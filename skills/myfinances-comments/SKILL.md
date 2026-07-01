---
name: myfinances-comments
description: "Trigger: any human-facing text — inline comments, KDoc, commit messages, PR titles/descriptions, issue titles/descriptions, review replies. Writing rules for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Writing an inline code comment or KDoc"
    - "Writing a commit message"
    - "Writing a PR title or description"
    - "Writing an issue title or description"
    - "Replying in a review or thread"
---

## Activation Contract

Load this skill when writing ANY human-facing text in the project:
- Inline code comments and KDoc.
- Commit messages.
- PR titles and descriptions.
- Issue titles and descriptions.
- PR/issue/review comments and thread replies.

## Universal Rule — No Internal Identifiers, Anywhere

Across EVERY surface above: describe the change in plain language. NEVER use internal task, requirement, or process identifiers — no `T-021`, `PR-2b`, `R-ACC-01`, "slice 3", or SDD-flow enumerations. They are meaningless to anyone outside our process and rot when the plan changes. Traceability lives in the SDD tooling (engram/tasks), never leaked into human-facing text.

- BAD commit: `feat(ledger): add Account (T-020, R-ACC-01)`
- GOOD commit: `feat(ledger): add Account entity with opening-balance and currency invariants`
- BAD PR title: `PR-2b: ledger persistence`
- GOOD PR title: `feat(ledger): persist accounts and transactions with Room`

State WHAT changed and WHY in words. If a requirement matters, explain the rule, do not cite its code.

## Inline Code Comments (in source)

- **Comment the WHY, never the WHAT.** The code already says what it does. A comment earns its place only by explaining intent, a non-obvious decision, or a trade-off.
- **NEVER reference task or process identifiers in code.** No `T-021`, `PR-2a`, `R-TXN-06`, "slice 3", or any SDD-flow enumeration inside comments or KDoc. They are noise to anyone who does not know our process and rot the moment the plan changes. Traceability to a spec/requirement belongs in the PR description and commit message, not in the source.
- **Explain the rule in plain language.** Instead of `// enforce cardinality (R-TXN-06)`, write `// a transfer always moves money between two accounts, so it must have exactly two postings`.
- **Prefer self-documenting code.** A clear name beats a comment. Reach for a comment only when naming cannot carry the meaning.
- **No commented-out code, no redundant restatements** (`i++ // increment i`).
- **KDoc on public domain types** documents invariants and contracts (the guarantees a caller can rely on), not a restatement of the signature.

```kotlin
// BAD — references the SDD flow, explains nothing
init {
    // Posting cardinality (R-TXN-06)
    require(postings.size == 2)
}

// GOOD — explains the domain reason in plain language
init {
    // a transfer moves money between two accounts, so it always has two postings
    require(postings.size == 2)
}
```

## Collaboration Comments (PR / issue / review)

| Rule | Requirement |
|------|-------------|
| Be useful fast | Start with the actionable point. Do not recap the whole PR first. |
| Warm and direct | Sound like a thoughtful teammate, not a corporate bot. |
| Keep it short | 1–3 short paragraphs or a tight bullet list. |
| Explain why | Give the technical reason when requesting a change. |
| Avoid pile-ons | Comment on the highest-value issue, not every preference. |
| Match the thread's language | Spanish thread → Spanish; English thread → English. Spanish defaults to neutral/professional unless the context calls for regional tone. |
| No em dashes | Use commas, periods, or parentheses. |

Formula: `<direct observation or request>` → `<why it matters, if needed>` → `<concrete next action>`.

```markdown
Good approach overall. I'd split the validation out of the UI wiring into its own commit.

That narrows the reviewer's focus and makes rollback cleaner if the integration fails.
```

## Execution Steps

1. Identify the surface: source comment, commit message, PR/issue text, or review reply.
2. Remove any task, requirement, or process identifier (T-xxx, PR-2b, R-ACC-01, slice N) — replace with a plain-language description of the rule or change.
3. For inline comments: state WHY the code does what it does, not what it does; prefer self-documenting names over comments.
4. For commit/PR/issue text: describe what changed and why in words; if a rule matters, explain the rule, do not cite its code.
5. For review replies: lead with the actionable point, give the technical reason, propose the concrete next action.

## Output Contract

When reviewing comments: flag task/process identifiers in source, comments that restate the code, commented-out code, em dashes in collaboration comments, and language mismatches with the thread.

## References

- **Collaboration voice**: global skill `comment-writer`
- **Commit messages (also no task identifiers)**: `skills/myfinances-commits/SKILL.md`
