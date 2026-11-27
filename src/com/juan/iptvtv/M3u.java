package com.juan.iptvtv;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parser M3U/M3U8 ligero (formato #EXTINF de iptv-org y similares). */
final class M3u {
    private static final Pattern ATTR = Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
    private static final Pattern QUALITY = Pattern.compile("\\s*\\((\\d{3,4}[pi]|4K|2K|UHD|FHD|HD|SD)\\)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAGS = Pattern.compile("\\s*\\[[^\\]]*\\]");
    private static final Map<String, String> ES = new HashMap<>();

    static {
        String[] t = {
            "animation", "Animación", "auto", "Motor", "business", "Negocios",
            "classic", "Clásicos", "comedy", "Comedia", "cooking", "Cocina",
            "culture", "Cultura", "documentary", "Documentales", "education", "Educación",
            "entertainment", "Entretenimiento", "family", "Familia", "general", "General",
            "interactive", "Interactivo", "kids", "Infantil", "legislative", "Institucional",
            "lifestyle", "Estilo de vida", "movies", "Películas", "music", "Música",
            "news", "Noticias", "outdoor", "Aire libre", "public", "Pública", "relax", "Relax",
            "religious", "Religión", "science", "Ciencia", "series", "Series",
            "shop", "Compras", "sports", "Deportes", "travel", "Viajes",
            "weather", "El tiempo", "undefined", "Otros", "xxx", "Adultos"
        };
        for (int i = 0; i < t.length; i += 2) ES.put(t[i], t[i + 1]);
    }

    static String normalize(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    static String[] parseGroupKeys(String raw) {
        if (raw == null || raw.trim().isEmpty()) return new String[] { "undefined" };
        String[] parts = raw.split(";");
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            p = p.trim().toLowerCase(Locale.ROOT);
            if (p.isEmpty()) continue;
            if (!out.contains(p)) out.add(p);
        }
        if (out.isEmpty()) out.add("undefined");
        return out.toArray(new String[0]);
    }

    static String[] translateGroupKeys(String[] keys) {
        if (keys == null || keys.length == 0) {
            return new String[] { I18n.category("undefined") };
        }
        List<String> out = new ArrayList<>(keys.length);
        for (String k : keys) {
            String g = I18n.category(k);
            if (!out.contains(g)) out.add(g);
        }
        if (out.isEmpty()) out.add(I18n.category("undefined"));
        return out.toArray(new String[0]);
    }

    static String[] parseGroups(String raw) {
        return translateGroupKeys(parseGroupKeys(raw));
    }

    /** Devuelve el texto tras la primera coma que no esté entre comillas. */
    static String titleOf(String extinf) {
        boolean q = false;
        for (int i = 0; i < extinf.length(); i++) {
            char c = extinf.charAt(i);
            if (c == '"') q = !q;
            else if (c == ',' && !q) return extinf.substring(i + 1).trim();
        }
        return "";
    }

    static boolean isSupportedStreamUrl(String url) {
        if (url == null) return false;
        String low = url.trim().toLowerCase(Locale.ROOT);
        return low.startsWith("http://") || low.startsWith("https://")
                || low.startsWith("rtsp://") || low.startsWith("mms://");
    }

    static List<Channel> parse(File f) throws IOException {
        try (Reader r = new InputStreamReader(new FileInputStream(f), "UTF-8")) {
            return parse(r);
        }
    }

    static List<Channel> parseString(String content) throws IOException {
        return parse(new StringReader(content != null ? content : ""));
    }

    static List<Channel> parse(Reader reader) throws IOException {
        List<Channel> list = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(reader, 32 * 1024)) {
            Channel cur = null;
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && line.charAt(0) == '\uFEFF') line = line.substring(1).trim();
                if (line.isEmpty()) continue;

                if (line.startsWith("#EXTINF")) {
                    cur = new Channel();
                    String groupRaw = null;
                    Matcher m = ATTR.matcher(line);
                    while (m.find()) {
                        String k = m.group(1).toLowerCase(Locale.ROOT);
                        if (k.equals("tvg-logo")) cur.logo = m.group(2).trim();
                        else if (k.equals("group-title")) groupRaw = m.group(2);
                        else if (k.equals("http-user-agent")) cur.userAgent = m.group(2);
                        else if (k.equals("http-referrer") || k.equals("http-referer")) cur.referrer = m.group(2);
                    }
                    cur.groupKeys = parseGroupKeys(groupRaw);
                    cur.groups = translateGroupKeys(cur.groupKeys);
                    String title = titleOf(line);
                    Matcher qm = QUALITY.matcher(title);
                    if (qm.find()) cur.quality = qm.group(1);
                    title = TAGS.matcher(QUALITY.matcher(title).replaceAll("")).replaceAll("").trim();
                    cur.name = title.isEmpty() ? "Canal" : title;
                } else if (line.startsWith("#EXTVLCOPT:")) {
                    if (cur == null) continue;
                    String opt = line.substring(11);
                    int eq = opt.indexOf('=');
                    if (eq < 0) continue;
                    String k = opt.substring(0, eq).trim().toLowerCase(Locale.ROOT);
                    String v = opt.substring(eq + 1).trim();
                    if (k.equals("http-user-agent")) cur.userAgent = v;
                    else if (k.equals("http-referrer") || k.equals("http-referer")) cur.referrer = v;
                } else if (line.startsWith("#EXTGRP:")) {
                    if (cur != null) {
                        cur.groupKeys = parseGroupKeys(line.substring(8));
                        cur.groups = translateGroupKeys(cur.groupKeys);
                    }
                } else if (line.charAt(0) != '#') {
                    if (!isSupportedStreamUrl(line)) {
                        cur = null;
                        continue;
                    }
                    if (cur == null) {
                        cur = new Channel();
                        cur.name = line;
                        cur.groupKeys = parseGroupKeys(null);
                        cur.groups = translateGroupKeys(cur.groupKeys);
                    }
                    cur.url = line;
                    cur.key = normalize(cur.name);
                    list.add(cur);
                    cur = null;
                }
            }
        }
        return list;
    }
}
