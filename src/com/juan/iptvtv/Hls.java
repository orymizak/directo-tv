package com.juan.iptvtv;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inspector de manifiestos HLS (#EXT-X-STREAM-INF).
 * Permite descubrir todas las calidades disponibles de un canal (2160p, 1080p, 720p, 480p…),
 * seleccionar una variante con fallback cuando la calidad preferida no está disponible,
 * y detectar emisiones de solo audio.
 */
final class Hls {
    private static final Pattern RES = Pattern.compile("RESOLUTION=(\\d+)x(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BW = Pattern.compile("(?:AVERAGE-)?BANDWIDTH=(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CODECS = Pattern.compile("CODECS=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    static final class Variant implements Comparable<Variant> {
        final String label;
        final String url;
        final int width;
        final int height;
        final long bandwidth;
        final boolean audioOnly;

        Variant(String label, String url, int width, int height, long bandwidth, boolean audioOnly) {
            this.label = label;
            this.url = url;
            this.width = width;
            this.height = height;
            this.bandwidth = bandwidth;
            this.audioOnly = audioOnly;
        }

        @Override
        public int compareTo(Variant o) {
            if (this.audioOnly != o.audioOnly) return this.audioOnly ? 1 : -1;
            if (this.height != o.height) return Integer.compare(o.height, this.height);
            return Long.compare(o.bandwidth, this.bandwidth);
        }
    }

    static final class PickResult {
        final int index;
        final boolean exactMatch;
        final int requestedHeight;
        final int selectedHeight;

        PickResult(int index, boolean exactMatch, int requestedHeight, int selectedHeight) {
            this.index = index;
            this.exactMatch = exactMatch;
            this.requestedHeight = requestedHeight;
            this.selectedHeight = selectedHeight;
        }
    }

    /** Descarga el manifiesto maestro y devuelve las variantes ordenadas de mayor a menor calidad. */
    static List<Variant> fetchVariants(Channel c) {
        List<Variant> out = new ArrayList<>();
        try {
            HttpURLConnection con = Net.open(c.url, c.headers(), 4500, 5500);
            try {
                String base = con.getURL().toString();
                String ct = con.getContentType();
                byte[] body = Net.readBytes(con.getInputStream(), 65536);
                String txt = new String(body, "UTF-8");
                if (!txt.trim().startsWith("#EXTM3U")) {
                    boolean isAudio = ct != null && ct.toLowerCase(Locale.ROOT).startsWith("audio/");
                    out.add(new Variant(isAudio ? "Solo audio" : "Directo", base, 0, isAudio ? 0 : 720, 0L, isAudio));
                    return out;
                }
                out = parseMaster(base, txt);
                if (out.isEmpty()) {
                    out.add(new Variant(c.quality.isEmpty() ? "Directo" : c.quality, base, 0, 720, 0L, false));
                }
            } finally {
                con.disconnect();
            }
        } catch (Throwable ignored) { }
        return out;
    }

    static List<Variant> parseMaster(String baseUrl, String txt) {
        List<Variant> list = new ArrayList<>();
        if (txt == null) return list;
        Set<String> seenUrls = new LinkedHashSet<>();
        String[] lines = txt.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (!l.startsWith("#EXT-X-STREAM-INF:")) continue;
            int w = 0, h = 0;
            long bw = 0L;
            Matcher mr = RES.matcher(l);
            if (mr.find()) {
                try {
                    w = Integer.parseInt(mr.group(1));
                    h = Integer.parseInt(mr.group(2));
                } catch (NumberFormatException ignored) { }
            }
            Matcher mb = BW.matcher(l);
            if (mb.find()) {
                try { bw = Long.parseLong(mb.group(1)); } catch (NumberFormatException ignored) { }
            }
            String codecs = "";
            Matcher mc = CODECS.matcher(l);
            if (mc.find()) codecs = mc.group(1).toLowerCase(Locale.ROOT);
            boolean hasVideoCodec = codecs.contains("avc") || codecs.contains("hev")
                    || codecs.contains("hvc") || codecs.contains("vp9") || codecs.contains("av01")
                    || codecs.contains("mp4v");
            boolean hasAudioCodec = codecs.contains("mp4a") || codecs.contains("ac-3")
                    || codecs.contains("ec-3") || codecs.contains("opus") || codecs.contains("vorbis");
            boolean audioOnly = (w == 0 && h == 0) && (!codecs.isEmpty() && hasAudioCodec && !hasVideoCodec);

            String uri = null;
            for (int j = i + 1; j < lines.length; j++) {
                String u = lines[j].trim();
                if (u.isEmpty()) continue;
                if (u.charAt(0) != '#') { uri = u; i = j; break; }
            }
            if (uri == null) continue;
            String fullUrl;
            try {
                fullUrl = baseUrl != null && !baseUrl.isEmpty()
                        ? new URL(new URL(baseUrl), uri).toString()
                        : uri;
            } catch (Exception e) {
                fullUrl = uri;
            }
            if (!seenUrls.add(fullUrl)) continue;
            String label;
            if (audioOnly) {
                label = "Solo audio" + (bw > 0 ? " (" + (bw / 1000) + " kbps)" : "");
            } else if (h > 0) {
                label = h + "p" + (bw > 0 ? " (" + String.format(Locale.ROOT, "%.1f Mbps", bw / 1000000f) + ")" : "");
            } else if (bw > 0) {
                label = String.format(Locale.ROOT, "%.1f Mbps", bw / 1000000f);
            } else {
                label = "Estándar";
            }
            list.add(new Variant(label, fullUrl, w, h, bw, audioOnly));
        }
        Collections.sort(list);
        return list;
    }

    /**
     * Selecciona la variante más adecuada para la altura preferida e informa si fue
     * coincidencia exacta o fallback a otra resolución disponible.
     */
    static PickResult pickVariantWithFallback(List<Variant> variants, int prefHeight) {
        if (variants == null || variants.isEmpty() || prefHeight <= 0) {
            return new PickResult(-1, true, prefHeight, 0);
        }
        int idx = pickVariantIndex(variants, prefHeight);
        if (idx < 0) return new PickResult(-1, true, prefHeight, 0);
        Variant v = variants.get(idx);
        boolean anyWithHeight = false;
        for (Variant item : variants) {
            if (!item.audioOnly && item.height > 0) {
                anyWithHeight = true;
                break;
            }
        }
        boolean exact = !anyWithHeight || v.height == prefHeight;
        return new PickResult(idx, exact, prefHeight, v.height);
    }

    /**
     * Elige la variante que coincida con la altura máxima preferida (0 = automática,
     * 2160 = 4K, 1080 = hasta 1080p, 720 = hasta 720p, 480 = hasta 480p, 360 = hasta 360p).
     */
    static int pickVariantIndex(List<Variant> variants, int prefMaxHeight) {
        if (variants == null || variants.isEmpty()) return -1;
        int target = prefMaxHeight <= 0 ? 1080 : prefMaxHeight;
        int lastVideo = -1;
        for (int i = 0; i < variants.size(); i++) {
            Variant v = variants.get(i);
            if (!v.audioOnly) {
                lastVideo = i;
                if (v.height <= target) return i;
            }
        }
        return lastVideo >= 0 ? lastVideo : 0;
    }
}
