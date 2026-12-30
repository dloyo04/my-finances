# Sites MCP remote bridge — first read-only slice

## Scope
S1. Provide a private Sites Worker, authenticated outbound Android session and a synthetic end-to-end balance probe.
S2. Offer explicit profile-pinned accounts and balances, no remote writes, no change to the existing local server.
S3. Limit access to the foreground panel, 15 minutes, stop on profile switch/background; no persisted credentials.
S4. Keep existing local debt migration branch untouched; do not install APK or connect real financial records in this PR.

## Tasks
- T1: Worker, D1 migrations, authenticated and encrypted transient response, expiration and tests.
- T2: Android client, masked credential fields, demo mode and profile-bound reads.
- T3: Verify bridge and Android unit tests; review PR. Hosted deployment/device validation follow after review.
- T4 (separate slice): add longer-lived background sessions only after on-device tests; read scope expansion and reviewed write proposals (never remote commit). No automatic migrations.

## Verification
- Worker: 4/4 Node tests, real in-memory SQLite adapter. Disabling the caller identity check in an isolated copy made the authorization test fail as expected.
- Android: :androidApp:testDebugUnitTest --tests '*Mcp*Test', 4/4 (existing HTTP MCP test + three new remote tests). Android compilation succeeded.
- Not verified: published Sites/D1, physical phone handshake, device lock/background, real-ledger access. No deployment or installation performed.
- Guardian pending: Claude login expired; Codex timed out; Gemini CLI rejected its client tier. Owner explicitly authorized publishing a draft PR without the unavailable review. Do not merge or deploy before review and a synthetic live device test.
