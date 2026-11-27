# Directo TV

[Español](#español) | [English](#english)

---

## Español

Reproductor de televisión en directo (IPTV) nativo y ultraligero (~60 KB de código, Java puro, sin dependencias externas) para Android TV, TV Box, tablets y smartphones (32 y 64 bits). Requiere Android 5.0 (API 21) o superior.

Este repositorio contiene únicamente el código fuente. El proyecto se encuentra en fase de desarrollo.

### Compilación

Requisitos: JDK 8+ y Android SDK (`build-tools/34.0.0`, `platforms/android-34`).

```bash
./build.sh
```

### Releases

Los paquetes instalables se publicarán en la sección de [Releases](https://github.com/orymizak/directo-tv/releases) bajo la siguiente nomenclatura:

- `directotv-vx.x-android.apk` — Dispositivos móviles y tablets.
- `directotv-vx.x-tv.apk` — Android TV y TV Box.

### Licencia

Distribuido bajo la licencia MIT. Véase el archivo [LICENSE](LICENSE).

### Créditos

- [iptv-org/iptv](https://github.com/iptv-org/iptv) — Catálogos públicos de canales M3U.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans) — Tipografía diseñada por Steve Matteson (Apache License 2.0 / OFL).
- Android Open Source Project (AOSP) — SDK y herramientas de compilación nativas (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).

---

## English

Ultra-lightweight native live TV (IPTV) player (~60 KB of code, pure Java, zero external dependencies) for Android TV, TV boxes, tablets, and smartphones (32 & 64-bit). Requires Android 5.0 (API 21) or higher.

This repository contains the source code only. The project is currently under development.

### Build

Requirements: JDK 8+ and Android SDK (`build-tools/34.0.0`, `platforms/android-34`).

```bash
./build.sh
```

### Releases

Installable packages will be published under [Releases](https://github.com/orymizak/directo-tv/releases) using the following naming scheme:

- `directotv-vx.x-android.apk` — Mobile devices and tablets.
- `directotv-vx.x-tv.apk` — Android TV and set-top boxes.

### License

Distributed under the MIT License. See [LICENSE](LICENSE) for details.

### Credits

- [iptv-org/iptv](https://github.com/iptv-org/iptv) — Public M3U channel catalogs.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans) — Typeface designed by Steve Matteson (Apache License 2.0 / OFL).
- Android Open Source Project (AOSP) — Native SDK and build tools (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
