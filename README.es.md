<p align="center">
  <img src="docs/logo-readme.png" alt="Directo TV" width="400">
</p>

<p align="center">
  <b>Cliente IPTV ligero para Android TV, tablets y teléfonos.</b><br>
  Java puro · Sin dependencias externas · Android 5.0+ (API 21) · APK &lt;500 KB
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Español</b> · <a href="README.pt.md">Português</a>
</p>

---

## Descripción general

Directo TV es un reproductor IPTV nativo para Android diseñado para mantener un consumo mínimo de memoria, navegación determinista con D-pad y sobrecarga de ejecución reducida. Está compilado directamente contra el framework de Android sin Gradle, AndroidX, ExoPlayer ni SDKs de terceros; el APK firmado completo pesa menos de 500 KB y da soporte a Android TV (Leanback) y dispositivos táctiles desde API 21.

## Arquitectura y capacidades

### Motor de reproducción
- **Reproducción HLS nativa:** Delega la decodificación al stack `MediaPlayer` / `VideoView` del sistema sin códecs empaquetados.
- **Análisis de manifiestos HLS y control de calidad:** Procesa listas maestras para seleccionar variantes explícitas (`4K`, `2K`, `1080p`, `720p`, `480p`, `360p` o `Automático`) con degradación automática ante fallos de variante.
- **Picture-in-Picture persistente:** Implementado sobre un controlador compartido de `TextureView` + `MediaPlayer` (`PipController`) que mantiene la transmisión activa entre la guía y el reproductor a pantalla completa sin reconexiones ni colisiones de superficie (`SurfaceView`).
- **Subtítulos y closed captions:** Detecta y renderiza pistas CEA-608 y subtítulos HLS integrados.
- **Detección de fallos de transmisión:** Identifica emisiones de solo audio, solo video, tiempos de espera agotados y errores de reproducción, mostrando un modal con derivación a reproductor externo (p. ej. VLC) y avisos persistentes.
- **Controles de sesión:** Temporizador de apagado con atenuación progresiva de volumen y control interno de brillo por capa.

### Catálogo y gestión de listas
- **Catálogos integrados:** Listas M3U públicas de [iptv-org](https://github.com/iptv-org/iptv) organizadas por idioma.
- **Fuentes M3U personalizadas:** Soporta URLs remotas y direcciones en red local (p. ej. `192.168.1.100:8080/playlist.m3u`) con verificación HTTP integrada.
- **Comprobación en segundo plano:** Verificador asíncrono de disponibilidad (`StreamChecker`) que marca y permite ocultar canales inactivos.
- **Organización y resiliencia sin conexión:** Favoritos de canales y secciones, filtrado y reordenamiento de categorías, búsqueda incremental y caché local de listas ante caídas del origen.

### Multiplataforma y aislamiento de estado
- **Paridad de entrada:** Grafo completo de foco para D-pad / control remoto en Android TV; gestos táctiles y deslizamientos en teléfonos y tablets.
- **Múltiples perfiles:** Hasta cuatro perfiles independientes, cada uno aislado con su propia lista, favoritos, orden de categorías y preferencias de reproducción.
- **Internacionalización:** Capa i18n integrada con soporte para inglés, español, portugués, francés, italiano, alemán, catalán y detección automática del sistema.

## Instalación

Los binarios firmados se publican en [GitHub Releases](https://github.com/orymizak/directo-tv/releases):

| Artefacto | Destino |
| --- | --- |
| `directotv-vx.x-android.apk` | Teléfonos y tablets |
| `directotv-vx.x-tv.apk` | Android TV y TV Box |

En Android TV es necesario habilitar la instalación desde orígenes desconocidos para el gestor de archivos o navegador utilizado.

## Compilación

El pipeline invoca directamente las herramientas de línea de comandos del Android SDK, sin Gradle ni wrappers.

**Requisitos**
- JDK 8+
- Android SDK con `build-tools/34.0.0` y `platforms/android-34` (resuelto mediante `$ANDROID_HOME`, por defecto `~/Library/Android/sdk`)

```bash
./build.sh
```

`build.sh` ejecuta `aapt2`, `javac`, `d8`, `zipalign` y `apksigner` en secuencia y genera un `IPTV-TV.apk` firmado en la raíz del repositorio. Si no existe keystore, genera uno local automáticamente.

### Pruebas unitarias

Los parsers principales (M3U, resolución de variantes HLS y selección/degradación de calidad) están desacoplados de la UI de Android y se ejecutan en una JVM estándar. Tras generar `build/gen` con `./build.sh`:

```bash
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/test
javac -nowarn -d build/test -cp "$JAR" $(find src build/gen -name '*.java') tools/UnitTests.java
java -cp "build/test:$JAR" com.juan.iptvtv.UnitTests
```

### Validador CLI de streams

`tools/check_streams.py` replica la sonda HTTP de la aplicación para validar listas M3U en lote desde consola:

```bash
python3 tools/check_streams.py lista.m3u resultados.json
```

## Estructura del repositorio

```text
src/com/juan/iptvtv/   Código fuente (actividades, parsers M3U/HLS, PiP, i18n, perfiles)
res/                   Layouts XML, drawables vectoriales/bitmap, iconos y banner Leanback
assets/fonts/          Tipografía Open Sans Light empaquetada
docs/                  Recursos de documentación
tools/                 Suite de pruebas unitarias JVM y validador de streams en Python
build.sh               Script de compilación directa con Android SDK CLI
```

## Contribuciones

Se aceptan issues y pull requests. Mantén cada PR acotado a una corrección o funcionalidad concreta y verifica que `./build.sh` y `UnitTests` finalicen sin errores antes de enviar.

## Aviso legal

Directo TV no aloja, distribuye ni comercializa transmisiones multimedia. Es un cliente de reproducción para listas M3U públicas o proporcionadas por el usuario. Cada usuario es responsable de cumplir la legislación vigente y los términos de sus proveedores.

## Reconocimientos

- [iptv-org/iptv](https://github.com/iptv-org/iptv) — catálogos públicos de canales M3U.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans) — tipografía de Steve Matteson (Apache 2.0 / OFL).
- Android Open Source Project — SDK y toolchain de compilación (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
- [Claude](https://www.anthropic.com/claude) (Anthropic) y [Gemini](https://gemini.google.com) (Google) — asistencia en ingeniería y documentación.

## Licencia

MIT. Véase [LICENSE](LICENSE). Mantenido por [David Orymizak Batiz](https://github.com/orymizak).
