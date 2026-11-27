package com.juan.iptvtv;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Un canal de la lista M3U. */
final class Channel {
    String name = "";
    String url = "";
    String logo = "";
    String quality = "";
    String userAgent;
    String referrer;
    String[] groups = new String[0];
    /** Claves crudas de grupo en minúsculas (para persistir secciones favoritas con independencia del idioma). */
    String[] groupKeys = new String[0];
    /** Nombre normalizado (minúsculas, sin acentos) para la búsqueda. */
    String key = "";

    Map<String, String> headers() {
        Map<String, String> h = new HashMap<>();
        if (userAgent != null && !userAgent.isEmpty()) h.put("User-Agent", userAgent);
        if (referrer != null && !referrer.isEmpty()) h.put("Referer", referrer);
        return h;
    }

    String groupLabel() {
        StringBuilder sb = new StringBuilder();
        for (String g : groups) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(g);
        }
        return sb.toString();
    }

    /** Indica si el canal pertenece a la categoría Música / Radio. */
    boolean isMusic() {
        for (String g : groups) {
            String low = M3u.normalize(g);
            if (low.contains("musica") || low.contains("music") || low.contains("radio")) {
                return true;
            }
        }
        String n = M3u.normalize(name);
        return n.contains("radio") || n.contains("fm ") || n.endsWith(" fm");
    }

    /** Iniciales limpias de 1 a 2 caracteres para el mosaico Metro. */
    String initials() {
        String clean = name != null ? name.replaceAll("[^\\p{L}\\p{N}]", "") : "";
        if (clean.isEmpty()) return "TV";
        return clean.length() > 2
                ? clean.substring(0, 2).toUpperCase(Locale.ROOT)
                : clean.toUpperCase(Locale.ROOT);
    }

    /** Lista de reproducción compartida entre la pantalla principal y el reproductor. */
    static List<Channel> playing;

    /** Canal actualmente en ventana PiP (Picture-in-Picture). */
    static Channel pipChannel;
}
