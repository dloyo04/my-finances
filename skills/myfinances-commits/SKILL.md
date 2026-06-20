---
name: myfinances-commits
description: "Trigger: Committing code, writing a commit message, staging files, splitting a change into commits. Commit conventions for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Committing code"
    - "Writing a commit message"
    - "Splitting a change into work-unit commits"
---

## Activation Contract

Load this skill when:
- Running `git commit`.
- Deciding what to stage for a commit.
- Splitting a multi-step change into reviewable units.

## Hard Rules

- Conventional Commits format: `<type>(<scope>): <short imperative description>`.
- Valid types: `feat`, `fix`, `test`, `refactor`, `chore`, `docs`, `perf`.
- Scope is the Gradle module or domain area: `money`, `ledger`, `exchange`, `persistence`, `skills`, `build`.
- Commit at WORK-UNIT granularity: one deliverable behavior per commit. Tests belong in the same commit as the code they verify — NEVER in a separate "add tests" commit.
- The commit message describes the OUTCOME, not the file list. "add Account domain entity with R-ACC invariants" — not "add Account.kt and AccountTest.kt".
- NO `Co-Authored-By` lines. NO AI attribution of any kind.
- Keep each commit self-contained: the repo must build and tests must pass after applying only that commit.

## Work-Unit Checklist

Before committing:
- [ ] The diff has one clear purpose.
- [ ] Tests for this behavior are staged alongside the production code.
- [ ] `./gradlew :<module>:testDebugUnitTest` passes on this commit alone.
- [ ] Message is imperative, specific, and under 72 characters on the subject line.
- [ ] No debug artifacts, no `console.log`, no commented-out code included.

## Split Examples

| Weak | Work-unit |
|------|-----------|
| `add domain files` | `feat(ledger): add Account entity with archive invariant (R-ACC-01)` |
| `add tests` | Tests committed alongside the entity they verify |
| `wip` | Not acceptable — commit only complete, passing units |
| `fix stuff` | `fix(money): throw CurrencyMismatchException on cross-currency add` |

## Commands

```bash
# Review what will be committed
git diff --cached --stat

# Check recent message style
git log --oneline -5

# Commit with conventional message
git commit -m "feat(ledger): add BalanceService with posting-sum formula (R2)"
```

## Output Contract

When reviewing: flag non-conventional messages, commits that separate tests from code, and any `Co-Authored-By` lines.
When committing: produce the exact `git commit -m "..."` command with the populated message.

## References

- **Work-unit discipline**: global skill `work-unit-commits`
- **PR conventions**: `skills/myfinances-prs/SKILL.md`
