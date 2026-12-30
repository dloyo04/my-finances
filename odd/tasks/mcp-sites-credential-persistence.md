# MCP Sites · encrypted pairing persistence
Status: draft; owner requested reusable local credentials on 2026-12-30.

## Acceptance
- User starts a session explicitly. Connecting with new URL / Sites bearer / device key saves them atomically to an encrypted file in Context.noBackupFilesDir, using AES-256-GCM with a fresh provider-generated IV and non-exportable Android Keystore AES key. No secrets in Room, ledger backup, source, logging, saved-instance state, or intent.
- Reopening the panel after stop, process death or reboot restores encrypted pairing, not an active remote session. Saved bearer/device key are not rendered on screen; changing the configuration requires entering new values. Reconnection still respects the selected profile, permissions and bridge lifecycle.
- A dedicated, explicitly confirmed Forget action is available only with no active session; it deletes the dedicated key first and the ciphertext second. No ledger mutation or Site secret rotation. Missing, invalidated or tampered keys/files fail closed and can be re-paired after Forget.
- No new Android dependencies or cloud storage.

## Review and integration
Stacked on feat/mcp-sites-bridge (draft #134), the latest available remote version of the Sites panel. The user's newer local foreground-service code is not on GitHub; do not replace that service with the draft's older foreground-only panel. When integrating, reuse the cipher/store and saved/edit/forget flows with the service's connection state and manual start/stop; remove only obsolete lifecycle handlers according to the service's design. Keep current read/write toggle and all existing safeguards. No merge/installation performed.

## Verification
JVM compile via Kotlin 2.3.10 + JUnit 4: four pure tests cover authenticated roundtrip, randomized ciphertext, tampering/truncation/wrong key, strict URL/header validation, store lifecycle and crypto-erase. Android full Gradle build and real Keystore lifecycle remain to be verified on a supported Android SDK/device. Do not run Forget against a real user's credential store as a test: use a disposable profile/app installation or distinct test alias and file. Confirm restart, manual connect, stop, and forget; verify no backup contains these values.
