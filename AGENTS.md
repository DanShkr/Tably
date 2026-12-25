# Tably project guidance

## Verification

Use JDK 17 and the Android SDK platform 35. Run before committing behavior changes:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Exercise the affected flow on an emulator or device when changing reminders, permissions, storage, or UI. Check English and Russian, light and dark themes, and a narrow portrait screen.

## Interface

- Keep the app portrait-only. Do not add landscape layouts or enable resizeable/multi-window activity behavior.
- Use the existing Montserrat font files and weights: regular 400, medium 500, semibold 600, bold 700.
- Use local Lucide icons through `AppIcon` and `LucideIcon`. Do not mix them with Material Icons, emojis, or icon fonts. The Tably mascot is only the launcher artwork and opt-in companion illustration.
- Keep the in-app Tably companion disabled by default. Use the waving artwork for the empty state and resting artwork for all-done; do not add gamification.
- Keep controls simple and touch-friendly. Use gentle `AnimatedVisibility` transitions for conditional controls; avoid bouncy or gamified animation.
- Put user-facing text in `values/strings.xml` and `values-ru/strings.xml`, keeping resource keys and plurals in sync. Follow the phone locale and 12/24-hour setting.
- Keep treatment duration **Ongoing** by default. Do not introduce lifetime wording or pressure-based adherence features.
- Do not add XP, streak pressure, achievements, or confetti.

## Data and privacy

- Keep the app offline: no account, analytics, backend, cloud sync, or backup restoration of medical data.
- Store package photos in internal app storage and access camera output through the existing `FileProvider`.
- Copy gallery images into internal storage instead of depending on long-lived external URI access.
- Delete replaced or removed photo files with their medication.
- Preserve discreet notifications by default. Medication names are opt-in.
- Do not commit keystores, signing passwords, local SDK properties, databases, or emulator data.

## Room and scheduling

- Never use destructive migrations. Add explicit Room migrations and commit the generated schema under `app/schemas/`.
- Keep scheduling calculations in `DoseSchedule.kt` as pure, testable functions and add unit coverage for changes.
- Daily is the default repeat mode. Every-N-days schedules use their anchor date, weekly schedules use selected weekdays, and monthly dates use the last day of shorter months.
- Treatment end dates are inclusive and optional.
- Restore alarms after reboot, package replacement, clock changes, and time-zone changes.
- `Taken` decrements stock once per dose, including notification actions and early doses. `Skip` does not decrement stock. Do not decrement twice for an existing Taken record.
- Refill reminders use pills per dose, the recurring schedule, and the configured number of days before run-out.

## Platform conventions

- Keep broadcast receivers non-exported unless Android explicitly requires otherwise.
- Validate receiver actions before doing work.
- Request notification permission at runtime and send users to Android notification settings to disable it.
- Use exact alarms only when permitted and retain the inexact `AlarmManager` fallback.
- Keep notification and exact-alarm settings synchronized when returning to the app.

## Licensing

- Project code and original assets are licensed under Apache-2.0; keep the `LICENSE` file and copyright notices intact.
- Third-party font and icon licenses live in `licenses/` and must remain with redistributed assets.

## Releases

- Version lives in `gradle.properties` as `VERSION_NAME`.
- GitHub Actions tests pull requests and `main`; version tags build signed APKs and publish GitHub Releases.
- Never add a debug-signing fallback to release builds.
- Use `./gradlew :app:assembleFdroid` for unsigned F-Droid builds; this build type must never require upload credentials.
- Follow the screenshot and verification conventions in `README.md` when changing the interface.
