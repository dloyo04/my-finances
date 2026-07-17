---
name: myfinances-prs
description: "Trigger: Creating a PR, writing a PR description, stacking branches, slice boundaries. PR workflow rules for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Creating a pull request"
    - "Writing a PR title or description"
    - "Deciding a slice boundary"
    - "Stacking branches for dependent slices"
---

## Activation Contract

Load this skill when:
- Running `gh pr create`.
- Deciding how large a slice should be.
- Writing a PR title or body.
- Planning a branch for the next dependent slice.

## Hard Rules

- One slice = one PR. A slice is the smallest independently reviewable unit of behavior with its own tests.
- The USER reviews, approves, and merges every PR. The orchestrator ONLY raises the PR (`gh pr create`). Never run `gh pr merge` automatically.
- PR title is a Conventional Commit: `feat(ledger): add Account domain entity and invariant tests`.
- PR body MUST include: what changed (bullet list), why it is needed, how to verify (test command or manual steps), and any follow-ups deferred to a later slice.
- 400-line budget: if a slice will exceed 400 changed lines, split it or record `size:exception` with a justification comment in the PR body.
- Stacked branches: if a slice B depends on unmerged slice A, branch B off A's branch — not off main. State the dependency chain in the PR body.
- No AI attribution (`Co-Authored-By`) in PR descriptions or commit messages.

## PR Body Template

```markdown
## What
- <bullet: domain entity / behavior / module added or changed>
- <bullet: tests added>

## Why
<one sentence: which domain rule or spec requirement this implements>

## Verify
```bash
./gradlew :<module>:testAndroidHostTest
```
<expected output: N tests, 0 failures>

## Follow-ups
- <anything explicitly deferred to a later slice>
```

## Chained PRs (when a slice exceeds the budget)

When a change is too big for one ≤400-line PR, split it into a chain. Two strategies — do NOT mix them within one feature:

- **Stacked-to-main** (default here): each slice can land independently and merges straight to `main` in order. Best for our domain-first → persistence-second → UI flow, where each layer is independently valuable.
- **Feature-branch-chain**: a draft/no-merge tracker PR accumulates the feature; child PR #1 targets the tracker branch, later children target the immediate parent. Use only when the feature must integrate fully before reaching `main`.

Rules for any chain:
- Keep each PR reviewable in **≤60 minutes**; one deliverable work unit per PR; tests/docs travel with their unit.
- Every child PR body states: start, end, prior dependency, follow-up, and out-of-scope.
- Include a dependency line marking the current PR with `📍`, e.g. `domain-layer ✅ → 📍 persistence-layer (this) → ui-layer`.
- A polluted diff (showing a parent's commits) is a base bug — retarget or rebase until only this work unit appears.

## Decision Gates

| Situation | Action |
|-----------|--------|
| Slice exceeds 400 lines, each part lands independently | Stacked-to-main chain: domain-first + persistence-second PRs |
| Slice exceeds 400 lines, must integrate before main | Feature-branch-chain with a draft tracker PR |
| Generated/vendor/migration diff cannot split cleanly | Record `size:exception` with justification in the body |
| Next slice depends on this unmerged PR | Branch off the current PR branch; state the chain (with `📍`) in the body |
| PR is ready but base is not yet merged | Mark PR as draft; undraft after the base merges |
| User merges the base before the stacked branch | Rebase the stacked branch onto main, force-push, update PR base |

## Execution Steps

1. Confirm the slice has a single deliverable unit with its own passing tests before raising a PR.
2. Write the PR title as a Conventional Commit subject line describing the outcome in plain language.
3. Fill the PR body: What (bullet list), Why (one sentence), Verify (exact test command + expected output), Follow-ups.
4. If the diff will exceed 400 lines, split into a chain or document `size:exception` with justification.
5. Run `gh pr create` with the populated title and body; never run `gh pr merge`.

## Commands

```bash
# Create a PR (orchestrator usage)
gh pr create \
  --title "feat(ledger): add Account domain entity and tests" \
  --body "$(cat <<'EOF'
## What
- Account domain entity enforcing a non-empty name and a non-negative opening balance
- 13 tests covering valid construction and rejected invalid states

## Why
Accounts are the container money sits in; their invariants must hold before anything books against them.

## Verify
./gradlew :shared:ledger:testAndroidHostTest
# Expected: 13 tests, 0 failures

## Follow-ups
- Room persistence for accounts comes in a later slice
EOF
)"

# Check PR status
gh pr status

# View PR diff
gh pr diff
```

## Output Contract

When creating: return the `gh pr create` command with the populated body.
When reviewing a PR setup: flag missing verification steps, missing follow-up list, and AI attribution.

## References

- **PR workflow decision**: engram topic `infra/pr-workflow`
- **Work units**: `skills/myfinances-commits/SKILL.md`
- **comment-writer tone**: global skill `comment-writer`
