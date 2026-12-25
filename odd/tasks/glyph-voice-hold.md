# Glyph voice hold

## Scope

Do not start audio capture or show recording feedback on a quick tap. The user must hold the Glyph Button continuously for 3 seconds before speech recognition can start. Release before that cancels the timer without invoking the recognizer; the normal system change gesture still cycles active alerts. A recording hold must not also cycle alerts. Leaving the toy or AOD/disconnect cancels pending or active capture without submitting it.

## Verification

- [x] Regression tests for quick taps, the 2999/3000 ms boundary, release, duplicate events, ordinary change, stale timer and lifecycle cancellation.
- [x] Red/green isolated JVM run (Kotlin 2.3.10; 8 expected failures with immediate activation, then 9 passing tests).
- [ ] Android build and physical Nothing Phone (3) check: switch toys with quick taps, use a shorter system long press to cycle alerts, hold for three seconds until the recording animation appears, speak a fictional expense and release. Verify exactly one draft, and verify leaving during the countdown never starts the microphone. Actual recognition readiness follows the platform's startup latency.

Run `bash gradlew :androidApp:testDebugUnitTest --tests 'com.nomoney.android.glyph.GlyphVoiceHoldTest'` in an Android SDK environment. No changes to the ledger, voice parser or animations.
