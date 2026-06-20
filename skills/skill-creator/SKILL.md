---
name: skill-creator
description: "Trigger: When creating new skills or documenting agent conventions. Guidelines for skill structures, naming conventions, and file layouts."
license: Apache-2.0
metadata:
  author: afv-clone
  version: "1.0"
  scope: [root, skills]
  auto_invoke: "Creating new skills"
---

## Activation Contract

Load this skill when:
- Creating a new skill folder under `skills/`.
- Structuring or documenting project-specific patterns, conventions, or guides for agents.
- Defining triggers, metadata, scopes, and tools for new skill integrations.

## Hard Rules

- ALWAYS name skills in lowercase hyphenated format (e.g., `kotlin-multiplatform`).
- ALWAYS place the main instructions file in `skills/{skill-name}/SKILL.md`.
- NEVER include a `Keywords` section in the skill document.
- ALWAYS place supporting templates, schemas, and larger examples in `skills/{skill-name}/assets/`.
- ALWAYS place references to other local documents under `skills/{skill-name}/references/`.
- NEVER link to external URLs; references MUST be relative paths or use `file://` scheme.
- ALWAYS update `AGENTS.md` index after creating a skill (manually or via sync scripts).

## Decision Gates

| Situation | Action |
|-----------|--------|
| Creating a generic technology skill | Use `{technology}` (e.g., `kotlin-testing`) |
| Creating a project-specific skill | Use `{project}-{component}` (e.g., `afv-compose`) |
| Creating an action-oriented workflow | Use `{action}-{target}` (e.g., `skill-sync`) |
| Need code templates or JSON schemas | Store in `assets/` subdirectory |
| Link to developer guides or local files | Store in `references/` subdirectory |

## Execution Steps

1. **Verify Uniqueness**: Check existing directories under `skills/` to ensure the skill is new.
2. **Create Directories**: Create `skills/{skill-name}/`, and optionally `assets/` and `references/`.
3. **Write SKILL.md**: Draft the file using the standard template: Frontmatter, Activation, Hard Rules, Decision Gates, Execution, Output, References.
4. **Populate Assets**: Write supporting documents, code snippets, or schemas to the `assets/` folder.
5. **Populate References**: Link to local files in the project.
6. **Register Skill**: Run `skills/skill-sync/assets/sync.ps1` to update target index files and `AGENTS.md`.

## Output Contract

- A fully structured `skills/{skill-name}/` folder.
- A compliant `SKILL.md` file matching the template.
- Updated `AGENTS.md` index.

## References

- **Standard Template**: [assets/SKILL-TEMPLATE.md](assets/SKILL-TEMPLATE.md)
- **Style Guide**: Global `skill-writing` skill (auto-loaded by agents).
