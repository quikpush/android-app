# 0003. Login contract

## Status

Proposed, 2026-12-17.

## Context

The push server registers a device with `PUT /v1/devices` and a Bearer session token, and checks
the token with an external auth service. How an app gets a session token is not defined
anywhere. The app signs in with a username and password.

## Decision

The app expects the auth service to offer:

- `POST /v1/auth/login` with `{"username": "...", "password": "..."}`. It answers `200` with
  `{"session_token": "...", "expires_at": <unix seconds>}` (`expires_at` optional), or `401`
  with `{"error": "..."}` for wrong credentials.
- `POST /v1/auth/logout` with `Authorization: Bearer <session token>`. It answers `204`.

The app:

- Stores the session token encrypted with an AES-GCM key in the Android Keystore, in DataStore.
  The session file is excluded from backups because the key cannot leave the device.
- Registers the device with the push server after sign in and at every start; a `401` from the
  push server ends the session and shows the login screen with a notice.
- On sign out, removes the device from the push server and calls logout, ignoring network
  errors so signing out always works. Received messages stay on the device.

## Consequences

- The auth service must implement this contract, or the `AuthApi` client must be adapted to
  the real one.
- There is no token refresh: when the session expires the user signs in again.
