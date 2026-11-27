<p align="center">
  <img src="docs/logo-readme.png" alt="Directo TV" width="400">
</p>

<p align="center">
  <b>Cliente IPTV leve para Android TV, tablets e celulares.</b><br>
  Java puro · Zero dependências externas · Android 5.0+ (API 21) · APK &lt;500 KB
</p>

<p align="center">
  <a href="README.md">English</a> · <a href="README.es.md">Español</a> · <b>Português</b>
</p>

---

## Visão geral

Directo TV é um player IPTV nativo para Android projetado para baixo consumo de memória, navegação determinística por D-pad e sobrecarga mínima em tempo de execução. Compilado diretamente contra o framework Android sem Gradle, AndroidX, ExoPlayer ou SDKs de terceiros, o APK assinado completo permanece abaixo de 500 KB, atendendo Android TV (Leanback) e dispositivos touch a partir da API 21.

## Arquitetura e recursos

### Motor de reprodução
- **Reprodução HLS nativa:** Delega a decodificação à pilha `MediaPlayer` / `VideoView` do sistema, sem codecs empacotados.
- **Parsing de manifestos HLS e controle de qualidade:** Analisa playlists master para seleção explícita de variantes (`4K`, `2K`, `1080p`, `720p`, `480p`, `360p` ou `Automático`) com fallback automático em caso de falha da variante.
- **Picture-in-Picture persistente:** Implementado sobre um controlador compartilhado de `TextureView` + `MediaPlayer` (`PipController`) que mantém o stream ativo entre o guia de canais e a tela cheia sem reconexões ou colisões de superfície (`SurfaceView`).
- **Legendas e closed captions:** Descobre e renderiza faixas embutidas CEA-608 e legendas HLS.
- **Detecção de falhas de stream:** Identifica transmissões somente áudio, somente vídeo, timeouts e erros de reprodução, exibindo um modal com encaminhamento para player externo (ex.: VLC) e notificações persistentes.
- **Controles de sessão:** Timer de desligamento com redução progressiva de volume e ajuste interno de brilho via camada de sobreposição.

### Catálogo e gerenciamento de listas
- **Catálogos integrados:** Listas M3U públicas do [iptv-org](https://github.com/iptv-org/iptv) agrupadas por idioma.
- **Fontes M3U personalizadas:** Suporta URLs remotas e endpoints em rede local (ex.: `192.168.1.100:8080/playlist.m3u`) com teste HTTP integrado.
- **Verificação em segundo plano:** Sonda assíncrona de disponibilidade (`StreamChecker`) que marca e permite ocultar canais fora do ar.
- **Organização e resiliência offline:** Favoritos para canais e seções, filtragem e reordenação de categorias, busca em tempo real e cache local de playlists quando a origem está indisponível.

### Multiplataforma e isolamento de estado
- **Paridade de entrada:** Grafo completo de foco para D-pad / controle remoto no Android TV; gestos de toque e deslizamento em celulares e tablets.
- **Múltiplos perfis:** Até quatro perfis independentes, cada um isolado com sua própria lista, favoritos, organização de categorias e preferências de reprodução.
- **Internacionalização:** Camada i18n integrada com suporte a inglês, espanhol, português, francês, italiano, alemão, catalão e detecção automática do idioma do sistema.

## Instalação

Os binários assinados são distribuídos em [GitHub Releases](https://github.com/orymizak/directo-tv/releases):

| Artefato | Destino |
| --- | --- |
| `directotv-vx.x-android.apk` | Celulares e tablets |
| `directotv-vx.x-tv.apk` | Android TV e TV Box |

No Android TV, habilite a instalação de fontes desconhecidas para o gerenciador de arquivos ou navegador utilizado no sideload.

## Compilação

O pipeline aciona diretamente as ferramentas de linha de comando do Android SDK, sem Gradle nem wrappers.

**Pré-requisitos**
- JDK 8+
- Android SDK com `build-tools/34.0.0` e `platforms/android-34` (resolvido via `$ANDROID_HOME`, padrão `~/Library/Android/sdk`)

```bash
./build.sh
```

`build.sh` executa `aapt2`, `javac`, `d8`, `zipalign` e `apksigner` em sequência e gera um `IPTV-TV.apk` assinado na raiz do repositório. Caso não exista keystore, um keystore local é gerado automaticamente.

### Testes unitários

Os parsers centrais (M3U, resolução de variantes HLS e lógica de fallback de qualidade) são desacoplados da UI Android e executam em uma JVM padrão. Após gerar `build/gen` via `./build.sh`:

```bash
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/test
javac -nowarn -d build/test -cp "$JAR" $(find src build/gen -name '*.java') tools/UnitTests.java
java -cp "build/test:$JAR" com.juan.iptvtv.UnitTests
```

### Validador CLI de streams

`tools/check_streams.py` replica a verificação HTTP do aplicativo para testar listas M3U em lote via linha de comando:

```bash
python3 tools/check_streams.py lista.m3u resultados.json
```

## Estrutura do repositório

```text
src/com/juan/iptvtv/   Código-fonte (activities, parsers M3U/HLS, PiP, i18n, perfis)
res/                   Layouts XML, drawables vetoriais/bitmap, ícones e banner Leanback
assets/fonts/          Tipografia Open Sans Light empacotada
docs/                  Recursos de documentação
tools/                 Suíte de testes unitários JVM e validador de streams em Python
build.sh               Script de build direto com Android SDK CLI
```

## Contribuições

Issues e pull requests são bem-vindos. Mantenha cada PR focado em uma única correção ou funcionalidade e garanta que `./build.sh` e `UnitTests` passem antes do envio.

## Aviso legal

O Directo TV não hospeda, distribui nem comercializa streams de mídia. É um cliente de reprodução para listas M3U fornecidas pelo usuário ou disponíveis publicamente. O usuário é responsável por cumprir a legislação aplicável e os termos dos provedores.

## Créditos

- [iptv-org/iptv](https://github.com/iptv-org/iptv) — catálogos públicos de canais M3U.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans) — tipografia de Steve Matteson (Apache 2.0 / OFL).
- Android Open Source Project — SDK e toolchain de build (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
- [Claude](https://www.anthropic.com/claude) (Anthropic) e [Gemini](https://gemini.google.com) (Google) — assistência em engenharia e documentação.

## Licença

MIT. Consulte [LICENSE](LICENSE). Mantido por [David Orymizak Batiz](https://github.com/orymizak).
