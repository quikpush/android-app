## Project
QuikPush for Android receives push messages from the QuikPush push server (FCM data messages) and shows them as notifications and in a list. Kotlin, Jetpack Compose with Material 3, Hilt, Room, DataStore, WorkManager, OkHttp and kotlinx-serialization; optional Firebase. The message format is in docs/adr/0002-message-payload.md, the login contract in docs/adr/0003-login-contract.md, the push server API in its README (https://github.com/quikpush/push-server). Licensed under AGPL-3.0-only with an attribution term in NOTICE. Coding standards in docs/CodingStandards.md.

## Approach
- Read existing files before writing. Don't re-read unless changed.
- Thorough in reasoning, concise in output.
- Skip files over 100KB unless required.
- No sycophantic openers or closing fluff.
- No emojis or em-dashes, anywhere (code, comments, docs, commit messages, pull requests).
- Do not guess APIs, versions, flags, commit SHAs, or package names. Verify by reading code or docs before asserting.
- Record significant decisions as a new ADR in `docs/adr/` and add it to its README.

## Hard rules
- A human is in control of everything. No automated submissions: commit, push or open a pull request only when the user explicitly asks for that action in the current conversation. Never merge, never enable auto-merge.
- Never commit, push or merge to `main`. Create a branch from `main` first; changes land through a reviewed pull request that a human squashes and merges.
- Push payloads come from anyone holding an API key for the user: treat every data value as untrusted (lengths, numbers, http(s) links only).
- The session token is never logged and is stored only encrypted with the Android Keystore (`TokenCipher`). No secrets in source, resources or `BuildConfig`. `app/google-services.json` is never committed.

## Coding standards
- Follow docs/CodingStandards.md for all Kotlin (PascalCase types, camelCase members, UPPER_SNAKE_CASE constants, declared return and property types, `val` over `var`, no unexplained `!!`, Allman braces for classes, functions and control flow, trailing lambdas and Compose content lambdas on the same line, 4 spaces, exhaustive `when`, coroutines in structured scopes).
- Doxygen-style KDoc: `/** */` with `@brief`/`@param`/`@return`.
- Every new .kt file starts with the copyright header below, then one blank line. `${YEAR}` is the current year when the file is created and is never updated. `${AUTHOR}` is the full name of the user who asked for the file (take it from `git config user.name`), never Claude or another AI. Do not change the header of an existing file. Never add it to generated or third-party code.
  ```kotlin
  // Copyright (c) ${YEAR} ${AUTHOR}
  // This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
  // SPDX-License-Identifier: AGPL-3.0-only
  ```
- User-facing strings come from `res/values/strings.xml`.

## Build
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```
compileSdk is 36.1 with AGP 9.0.1; libraries are pinned to the newest versions that still compile against 36 (newer AndroidX and OkHttp need compileSdk 37 and AGP 9.1). Without `app/google-services.json` debug builds work without Firebase, but release builds fail unless `-Pquikpush.skipFirebase` is passed (CI does). Debug builds accept fake pushes over adb (README).

## Git
- Branches: `feat/<topic>`, `fix/<topic>`, `hotfix/<topic>`, `docs/<topic>` (documentation only), created from `main`.
- Every change reaches `main` through a reviewed pull request, squashed on merge.
- Files are CRLF except `*.sh` and `gradlew` (LF); keep existing line endings.
