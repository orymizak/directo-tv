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
 * Permite descubrir todas las calidades disponibles de un canal (4K, 2K, 1080p, 720p, 480p, 360p),
 * seleccionar una variante con fallback cuando la calidad preferida no está disponible,
 * y detectar emisiones de solo audio o subtítulos/CC declarados en el manifiesto.
 */
final class Hls {
    private static final Pattern RES = Pattern.compile("RESOLUTION=(\\d+)x(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BW = Pattern.compile("(?:AVERAGE-)?BANDWIDTH=(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CODECS = Pattern.compile("CODECS=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern MEDIA_SUBS = Pattern.compile("#EXT-X-MEDIA:.*TYPE=(?:SUBTITLES|CLOSED-CAPTIONS)", Pattern.CASE_INSENSITIVE);
    private static final Pattern MEDIA_NAME = Pattern.compile("NAME=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern MEDIA_LANG = Pattern.compile("LANGUAGE=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    static final class Variant implements Comparable<Variant> {
        final String label;
        final String url;
        final int width;
        final int height;
        final long bandwidth;
        final boolean audioOnly;
        final List<String> declaredSubtitles;

        Variant(String label, String url, int width, int height, long bandwidth, boolean audioOnly) {
            this(label, url, width, height, bandwidth, audioOnly, Collections.<String>emptyList());
        }

        Variant(String label, String url, int width, int height, long bandwidth, boolean audioOnly, List<String> subs) {
            this.label = label;
            this.url = url;
            this.width = width;
            this.height = height;
            this.bandwidth = bandwidth;
            this.audioOnly = audioOnly;
            this.declaredSubtitles = subs != null ? subs : Collections.<String>emptyList();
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

    /** Estándar de etiqueta de calidad homologado con Configuración (4K, 2K, 1080p, 720p, 480p, 360p). */
    static String standardQualityLabel(int height, long bandwidth, boolean audioOnly) {
        if (audioOnly) {
            return I18n.tr("audio_only_label");
        }
        int h = height > 0 ? height : estimateHeightFromBandwidth(bandwidth);
        if (h >= 2160) return I18n.tr("opt_q_2160");
        if (h >= 1440) return I18n.tr("opt_q_1440");
        if (h >= 1080) return I18n.tr("opt_q_1080");
        if (h >= 720) return I18n.tr("opt_q_720");
        if (h >= 480) return I18n.tr("opt_q_480");
        if (h > 0) return I18n.tr("opt_q_360");
        return I18n.tr("opt_q_720");
    }

    static int estimateHeightFromBandwidth(long bw) {
        if (bw <= 0L) return 0;
        if (bw >= 12_000_000L) return 2160;
        if (bw >= 7_000_000L) return 1440;
        if (bw >= 3_500_000L) return 1080;
        if (bw >= 1_500_000L) return 720;
        if (bw >= 700_000L) return 480;
        return 360;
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
                    int h = isAudio ? 0 : 720;
                    out.add(new Variant(standardQualityLabel(h, 0L, isAudio), base, 0, h, 0L, isAudio));
                    return out;
                }
                out = parseMaster(base, txt);
                List<String> subs = parseCaptionsFromMaster(txt);
                if (out.isEmpty()) {
                    String qLabel = (c.quality != null && !c.quality.isEmpty())
                            ? normalizeChannelQualityLabel(c.quality)
                            : standardQualityLabel(720, 0L, false);
                    out.add(new Variant(qLabel, base, 0, 720, 0L, false, subs));
                } else if (!subs.isEmpty()) {
                    List<Variant> withSubs = new ArrayList<>(out.size());
                    for (Variant v : out) {
                        withSubs.add(new Variant(v.label, v.url, v.width, v.height, v.bandwidth, v.audioOnly, subs));
                    }
                    out = withSubs;
                }
            } finally {
                con.disconnect();
            }
        } catch (Throwable ignored) { }
        return out;
    }

    static String normalizeChannelQualityLabel(String rawQ) {
        if (rawQ == null || rawQ.trim().isEmpty()) return "";
        String u = rawQ.trim().toUpperCase(Locale.ROOT);
        if (u.contains("2160") || u.contains("4K") || u.contains("UHD")) return I18n.tr("opt_q_2160");
        if (u.contains("1440") || u.contains("2K") || u.contains("QHD")) return I18n.tr("opt_q_1440");
        if (u.contains("1080") || u.contains("FHD")) return I18n.tr("opt_q_1080");
        if (u.contains("720") || u.equals("HD")) return I18n.tr("opt_q_720");
        if (u.contains("480") || u.contains("576") || u.equals("SD")) return I18n.tr("opt_q_480");
        if (u.contains("360") || u.contains("240")) return I18n.tr("opt_q_360");
        return rawQ.trim();
    }

    /** Extrae etiquetas de pistas de subtítulos / Closed Captions declaradas en el manifiesto HLS (#EXT-X-MEDIA). */
    static List<String> parseCaptionsFromMaster(String txt) {
        List<String> subs = new ArrayList<>();
        if (txt == null) return subs;
        for (String line : txt.split("\n")) {
            String l = line.trim();
            if (!MEDIA_SUBS.matcher(l).find()) continue;
            String name = "";
            String lang = "";
            Matcher mn = MEDIA_NAME.matcher(l);
            if (mn.find()) name = mn.group(1).trim();
            Matcher ml = MEDIA_LANG.matcher(l);
            if (ml.find()) lang = ml.group(1).trim();
            String label = !name.isEmpty() ? name : (!lang.isEmpty() ? lang.toUpperCase(Locale.ROOT) : "CC");
            if (!lang.isEmpty() && !name.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(lang.toLowerCase(Locale.ROOT))) {
                label = name + " (" + lang.toUpperCase(Locale.ROOT) + ")";
            }
            if (!subs.contains(label)) subs.add(label);
        }
        return subs;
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

            if (!audioOnly && h <= 0 && bw > 0) {
                h = estimateHeightFromBandwidth(bw);
            }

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
            String label = standardQualityLabel(h, bw, audioOnly);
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
     * 2160 = 4K, 1440 = 2K, 1080 = 1080p, 720 = 720p, 480 = 480p, 360 = 360p).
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
