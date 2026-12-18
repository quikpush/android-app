# 0001. Android app

## Status

Proposed, 2026-12-17.

## Context

QuikPush needs an Android client that behaves like ntfy or Pushover: it receives messages from
the push server and shows them as notifications and in a list. The push server delivers FCM
data messages to the devices of a user and has no content schema of its own. The workspace's
other Android apps (android-mail, android-pass) use XML Views, a manual service locator and
SharedPreferences, with AGP 9.0.1, minSdk 29 and targetSdk 36.

## Decision

- Kotlin with Jetpack Compose and Material 3, a single activity and Navigation Compose with
  type-safe routes. This new app does not share UI code with the mail apps, and Compose makes
  the theming (light, dark, system, pure black) simpler.
- Hilt for dependency injection, Room for messages and channel settings, DataStore for settings
  and the session, WorkManager for urgent repeats and retention, OkHttp and
  kotlinx-serialization for HTTP.
- Same build baseline as the other apps: AGP 9.0.1, Gradle 9.2.1, compileSdk 36.1, minSdk 29,
  targetSdk 36, version catalog. Libraries are pinned to the newest versions that compile
  against SDK 36; moving to compileSdk 37 needs AGP 9.1 or later and is a separate change.
- Application id `com.quikpush.android`, registered in the Firebase project `quikpush`. Debug
  builds use the same id so they work with the same `google-services.json`.
- Delivery through FCM only. The google-services plugin is applied only when
  `app/google-services.json` exists, so the app builds without a Firebase project. A WebSocket
  or SSE fallback for devices without Google Play services is left for later.
- Server URLs are build configuration (`BuildConfig`), overridable from `local.properties`.
  Users cannot change them.
- Debug builds include a receiver that feeds fake pushes over adb through the same code path as
  FCM, protected by the `DUMP` permission that only the shell holds.

## Consequences

- The app does not work on devices without Google Play services until the fallback exists.
- Self-hosting needs a custom build with other server URLs.
- The app diverges from the View-based mail apps; their conventions (coding standards, CLAUDE.md,
  branch rules) are kept.
