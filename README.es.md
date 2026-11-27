<p align="center">
  <img src="res/drawable/logo_acerca_de.png" alt="Logo de IPTV" width="420">
</p>

<h1 align="center">Directo TV</h1>

<p align="center">
  <b>Televisión en directo para el sofá, la tablet y el teléfono, en un paquete más ligero que la mayoría de los fondos de pantalla.</b><br>
  Java puro. Sin librerías externas. Android 5.0 o superior.
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Español</b> · <a href="README.pt.md">Português</a>
</p>

---

## Por qué existe

La mayoría de los reproductores IPTV son pesados, están llenos de anuncios o están pensados para quien disfruta más configurando que viendo. Directo TV va en sentido contrario: lo abres, eliges un canal y a ver. Funciona igual de bien en el TV Box viejo del cuarto de invitados que en un teléfono nuevo, y el APK completo pesa menos de 500 KB.

> El proyecto está en desarrollo activo. Las cosas cambian rápido y cualquier comentario es bienvenido.

## Qué hace

**Para ver**
- Reproduce streams HLS en directo con el reproductor del sistema, sin códecs empaquetados.
- Calidad adaptativa, o elígela tú: 4K, 2K, 1080p, 720p, 480p, 360p. Si la que elegiste no está disponible, se ajusta sola en lugar de fallar.
- Picture-in-picture que se mantiene al pasar entre la guía y el reproductor, sin reconectar.
- Subtítulos y closed captions (CEA-608 / HLS) cuando el canal los ofrece.
- Temporizador de apagado con bajada suave de volumen, y un ajuste rápido de brillo para la noche.
- Detecta emisiones de solo audio o solo vídeo y ofrece abrirlas en un reproductor externo como VLC.

**Para encontrar qué ver**
- Catálogos públicos y gratuitos de [iptv-org](https://github.com/iptv-org/iptv), por idioma, listos desde el primer momento.
- Tu propia lista: cualquier M3U por URL o dirección de red local (`192.168.1.100:8080/playlist.m3u`), con prueba de conexión integrada.
- Comprueba qué canales están realmente en línea y puede ocultar los caídos.
- Favoritos para canales y secciones completas, fijados arriba si quieres.
- Filtra, oculta y reordena secciones. Búsqueda mientras escribes.

**Para cualquier pantalla**
- Navegación completa con D-pad y control remoto en Android TV; toques y deslizamientos en teléfonos y tablets.
- Hasta cuatro perfiles, cada uno con sus favoritos, lista y ajustes.
- Interfaz en inglés, español, portugués, francés, italiano, alemán y catalán, o en el idioma del sistema.
- Funciona sin conexión con la última lista guardada cuando la fuente no responde.

## Instalación

Los APK firmados se publicarán en la página de [Releases](https://github.com/orymizak/directo-tv/releases):

| Archivo | Para |
| --- | --- |
| `directotv-vx.x-android.apk` | Teléfonos y tablets |
| `directotv-vx.x-tv.apk` | Android TV y TV Box |

En Android TV puede que primero tengas que permitir la instalación de orígenes desconocidos para tu gestor de archivos o navegador.

## Compílalo tú mismo

Sin Gradle, sin wrapper, sin esperas. Solo las herramientas de línea de comandos del Android SDK.

**Requisitos**
- JDK 8 o superior
- Android SDK con `build-tools/34.0.0` y `platforms/android-34` (el script busca en `$ANDROID_HOME`, por defecto `~/Library/Android/sdk`)

```bash
./build.sh
```

Ejecuta `aapt2`, `javac`, `d8`, `zipalign` y `apksigner` en orden y deja un `IPTV-TV.apk` firmado en la raíz del proyecto. Si no hay keystore, se genera uno local.

### Pruebas

Las pruebas unitarias del parser M3U, los manifiestos HLS y la selección de calidad corren en una JVM normal. Después de compilar (para que exista `build/gen`):

```bash
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/test
javac -nowarn -d build/test -cp "$JAR" $(find src build/gen -name '*.java') tools/UnitTests.java
java -cp "build/test:$JAR" com.juan.iptvtv.UnitTests
```

### Revisar una lista desde tu computadora

`tools/check_streams.py` usa la misma lógica que la app para ver qué canales de un M3U responden:

```bash
python3 tools/check_streams.py lista.m3u resultados.json
```

## Estructura

```
src/com/juan/iptvtv/   Código de la app (actividades, parsers M3U y HLS, PiP, i18n, perfiles)
res/                   Layouts, drawables, iconos y banner de TV
assets/fonts/          Open Sans Light
tools/                 Pruebas unitarias y script de comprobación de streams
build.sh               Compilación sin Gradle
```

## Contribuir

¿Encontraste una lista que rompe el parser, un control remoto que no navega bien o una traducción que suena rara? Abre un issue o un pull request. Los cambios pequeños y enfocados son los más fáciles de revisar, y las traducciones siempre se agradecen.

Directo TV no aloja, vende ni proporciona ningún stream. Solo reproduce listas que tú eliges o que son públicas. Respeta los términos de uso y las leyes de tu país.

## Créditos

- [iptv-org/iptv](https://github.com/iptv-org/iptv), por los catálogos públicos de canales M3U.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans), tipografía de Steve Matteson (Apache License 2.0 / OFL).
- Android Open Source Project, por el SDK y las herramientas de compilación (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
- [Claude](https://www.anthropic.com/claude) de Anthropic y [Gemini](https://gemini.google.com) de Google, asistentes de IA que ayudaron con código, pruebas y documentación.

## Licencia

MIT. Véase [LICENSE](LICENSE). Hecho por [David Orymizak Batiz](https://github.com/orymizak).
