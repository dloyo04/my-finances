# my-finances skills

Project coding-standards skills. `AGENTS.md` (at the repo root) is canonical; these
skills are the detailed playbooks behind its golden rules. Every AI assistant and every
contributor follows them.

## Project skills

| Skill | Covers |
|-------|--------|
| `myfinances-architecture` | Hexagonal + screaming architecture, module map, dependency direction |
| `myfinances-money` | `Money`/BigDecimal only, never Double/Float, FX rates frozen, no silent zero |
| `myfinances-testing` | Test-first (RED→GREEN→REFACTOR), behavior naming, layer strategy |
| `myfinances-persistence` | Room as adapter, `*Entity` separate from domain, ports, soft delete |
| `myfinances-coroutines` | KMP dispatcher injection, Flow/StateFlow, ViewModel state |
| `myfinances-prs` | One slice = one PR (user merges), body format, stacked/chained PRs |
| `myfinances-commits` | Conventional commits, work-unit granularity, no AI attribution |
| `myfinances-comments` | Writing rules for every human-facing text: no internal IDs, warm and direct |

## Meta-skills (authoring toolchain)

`skill-creator` (skill layout), `skill-writing` (LLM-first writing guide), `skill-sync`
(syncs skill metadata into AGENTS.md auto-invoke tables).

## Setup

Install the skills into your AI assistant(s). The script symlinks this `skills/` folder
into each assistant's skill directory and derives its config from the root `AGENTS.md`:

```bash
./skills/setup.sh            # interactive: pick assistants
./skills/setup.sh --all      # configure all assistants
./skills/setup.sh --claude   # only Claude Code
```

On Windows PowerShell, use `./skills/setup.ps1` with the same flags.
