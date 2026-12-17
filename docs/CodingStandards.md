# QuikPush for Android Kotlin Coding Standards

This document describes how Kotlin code in `android-app` is written. It has the same shape and
intent as the standards of the push server and the other Android apps of the workspace,
translated to Kotlin, Jetpack Compose and Android idioms.

## 0. Guiding principle

**Readability and maintainability are paramount.** Every rule below serves that goal. Code is
read far more often than it is written, so optimise for the next reader: visible types,
predictable names, one idea per line and a consistent layout. When a rule and readability
genuinely conflict, choose readability and leave a comment explaining why.

Rules are marked as:

- **Must**: required. Code review should reject code that breaks it.
- **Should**: the default. Deviate only with a reason, ideally in a comment.

---

## 1. Naming (Must)

| Kind | Style | Example |
|------|-------|---------|
| Packages | lowercase, under `com.quikpush.android` | `com.quikpush.android.notify` |
| Classes, interfaces, objects, enums | `PascalCase` | `MessageRepository`, `PushPayloadParser` |
| Composable functions | `PascalCase` | `MessageRow`, `SettingsScreen` |
| Functions and properties | `camelCase` | `observeMessages()`, `retrySeconds` |
| Backing properties | `_camelCase` | `_state` with `state` |
| Constants (`const val`, companion `val` of immutable values) | `UPPER_SNAKE_CASE` | `DEFAULT_CHANNEL` |
| Enum entries | `PascalCase` or `UPPER_SNAKE_CASE`, consistently within one enum | `Priority.URGENT` |
| Local variables and parameters | `camelCase` | `messageId`, `quietHours` |
| Files | match the main type | `NotificationPublisher.kt` |
| Resources | `snake_case`, prefixed by type | `ic_stat_notify`, `settings_title` |

- Names describe meaning, not type: `pendingMessageId`, not `idLong`.
- Booleans read as a question or state: `isRead`, `hasNotificationPermission`.
- Spell words out; short names only for loop indices and short lambdas (`it` for one-line
  lambdas only).

---

## 2. Types

### 2.1 Visible types (Must / Should)

- **Must**: public and internal functions declare their return type, and properties declare
  their type, except where the initialiser is a constructor call. Composables return `Unit` and
  need no declared type.
- **Should**: local `val`/`var` declare their type unless the right-hand side is a constructor
  call or a literal.

### 2.2 Immutability (Must)

- `val` over `var`; read-only collection types (`List`, `Map`) in signatures.
- Data that does not change is a `data class` with `val` properties.
- `lateinit var` only for Hilt field injection in Android entry points.

### 2.3 Null safety (Must)

- No `!!` except where a comment says why the value cannot be null. Prefer `?.`, `?:` and early
  returns.
- Push payloads, server responses and intents are untrusted until checked.

### 2.4 Enums (Must)

Enums that are stored or sent carry an explicit value property and are mapped by that value,
never by `ordinal`. New entries go at the end.

---

## 3. Imports (Must)

- No wildcard imports.
- One sorted block (Android Studio's default order); unused imports removed.

---

## 4. Formatting

### 4.1 Braces (Must)

Braces go on their own line (Allman style) for classes, objects, functions, control flow,
`try`/`catch` and `init`. Control-flow bodies always use braces, even for one statement.

```kotlin
if (rowId < 0)
{
    return null
}
```

Kotlin requires a trailing lambda to start on the line of its call, so lambdas stay on that line:
`scope.launch {`, `Column(modifier) {`, `dataStore.edit {`. This includes every Compose content
lambda. Single-expression functions (`fun isMuted(now: Long): Boolean = mutedUntil > now`) may
stay on one line.

### 4.2 One line, blank lines between steps (Should)

Keep a call, expression or declaration on one line; there is no hard column limit. Break only at
a logical boundary (a builder chain, a long Composable argument list). Separate logical steps with
one blank line; never two in a row.

### 4.3 `when` (Must)

Each branch on its own line; a branch with more than one statement uses braces. `when` over an
enum or sealed type is exhaustive, without `else`, so the compiler reports new cases.

### 4.4 Conditional expressions (Must)

`if`/`else` as an expression is fine for a simple choice between two values. Never nest it; use
`when` instead.

### 4.5 Indentation and files

- 4 spaces, no tabs.
- Files are UTF-8 and CRLF; keep existing line endings.

### 4.6 Copyright header (Must)

Every new `.kt` file starts with this header and one blank line. `${YEAR}` is the year the file
is created and is never updated. `${AUTHOR}` is the full name of the person who created the file;
that person holds its copyright. The header of an existing file is not changed, and it is never
added to generated or third-party code.

```kotlin
// Copyright (c) ${YEAR} ${AUTHOR}
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only
```

---

## 5. Structure (Must)

Code is grouped by feature under `com.quikpush.android`:

| Package | Contents |
|---------|----------|
| `data` | Domain types, `MessageRepository`, Room (`data.db`) |
| `push` | FCM service, payload parsing, token provider, `PushHandler` |
| `notify` | Notification channels, publishing, action receiver, workers |
| `session` | Login, logout, device registration, encrypted token storage |
| `network` | HTTP clients of the auth service and push server |
| `settings` | User settings in DataStore |
| `di` | Hilt modules |
| `ui` | Activity, navigation, theme, and one package per screen |
| `util` | Small helpers (formatting, sharing) |

- Screens are Composables that only present state and forward events. State and logic live in a
  `@HiltViewModel`, which talks to repositories, never to the HTTP clients directly.
- User-facing strings come from `res/values*/strings.xml`, never literals.
- Debug-only code lives in `src/debug` and is never referenced from `src/main`.

---

## 6. Classes

- Classes are `final` by default; add `open` only for a designed extension point.
- Dependencies come in through the constructor (`@Inject constructor`); no mutable singletons
  beyond those Android requires.
- Member order: properties, `init`, public functions, private functions, companion object last.

---

## 7. Concurrency and error handling

- Coroutines in structured scopes (`viewModelScope`, the `@ApplicationScope` scope, a worker's
  scope). No `GlobalScope`, no blocking calls on the main thread. `runBlocking` only where the
  platform gives a background thread and expects the work to finish before returning (FCM).
- Network and disk work runs on `Dispatchers.IO` (Room and DataStore do this themselves).
- Catch exceptions at boundaries (network, Keystore, platform calls) and convert them to UI
  state. Never swallow one silently: an empty `catch` needs a comment saying why.

---

## 8. Comments

- Explain **why**, not what. Fewer, accurate comments are better than many.
- KDoc (`/** */` with `@brief`, `@param`, `@return`) on public APIs, with an ADR reference
  where one exists.

---

## 9. Tests

- Unit tests (JUnit) in `app/src/test/`, mirroring the main package.
- Test names describe the behaviour.
- New logic comes with tests. Keep logic in plain Kotlin (parsers, rules) so it can be tested
  without a device.

---

## 10. Security (Must)

- Never log session tokens, passwords or message contents.
- Passwords are held in a `CharArray` and wiped after use where the API allows.
- The session token is stored only through `TokenCipher` (Android Keystore, AES-GCM).
- No secrets in source, resources or `BuildConfig`. `app/google-services.json` is not committed.
- Links from messages are opened only when they are http or https.

---

## 11. Quick checklist

Before opening a pull request:

- [ ] Readable first: someone new to the file can follow it without jumping elsewhere.
- [ ] Names follow section 1; constants `UPPER_SNAKE_CASE`.
- [ ] Return types and property types declared; local types visible.
- [ ] `val` over `var`; no unexplained `!!`.
- [ ] Stored enums mapped by explicit value, never `ordinal`.
- [ ] Allman braces, always present on control flow; exhaustive `when`; no nested `if` expressions.
- [ ] Copyright header on new files.
- [ ] No logic in Composables; strings in resources.
- [ ] Coroutines in structured scopes; no blocking on the main thread.
- [ ] Secrets never logged.
- [ ] `./gradlew testDebugUnitTest lintDebug` passes.
- [ ] Work is on a branch, not `main`, and goes through a reviewed pull request.
