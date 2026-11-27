package com.juan.iptvtv;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

final class Net {
    static final String UA = "Mozilla/5.0 (Linux; Android TV) IPTV-TV/1.0";

    /** Abre una conexión siguiendo redirecciones (incluido http <-> https). */
    static HttpURLConnection open(String url) throws IOException {
        return open(url, null, 10000, 20000);
    }

    static HttpURLConnection open(String url, java.util.Map<String, String> headers,
                                  int connectMs, int readMs) throws IOException {
        for (int i = 0; i < 6; i++) {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(connectMs);
            c.setReadTimeout(readMs);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", UA);
            if (headers != null) {
                for (java.util.Map.Entry<String, String> e : headers.entrySet()) {
                    c.setRequestProperty(e.getKey(), e.getValue());
                }
            }
            int code = c.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = c.getHeaderField("Location");
                c.disconnect();
                if (loc == null) throw new IOException("Redirección sin destino");
                url = new URL(new URL(url), loc).toString();
                continue;
            }
            if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                c.disconnect();
                throw new IOException("Error HTTP " + code);
            }
            return c;
        }
        throw new IOException("Demasiadas redirecciones");
    }

    static void download(String url, File out) throws IOException {
        HttpURLConnection c = open(url);
        try (InputStream in = new BufferedInputStream(c.getInputStream());
             OutputStream os = new FileOutputStream(out)) {
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) os.write(b, 0, n);
        } finally {
            c.disconnect();
        }
    }

    static byte[] readBytes(InputStream in, int max) throws IOException {
        byte[] b = new byte[max];
        int off = 0, n;
        try {
            while (off < max && (n = in.read(b, off, max - off)) > 0) off += n;
        } finally {
            try { in.close(); } catch (IOException ignored) { }
        }
        byte[] r = new byte[off];
        System.arraycopy(b, 0, r, 0, off);
        return r;
    }

    static byte[] bytes(String url, int max) throws IOException {
        HttpURLConnection c = open(url);
        try (InputStream in = new BufferedInputStream(c.getInputStream())) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
                if (bo.size() > max) throw new IOException("Imagen demasiado grande");
            }
            return bo.toByteArray();
        } finally {
            c.disconnect();
        }
    }
}
