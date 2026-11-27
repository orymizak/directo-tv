<p align="center">
  <img src="res/drawable/logo_acerca_de.png" alt="IPTV logo" width="420">
</p>

<h1 align="center">Directo TV</h1>

<p align="center">
  <b>Live TV for the couch, the tablet and the phone, in a package smaller than most wallpapers.</b><br>
  Pure Java. No external libraries. Android 5.0 and up.
</p>

<p align="center">
  <b>English</b> · <a href="README.es.md">Español</a> · <a href="README.pt.md">Português</a>
</p>

---

## Why this exists

Most IPTV players are either heavy, full of ads, or built for someone who enjoys configuring things more than watching them. Directo TV goes the other way: open it, pick a channel, watch. It runs on the old TV box in the guest room as happily as on a new phone, and the whole APK weighs under 500 KB.

> The project is in active development. Things move fast, and feedback is very welcome.

## What it does

**Watching**
- Plays live HLS streams with the Android system player, no bundled codecs.
- Adaptive quality, or pin it yourself: 4K, 2K, 1080p, 720p, 480p, 360p. If your choice is not available, it falls back gracefully instead of failing.
- Picture-in-picture that survives moving between the guide and the player, without reconnecting.
- Subtitles and closed captions (CEA-608 / HLS) when the channel provides them.
- Sleep timer with a gentle volume fade, plus a quick brightness toggle for late nights.
- Detects audio-only or video-only streams and offers to hand them to an external player such as VLC.

**Finding something to watch**
- Free public catalogs from [iptv-org](https://github.com/iptv-org/iptv), by language, out of the box.
- Your own playlist: any M3U by URL or local network address (`192.168.1.100:8080/playlist.m3u`), with a built-in connection test.
- Checks which channels are actually online and can hide the dead ones for you.
- Favorites for channels and whole sections, pinned to the top if you like.
- Filter, hide and reorder sections. Search as you type.

**Made for every screen**
- Full D-pad and remote navigation on Android TV, touch and swipe on phones and tablets.
- Up to four profiles, each with its own favorites, playlist and settings.
- Interface in English, Spanish, Portuguese, French, Italian, German and Catalan, or follow the system language.
- Works offline with the last cached playlist when the source is down.

## Install

Signed APKs will be published on the [Releases](https://github.com/orymizak/directo-tv/releases) page:

| File | For |
| --- | --- |
| `directotv-vx.x-android.apk` | Phones and tablets |
| `directotv-vx.x-tv.apk` | Android TV and TV boxes |

On Android TV you may need to allow installs from unknown sources for your file manager or browser first.

## Build it yourself

No Gradle, no wrapper, no waiting. Just the Android SDK command-line tools.

**Requirements**
- JDK 8 or newer
- Android SDK with `build-tools/34.0.0` and `platforms/android-34` (the script looks in `$ANDROID_HOME`, defaulting to `~/Library/Android/sdk`)

```bash
./build.sh
```

That runs `aapt2`, `javac`, `d8`, `zipalign` and `apksigner` in sequence and leaves a signed `IPTV-TV.apk` in the project root. If no keystore is present, a local one is generated for you.

### Tests

Unit tests for the M3U parser, HLS manifest handling and quality selection run on a plain JVM. After a build (so `build/gen` exists):

```bash
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/test
javac -nowarn -d build/test -cp "$JAR" $(find src build/gen -name '*.java') tools/UnitTests.java
java -cp "build/test:$JAR" com.juan.iptvtv.UnitTests
```

### Checking a playlist from your computer

`tools/check_streams.py` uses the same logic as the app to see which channels in an M3U respond:

```bash
python3 tools/check_streams.py playlist.m3u results.json
```

## Project layout

```
src/com/juan/iptvtv/   App source (activities, M3U and HLS parsing, PiP, i18n, profiles)
res/                   Layouts, drawables, icons and TV banner
assets/fonts/          Open Sans Light
tools/                 Unit tests and the stream checker script
build.sh               Gradle-free build pipeline
```

## Contributing

Found a channel list that breaks the parser, a remote that does not navigate right, or a translation that reads oddly? Open an issue or a pull request. Small, focused changes are the easiest to review, and translations are always appreciated.

Directo TV does not host, sell or provide any streams. It only plays playlists that you choose or that are publicly available. Please respect the terms and the laws of your country.

## Credits

- [iptv-org/iptv](https://github.com/iptv-org/iptv) for the public M3U channel catalogs.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans), typeface by Steve Matteson (Apache License 2.0 / OFL).
- Android Open Source Project, for the SDK and build tools (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
- [Claude](https://www.anthropic.com/claude) by Anthropic and [Gemini](https://gemini.google.com) by Google, AI assistants that helped with code, tests and documentation along the way.

## License

MIT. See [LICENSE](LICENSE). Made by [David Orymizak Batiz](https://github.com/orymizak).
