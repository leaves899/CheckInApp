# Repository Guidelines

## Project Overview

**CheckInApp（打卡助手）** is a local-first Android fitness check-in app. Users manage weekly training plans written in Markdown, check in daily (checkbox or numeric values), view progress rings and statistics, and configure local reminders. All data stays on-device (Room + optional backup export).

| Item | Value |
|------|--------|
| Language | Kotlin |
| UI | Jetpack Compose + Material Design 3 |
| Architecture | MVVM + layered packages (`data` / `domain` / `ui` / `di`) |
| DI | Hilt |
| Persistence | Room (DB version **6**, migrations `1→2`, `2→3`, `3→4`, `4→5`, `5→6`) |
| Async | Kotlin Coroutines + Flow |
| Preferences | DataStore Preferences |
| Package | `com.checkin.app` |
| minSdk / targetSdk / compileSdk | 26 / 34 / 34 |
| versionName / versionCode | **3.0.0** / **10** |
| AGP / Kotlin / Gradle | 8.2.2 / 1.9.22 / 8.5 |
| Compose compiler | 1.5.8 (BOM `2024.02.00`) |
| CI | `.github/workflows/android-ci.yml` (`test`, `lint`, `assembleDebug`, `assembleRelease`) |

Product requirements and design notes live under `docs/` (`requirements.md`, `development-summary.md`, `implementation-plan.md`, `superpowers/specs/`).

## Project Structure & Module Organization

Single application module `:app`. Production code is under `app/src/main/java/com/checkin/app/`:

```
com.checkin.app/
├── CheckInApp.kt, MainActivity.kt     # Application + NavHost entry
├── data/
│   ├── model/                         # Room entities + TaskCategory
│   ├── database/                      # AppDatabase, TypeConverters, DAOs
│   ├── repository/                    # Template / Task / Record repositories
│   ├── initializer/                   # Default Markdown template seed
│   └── backup/                        # Local backup payload + service
├── domain/
│   ├── parser/MarkdownParser.kt       # Markdown → DailyTask map
│   ├── reminder/                      # AlarmManager schedule + receivers
│   └── stats/StatsCalculator.kt       # Completion / streak helpers
├── ui/
│   ├── screen/                        # Home, Template, TemplateEditor, Statistics, Settings
│   ├── component/                     # ActivityRings, TaskCard, BottomNavBar, …
│   ├── viewmodel/                     # Screen ViewModels
│   └── theme/                         # Color, Theme, Type
├── di/                                # Hilt modules (Database, App)
└── viewmodel/SettingsState.kt         # Shared settings UI state helpers
```

Other important paths:

- `app/src/main/res/` — Android resources (themes, drawables, strings)
- `app/src/main/assets/templates/` — shipped Markdown templates (e.g. `fat_loss_muscle_running.md`)
- `app/src/test/java/` — JVM unit tests mirroring production packages
- `app/src/androidTest/java/` — instrumentation tests (placeholder tree)
- `docs/` — requirements, design, and implementation notes

### Navigation (MainActivity)

Bottom nav routes: `home`, templates, statistics, settings. Nested route for Markdown template create/edit: `TemplateEditorScreen`. Theme follows `settingsState().isDarkMode`.

### Domain notes agents should respect

- **MarkdownParser** supports multi-layer plans (weekly summary table + per-day sections) and falls back to a flat table. Weekdays map to `1–7` (周一–周日). Task kinds include checkbox (`□`) and numeric fields (`___个` / `___km` / etc.).
- **Room entities**: `PlanTemplate`, `DailyTask`, `CheckInRecord`, `WeeklySummary`, `ReminderSetting`. Prefer repositories over calling DAOs from UI.
- **Reminders**: `ReminderScheduler` + `ReminderReceiver` + `BootReceiver`; permissions include `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`.
- **Backup**: `data/backup` exports/imports app data locally; do not introduce cloud auth without an explicit product decision.

## Build, Test, and Development Commands

Use the Gradle wrapper from the repository root (pinned Gradle 8.5). On Windows:

```powershell
.\gradlew.bat assembleDebug       # Build debug APK
.\gradlew.bat assembleRelease     # Build release APK (minify currently off)
.\gradlew.bat test                # JVM unit tests
.\gradlew.bat testDebugUnitTest   # Debug-variant unit tests only
.\gradlew.bat lint                # Android lint
.\gradlew.bat connectedCheck      # Device/emulator instrumented checks
```

On Unix-like shells: `./gradlew` with the same tasks.

Open the project in **Android Studio** for emulator runs, Compose previews, and Logcat. SDK path belongs in `local.properties` only (never commit machine-specific paths).

Dependency/plugin resolution prefers Aliyun mirrors, then Google/Maven Central (see `settings.gradle.kts`). Gradle distribution may come from a Tencent mirror (`gradle-wrapper.properties`).

## Coding Style & Naming Conventions

- **Indentation**: 4 spaces; `kotlin.code.style=official` is set in `gradle.properties`.
- **Naming**: types/composables `PascalCase`; functions/properties `camelCase`; constants `SCREAMING_SNAKE_CASE` (e.g. `MarkdownParser`, `getTodayTasks()`).
- Prefer small, single-responsibility classes and functions. Use explicit types on public APIs.
- **Layering**: screens render state; ViewModels own UI state and coordinate use of repositories; repositories/DAOs own persistence; pure logic (parser, stats) stays in `domain/`.
- Compose: keep stateful logic in ViewModels; reusable UI in `ui/component/`.
- Hilt: annotate Application/Activity/ViewModels as required; provide DB and shared deps via `di/`.
- Add focused KDoc where parsing rules, migrations, or scheduling behavior are non-obvious.
- When changing Room schema: bump `AppDatabase` version, add a `Migration`, and cover it in `AppDatabaseMigrationTest` (or equivalent). `exportSchema` is currently `false`.

## Testing Guidelines

Configured stack: **JUnit 4**, **kotlinx-coroutines-test**, **MockK**, **androidx.arch.core:core-testing**. Compose UI test artifacts are available for instrumented tests.

Existing unit tests (extend rather than orphan):

| Area | Example |
|------|---------|
| Parser | `MarkdownParserTest` |
| Stats | `StatsCalculatorTest` |
| DB migrations | `AppDatabaseMigrationTest` |
| ViewModels | `HomeViewModelTest`, `TemplateViewModelTest` |

Name tests after behavior (`loadsTasksForSelectedDay`, `parsesFlatCheckboxTable`). Prefer unit tests for parser, repository orchestration, stats, and ViewModels; use Compose/device tests for critical user flows. Run `.\gradlew.bat test` before submitting changes.

## Commit & Pull Request Guidelines

This checkout may start with **no commits**. Use concise imperative subjects (e.g. `Add template editor validation`, `Fix reminder reschedule on boot`).

Pull requests should:

1. Explain the behavior change and why.
2. Name affected screens, entities, or domain modules.
3. List validation commands run (at least `test`, and `assembleDebug` when UI/build files change).
4. Link the relevant requirement or design note under `docs/` when applicable.
5. Include screenshots or short recordings for UI changes.

## Security & Configuration Tips

- Keep `local.properties`, signing keys, credentials, and generated APKs out of version control.
- Do not commit secrets or production keystores.
- Treat Room schema and notification/alarm permission changes carefully; user data is local and user-facing.
- Prefer local-only features; any network or account feature needs an explicit product decision.
- Generated build output under `app/build/` and caches under `.gradle/` must not be committed.

## Common Agent Pitfalls

- Do not call Room DAOs directly from Composables; go through ViewModel → Repository.
- Do not break Markdown weekday/`stableKey`/`category` semantics without updating parser tests and any dependent stats/ring logic.
- After template edit/save, task regeneration must stay consistent with active-template rules (migrations already enforce a single active template in some paths).
- Repositories and mirrors are configured for China-friendly resolution; avoid hard-coding alternate repos in module `build.gradle.kts` (`FAIL_ON_PROJECT_REPOS` is enabled).
