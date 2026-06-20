---
name: skill-sync
description: "Trigger: When updating skill metadata, regenerating Auto-invoke tables, or running sync.ps1/sync.sh. Syncs skill metadata to AGENTS.md files."
license: Apache-2.0
metadata:
  author: afv-clone
  version: "1.0"
  scope: [root, skills]
  auto_invoke:
    - "After creating/modifying a skill"
    - "Regenerate AGENTS.md Auto-invoke tables"
    - "Troubleshoot why a skill is missing from AGENTS.md auto-invoke"
---

## Activation Contract

Load this skill when:
- Creating, editing, or deleting skills in the `skills/` folder.
- Updating `metadata.scope` or `metadata.auto_invoke` in skill frontmatter.
- Manually triggering `./skills/skill-sync/assets/sync.ps1` or `./skills/skill-sync/assets/sync.sh`.
- Rebuilding `AGENTS.md` index files or debugging missing auto-invoke listings.

## Hard Rules

- ALWAYS declare `metadata.scope` as an array (e.g., `[root, composeApp]`) in each skill.
- ALWAYS declare `metadata.auto_invoke` as a list of strings or single string describing user actions that trigger the skill.
- ALWAYS skip generating table entries for skills with `metadata.reference_only: true`.
- NEVER commit changes to skill frontmatter without running the sync script (`sync.ps1` or `sync.sh`).
- ALWAYS ensure the sync script updates corresponding `AGENTS.md` files for matching scopes.

## Decision Gates

| Situation | Action |
|-----------|--------|
| Skill is for historical reference or design only | Set `metadata.reference_only: true` and omit `auto_invoke` |
| Skill targets multiple modules | Define multiple scope elements (e.g., `scope: [root, composeApp, app]`) |
| Environment is running Windows OS | Execute `.\skills\skill-sync\assets\sync.ps1` |
| Environment is running Unix/macOS | Execute `./skills/skill-sync/assets/sync.sh` |

## Execution Steps

1. **Verify Metadata**: Ensure the target skill contains `metadata.scope` and `metadata.auto_invoke` (or `reference_only`).
2. **Select Sync Script**: Locate the OS-appropriate sync script in `skills/skill-sync/assets/`.
3. **Execute Sync**: Run the script (add `-DryRun` or `--dry-run` to preview changes).
4. **Inspect Output**: Review updated `AGENTS.md` files to verify that the auto-invoke table has updated correctly.
5. **Resolve Mismatches**: If a skill is missing, confirm it is not marked `reference_only` and that its scope matches the directory of the target `AGENTS.md`.

## Output Contract

- Updated `AGENTS.md` files containing correctly formatted auto-invoke markdown tables.

### Code Example

```powershell
# Run full sync on Windows
.\skills\skill-sync\assets\sync.ps1
```

```bash
# Run full sync on Bash
./skills/skill-sync/assets/sync.sh
```

## References

- **Conventions**: [AGENTS.md](../../AGENTS.md)
- **Skill Creator**: [skill-creator](../skill-creator/SKILL.md)
