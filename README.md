# NekoSMS

A pattern-based SMS blocker for Android powered by modern LibXposed API (LSPosed).

> Maintained independently at [finalpi/NekoSMS](https://github.com/finalpi/NekoSMS), originally based on NekoSMS (GPLv3).

## Requirements

- Android 8.0 (API 26) or newer (tested up to Android 16)
- An Xposed framework supporting **LibXposed API 101 / 102** (such as modern LSPosed)
- Enable the module and keep `com.android.phone` in scope

## Features

- Works with all SMS apps, stock or third-party
- Block or whitelist messages based on sender and/or body
- Supports regular expressions, wildcard patterns, substring, prefix, suffix, and exact match
- Automatic cleanup of old blocked messages (configurable retention days)
- Backup and restore your filter rules across devices (`.nsbak`)
- Supports LibXposed API 102 hot reload and service status detection
- No internet access, no ads, no telemetry

## Permissions

- `READ_SMS`, `WRITE_SMS`: restore blocked messages back to the system SMS inbox
- `POST_NOTIFICATIONS`: display blocked message notifications on Android 13+
- `VIBRATE`: notification vibration

## How it works

NekoSMS hooks `com.android.internal.telephony.InboundSmsHandler` inside `com.android.phone` via LibXposed API.
Incoming `SMS_DELIVER` intents are evaluated against whitelist and blacklist rules before delivery to the default SMS app; matching spam messages are stored locally in NekoSMS and dropped from the system broadcast.

## Building

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

Release signing is configured automatically when `RELEASE_KEYSTORE_FILE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` are provided in the environment (or via GitHub Actions Secrets).

## Automatic Releases

Pushing a commit to `master` with an unreleased `versionName` in `app/build.gradle.kts` (or pushing a version tag such as `0.26.0` / `v0.26.0`) automatically runs unit tests, builds and verifies the signed Release APK, generates `checksums.txt`, and publishes a GitHub Release with auto-generated release notes.

## License

All code is licensed under [GPLv3](LICENSE.txt).
Icons are from Google's Material Icons library.
