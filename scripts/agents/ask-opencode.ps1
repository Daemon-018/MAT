# Ask OpenCode to do something in this repo and print its answer.
# Usage: .\scripts\agents\ask-opencode.ps1 -Prompt "Summarize docs/AGENT_STATUS.md"
#        .\scripts\agents\ask-opencode.ps1 -Prompt "Fix the failing test" -Auto
param(
    [Parameter(Mandatory = $true)][string]$Prompt,
    [string]$Workdir = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path,
    [string]$Session,
    [switch]$Auto
)

$ErrorActionPreference = 'Stop'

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
    & $cli @args 2>&1 | Out-String -Stream
} finally {
    Pop-Location
    foreach ($k in $saved.Keys) { Set-Item "Env:$k" $saved[$k] }
}
