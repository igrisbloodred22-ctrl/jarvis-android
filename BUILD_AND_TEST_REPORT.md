# Build & Test Report — JARVIS Family Voice Edition (v3.0.0)

Verified locally on Windows with JDK 17, Android SDK platform 35 / build-tools 35.0.0, Gradle 8.9 (clean build, all 75 tasks executed).

## Commands
```powershell
$env:JAVA_HOME = "C:\Users\puppa\AppData\Local\jarvis-build\jdk17"
$env:ANDROID_HOME = "C:\Users\puppa\AppData\Local\jarvis-build\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
& "C:\Users\puppa\AppData\Local\jarvis-build\gradle-8.9\bin\gradle.bat" :app:clean :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:assembleDebug --no-daemon
```

Result: **BUILD SUCCESSFUL in 2m 20s — 75 actionable tasks: 75 executed**, zero Kotlin/Java compiler errors and zero compiler warnings.

## JVM unit tests (`testDebugUnitTest`)
| Suite | Tests | Failures | Errors |
|---|---:|---:|---:|
| `com.jarvis.family.TimeParserTest` | 8 | 0 | 0 |
| `com.jarvis.family.CommandParserTest` | 5 | 0 | 0 |
| `com.jarvis.family.CommandRouterTest` | 11 | 0 | 0 |
| `com.jarvis.family.DomainLogicTest` | 7 | 0 | 0 |
| **Total** | **31** | **0** | **0** |

Coverage of unit tests:
- Relative/absolute/weekday time parsing, title extraction, date and relative formatting.
- Longest-trigger command matching, normalization, disabled rules, call target and song query extraction.
- Central permission authorization for owner/non-owner/disabled profiles, owner-only rules, unknown-speaker policies, guest ID policy, confirmation kinds, addressed routing between JARVIS and FRIDAY, explicit assistant switching.
- Wake-phrase detection (default + custom phrases + explicit switch), safe arithmetic parser (including division-by-zero and injection rejection), voice gender heuristic, FRIDAY offline deterministic analysis, acoustic feature extraction and cosine similarity.

## Instrumented tests (`assembleDebugAndroidTest`)
`app/src/androidTest/java/com/jarvis/family/AppIntegrationTest.kt` compiles into `app-debug-androidTest.apk` (5 tests): expected package name, Room seeding + owner authorization, Keystore `SecureStore` round-trip, admin PIN PBKDF2 hashing/verification, and on-device time parsing.

> Instrumented tests were **compiled but not executed** here because no Android emulator/device is attached in this environment. They are designed to run on a device or CI emulator via `connectedDebugAndroidTest`.

## Artifacts
| Artifact | Path | Size | SHA-256 |
|---|---|---:|---|
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` | 23,759,691 bytes | `439AA8CA1C13AD7B17513A5BC92307694E6C7104E8B8AB58908ED173F6AAF8FB` |
| Instrumented test APK | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` | 962,596 bytes | — |

The GitHub Actions workflow (`.github/workflows/android.yml`) runs `testDebugUnitTest assembleDebugAndroidTest assembleDebug`, uploads the APK and test reports, and prints failing XML and Gradle daemon logs on failure.

## Notable fixes applied during verification
- Replaced starter Activity with Compose `FragmentActivity` host, navigation graph, admin gates and first-run PIN flow; added `JarvisApplication`; removed obsolete starter receivers.
- Fixed Compose `SettingToggle` named `onCheckedChange` usage across all screens, `combine` arity limits, Media3 notification provider API, `padStart` char argument, and cast/smart-cast issues.
- Fixed runtime hazards: stale exact-alarm/notification permission state in Reminders, Android 8–12 false notification warning, custom wake phrases ignored by background service, unguarded MediaStore queries without audio permission, blocking network I/O on Main thread in FRIDAY's optional AI provider, and stuck `PROCESSING` status on navigate/no-match outcomes.
