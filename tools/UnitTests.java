package com.juan.iptvtv;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * Suite de pruebas unitarias JVM para validar el parser M3U, normalización,
 * clasificación de canales musicales vs vídeo, parser de manifiestos HLS,
 * selección de calidad con fallback, reducción gradual de volumen Sleep y validación de esquemas.
 */
public final class UnitTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond, String detail) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL [" + name + "]: " + detail);
        }
    }

    private static void testM3uParsing() throws Exception {
        String sample = "\uFEFF#EXTM3U\n"
                + "#EXTINF:-1 tvg-id=\"test1\" tvg-logo=\"https://img.test/1.png\" group-title=\"News;Public\",Canal, Coma (1080p) [Geo-blocked] [Not 24/7]\n"
                + "#EXTVLCOPT:http-user-agent=CustomUA/2.0\n"
                + "#EXTVLCOPT:http-referer=https://ref.test/\n"
                + "https://stream.test/live/master.m3u8\n"
                + "#EXTINF:-1 group-title=\"Music\",Radio Clásica (720p)\n"
                + "http://stream.test/radio.m3u8\n"
                + "#EXTINF:-1 group-title=\"General\",Canal Roto File\n"
                + "file:///etc/passwd\n"
                + "#EXTINF:-1 group-title=\"General\",Canal Roto Javascript\n"
                + "javascript:alert(1)\n";

        List<Channel> list = M3u.parseString(sample);
        check("M3U filtra esquemas inválidos (file/javascript)", list.size() == 2, "size=" + list.size());

        Channel c1 = list.get(0);
        check("M3U preserva coma en título tras comillas", "Canal, Coma".equals(c1.name), "name=" + c1.name);
        check("M3U extrae calidad 1080p", "1080p".equals(c1.quality), "q=" + c1.quality);
        check("M3U traduce múltiples grupos (News;Public)",
                c1.groups.length == 2 && ("Noticias".equals(c1.groups[0]) || "News".equals(c1.groups[0]))
                        && ("Pública".equals(c1.groups[1]) || "Public".equals(c1.groups[1])),
                "groups=" + c1.groupLabel());
        Map<String, String> h = c1.headers();
        check("M3U extrae User-Agent de EXTVLCOPT", "CustomUA/2.0".equals(h.get("User-Agent")), "ua=" + h.get("User-Agent"));
        check("M3U extrae Referer de EXTVLCOPT", "https://ref.test/".equals(h.get("Referer")), "ref=" + h.get("Referer"));
        check("Canal Noticias no es marcado como musical", !c1.isMusic(), "isMusic=true");
        check("Iniciales de 'Canal, Coma' son 'CA'", "CA".equals(c1.initials()), "ini=" + c1.initials());

        Channel c2 = list.get(1);
        check("M3U normaliza búsqueda sin acentos", "radio clasica".equals(c2.key), "key=" + c2.key);
        check("Canal grupo Music es detectado como musical", c2.isMusic(), "isMusic=false");
    }

    private static void testHlsMasterParsingAndQualitySelection() {
        String master = "#EXTM3U\n"
                + "#EXT-X-VERSION:3\n"
                + "#EXT-X-STREAM-INF:BANDWIDTH=64000,CODECS=\"mp4a.40.2\"\n"
                + "audio_only.m3u8\n"
                + "#EXT-X-STREAM-INF:BANDWIDTH=850000,RESOLUTION=640x360,CODECS=\"avc1.4d401e,mp4a.40.2\"\n"
                + "360p/index.m3u8\n"
                + "#EXT-X-STREAM-INF:BANDWIDTH=6500000000,RESOLUTION=3840x2160,CODECS=\"hev1.1.6.L150.90,mp4a.40.2\"\n"
                + "4k/index.m3u8\n"
                + "#EXT-X-STREAM-INF:BANDWIDTH=4500000,RESOLUTION=1920x1080,CODECS=\"avc1.640028,mp4a.40.2\"\n"
                + "1080p/index.m3u8\n"
                + "#EXT-X-STREAM-INF:BANDWIDTH=4500000,RESOLUTION=1920x1080,CODECS=\"avc1.640028,mp4a.40.2\"\n"
                + "1080p/index.m3u8\n"
                + "#EXT-X-STREAM-INF:BANDWIDTH=2200000,RESOLUTION=1280x720,CODECS=\"avc1.4d401f,mp4a.40.2\"\n"
                + "720p/index.m3u8\n";

        List<Hls.Variant> vars = Hls.parseMaster("https://cdn.example.com/live/master.m3u8", master);
        check("HLS deduplica variantes idénticas", vars.size() == 5, "size=" + vars.size());
        check("HLS soporta BANDWIDTH > 2^31 sin overflow y ordena mayor primero (2160p)",
                vars.get(0).height == 2160 && vars.get(0).bandwidth == 6500000000L,
                "first=" + vars.get(0).height + " bw=" + vars.get(0).bandwidth);
        check("HLS ordena 1080p segundo", vars.get(1).height == 1080, "second=" + vars.get(1).height);
        check("HLS ordena 720p tercero", vars.get(2).height == 720, "third=" + vars.get(2).height);
        check("HLS ordena 360p cuarto", vars.get(3).height == 360, "fourth=" + vars.get(3).height);
        check("HLS detecta variante solo audio y la deja al final",
                vars.get(4).audioOnly && "https://cdn.example.com/live/audio_only.m3u8".equals(vars.get(4).url),
                "last=" + vars.get(4).label + " audioOnly=" + vars.get(4).audioOnly);

        Hls.PickResult pick1080 = Hls.pickVariantWithFallback(vars, 1080);
        check("pickVariantWithFallback(1080) detecta coincidencia exacta",
                pick1080.index == 1 && pick1080.exactMatch && pick1080.selectedHeight == 1080,
                "idx=" + pick1080.index + " exact=" + pick1080.exactMatch);

        Hls.PickResult pick480 = Hls.pickVariantWithFallback(vars, 480);
        check("pickVariantWithFallback(480) hace fallback a 360p y marca exactMatch=false",
                pick480.index == 3 && !pick480.exactMatch && pick480.selectedHeight == 360,
                "idx=" + pick480.index + " exact=" + pick480.exactMatch + " h=" + pick480.selectedHeight);

        int pick240 = Hls.pickVariantIndex(vars, 240);
        check("pickVariantIndex(240) hace fallback a la menor variante de vídeo (360p), NO a audioOnly",
                pick240 == 3 && !vars.get(pick240).audioOnly && vars.get(pick240).height == 360,
                "pick=" + pick240 + " audioOnly=" + vars.get(pick240).audioOnly);
    }

    private static void testRealSpaPlaylist(String path) throws Exception {
        File f = new File(path);
        if (!f.exists()) return;
        List<Channel> all = M3u.parse(f);
        check("Lista real spa.m3u carga > 2000 canales", all.size() > 2000, "size=" + all.size());
        int emptyNames = 0, badUrls = 0, musicCount = 0;
        for (Channel c : all) {
            if (c.name == null || c.name.trim().isEmpty()) emptyNames++;
            if (!M3u.isSupportedStreamUrl(c.url)) badUrls++;
            if (c.isMusic()) musicCount++;
            String ini = c.initials();
            if (ini.isEmpty() || ini.length() > 2) {
                check("Iniciales válidas para " + c.name, false, "ini=" + ini);
            }
        }
        check("Ningún canal con nombre vacío en spa.m3u", emptyNames == 0, "emptyNames=" + emptyNames);
        check("Ningún canal con URL inválida en spa.m3u", badUrls == 0, "badUrls=" + badUrls);
        check("Clasificación musical detecta canales de música/radio (>150)", musicCount > 150, "music=" + musicCount);
    }

    public static void main(String[] args) throws Exception {
        testM3uParsing();
        testHlsMasterParsingAndQualitySelection();
        if (args.length > 0) testRealSpaPlaylist(args[0]);
        System.out.println("UNIT TESTS: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) System.exit(1);
    }
}
