<p align="center">
  <img src="res/drawable/logo_acerca_de.png" alt="Logo do IPTV" width="420">
</p>

<h1 align="center">Directo TV</h1>

<p align="center">
  <b>TV ao vivo para o sofá, o tablet e o celular, num pacote mais leve que a maioria dos papéis de parede.</b><br>
  Java puro. Sem bibliotecas externas. Android 5.0 ou superior.
</p>

<p align="center">
  <a href="README.md">English</a> · <a href="README.es.md">Español</a> · <b>Português</b>
</p>

---

## Por que existe

A maioria dos players de IPTV é pesada, cheia de anúncios ou feita para quem gosta mais de configurar do que de assistir. O Directo TV vai na direção contrária: abra, escolha um canal e assista. Roda tão bem no TV Box antigo do quarto de hóspedes quanto num celular novo, e o APK inteiro tem menos de 500 KB.

> O projeto está em desenvolvimento ativo. As coisas mudam rápido e qualquer feedback é bem-vindo.

## O que ele faz

**Para assistir**
- Reproduz streams HLS ao vivo com o player do sistema, sem codecs embutidos.
- Qualidade adaptativa, ou escolha você: 4K, 2K, 1080p, 720p, 480p, 360p. Se a escolhida não estiver disponível, ele se ajusta em vez de falhar.
- Picture-in-picture que continua ao passar entre o guia e o player, sem reconectar.
- Legendas e closed captions (CEA-608 / HLS) quando o canal oferece.
- Timer de desligamento com redução suave de volume, e um ajuste rápido de brilho para a noite.
- Detecta transmissões só de áudio ou só de vídeo e oferece abri-las num player externo como o VLC.

**Para achar o que assistir**
- Catálogos públicos e gratuitos do [iptv-org](https://github.com/iptv-org/iptv), por idioma, prontos desde o início.
- Sua própria lista: qualquer M3U por URL ou endereço da rede local (`192.168.1.100:8080/playlist.m3u`), com teste de conexão integrado.
- Verifica quais canais estão realmente no ar e pode esconder os que caíram.
- Favoritos para canais e seções inteiras, fixados no topo se quiser.
- Filtre, oculte e reordene seções. Busca enquanto você digita.

**Para qualquer tela**
- Navegação completa com D-pad e controle remoto no Android TV; toque e deslize em celulares e tablets.
- Até quatro perfis, cada um com seus favoritos, lista e configurações.
- Interface em inglês, espanhol, português, francês, italiano, alemão e catalão, ou no idioma do sistema.
- Funciona offline com a última lista salva quando a fonte não responde.

## Instalação

Os APKs assinados serão publicados na página de [Releases](https://github.com/orymizak/directo-tv/releases):

| Arquivo | Para |
| --- | --- |
| `directotv-vx.x-android.apk` | Celulares e tablets |
| `directotv-vx.x-tv.apk` | Android TV e TV Box |

No Android TV talvez seja preciso permitir antes a instalação de fontes desconhecidas para o seu gerenciador de arquivos ou navegador.

## Compile você mesmo

Sem Gradle, sem wrapper, sem espera. Só as ferramentas de linha de comando do Android SDK.

**Requisitos**
- JDK 8 ou superior
- Android SDK com `build-tools/34.0.0` e `platforms/android-34` (o script procura em `$ANDROID_HOME`, por padrão `~/Library/Android/sdk`)

```bash
./build.sh
```

Ele executa `aapt2`, `javac`, `d8`, `zipalign` e `apksigner` em sequência e deixa um `IPTV-TV.apk` assinado na raiz do projeto. Se não houver keystore, um local é gerado.

### Testes

Os testes unitários do parser M3U, dos manifestos HLS e da seleção de qualidade rodam numa JVM comum. Depois de compilar (para que `build/gen` exista):

```bash
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/test
javac -nowarn -d build/test -cp "$JAR" $(find src build/gen -name '*.java') tools/UnitTests.java
java -cp "build/test:$JAR" com.juan.iptvtv.UnitTests
```

### Verificar uma lista pelo computador

`tools/check_streams.py` usa a mesma lógica do app para ver quais canais de um M3U respondem:

```bash
python3 tools/check_streams.py lista.m3u resultados.json
```

## Estrutura

```
src/com/juan/iptvtv/   Código do app (activities, parsers M3U e HLS, PiP, i18n, perfis)
res/                   Layouts, drawables, ícones e banner de TV
assets/fonts/          Open Sans Light
tools/                 Testes unitários e script de verificação de streams
build.sh               Build sem Gradle
```

## Contribuir

Achou uma lista que quebra o parser, um controle remoto que não navega direito ou uma tradução estranha? Abra uma issue ou um pull request. Mudanças pequenas e focadas são as mais fáceis de revisar, e traduções são sempre bem-vindas.

O Directo TV não hospeda, vende nem fornece nenhum stream. Ele só reproduz listas que você escolhe ou que são públicas. Respeite os termos de uso e as leis do seu país.

## Créditos

- [iptv-org/iptv](https://github.com/iptv-org/iptv), pelos catálogos públicos de canais M3U.
- [Open Sans](https://fonts.google.com/specimen/Open+Sans), tipografia de Steve Matteson (Apache License 2.0 / OFL).
- Android Open Source Project, pelo SDK e pelas ferramentas de build (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).
- [Claude](https://www.anthropic.com/claude), da Anthropic, e [Gemini](https://gemini.google.com), do Google, assistentes de IA que ajudaram com código, testes e documentação.

## Licença

MIT. Veja [LICENSE](LICENSE). Feito por [David Orymizak Batiz](https://github.com/orymizak).
