# 0002. Message payload and notifications

## Status

Proposed, 2026-12-17.

## Context

The push server forwards a map of strings (at most 4096 bytes) from a backend to the devices of a
user and defines no keys. The app needs titles, bodies, priorities, grouping and links. Users
know these concepts from ntfy (topics, priorities 1 to 5) and Pushover (titles, URLs, emergency
messages that repeat until acknowledged). Android fixes a notification channel's importance when
it is created, and users tune sound and importance per channel in the system settings.

## Decision

- The app reads these keys; every other key except those FCM adds (`from`, `message_type`,
  `collapse_key`, `google.*`, `gcm.*`) is kept and shown in the message details:

  | Key | Meaning |
  |-----|---------|
  | `title` | Optional, at most 250 characters. |
  | `message` | Body, basic Markdown. A message without title and body is dropped. |
  | `priority` | 1 min, 2 low, 3 default, 4 high, 5 urgent; or those names (`max`, `emergency` also mean 5). Out of range numbers are clamped; unknown values mean 3. |
  | `channel` | Channel name, lower-cased, at most 64 characters; `topic` is accepted as an alias. Default `general`. |
  | `url`, `url_title` | Link and its label. Only http and https links are kept. |
  | `id` | Sender id. Stored with a unique index, so a repeated delivery is stored and shown once. |
  | `timestamp` | Unix seconds, or milliseconds when at least 10^12. Default: receive time. |
  | `retry`, `expire` | Urgent messages alert again every `retry` seconds (minimum 30, default 300) until acknowledged or `expire` seconds have passed (maximum 10800, default 3600). |

- Channels exist only in the app: they come from the `channel` key of received messages. The
  server is not changed.
- Each channel gets an Android notification channel group with five channels, one per priority
  (min, low, default, high importance; urgent is high importance with the alarm sound, a
  vibration pattern and a request to bypass Do Not Disturb).
- Notifications of a channel are grouped under a summary when two or more are unread. Actions:
  mark read (acknowledge for urgent), open link, copy.
- A muted or snoozed channel stores messages without notifying. During quiet hours
  notifications below urgent are posted silently.
- Opening, marking read or deleting a message acknowledges it and stops its repeats. Repeats
  run as a WorkManager chain per message.
- Messages older than the retention setting (default 30 days, or forever) are deleted daily.

## Consequences

- Backends should send these keys; the push server README can link to this ADR.
- Channel names are free text, so a typo creates a new channel and a new set of Android
  channels. Deleting Android channels is left to the user.
- Repeats depend on WorkManager timing, which Android may defer slightly under Doze.
