# Spotify Enhanced

An Android companion player for Spotify, focused on a clean AMOLED interface and smooth UI transitions.

> **Early development:** this is the first starter build (v0.1.0). It is not a modified Spotify APK and it does not download music.

## Current features

- Dark, AMOLED-friendly player screen
- Animated transitions for track title and album artwork
- Reads the active Spotify media session
- Previous, play/pause, and next controls
- GitHub Actions workflow to build a debug APK automatically

## Requirements

- Android 8.0 (API 26) or newer
- Spotify installed
- Notification access granted to Spotify Enhanced

## Setup

1. Install and open Spotify Enhanced.
2. Tap **Enable media access**.
3. Find **Spotify Enhanced** in Android's notification access settings and allow access.
4. Start playing music in Spotify and return to the app.

Android uses notification-listener access to let the companion app discover Spotify's media session. Playback controls are sent through Android's media-session APIs.

## Build an APK

Every push to `main` triggers the Android workflow. Open the repository's **Actions** tab, select the latest successful run, and download the `Spotify-Enhanced-debug` artifact.

To publish an APK as a GitHub Release, push a version tag, for example:

```bash
git tag v0.1.0
git push origin v0.1.0
```

The workflow attaches the debug APK to that release.

## Current limitations

- Spotify must be installed and actively expose a media session.
- This app controls playback; it does not replace Spotify's streaming service or Premium features.
- The progress bar is currently a visual placeholder.
- This is an unsigned debug APK. Android may show an installation warning. A proper signed release and in-app update path can be added later.
- Some device/Spotify versions may expose different metadata or artwork.

## Roadmap

- Live playback progress and seeking
- More animation and blur controls
- Customizable accent colors and player layout
- Proper signed release builds and update support

## Privacy

The app currently reads the active Spotify media-session metadata and sends playback commands to that session. It does not contain analytics, ads, a downloader, or a backend service.
