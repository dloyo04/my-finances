[CmdletBinding()]
param(
    [switch]$All,
    [switch]$Cursor,
    [switch]$Kiro,
    [switch]$OpenCode,
    [Alias('AS')]
    [switch]$AndroidStudio,
    [switch]$Gemini,
    [switch]$Copilot,
    [switch]$Claude,
    [switch]$Codex,
    [switch]$Help
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$script:ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$script:RepoRoot = Split-Path -Parent $script:ScriptDir
$script:SkillsSource = $script:ScriptDir

function Show-Help {
    Write-Host "Usage: ./skills/setup.ps1 [-All] [-Cursor] [-Kiro] [-OpenCode] [-AndroidStudio] [-Gemini] [-Copilot] [-Claude] [-Codex] [-Help]"
    Write-Host ""
    Write-Host "Configure AI coding assistants for this repository."
    Write-Host "AGENTS.md stays canonical; assistant-specific files are compatibility or derived artifacts."
    Write-Host ""
    Write-Host "Options:"
    Write-Host "  -All        Configure all AI assistants"
    Write-Host "  -Cursor     Configure Cursor (.cursor/skills/ + legacy .cursorrules pointer)"
    Write-Host "  -Kiro       Configure Kiro"
    Write-Host "  -OpenCode   Configure OpenCode"
    Write-Host "  -AndroidStudio"
    Write-Host "              Configure Android Studio Agent Mode (.agent/skills/ derived from skills/)"
    Write-Host "  -Gemini     Configure Gemini CLI (.gemini/skills/ + GEMINI.md)"
    Write-Host "  -Copilot    Configure Copilot"
    Write-Host "  -Claude     Configure Claude Code (.claude/skills/ + CLAUDE.md @AGENTS.md import)"
    Write-Host "  -Codex      Configure Codex (.codex/skills/; reads AGENTS.md natively)"
    Write-Host "  -Help       Show this help message"
    Write-Host ""
    Write-Host "If no options are provided, runs in interactive mode."
    Write-Host ""
}

function Show-Menu {
    Write-Host "Which AI assistants do you use?" -ForegroundColor Cyan
    Write-Host "(Use numbers to toggle, Enter to confirm)" -ForegroundColor Cyan
    Write-Host ""

    $options = @(
        @{ Name = "Cursor"; Selected = $false; Flag = "Cursor" },
        @{ Name = "Kiro"; Selected = $false; Flag = "Kiro" },
        @{ Name = "OpenCode"; Selected = $true; Flag = "OpenCode" },
        @{ Name = "Android Studio"; Selected = $false; Flag = "AndroidStudio" },
        @{ Name = "Gemini CLI"; Selected = $false; Flag = "Gemini" },
        @{ Name = "Copilot"; Selected = $false; Flag = "Copilot" },
        @{ Name = "Claude"; Selected = $false; Flag = "Claude" },
        @{ Name = "Codex"; Selected = $false; Flag = "Codex" }
    )

    $done = $false
    while (-not $done) {
        for ($i = 0; $i -lt $options.Count; $i++) {
            $opt = $options[$i]
            if ($opt.Selected) {
                Write-Host "  [x] $($i + 1). $($opt.Name)" -ForegroundColor Green
            } else {
                Write-Host "  [ ] $($i + 1). $($opt.Name)"
            }
        }
        Write-Host ""
        Write-Host "  a. Select all" -ForegroundColor Yellow
        Write-Host "  n. Select none" -ForegroundColor Yellow
        Write-Host ""
        
        $choice = Read-Host "Toggle (1-8, a, n) or Enter to confirm"

        switch ($choice) {
            '1' { $options[0].Selected = -not $options[0].Selected }
            '2' { $options[1].Selected = -not $options[1].Selected }
            '3' { $options[2].Selected = -not $options[2].Selected }
            '4' { $options[3].Selected = -not $options[3].Selected }
            '5' { $options[4].Selected = -not $options[4].Selected }
            '6' { $options[5].Selected = -not $options[5].Selected }
            '7' { $options[6].Selected = -not $options[6].Selected }
            '8' { $options[7].Selected = -not $options[7].Selected }
            { $_ -in 'a', 'A' } { foreach ($opt in $options) { $opt.Selected = $true } }
            { $_ -in 'n', 'N' } { foreach ($opt in $options) { $opt.Selected = $false } }
            '' { $done = $true }
            default { Write-Host "Invalid option" -ForegroundColor Red }
        }
        
        if (-not $done) {
            Write-Host "`n-----------------------------------`n"
            Write-Host "Which AI assistants do you use?" -ForegroundColor Cyan
            Write-Host "(Use numbers to toggle, Enter to confirm)" -ForegroundColor Cyan
            Write-Host ""
        }
    }

    return $options
}

function Ensure-Directory([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path)) {
        New-Item -ItemType Directory -Path $Path | Out-Null
    }
}

function Reset-Target([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path)) {
        return
    }

    $item = Get-Item -LiteralPath $Path -Force
    if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
        Remove-Item -LiteralPath $Path -Force -Recurse
        return
    }

    $backup = "$Path.backup.$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"
    Move-Item -LiteralPath $Path -Destination $backup
}

function Link-Or-Copy-Skills([string]$Target) {
    Reset-Target -Path $Target

    try {
        # Try Junction first as it doesn't require admin privileges for directories on Windows
        New-Item -ItemType Junction -Path $Target -Target $script:SkillsSource | Out-Null
        Write-Host "  [OK] $Target -> skills/ (junction)" -ForegroundColor Green
    }
    catch {
        try {
            New-Item -ItemType SymbolicLink -Path $Target -Target $script:SkillsSource | Out-Null
            Write-Host "  [OK] $Target -> skills/ (symlink)" -ForegroundColor Green
        }
        catch {
            Copy-Item -LiteralPath $script:SkillsSource -Destination $Target -Recurse -Force
            Write-Host "  [OK] $Target -> skills/ (copied; links unavailable)" -ForegroundColor Yellow
        }
    }
}

function Copy-Agents([string]$TargetName) {
    $agentsFiles = Get-ChildItem -LiteralPath $script:RepoRoot -Filter AGENTS.md -Recurse -File |
        Where-Object { $_.FullName -notmatch '[\\/]\.[^\\/]+[\\/]' }

    $count = 0
    foreach ($file in $agentsFiles) {
        Copy-Item -LiteralPath $file.FullName -Destination (Join-Path $file.DirectoryName $TargetName) -Force
        $count++
    }

    Write-Host "  [OK] Copied $count AGENTS.md -> $TargetName" -ForegroundColor Green
}

function Write-ClaudeImports {
    # Exclude hidden assistant dirs (e.g. .claude\skills, .gemini\skills) whose
    # linked/copied skills/ would otherwise be traversed and produce duplicates.
    $agentsFiles = Get-ChildItem -LiteralPath $script:RepoRoot -Filter AGENTS.md -Recurse -File |
        Where-Object { $_.FullName -notmatch '[\\/]\.[^\\/]+[\\/]' }

    $count = 0
    foreach ($file in $agentsFiles) {
        $claudePath = Join-Path $file.DirectoryName 'CLAUDE.md'
        Set-Content -LiteralPath $claudePath -Value '@AGENTS.md'
        $count++
    }

    Write-Host "  [OK] Wrote $count CLAUDE.md (@AGENTS.md import)" -ForegroundColor Green
}

function Update-Gitignore {
    $gitignorePath = Join-Path $script:RepoRoot '.gitignore'
    $entries = @(
        '# AI Assistant Directories',
        '.cursor/skills/',
        '.kiro/skills/',
        '.opencode/skills/',
        '.agent/skills/',
        '.gemini/skills/',
        'GEMINI.md',
        '.github/copilot-instructions.md',
        '.claude/skills/',
        'CLAUDE.md',
        '.codex/skills/'
    )
    
    if (Test-Path $gitignorePath) {
        $content = Get-Content $gitignorePath -Raw
        $added = @()
        
        foreach ($entry in $entries) {
            if ($entry -eq '# AI Assistant Directories' -or $content -notmatch [regex]::Escape($entry)) {
                $added += $entry
            }
        }
        
        if ($added.Count -gt 1) {
            Add-Content $gitignorePath -Value "`n$([string]::Join("`n", $added))"
            Write-Host "  [OK] Updated .gitignore with AI assistant entries" -ForegroundColor Green
        } else {
            Write-Host "  [OK] .gitignore already contains AI assistant entries" -ForegroundColor Gray
        }
    } else {
        Set-Content $gitignorePath -Value ($entries -join "`n")
        Write-Host "  [OK] Created .gitignore with AI assistant entries" -ForegroundColor Green
    }
}

function Setup-Cursor {
    $base = Join-Path $script:RepoRoot '.cursor'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
    Write-Host "  [OK] Cursor uses AGENTS.md as canonical guidance; .cursorrules remains legacy compatibility only" -ForegroundColor Blue
    Write-Host "  [OK] .cursor/rules/ is intentionally not created" -ForegroundColor Blue
}

function Setup-Kiro {
    $base = Join-Path $script:RepoRoot '.kiro'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
}

function Setup-OpenCode {
    $base = Join-Path $script:RepoRoot '.opencode'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
}

function Setup-AndroidStudio {
    $base = Join-Path $script:RepoRoot '.agent'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
    Write-Host "  [OK] Android Studio reads derived skills from .agent/skills/; AGENTS.md and repo skills/ stay canonical" -ForegroundColor Blue
}

function Remove-StaleGeminiArtifacts {
    $agentsFiles = Get-ChildItem -LiteralPath $script:RepoRoot -Filter AGENTS.md -Recurse -File |
        Where-Object { $_.FullName -notmatch '[\\/]\.[^\\/]+[\\/]' }

    $removed = 0
    foreach ($file in $agentsFiles) {
        $geminiPath = Join-Path $file.DirectoryName 'GEMINI.md'
        if (Test-Path -LiteralPath $geminiPath) {
            Remove-Item -LiteralPath $geminiPath -Force
            $removed++
        }
    }

    if ($removed -gt 0) {
        Write-Host "  [OK] Removed $removed stale GEMINI.md artifact(s) to avoid Android Studio aiexclude conflicts" -ForegroundColor Yellow
        Write-Host "  [OK] Re-run with -Gemini too if you want Gemini CLI artifacts restored in the same pass" -ForegroundColor Blue
    }
}

function Setup-Gemini {
    $base = Join-Path $script:RepoRoot '.gemini'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
    Copy-Agents -TargetName 'GEMINI.md'
}

function Remove-StaleClaudeMd {
    $agentsFiles = Get-ChildItem -LiteralPath $script:RepoRoot -Filter AGENTS.md -Recurse -File |
        Where-Object { $_.FullName -notmatch '[\\/]\.[^\\/]+[\\/]' }

    $removed = 0
    foreach ($file in $agentsFiles) {
        $claudePath = Join-Path $file.DirectoryName 'CLAUDE.md'
        if (Test-Path -LiteralPath $claudePath) {
            Remove-Item -LiteralPath $claudePath -Force
            $removed++
        }
    }

    if ($removed -gt 0) {
        Write-Host "  [OK] Removed $removed stale CLAUDE.md artifact(s) to avoid Android Studio aiexclude conflicts" -ForegroundColor Yellow
        Write-Host "  [OK] Re-run with -Claude too if you want Claude Code artifacts restored in the same pass" -ForegroundColor Blue
    }
}

function Setup-Claude {
    $base = Join-Path $script:RepoRoot '.claude'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
    Write-ClaudeImports
}

function Setup-Codex {
    $base = Join-Path $script:RepoRoot '.codex'
    Ensure-Directory -Path $base
    Link-Or-Copy-Skills -Target (Join-Path $base 'skills')
    Write-Host "  [OK] Codex reads AGENTS.md natively; no derived instruction file is generated" -ForegroundColor Blue
}

function Setup-Copilot {
    $base = Join-Path $script:RepoRoot '.github'
    Ensure-Directory -Path $base
    $copilotInstructions = Join-Path $base 'copilot-instructions.md'
    $agentsPath = Join-Path $script:RepoRoot 'AGENTS.md'
    if (Test-Path -LiteralPath $agentsPath) {
        Copy-Item -LiteralPath $agentsPath -Destination $copilotInstructions -Force
        Write-Host "  [OK] Copilot: .github/copilot-instructions.md" -ForegroundColor Green
    } else {
        Write-Host "  [WARN] AGENTS.md not found in repo root" -ForegroundColor Yellow
    }
}

if ($Help) {
    Show-Help
    exit 0
}

if ($All) {
    $Cursor = $true
    $Kiro = $true
    $OpenCode = $true
    $AndroidStudio = $true
    $Gemini = $true
    $Copilot = $true
    $Claude = $true
    $Codex = $true
}

$isInteractive = -not ($Cursor -or $Kiro -or $OpenCode -or $AndroidStudio -or $Gemini -or $Copilot -or $Claude -or $Codex -or $All)

if ($isInteractive) {
    $selectedOptions = Show-Menu
    foreach ($opt in $selectedOptions) {
        if ($opt.Selected) {
            Set-Variable -Name $opt.Flag -Value $true -Scope Script
        }
    }
}

if (-not ($Cursor -or $Kiro -or $OpenCode -or $AndroidStudio -or $Gemini -or $Copilot -or $Claude -or $Codex)) {
    Write-Host "No AI assistants selected. Nothing to do." -ForegroundColor Yellow
    exit 0
}

$skillCount = @(Get-ChildItem -LiteralPath $script:SkillsSource -Recurse -Filter SKILL.md -File).Count
if ($skillCount -eq 0) {
    # If no SKILL.md found, still warn but proceed in case it's just a folder link they want
    Write-Host "Warning: No skills (SKILL.md) found in $($script:SkillsSource)" -ForegroundColor Yellow
    $skillCount = 0
}

Write-Host "AI Skills Setup"
Write-Host "==============="
Write-Host "Found $skillCount skills to configure" -ForegroundColor Blue
Write-Host ""

$steps = @()
if ($Cursor) { $steps += @{ Name = 'Cursor'; Action = { Setup-Cursor } } }
if ($Kiro) { $steps += @{ Name = 'Kiro'; Action = { Setup-Kiro } } }
if ($OpenCode) { $steps += @{ Name = 'OpenCode'; Action = { Setup-OpenCode } } }
if ($AndroidStudio) { $steps += @{ Name = 'Android Studio'; Action = { Setup-AndroidStudio } } }
if ($Gemini) { $steps += @{ Name = 'Gemini CLI'; Action = { Setup-Gemini } } }
if ($Copilot) { $steps += @{ Name = 'Copilot'; Action = { Setup-Copilot } } }
if ($Claude) { $steps += @{ Name = 'Claude'; Action = { Setup-Claude } } }
if ($Codex) { $steps += @{ Name = 'Codex'; Action = { Setup-Codex } } }

for ($i = 0; $i -lt $steps.Count; $i++) {
    $step = $steps[$i]
    Write-Host "[$($i + 1)/$($steps.Count)] Setting up $($step.Name)..." -ForegroundColor Yellow
    & $step.Action
    if ($step.Name -eq 'Android Studio' -and -not $Gemini) {
        Remove-StaleGeminiArtifacts
    }
    if ($step.Name -eq 'Android Studio' -and -not $Claude) {
        Remove-StaleClaudeMd
    }
}

# Update .gitignore
Write-Host ""
Write-Host "Updating .gitignore..." -ForegroundColor Yellow
Update-Gitignore

Write-Host ""
Write-Host "Successfully configured AI skills!" -ForegroundColor Green
Write-Host ""
Write-Host "Configured:"
if ($Cursor) { Write-Host "  - Cursor:      .cursor/skills/ + legacy .cursorrules pointer to AGENTS.md" }
if ($Kiro) { Write-Host "  - Kiro:        .kiro/skills/" }
if ($OpenCode) { Write-Host "  - OpenCode:    .opencode/skills/" }
if ($AndroidStudio) { Write-Host "  - Android Studio: .agent/skills/ (derived from skills/)" }
if ($Gemini) { Write-Host "  - Gemini CLI:  .gemini/skills/ + GEMINI.md" }
if ($Copilot) { Write-Host "  - Copilot:     .github/copilot-instructions.md" }
if ($Claude) { Write-Host "  - Claude:      .claude/skills/ + CLAUDE.md (@AGENTS.md import)" }
if ($Codex) { Write-Host "  - Codex:       .codex/skills/ (AGENTS.md native)" }
Write-Host ""
Write-Host "Note: Restart your AI assistant to load the skills." -ForegroundColor Blue
Write-Host "      AGENTS.md and repo skills/ remain canonical - edit them, then re-run this script." -ForegroundColor Blue
if ($AndroidStudio) {
    Write-Host "      .agent/skills/ is a derived Android Studio artifact; do not edit it directly." -ForegroundColor Blue
    if (-not $Gemini) {
        Write-Host "      Android Studio-only setup removes generated GEMINI.md artifacts; re-run with -Gemini if you still need Gemini CLI files." -ForegroundColor Blue
    }
    if (-not $Claude) {
        Write-Host "      Android Studio-only setup removes generated CLAUDE.md artifacts; re-run with -Claude if you still need Claude Code files." -ForegroundColor Blue
    }
}
if ($Cursor) {
    Write-Host "      .cursorrules is legacy compatibility only, and .cursor/rules/ stays absent unless a proven derived need appears." -ForegroundColor Blue
}
