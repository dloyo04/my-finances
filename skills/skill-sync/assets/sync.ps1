#!/usr/bin/env pwsh

[CmdletBinding()]
param(
    [switch]$DryRun,
    [string]$Scope
)

$ErrorActionPreference = 'Stop'

$validScopes = @('root', 'androidApp', 'shared', 'composeApp', 'app', 'iosApp', 'skills')
if ($Scope -and $Scope -notin $validScopes) {
    throw "Unknown scope '$Scope'. Valid scopes: $($validScopes -join ', ')"
}

function Write-Info($message) {
    Write-Host $message -ForegroundColor Cyan
}

function Write-Warn($message) {
    Write-Host $message -ForegroundColor Yellow
}

function Write-Success($message) {
    Write-Host $message -ForegroundColor Green
}

function Get-AgentsPath([string]$repoRoot, [string]$scopeName) {
    switch ($scopeName) {
        'root' { return [System.IO.Path]::Combine($repoRoot, 'AGENTS.md') }
        'androidApp' { return [System.IO.Path]::Combine($repoRoot, 'androidApp', 'AGENTS.md') }
        'shared' { return [System.IO.Path]::Combine($repoRoot, 'shared', 'AGENTS.md') }
        'composeApp' { return [System.IO.Path]::Combine($repoRoot, 'composeApp', 'AGENTS.md') }
        'app' { return [System.IO.Path]::Combine($repoRoot, 'app', 'AGENTS.md') }
        'iosApp' { return [System.IO.Path]::Combine($repoRoot, 'iosApp', 'AGENTS.md') }
        'skills' { return [System.IO.Path]::Combine($repoRoot, 'skills', 'AGENTS.md') }
        default { return $null }
    }
}

function Unquote-Scalar([string]$value) {
    if ($null -eq $value) {
        return ''
    }

    $trimmed = $value.Trim()
    if ($trimmed.Length -ge 2) {
        if (($trimmed.StartsWith('"') -and $trimmed.EndsWith('"')) -or ($trimmed.StartsWith("'") -and $trimmed.EndsWith("'"))) {
            return $trimmed.Substring(1, $trimmed.Length - 2)
        }
    }

    return $trimmed
}

function Parse-InlineList([string]$value) {
    $trimmed = $value.Trim()
    if (-not ($trimmed.StartsWith('[') -and $trimmed.EndsWith(']'))) {
        return @()
    }

    $inner = $trimmed.Substring(1, $trimmed.Length - 2).Trim()
    if ([string]::IsNullOrWhiteSpace($inner)) {
        return @()
    }

    return @(
        $inner.Split(',') |
            ForEach-Object { Unquote-Scalar $_ } |
            Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
    )
}

function Read-ListValue {
    param(
        [string[]]$Lines,
        [int]$StartIndex,
        [string]$InlineValue,
        [ref]$LastIndex,
        [switch]$SplitScalarOnComma
    )

    $items = New-Object System.Collections.Generic.List[string]
    $trimmedInline = $InlineValue.Trim()

    if ($trimmedInline) {
        if ($trimmedInline.StartsWith('[') -and $trimmedInline.EndsWith(']')) {
            foreach ($item in Parse-InlineList $trimmedInline) {
                $items.Add($item)
            }
        }
        elseif ($SplitScalarOnComma) {
            foreach ($item in ($trimmedInline -split ',')) {
                $parsed = Unquote-Scalar $item
                if (-not [string]::IsNullOrWhiteSpace($parsed)) {
                    $items.Add($parsed)
                }
            }
        }
        else {
            $parsed = Unquote-Scalar $trimmedInline
            if (-not [string]::IsNullOrWhiteSpace($parsed)) {
                $items.Add($parsed)
            }
        }

        $LastIndex.Value = $StartIndex
        return $items.ToArray()
    }

    $index = $StartIndex + 1
    while ($index -lt $Lines.Length) {
        $line = $Lines[$index]
        if ($line -match '^\s*-[ ]*(.+?)\s*$') {
            $parsed = Unquote-Scalar $matches[1]
            if (-not [string]::IsNullOrWhiteSpace($parsed)) {
                $items.Add($parsed)
            }
            $index++
            continue
        }
        break
    }

    $LastIndex.Value = $index - 1
    return $items.ToArray()
}

function Get-FrontmatterLines([string]$filePath) {
    $raw = [System.IO.File]::ReadAllText($filePath)
    $match = [regex]::Match($raw, '(?s)^---\r?\n(.*?)\r?\n---\r?\n')
    if (-not $match.Success) {
        return @()
    }

    return ($match.Groups[1].Value -split "`r?`n")
}

function Get-SkillMetadata([string]$filePath) {
    $lines = Get-FrontmatterLines $filePath
    if ($lines.Count -eq 0) {
        return $null
    }

    $name = $null
    $scopes = @()
    $autoInvoke = @()
    $referenceOnly = $false

    for ($i = 0; $i -lt $lines.Length; $i++) {
        $line = $lines[$i]

        if (-not $name -and $line -match '^name:\s*(.+?)\s*$') {
            $name = Unquote-Scalar $matches[1]
            continue
        }

        if ($line -match '^metadata:\s*$') {
            $i++
            while ($i -lt $lines.Length) {
                $metaLine = $lines[$i]
                if ($metaLine -notmatch '^\s+') {
                    $i--
                    break
                }

                if ($metaLine -match '^\s+scope:\s*(.*?)\s*$') {
                    $lastIndex = $i
                    $scopes = Read-ListValue -Lines $lines -StartIndex $i -InlineValue $matches[1] -LastIndex ([ref]$lastIndex) -SplitScalarOnComma
                    $i = $lastIndex + 1
                    continue
                }

                if ($metaLine -match '^\s+auto_invoke:\s*(.*?)\s*$') {
                    $lastIndex = $i
                    $autoInvoke = Read-ListValue -Lines $lines -StartIndex $i -InlineValue $matches[1] -LastIndex ([ref]$lastIndex)
                    $i = $lastIndex + 1
                    continue
                }

                if ($metaLine -match '^\s+reference_only:\s*(.*?)\s*$') {
                    $referenceOnly = (Unquote-Scalar $matches[1]).ToLowerInvariant() -eq 'true'
                    $i++
                    continue
                }

                $i++
            }
        }
    }

    return [pscustomobject]@{
        Name = $name
        Scope = @($scopes)
        AutoInvoke = @($autoInvoke)
        ReferenceOnly = $referenceOnly
        FilePath = $filePath
    }
}

function New-AutoInvokeSection {
    param(
        [Parameter(Mandatory)]
        [object[]]$Entries,
        [Parameter(Mandatory)]
        [string]$Newline
    )

    $sectionLines = New-Object System.Collections.Generic.List[string]
    $sectionLines.Add('### Auto-invoke Skills')
    $sectionLines.Add('')
    $sectionLines.Add('When performing these actions, ALWAYS invoke the corresponding skill FIRST:')
    $sectionLines.Add('')
    $sectionLines.Add('| Action | Skill |')
    $sectionLines.Add('|--------|-------|')

    $rows = foreach ($entry in $Entries) {
        foreach ($action in $entry.Actions) {
            if (-not [string]::IsNullOrWhiteSpace($action)) {
                [pscustomobject]@{
                    Action = $action.Trim()
                    Skill = $entry.Skill
                }
            }
        }
    }

    foreach ($row in ($rows | Sort-Object Action, Skill)) {
        $sectionLines.Add("| $($row.Action) | ``$($row.Skill)`` |")
    }

    return ($sectionLines -join $Newline)
}

function Update-AgentsContent {
    param(
        [string]$Content,
        [string]$Section,
        [string]$Newline
    )

    $sectionHeading = [regex]::Match($Content, '(?m)^### Auto-invoke Skills$')
    if ($sectionHeading.Success) {
        $tailStart = [regex]::Match($Content.Substring($sectionHeading.Index + $sectionHeading.Length), '(?m)^(---|## )')
        $suffixIndex = if ($tailStart.Success) {
            $sectionHeading.Index + $sectionHeading.Length + $tailStart.Index
        }
        else {
            $Content.Length
        }

        return $Content.Substring(0, $sectionHeading.Index) + $Section + $Newline + $Newline + $Content.Substring($suffixIndex)
    }

    $availableSkills = [regex]::Match($Content, '(?m)^## Available Skills$')
    if ($availableSkills.Success) {
        $rest = $Content.Substring($availableSkills.Index + $availableSkills.Length)
        $insertAfter = [regex]::Match($rest, '(?m)^(---|## )')
        if ($insertAfter.Success) {
            $insertIndex = $availableSkills.Index + $availableSkills.Length + $insertAfter.Index
            return $Content.Substring(0, $insertIndex) + $Section + $Newline + $Newline + $Content.Substring($insertIndex)
        }
    }

    $trimmed = $Content.TrimEnd("`r", "`n")
    return $trimmed + $Newline + $Newline + $Section + $Newline
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = [System.IO.Path]::GetFullPath((Join-Path $scriptDir '..\..\..'))
$skillsDir = Join-Path $repoRoot 'skills'

Write-Info 'Skill Sync - Updating AGENTS.md Auto-invoke sections'
Write-Host '========================================================'
Write-Host ''

$skillsByScope = @{}
$missingMetadata = New-Object System.Collections.Generic.List[object]

$skillFiles = Get-ChildItem -Path $skillsDir -Directory |
    Sort-Object Name |
    ForEach-Object {
        $skillFile = Join-Path $_.FullName 'SKILL.md'
        if (Test-Path $skillFile) {
            Get-Item $skillFile
        }
    }

foreach ($skillFile in $skillFiles) {
    $metadata = Get-SkillMetadata $skillFile.FullName
    if ($null -eq $metadata) {
        continue
    }

    if ($metadata.ReferenceOnly) {
        continue
    }

    if ([string]::IsNullOrWhiteSpace($metadata.Name) -or $metadata.Scope.Count -eq 0 -or $metadata.AutoInvoke.Count -eq 0) {
        $missingParts = New-Object System.Collections.Generic.List[string]
        if ([string]::IsNullOrWhiteSpace($metadata.Name)) { $missingParts.Add('name') }
        if ($metadata.Scope.Count -eq 0) { $missingParts.Add('scope') }
        if ($metadata.AutoInvoke.Count -eq 0) { $missingParts.Add('auto_invoke') }
        $missingMetadata.Add([pscustomobject]@{
            Name = if ($metadata.Name) { $metadata.Name } else { $skillFile.Directory.Name }
            Missing = ($missingParts -join ', ')
        })
        continue
    }

    foreach ($scopeName in $metadata.Scope) {
        if ($Scope -and $scopeName -ne $Scope) {
            continue
        }

        if ($scopeName -notin $validScopes) {
            Write-Warn "Warning: Unknown scope '$scopeName' in $($skillFile.FullName)"
            continue
        }

        if (-not $skillsByScope.ContainsKey($scopeName)) {
            $skillsByScope[$scopeName] = New-Object System.Collections.Generic.List[object]
        }

        $skillsByScope[$scopeName].Add([pscustomobject]@{
            Skill = $metadata.Name
            Actions = @($metadata.AutoInvoke)
        })
    }
}

foreach ($scopeName in $validScopes) {
    if ($Scope -and $scopeName -ne $Scope) {
        continue
    }

    if (-not $skillsByScope.ContainsKey($scopeName)) {
        continue
    }

    $agentsPath = Get-AgentsPath -repoRoot $repoRoot -scopeName $scopeName
    if (-not $agentsPath -or -not (Test-Path $agentsPath)) {
        Write-Warn "Warning: No AGENTS.md found for scope '$scopeName'"
        continue
    }

    $displayPath = Resolve-Path -LiteralPath $agentsPath | ForEach-Object {
        $_.Path.Replace($repoRoot + [System.IO.Path]::DirectorySeparatorChar, '')
    }

    Write-Info "Processing: $scopeName -> $displayPath"

    $existingContent = [System.IO.File]::ReadAllText($agentsPath)
    $newline = if ($existingContent.Contains("`r`n")) { "`r`n" } else { "`n" }
    $section = New-AutoInvokeSection -Entries $skillsByScope[$scopeName].ToArray() -Newline $newline

    if ($DryRun) {
        Write-Warn "[DRY RUN] Would update $displayPath with:"
        Write-Host $section
        Write-Host ''
        continue
    }

    $updatedContent = Update-AgentsContent -Content $existingContent -Section $section -Newline $newline
    [System.IO.File]::WriteAllText($agentsPath, $updatedContent)
    Write-Success '  ✓ Updated Auto-invoke section'
}

Write-Host ''
Write-Success 'Done!'
Write-Host ''
Write-Info 'Skills missing sync metadata:'

if ($missingMetadata.Count -eq 0) {
    Write-Success '  All skills have sync metadata'
}
else {
    foreach ($entry in $missingMetadata) {
        Write-Warn "  $($entry.Name) - missing: $($entry.Missing)"
    }
}
