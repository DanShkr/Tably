# Tably

Tably is a private, offline medication reminder for Android. It is built with Kotlin and Jetpack Compose, with Montserrat typography, Lucide icons, a red accent, and English/Russian localization.

## Screenshots

| Medication editor | Repeat options | Medication list |
| --- | --- | --- |
| <img src="screenshots/editor-features.png" width="260" alt="Medication editor with optional photo, pill counter, duration, and repeat controls"> | <img src="screenshots/repeat-options.png" width="260" alt="Repeat options in a bottom sheet"> | <img src="screenshots/medications-en-dark.png" width="260" alt="Medication with package photo and remaining pills"> |

| Optional companion: empty state | Optional companion: all done |
| --- | --- |
| <img src="screenshots/companion-empty.png" width="260" alt="Tably companion welcoming the user"> | <img src="screenshots/companion-done.png" width="260" alt="Resting Tably companion after a completed dose"> |

[Watch the repeat-control animation](screenshots/repeat-animation.mp4)

## Features

- Daily, every-N-days, selected-weekday, and monthly schedules.
- Multiple reminder times, Taken/Skip states, and 10-minute notification snooze.
- Optional package photos from the camera or gallery, stored inside the app.
- Optional pill stock, pills-per-dose tracking, and refill reminders before the estimated run-out date.
- Optional treatment end date. **Ongoing** is the default.
- English and Russian selected from the phone locale, including localized dates and 12/24-hour time.
- System, light, and dark themes. The app is intentionally portrait-only.
- Tably mascot launcher icon, with an opt-in companion for the empty and all-done states.
- Discreet notifications by default; medication names can be enabled separately.
- Local-only data with no account, analytics, backend, cloud sync, or Android backup.

## Build

Requirements:

- JDK 17
- Android SDK with platform 35 and build tools
- Gradle wrapper included in the repository

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Android Studio is optional. To use an existing Pixel 6 emulator profile from this project:

```bash
$ANDROID_HOME/emulator/emulator -avd DosePixel6
```

## Verification

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

The tests cover daily scheduling, alternate-day anchors, selected weekdays, short months, treatment end dates, and refill timing. Emulator acceptance also covers English/Russian, manual theme changes, discreet notifications, gallery import, and stock decrement from a Taken notification action.

## Implementation

- **UI:** Jetpack Compose and Material 3.
- **Persistence:** Room for medications and dose records, DataStore for preferences.
- **Reminders:** `AlarmManager`, exact-alarm permission when available, inexact fallback otherwise.
- **Recovery:** reminders are restored after reboot, package replacement, time changes, and time-zone changes.
- **Photos:** internal app storage and `FileProvider`; selected gallery images are copied into that storage.
- **Icons:** local Lucide vector drawables through `AppIcon` and `LucideIcon`.
- **Animation:** `AnimatedVisibility` for conditional controls, with gentle springs and fades.

Relevant Google guidance:

- [Compose animation quick guide](https://developer.android.com/develop/ui/compose/animation/quick-guide)
- [AlarmManager exact-alarm guidance](https://developer.android.com/reference/android/app/AlarmManager)
- [Room database migrations](https://developer.android.com/training/data-storage/room/migrating-db-versions)
- [FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider)

## Releases

GitHub Actions runs tests and a debug build on pull requests and `main`. Version tags (`v*`) additionally build a signed release APK and publish it to GitHub Releases.

Set `VERSION_NAME` in `gradle.properties`, commit the change, and push a matching tag:

```bash
git tag v0.1.0
git push origin v0.1.0
```

To enable signed builds in GitHub Actions, set the Actions variable `SIGNING_ENABLED` to `true`. Without that variable, tag runs execute tests but skip release jobs, allowing a locally signed APK to be published manually instead.

Configure these repository secrets before enabling CI releases:

| Secret | Purpose |
| --- | --- |
| `UPLOAD_KEYSTORE_BASE64` | Base64-encoded upload keystore |
| `UPLOAD_KEYSTORE_PASSWORD` | Keystore password |
| `UPLOAD_KEY_ALIAS` | Key alias |
| `UPLOAD_KEY_PASSWORD` | Key password |

Release builds fail clearly when signing credentials are missing; debug keys are not used as a fallback. For local signing, place the upload key at `.release-signing/tably-upload.jks` and credentials in `.release-signing/key.properties`. Environment variables take precedence when set.

For an unsigned F-Droid build that F-Droid can sign with its own key:

```bash
./gradlew :app:assembleFdroid
```

The APK is written to `app/build/outputs/apk/fdroid/app-fdroid-unsigned.apk` and requires no signing secrets.

## Project structure

```text
app/src/main/java/space/sawn/reminder/
├── data/                 # Room, schedule rules, preferences, repository
├── reminders/            # Alarm scheduling and notification receivers
├── ui/                   # Compose screens, editor, theme, photos, icons
└── MainActivity.kt
app/src/test/             # Scheduling unit tests
screenshots/              # Emulator screenshots and animation recording
fastlane/                 # English and Russian store metadata
.github/workflows/ci.yml  # Tests, APK builds, and GitHub Releases
```

Agent-specific conventions are documented in [AGENTS.md](AGENTS.md). Third-party font and icon licenses are included in [`licenses/`](licenses/).

## License

Tably is licensed under the [Apache License, Version 2.0](LICENSE). Third-party assets retain the licenses included in [`licenses/`](licenses/).
