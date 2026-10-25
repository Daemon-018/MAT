# Ask OpenCode to do something in this repo and print its answer.
# Usage: .\scripts\agents\ask-opencode.ps1 -Prompt "Summarize docs/AGENT_STATUS.md"
#        .\scripts\agents\ask-opencode.ps1 -Prompt "Fix the failing test" -Auto
param(
    [Parameter(Mandatory = $true)][string]$Prompt,
    [string]$Workdir,
    [string]$Session,
    [switch]$Auto
)

$ErrorActionPreference = 'Stop'

# $PSScriptRoot can be empty depending on how the script is launched; fall back to
# the invocation path so the default workdir still resolves to the repo root.
if (-not $Workdir) {
    $scriptRoot = $PSScriptRoot
    if (-not $scriptRoot) { $scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path }
    if (-not $scriptRoot) { throw 'Cannot determine script directory; pass -Workdir explicitly.' }
    $Workdir = (Resolve-Path (Join-Path $scriptRoot '..\..')).Path
}

function Find-OpenCodeCli {
    if ($env:OPENCODE_CLI -and (Test-Path $env:OPENCODE_CLI)) { return $env:OPENCODE_CLI }
    $root = Join-Path $env:APPDATA 'ai.opencode.desktop\cli'
    if (Test-Path $root) {
        $candidate = Get-ChildItem $root -Directory |
            Sort-Object Name -Descending |
            ForEach-Object { Join-Path $_.FullName 'opencode-cli.exe' } |
            Where-Object { Test-Path $_ } |
            Select-Object -First 1
        if ($candidate) { return $candidate }
    }
    $cmd = Get-Command opencode -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw 'OpenCode CLI not found. Set $env:OPENCODE_CLI.'
}

$cli = Find-OpenCodeCli
$cliArgs = @('run', '--standalone')
if ($Session) { $cliArgs += @('--session', $Session) }
if ($Auto) { $cliArgs += '--auto' }
$cliArgs += $Prompt

# A parent agent's OPENCODE_* variables make the child attach to that session.
$saved = @{}
Get-ChildItem Env: | Where-Object { $_.Name -like 'OPENCODE*' -or $_.Name -eq 'AI_AGENT' } | ForEach-Object {
    $saved[$_.Name] = $_.Value
    Remove-Item "Env:$($_.Name)" -ErrorAction SilentlyContinue
}

try {
    Push-Location $Workdir
    # OpenCode writes progress logs to stderr; with ErrorActionPreference=Stop a
    # native command's stderr would abort the whole script, so relax it here.
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        # Convert merged error records to plain text so PowerShell does not prepend a
        # NativeCommandError banner to every run (it writes logs to stderr).
        & $cli @cliArgs 2>&1 | ForEach-Object {
            if ($_ -is [System.Management.Automation.ErrorRecord]) { $_.ToString() } else { "$_" }
        } | Out-String -Stream
    } finally {
        $ErrorActionPreference = $prevEap
    }
} finally {
    Pop-Location
    foreach ($k in $saved.Keys) { Set-Item "Env:$k" $saved[$k] }
}
