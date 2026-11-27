<p align="center">
  <img src="docs/logo-readme.png" alt="Directo TV" width="400">
</p>

<p align="center">
  <b>Lightweight IPTV client for Android TV, tablets, and phones.</b><br>
  Pure Java · Zero external dependencies · Android 5.0+ (API 21) · &lt;500 KB APK
</p>

<p align="center">
  <b>English</b> · <a href="README.es.md">Español</a> · <a href="README.pt.md">Português</a>
</p>

---

## Overview

Directo TV is a native Android IPTV player engineered for low memory footprint, deterministic D-pad navigation, and minimal runtime overhead. Built directly against the Android framework without Gradle, AndroidX, ExoPlayer, or third-party SDKs, the entire signed APK stays under 500 KB while targeting both Android TV (Leanback) and touch devices from API 21 onward.

## Architecture & Capabilities

### Playback Engine
- **Native HLS playback:** Delegates decoding to the platform `MediaPlayer` / `VideoView` stack with zero bundled codecs.
- **HLS manifest parsing & quality control:** Parses master playlists to expose explicit stream variants (`4K`, `2K`, `1080p`, `720p`, `480p`, `360p`, or `Auto`) with automatic fallback on variant failure.
- **Persistent Picture-in-Picture:** Backed by a shared `TextureView` + `MediaPlayer` controller (`PipController`) that survives transitions between the channel guide and full-screen playback without reconnecting or triggering `SurfaceView` z-order collisions.
- **Closed captions & subtitles:** Discovers and renders embedded CEA-608 and HLS subtitle tracks.
- **Stream fault detection:** Detects audio-only, video-only, timed-out, and unplayable streams, surfacing a modal dialog with external player handoff (e.g., VLC) and persistent status notifications.
- **Session controls:** Sleep timer with progressive volume fade and internal overlay-based brightness control.

### Catalog & Playlist Management
- **Built-in catalogs:** Preconfigured public [iptv-org](https://github.com/iptv-org/iptv) M3U playlists grouped by language.
- **Custom M3U sources:** Supports remote URLs and LAN endpoints (e.g., `192.168.1.100:8080/playlist.m3u`) with inline HTTP connectivity verification.
- **Background stream probing:** Asynchronous liveness checker (`StreamChecker`) that flags and optionally hides unresponsive channels.
- **Organization & offline resilience:** Channel and section favorites, category filtering/reordering, real-time search, and local playlist caching when upstream sources are unreachable.

### Multi-Form-Factor & State Isolation
- **Input parity:** Full D-pad / remote control focus graph on Android TV; touch and swipe gestures on phones and tablets.
- **Multi-profile storage:** Up to four independent profiles, each isolated with its own playlist, favorites, category layout, and playback settings.
- **Localization:** Built-in i18n layer supporting English, Spanish, Portuguese, French, Italian, German, Catalan, and system locale auto-detection.

## Installation

Signed release binaries are distributed via [GitHub Releases](https://github.com/orymizak/directo-tv/releases):

| Artifact | Target |
| --- | --- |
| `directotv-vx.x-android.apk` | Phones and tablets |
| `directotv-vx.x-tv.apk` | Android TV and TV boxes |

On Android TV, enable installation from unknown sources for the file manager or browser used to sideload the APK.

## Build

The build pipeline invokes the Android SDK command-line tools directly—no Gradle or build wrapper required.

**Prerequisites**
- JDK 8+
- Android SDK with `build-tools/34.0.0` and `platforms/android-34` (resolved via `$ANDROID_HOME`, defaulting to `~/Library/Android/sdk`)

```bash
./build.sh
```

`build.sh` runs `aapt2`, `javac`, `d8`, `zipalign`, and `apksigner` sequentially and outputs a signed `IPTV-TV.apk` in the repository root. If no signing keystore is present, a local keystore is generated automatically.

### Unit Tests

Core parsers (M3U, HLS variant resolution, and quality fallback logic) are decoupled from Android UI classes and execute on a standard JVM. After compiling resources (`./build.sh` generates `build/gen`):

```bash
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/test
javac -nowarn -d build/test -cp "$JAR" $(find src build/gen -name '*.java') tools/UnitTests.java
java -cp "build/test:$JAR" com.juan.iptvtv.UnitTests
```

### CLI Stream Validator

`tools/check_streams.py` replicates the app's HTTP liveness probe for batch-testing M3U playlists from a workstation:

```bash
python3 tools/check_streams.py playlist.m3u results.json
```

## Repository Layout

```text
src/com/juan/iptvtv/   Application source (activities, M3U/HLS parsers, PiP, i18n, profiles)
res/                   XML layouts, vector/bitmap drawables, icons, and Leanback banner
assets/fonts/          Bundled Open Sans Light typeface
docs/                  Documentation assets
tools/                 JVM unit test suite and Python stream checker
build.sh               Direct Android SDK CLI build script
```

## Contributing

Issues and pull requests are welcome. Keep pull requests scoped to a single fix or feature, and ensure `./build.sh` and `UnitTests` pass before submitting.

## Disclaimer

Directo TV does not host, distribute, or sell media streams. It is a client-side player for user-supplied or publicly available M3U playlists. Users are responsible for complying with applicable laws and content provider terms.

## Acknowledgements

- [iptv-org/iptv](https://github.com/iptv-org/iptv) — public M3U channel catalogs.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans) — typeface by Steve Matteson (Apache 2.0 / OFL).
- Android Open Source Project — SDK and build toolchain (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
- [Claude](https://www.anthropic.com/claude) (Anthropic) and [Gemini](https://gemini.google.com) (Google) — engineering and documentation assistance.

## License

MIT. See [LICENSE](LICENSE). Maintained by [David Orymizak Batiz](https://github.com/orymizak).
