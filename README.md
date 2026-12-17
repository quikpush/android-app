# QuikPush for Android

The Android app of QuikPush. It signs in to your account, registers the device with the
[push server](https://github.com/quikpush/push-server) and shows the messages your services
send, as notifications and in a searchable list.

## Status

Early development. Delivery is through Firebase Cloud Messaging (FCM) only; a fallback for
devices without Google Play services is planned.

## Features

- Message list with channel filter, search, unread state, swipe to delete with undo, and
  multi-select to mark read, share or delete.
- Message detail with basic Markdown, links, and every data key that was sent.
- Notifications grouped per channel. Each channel gets one Android notification channel per
  priority, so sounds and importance can be tuned in the system settings.
- Notification actions: mark read (acknowledge), open link, copy.
- Urgent (priority 5) messages alert again until acknowledged.
- Per-channel mute and snooze, quiet hours, and automatic deletion after N days.
- Light, dark or system theme, with an optional pure black dark mode.

## Sending a message

Backends send to `POST /v1/users/<user uuid>/messages` on the push server (see its README).
The app reads these keys of the `data` map ([ADR 0002](docs/adr/0002-message-payload.md)):

| Key | Meaning |
|-----|---------|
| `title` | Optional title. |
| `message` | Body; basic Markdown (bold, italic, code, links, headings, lists, quotes). |
| `priority` | `1` (min) to `5` (urgent), or `min`, `low`, `default`, `high`, `urgent`. Default `3`. |
| `channel` | Channel name, also accepted as `topic`. Default `general`. |
| `url`, `url_title` | Optional http(s) link and its label. |
| `id` | Optional sender id; a second message with the same id is dropped. |
| `timestamp` | Unix seconds or milliseconds; default is the receive time. |
| `retry`, `expire` | Urgent only: seconds between alerts (min 30, default 300) and how long to keep alerting (max 10800, default 3600). |

Any other key is shown in the message's details.

## Build

You need JDK 17 or later and the Android SDK with platform 36.1.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```

### Firebase

Push needs the Firebase project `quikpush`. Download its `google-services.json`, which has the
Android app `com.quikpush.android`, and put it in `app/`. It is not committed. Debug and
release builds share the application id, so only one of them can be installed at a time.

Without the file, debug builds still build and run, but no device token is issued and a
banner says so. Release builds fail without it, because such an app could never receive a
push. `-Pquikpush.skipFirebase` builds without Firebase on purpose, even when the file is
present.

CI writes the file from the repository secret `GOOGLE_SERVICES_JSON` on pushes to `main` and
manual runs, and fails if the secret is missing. Pull requests build with
`-Pquikpush.skipFirebase`, because GitHub does not pass secrets to forks. To set the secret:

```powershell
gh secret set GOOGLE_SERVICES_JSON --repo quikpush/android-app --body (Get-Content app\google-services.json -Raw)
```

### Server URLs

Release builds use `https://push.quikpush.com` and `https://auth.quikpush.com`; debug builds
use `http://10.0.2.2:8080` and `http://10.0.2.2:8081` (the host machine as seen from the
emulator). Override any of them in `local.properties` or with `-P`:

```properties
quikpush.debug.pushServerUrl=http://192.168.1.10:8080
quikpush.debug.authServerUrl=http://192.168.1.10:8080
quikpush.release.pushServerUrl=https://api.example.com
quikpush.release.authServerUrl=https://api.example.com
```

### Trying it without a server

Debug builds have a receiver that feeds a fake push through the same code as FCM. Every
string extra becomes a data key:

```bash
adb shell am broadcast -n com.quikpush.android/com.quikpush.android.debug.DebugPushReceiver \
    --es title "Disk almost full" --es message "**/var** is at 91%" --es priority 4 --es channel servers
```

## Documentation

| Document | Contents |
|----------|----------|
| [docs/CodingStandards.md](docs/CodingStandards.md) | Kotlin coding standards |
| [docs/adr](docs/adr/README.md) | Architecture decision records |

## License

AGPL-3.0-only, with an attribution term in [NOTICE](NOTICE).
