---
name: skill-writing
description: "Trigger: When creating or refactoring skills. LLM-first skill writing guide — required structure, token budget, hard rules, decision gates, and quality checks."
license: Apache-2.0
metadata:
  author: gentleman-programming
  version: "1.0"
  reference_only: true
---

## Activation Contract

Load this skill when:
- Creating a new SKILL.md
- Refactoring an existing skill
- User asks to review skill quality or style

## Hard Rules

- `description` MUST be one physical line, YAML-safe, quoted, trigger words first, ≤250 chars
- Body target: 180–450 tokens. Max: 1000 tokens — move extras to `assets/` or `references/`
- Required sections in order: Frontmatter → Activation Contract → Hard Rules → Decision Gates → Execution Steps → Output Contract → References
- Never add Keywords section — discovery uses frontmatter only
- Never use external URLs as primary references — local files only
- Never explain history, motivation, or tutorial background in the skill body

## Decision Gates

| Situation | Action |
|-----------|--------|
| Explanatory prose in body | Move to local `references/` |
| Same rule stated multiple ways | Collapse into one hard rule |
| Prose branching (if/else paragraphs) | Replace with decision table |
| Long examples (>10 lines) | Trim to smallest useful case |
| Body exceeds 1000 tokens | Move examples, schemas, background to `assets/` or `references/` |

## Execution Steps

1. Verify frontmatter: name, description (single-line, trigger-first, ≤250 chars), license, author, version
2. Verify section order: Activation → Hard Rules → Decision Gates → Execution Steps → Output Contract → References
3. Verify hard rules are testable — LLM can independently check compliance
4. Verify decision gates cover meaningful forks only — remove trivial ones
5. Verify output contract specifies exact format, artifacts, and return envelope
6. Verify references point to local files with `file://` or relative paths
7. Recheck description length and trigger words

## Output Contract

**If creating**: Return the complete SKILL.md with all required sections.
**If refactoring**: Return the refactored SKILL.md + diff summary (what moved, collapsed, trimmed, removed).

## References

- **Template**: See [assets/skill-template.md](assets/skill-template.md) for the empty skeleton
- **Registry**: See `skill-registry` skill for registration workflow after writing
- **Resolver**: See `_shared/skill-resolver.md` for the Skill Resolver Protocol
