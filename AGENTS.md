# AGENTS.md

Guidance for AI coding agents working in this repository.

## Project

Svitlo is an Android app (`com.mishuz.svitlo`) that provides a home screen widget with the current electricity outage schedule, so users don't need to open a browser to check it.

Documentation and design live in [`docs/`](docs/); start with [`docs/spec.md`](docs/spec.md). The implementation plan is in [`docs/plan.md`](docs/plan.md).

## Rules

- Before editing any file, describe the implementation plan and wait for the user's approval. Make changes only after they approve.
- Do not add a new project dependency without the user's permission.
- Do not write keys or passwords into code or git.
- If you are not sure about a change, ask the user instead of deciding yourself.
- Do not commit or push without the user's permission.
- After changes, run the build and tests (see [Commands](#commands)).

## Stack

- Kotlin
- Jetpack Compose with Material 3 for the app UI
- Jetpack Glance for the widget
- WorkManager for background updates
- Android Gradle Plugin 9.5.3, Gradle 9.6.0, daemon JDK 25
- Kotlin 2.2.10 Compose compiler plugin; AGP 9 provides built-in Kotlin, so do not add `org.jetbrains.kotlin.android`
- Java 11 source/target compatibility
- `minSdk` 24, `compileSdk` / `targetSdk` 37

## Commands

```sh
./gradlew assembleDebug            # build the debug APK
./gradlew testDebugUnitTest        # JVM unit tests
./gradlew lintDebug                # Android lint
./gradlew connectedDebugAndroidTest  # instrumented tests, needs a device or emulator
```

## Layout

- `app/src/main/java/com/mishuz/svitlo/` - app code; `MainActivity.kt` is the entry point
- `app/src/main/java/com/mishuz/svitlo/ui/theme/` - `SvitloTheme`, colors, typography
- `app/src/main/res/` - resources
- `app/src/main/keepRules/` - R8 keep rules
- `app/src/test/` - unit tests
- `app/src/androidTest/` - instrumented tests
- `gradle/libs.versions.toml` - version catalog

## Conventions

- Declare dependencies and plugins in `gradle/libs.versions.toml` and reference them through `libs.*`; no hardcoded versions in build scripts.
- Declare repositories only in `settings.gradle.kts` (`FAIL_ON_PROJECT_REPOS` is set).
- Build UI with Compose, wrapped in `SvitloTheme`. Pass a `Modifier` parameter to reusable composables and add an `@Preview`.
- Put user-facing text in `res/values/strings.xml`.
- Follow the official Kotlin code style.
- Do not commit `local.properties`.

## Gotchas

- Release builds limit R8 optimization to `androidx.**`, `kotlin.**` and `kotlinx.**` (`optimization.packageScope` in `app/build.gradle.kts`).
