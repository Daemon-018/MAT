#!/usr/bin/env node
/**
 * opencode-mcp — a minimal MCP (stdio) server that exposes the OpenCode CLI
 * as tools, so another agent (Freebuff Desktop/CLI, Claude, Codex, ...) can
 * hand work to OpenCode and read the result back.
 *
 * Tools:
 *   opencode_ask    Run `opencode run` with a prompt and return its answer.
 *   opencode_status Git branch / status / recent commits for a repo root.
 *
 * Env:
 *   OPENCODE_CLI        Full path to opencode-cli.exe (auto-detected otherwise)
 *   OPENCODE_MCP_ROOTS  Semicolon-separated list of directories this server may
 *                       operate in. Defaults to the directory this file lives
 *                       two levels above (the MAT repo).
 *
 * The server writes protocol messages to stdout only; diagnostics go to stderr.
 */

import { spawn } from 'node:child_process';
import { existsSync, readdirSync } from 'node:fs';
import path from 'node:path';
import process from 'node:process';
import readline from 'node:readline';

const SERVER_INFO = { name: 'opencode-mcp', version: '0.1.0' };
const SUPPORTED_PROTOCOLS = ['2024-11-05', '2025-03-26', '2025-06-18'];
const DEFAULT_PROTOCOL = '2025-06-18';

const REPO_ROOT = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1')), '..', '..');

const ROOTS = (process.env.OPENCODE_MCP_ROOTS || REPO_ROOT)
  .split(';')
  .map((p) => p.trim())
  .filter(Boolean)
  .map((p) => path.resolve(p));

function log(...args) {
  process.stderr.write(`[opencode-mcp] ${args.join(' ')}\n`);
}

/** Find the newest installed OpenCode CLI. */
function findCli() {
  if (process.env.OPENCODE_CLI) return process.env.OPENCODE_CLI;

  const appData = process.env.APPDATA;
  if (appData) {
    const cliRoot = path.join(appData, 'ai.opencode.desktop', 'cli');
    if (existsSync(cliRoot)) {
      const versions = readdirSync(cliRoot, { withFileTypes: true })
        .filter((d) => d.isDirectory())
        .map((d) => d.name)
        .sort()
        .reverse();
      for (const v of versions) {
        const candidate = path.join(cliRoot, v, 'opencode-cli.exe');
        if (existsSync(candidate)) return candidate;
      }
    }
  }
  return 'opencode';
}

/** Resolve git without relying on PATH (Git for Windows is not always on it). */
function findGit() {
  const candidates = [
    'C:\\Program Files\\Git\\cmd\\git.exe',
    'C:\\Program Files (x86)\\Git\\cmd\\git.exe',
    path.join(process.env.LOCALAPPDATA || '', 'Programs', 'Git', 'cmd', 'git.exe'),
  ];
  for (const c of candidates) if (c && existsSync(c)) return c;
  return 'git';
}

/**
 * The parent process is usually another agent (OpenCode/Freebuff), whose
 * OPENCODE_* variables would make the child attach to that session and hang.
 * Strip them so every call is a clean, independent headless run.
 */
function childEnv() {
  const env = { ...process.env, NO_COLOR: '1' };
  for (const key of Object.keys(env)) {
    if (key.startsWith('OPENCODE') || key === 'AI_AGENT') delete env[key];
  }
  return env;
}

function resolveRoot(requested) {
  const root = requested ? path.resolve(requested) : ROOTS[0];
  const allowed = ROOTS.some((r) => root === r || root.startsWith(r + path.sep));
  if (!allowed) {
    throw new Error(
      `Directory not allowed: ${root}. Allowed roots: ${ROOTS.join(', ')} (set OPENCODE_MCP_ROOTS to change).`,
    );
  }
  if (!existsSync(root)) throw new Error(`Directory does not exist: ${root}`);
  return root;
}

/** Run a command, capture output, and enforce a timeout. */
function run(command, args, { cwd, timeoutMs }) {
  return new Promise((resolve) => {
    const child = spawn(command, args, {
      cwd,
      windowsHide: true,
      stdio: ['ignore', 'pipe', 'pipe'],
      env: childEnv(),
    });

    let stdout = '';
    let stderr = '';
    let timedOut = false;

    const timer = setTimeout(() => {
      timedOut = true;
      child.kill();
    }, timeoutMs);

    child.stdout.on('data', (d) => (stdout += d.toString()));
    child.stderr.on('data', (d) => (stderr += d.toString()));
    child.on('error', (err) => {
      clearTimeout(timer);
      resolve({ code: -1, stdout, stderr: `${stderr}\n${err.message}`.trim(), timedOut });
    });
    child.on('close', (code) => {
      clearTimeout(timer);
      resolve({ code, stdout, stderr, timedOut });
    });
  });
}

const TOOLS = [
  {
    name: 'opencode_ask',
    description:
      'Ask OpenCode (running in this repo) to do something and return its final answer. ' +
      'Each call starts a fresh headless OpenCode session unless `session` is given. ' +
      'OpenCode has full file/terminal tools, so prompts must be specific about scope.',
    inputSchema: {
      type: 'object',
      properties: {
        prompt: { type: 'string', description: 'The message/task for OpenCode.' },
        workdir: {
          type: 'string',
          description: 'Directory to run in. Must be inside an allowed root. Defaults to the repo root.',
        },
        session: {
          type: 'string',
          description: 'Continue a specific OpenCode session ID instead of starting a new one.',
        },
        model: { type: 'string', description: 'Optional provider/model[#variant] override.' },
        auto_approve: {
          type: 'boolean',
          description:
            'Auto-approve OpenCode permission prompts (--auto). Only set for tasks you already scoped.',
        },
        timeout_seconds: {
          type: 'integer',
          description: 'Maximum run time. Default 900.',
          minimum: 30,
          maximum: 3600,
        },
      },
      required: ['prompt'],
      additionalProperties: false,
    },
  },
  {
    name: 'opencode_status',
    description: 'Report git branch, working-tree status, and recent commits for a repo root.',
    inputSchema: {
      type: 'object',
      properties: {
        workdir: { type: 'string', description: 'Repo root (defaults to the configured root).' },
        commits: { type: 'integer', description: 'How many recent commits to list. Default 5.' },
      },
      additionalProperties: false,
    },
  },
];

async function callTool(name, args) {
  if (name === 'opencode_ask') {
    const root = resolveRoot(args?.workdir);
    const cli = findCli();
    const cliArgs = ['run', '--standalone'];
    if (args.session) cliArgs.push('--session', args.session);
    if (args.model) cliArgs.push('--model', args.model);
    if (args.auto_approve) cliArgs.push('--auto');
    cliArgs.push(args.prompt);

    const timeoutMs = Math.min(Math.max(args.timeout_seconds ?? 900, 30), 3600) * 1000;
    log(`ask: cwd=${root} timeout=${timeoutMs}ms`);
    const result = await run(cli, cliArgs, { cwd: root, timeoutMs });

    const text = result.stdout.trim() || result.stderr.trim() || '(no output)';
    const failed = result.timedOut || result.code !== 0;
    let body = text;
    if (result.timedOut) body = `Timed out after ${timeoutMs / 1000}s.\n\n${text}`;
    else if (result.code !== 0) body = `OpenCode exited with code ${result.code}.\n\n${text}`;
    return { content: [{ type: 'text', text: body }], isError: failed };
  }

  if (name === 'opencode_status') {
    const root = resolveRoot(args?.workdir);
    const count = String(Math.min(Math.max(args?.commits ?? 5, 1), 50));
    const git = findGit();
    const [branch, status, logOut] = await Promise.all([
      run(git, ['rev-parse', '--abbrev-ref', 'HEAD'], { cwd: root, timeoutMs: 20000 }),
      run(git, ['status', '--short'], { cwd: root, timeoutMs: 20000 }),
      run(git, ['log', `-${count}`, '--oneline'], { cwd: root, timeoutMs: 20000 }),
    ]);
    const text = [
      `root: ${root}`,
      `branch: ${branch.stdout.trim() || branch.stderr.trim()}`,
      '',
      'status (empty = clean):',
      status.stdout.trim() || '(clean)',
      '',
      `last ${count} commits:`,
      logOut.stdout.trim() || '(none)',
    ].join('\n');
    return { content: [{ type: 'text', text }] };
  }

  throw new Error(`Unknown tool: ${name}`);
}

const handlers = {
  initialize(msg) {
    const requested = msg.params?.protocolVersion;
    const protocolVersion = SUPPORTED_PROTOCOLS.includes(requested) ? requested : DEFAULT_PROTOCOL;
    return {
      protocolVersion,
      capabilities: { tools: { listChanged: false } },
      serverInfo: SERVER_INFO,
    };
  },
  ping() {
    return {};
  },
  'tools/list'() {
    return { tools: TOOLS };
  },
  async 'tools/call'(msg) {
    const { name, arguments: args } = msg.params ?? {};
    try {
      return await callTool(name, args ?? {});
    } catch (err) {
      return { content: [{ type: 'text', text: String(err?.message ?? err) }], isError: true };
    }
  },
  'resources/list'() {
    return { resources: [] };
  },
  'prompts/list'() {
    return { prompts: [] };
  },
};

const send = (id, result) => {
  process.stdout.write(JSON.stringify({ jsonrpc: '2.0', id, result }) + '\n');
};
const sendError = (id, code, message) => {
  process.stdout.write(JSON.stringify({ jsonrpc: '2.0', id, error: { code, message } }) + '\n');
};

const rl = readline.createInterface({ input: process.stdin });
rl.on('line', async (line) => {
  const trimmed = line.trim();
  if (!trimmed) return;

  let msg;
  try {
    msg = JSON.parse(trimmed);
  } catch {
    sendError(null, -32700, 'Parse error');
    return;
  }

  // Notifications carry no id and expect no response.
  if (msg.id === undefined || msg.id === null) return;

  const handler = handlers[msg.method];
  if (!handler) {
    sendError(msg.id, -32601, `Method not found: ${msg.method}`);
    return;
  }

  try {
    send(msg.id, await handler(msg));
  } catch (err) {
    sendError(msg.id, -32603, String(err?.message ?? err));
  }
});

rl.on('close', () => process.exit(0));

log(`ready (roots: ${ROOTS.join(', ')})`);
