# Feature Status — JARVIS Family Voice Edition (v3.0.0)

Status legend: **Implemented** = working code in the app; **Best-effort / disclosed** = implemented with a documented platform limitation; **Not implemented** = explicitly out of scope.

| Area | Feature | Status | Notes |
|---|---|---|---|
| Assistants | Dual JARVIS / FRIDAY personas | Implemented | Distinct voice/rate/pitch/wake settings and visualizer styles; shared data and authorization engine |
| Assistants | Separate activation phrases + custom wake phrases | Implemented | Local deterministic phrase detection on recognized text (`WakeWordDetector`), including background service support |
| Assistants | Explicit "switch to FRIDAY / JARVIS" | Implemented | Both assistants route through the same `CommandRouter` |
| Assistants | FRIDAY optional HTTPS AI provider | Implemented (opt-in) | User-entered HTTPS OpenAI-compatible endpoint + Keystore-encrypted key, off by default; honest offline deterministic fallback |
| Voice | Manual Listen + text command fallback | Implemented | Android `SpeechRecognizer`, partial results, timeout, retry, friendly errors |
| Voice | Background wake-phrase foreground service | Best-effort / disclosed | Persistent notification, stop action; locked-screen listening NOT guaranteed; may rely on device network STT |
| Voice | TTS per assistant + voice picker + gender heuristic | Implemented | Android exposes no formal gender field; name-based heuristic + explicit manual voice selection |
| Voice | Informational acoustic sample enrollment | Best-effort / disclosed | Encrypted local feature vector + cosine similarity; NOT biometric authentication, never authorizes commands |
| Dashboard | Clock, status, visualizer, permissions, last exchange | Implemented | Animated visualizer with reduced-motion option |
| Family | Profiles, nicknames, quick templates, enable/disable | Implemented | Owner profile seeded; active authorization context selected manually |
| Family | Android Contacts picker/linking | Implemented | Nickname aliases (Dad/Papa/Father) resolved locally; ambiguous matches shown |
| Calling | "Call Dad" with confirmation + `ACTION_DIAL` | Implemented | Explicit confirmation dialog (or contact disambiguation), then dialler; never dials silently |
| Music | Local MediaStore library + SAF import | Implemented | Persisted URI permissions; permission-aware queries |
| Music | Media3 playback + notification controls | Implemented | Play/pause/resume/stop/next/previous, shuffle/repeat via `MediaController` / `MediaSessionService` |
| Reminders | Natural-language time parsing + Room persistence | Implemented | Relative minutes/hours, clock times, AM/PM, noon/midnight, weekdays, tomorrow |
| Reminders | AlarmManager + notification + reboot rescheduling | Implemented (exact-alarm honesty) | `setExactAndAllowWhileIdle` when permitted; otherwise `setAndAllowWhileIdle` with explicit delay disclosure; WorkManager + BootReceiver reschedule |
| Permissions | Configurable 16-rule command permission engine | Implemented | Trigger phrases, enabled, per-profile allow list, owner-only, confirmation; enforced in `CommandRouter.authorizeRule()` |
| Permissions | Unknown speaker policies | Implemented | `STRICT_ONLY_TIME` (default), `ALLOW_GUEST_COMMANDS`, `BLOCK_ALL` |
| Settings | 8 categories A–H | Implemented | Assistant, Family, Commands, Security, Music, Reminders, Appearance, About |
| Security | First-run admin PIN + PIN change | Implemented | 6+ digits, salted PBKDF2-SHA256, stored in Keystore-encrypted file |
| Security | Device authentication (biometric/credential) | Implemented | `BiometricPrompt`, capability-checked, optional |
| Security | Encrypted local secrets + full data erase | Implemented | AES-256-GCM Android Keystore; voice vectors, AI key, PIN hash, all local data deletable |
| Build | Gradle wrapper + GitHub Actions | Implemented | JVM unit tests, androidTest compilation, debug APK artifact, failure logs |
| Tests | JVM unit tests (31) + instrumented tests (5) | Implemented | See `BUILD_AND_TEST_REPORT.md` |

## Explicitly not implemented / not claimed
- Cinematic voice cloning, celebrity/studio voices, or guaranteed offline high-accuracy natural-language understanding.
- Secure biometric speaker identification or voice-based authorization of restricted commands.
- Automatic silent phone calling or lock-screen always-on microphone listening.
- Bundled cloud AI keys, third-party analytics, advertising, or telemetry.
- Play Store release signing (the workflow builds a debuggable APK for sideloading/testing).
