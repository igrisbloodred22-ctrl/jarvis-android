# JARVIS — Family Voice Edition

A native, local-first Android assistant app in Kotlin + Jetpack Compose with two distinct assistant personas (**JARVIS** and **FRIDAY**), family profiles, configurable command permissions, contact alias calling, local music playback, reminders, and encrypted local storage.

No cloud service, hardcoded API key, or paid subscription is required. Optional external AI for FRIDAY is strictly opt-in with a user-supplied HTTPS endpoint and key.

> **Honesty note:** This app is not a cinematic AI, does not perform secure biometric speaker recognition, and cannot guarantee locked-screen wake-word listening on Android. Read [Feature status](FEATURE_STATUS.md) and [Privacy & limitations](#privacy--limitations) before use.

---

## What is included

### Dual assistants
| Assistant | Persona preference | Default voice profile | Separate settings |
|---|---|---|---|
| **JARVIS** | Calm, concise, household-oriented | Lower pitch (0.92) / slower rate (0.94) | Wake phrase, TTS voice, gender heuristic, pitch, rate, visualizer style |
| **FRIDAY** | Precise, analytical, technical | Higher pitch (1.08) / normal rate (1.00) | Wake phrase, TTS voice, gender heuristic, pitch, rate, visualizer style |

Both share the same family profiles, contacts, music library, reminders, and **single authorization engine** (`CommandRouter`). Switching assistants never bypasses a permission rule. Activation phrases are detected locally on recognized text: "Hey JARVIS" / "Hey FRIDAY" (plus configurable custom phrases and "switch to FRIDAY" / "switch to JARVIS"). A manual Listen button and a text-command box are always available as reliable fallbacks.

### Real local features
- **Dashboard**: live clock, assistant identity, voice visualizer, microphone/listening state, permission status, last exchange, text fallback, quick navigation.
- **Voice input**: Android `SpeechRecognizer` with partial results, timeout, error handling, and one automatic retry for transient failures. Optional background foreground microphone service with a persistent notification (no guaranteed locked-screen operation).
- **Voice output**: Android `TextToSpeech` with per-assistant voice/rate/pitch, manual voice selection, documented gender-name heuristic (Android TTS exposes no formal gender field), and optional short confirmation tones.
- **Family profiles (B)**: owner + customizable family profiles, nicknames, enable/disable, active authorization context, quick templates, and informational acoustic sample enrollment.
- **Contacts & calling**: link Android contacts and save nicknames ("Dad", "Papa", "Father"); "Call Dad" resolves aliases/contacts, asks for **explicit confirmation** (or lets you pick among ambiguous matches), then opens Android's dialler with `ACTION_DIAL`. The app never places a call silently.
- **Music (E)**: MediaStore local audio browsing, SAF audio file import with persisted read permission, Media3 `ExoPlayer` + `MediaSessionService` playback with notification controls, play/pause/resume/stop/next/previous, shuffle and repeat.
- **Reminders (F)**: natural-language time parsing ("remind me to study at 6 PM", "reminder in 30 minutes", "next Friday at 3 PM"), Room persistence, `AlarmManager` scheduling, `BOOT_COMPLETED` + WorkManager rescheduling, notification channel with sound/vibration, history, editing, cancellation. The reply states honestly whether an **exact** alarm was granted; otherwise it discloses that Android may delay the alarm.
- **Configurable command permission engine (C)**: 16 default rules with editable trigger phrases, enable/disable, per-profile allowed list, owner-only flag, and confirmation requirement. Enforced centrally in `CommandRouter.authorizeRule()` for every command from both assistants — not just hidden in UI.
- **Settings (A–H)**: eight categories — Assistant, Family, Commands, Security, Music, Reminders, Appearance, About.
- **Security (D)**: first-run 6+ digit administrator PIN (salted PBKDF2-SHA256 hash inside Keystore-encrypted storage), optional Android biometrics/device credential gate via `BiometricPrompt`, unknown-speaker policies, voice-enrollment deletion, and full local data erase.
- **Encrypted local storage**: Android Keystore AES-256-GCM (`SecureStore`) protects the PIN hash, optional FRIDAY AI key, and informational acoustic feature vectors.
- **FRIDAY optional advanced AI**: user-supplied **HTTPS** OpenAI-compatible chat completions endpoint + key entered at runtime, off by default. Offline deterministic fallback covers verified arithmetic (`SafeCalculator`), exact unit conversions, local battery/storage/Android diagnostics, and generic troubleshooting checklists — no fabricated facts.

---

## Build instructions

### Option 1 — GitHub Actions (easiest, no local SDK needed)
1. Create a GitHub repository and upload the **contents** of `JARVIS-Family-Voice-Edition-GitHub-Ready/` to the repository root (preserve `.github/workflows/android.yml`, `gradle/`, `app/`, `gradlew`).
2. Open **Actions** → **Build & Test JARVIS APK** → **Run workflow** (or push to `main`).
3. The workflow sets up Java 17 + Gradle 8.9, runs `testDebugUnitTest assembleDebugAndroidTest assembleDebug`, uploads `app-debug.apk` as the `jarvis-family-debug-apk` artifact, and uploads test reports. On failure it prints failing test XML and Gradle daemon logs.
4. Download the artifact, extract `app-debug.apk`, and install it on an Android 8.0+ (API 26+) phone with **Install unknown apps** enabled.

### Option 2 — Local build
Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (or let Android Studio install them), internet access for first Gradle dependency download.

```powershell
# PowerShell (Windows)
$env:JAVA_HOME = "C:\path\to\jdk17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon testDebugUnitTest assembleDebugAndroidTest assembleDebug
```

```bash
# macOS / Linux
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew --no-daemon testDebugUnitTest assembleDebugAndroidTest assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

Or open the folder in **Android Studio Ladybug+**, let Gradle sync, then **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### First-use quick start
1. Install the APK and open JARVIS. Create a 6+ digit administrator PIN when prompted.
2. Grant microphone access when you tap **Listen** (or use the text box without microphone access).
3. In **Settings → B. Family → Contacts & nicknames**, grant Contacts permission, link a contact, and add nicknames such as `dad`.
4. Try: `"what time is it"`, `"Hey FRIDAY, calculate 12 * 12"`, `"call dad"`, `"remind me to study at 6 PM"`, `"play music"`, `"switch to FRIDAY"`.
5. Calls always show a confirmation dialog and then open the dialler; **you** must tap the call button there.

---

## Privacy & limitations

- **No secure biometric speaker verification.** `SpeechRecognizer` transcribes words; it does not prove who spoke. The optional voice sample enrollment computes a small local acoustic feature vector (cosine similarity) that can be fooled by playback or imitation and is **never** used to authorize restricted commands. Profile switching and sensitive actions require manual authentication (PIN or device unlock).
- **Wake-word listening is best-effort.** Android background microphone and foreground-service restrictions mean locked-screen detection is not guaranteed. The optional background service always shows a persistent notification and can be stopped from that notification or Settings. Device speech recognition may require internet depending on the phone; `EXTRA_PREFER_OFFLINE` is requested but not guaranteed.
- **Voice character is a preference, not superior accuracy.** JARVIS and FRIDAY differ in tone, voice/rate/pitch, visualizer style, and FRIDAY's optional AI integration. Neither voice implies greater factual accuracy.
- **External AI is opt-in.** Only when the owner enters an HTTPS endpoint and API key does FRIDAY send the request text to that chosen provider. No key or endpoint is bundled. Otherwise everything stays on-device (except Android's own system speech service if the device uses network recognition).
- **Exact alarms** require Android 12+ `SCHEDULE_EXACT_ALARM` permission where applicable; without it, alarms use `setAndAllowWhileIdle` and may be delayed by Doze.
- **Calling uses `ACTION_DIAL`** only — no silent or automatic outgoing calls.
- **Debug APK** is signed with the debug key for testing, not for Play Store distribution. `allowBackup="false"` and `usesCleartextTraffic="false"` are set.
- **No audio is recorded or uploaded by this app.** Voice enrollment keeps raw PCM in memory only and discards it after extracting the feature vector.

### Permissions
| Permission | Why | Optional? |
|---|---|---|
| `RECORD_AUDIO` | Voice commands and optional acoustic sample enrollment | Yes (text fallback works without it) |
| `READ_CONTACTS` | Link family contacts and resolve "Call Dad" | Yes |
| `POST_NOTIFICATIONS` | Reminder alerts and foreground-service notice | Needed for reminders/background listening |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (max SDK 32) | Browse local music | Yes (manual file import still works) |
| `SCHEDULE_EXACT_ALARM` | Precise reminder timing | Yes (standard alarms with disclosed delay) |
| `RECEIVE_BOOT_COMPLETED` | Reschedule reminders after reboot | Required for persistence |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Persistent notification for active listening/music | Required by platform when those features run |
| `INTERNET` | **Only** if owner configures an HTTPS AI endpoint | Yes |

---

## Technical stack
- Kotlin 2.0.21, Jetpack Compose (BOM 2024.10.00), Material 3, Navigation Compose
- Android Gradle Plugin 8.7.3, Gradle 8.9, KSP 2.0.21-1.0.27, JDK 17
- compileSdk / targetSdk 35, minSdk 26
- Room 2.6.1, DataStore Preferences 1.1.1, Media3 1.4.1, WorkManager 2.9.1, AndroidX Biometric 1.1.0
- Manual DI via `AppContainer` (no Hilt/KAPT), MVVM with `AndroidViewModel` + `StateFlow`

See [FEATURE_STATUS.md](FEATURE_STATUS.md) for the item-by-item status and [BUILD_AND_TEST_REPORT.md](BUILD_AND_TEST_REPORT.md) for verified build/test results.
