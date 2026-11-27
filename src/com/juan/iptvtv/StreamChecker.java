package com.juan.iptvtv;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Comprueba en segundo plano qué canales responden desde la conexión de la TV
 * (detecta caídos, 403/404 y bloqueos por región). Resultados válidos 24 h.
 */
final class StreamChecker {
    interface Listener {
        void onProgress(int done, int total, int dead);
        void onFinished(int checked, int dead);
    }

    private static final long VALID_MS = 24L * 60 * 60 * 1000;
    private static final int THREADS = 10;
    private static StreamChecker instance;

    /** url -> resultado (true = funciona) y hora de la comprobación. */
    private final Map<String, Boolean> ok = new ConcurrentHashMap<>();
    private final Map<String, Long> time = new ConcurrentHashMap<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final File file;
    private volatile boolean running, cancelled;
    static volatile boolean paused;
    private Listener listener;
    private volatile List<Channel> pending;

    static synchronized StreamChecker get(Context c) {
        if (instance == null) instance = new StreamChecker(c.getApplicationContext());
        return instance;
    }

    private StreamChecker(Context c) {
        file = new File(c.getFilesDir(), "status.tsv");
        load();
    }

    boolean isDead(String url) { return Boolean.FALSE.equals(ok.get(url)); }

    boolean isRunning() { return running; }

    void setListener(Listener l) { listener = l; }

    void mark(String url, boolean works) {
        ok.put(url, works);
        time.put(url, System.currentTimeMillis());
        saveAsync();
    }

    /** Olvida todos los resultados (para forzar una nueva comprobación completa). */
    void clear() {
        cancelled = true;
        ok.clear();
        time.clear();
        file.delete();
    }

    void start(List<Channel> channels) {
        if (running) { pending = channels; return; }
        pending = null;
        final long now = System.currentTimeMillis();
        final List<Channel> todo = new ArrayList<>();
        for (Channel c : channels) {
            Long t = time.get(c.url);
            if (t == null || now - t > VALID_MS) todo.add(c);
        }
        if (todo.isEmpty()) return;
        running = true;
        cancelled = false;
        final int total = todo.size();
        final AtomicInteger done = new AtomicInteger(), dead = new AtomicInteger();
        new Thread(() -> {
            ExecutorService pool = Executors.newFixedThreadPool(THREADS, r -> {
                Thread t = new Thread(() -> {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
                    r.run();
                });
                t.setDaemon(true);
                return t;
            });
            for (final Channel c : todo) {
                pool.execute(() -> {
                    while (paused && !cancelled) sleep(500);
                    if (cancelled) return;
                    boolean works = probe(c);
                    ok.put(c.url, works);
                    time.put(c.url, System.currentTimeMillis());
                    if (!works) dead.incrementAndGet();
                    int d = done.incrementAndGet();
                    if (d % 200 == 0) save();
                    if (d % 10 == 0 || d == total) {
                        final int dd = d, de = dead.get();
                        main.post(() -> { if (listener != null) listener.onProgress(dd, total, de); });
                    }
                });
            }
            pool.shutdown();
            try { pool.awaitTermination(2, TimeUnit.HOURS); } catch (InterruptedException ignored) { }
            save();
            running = false;
            final int de = dead.get(), dd = done.get();
            main.post(() -> {
                if (pending != null) { start(pending); return; }
                if (listener != null) listener.onFinished(dd, de);
            });
        }).start();
    }

    /**
     * Funciona si la playlist responde 200 y, siguiendo variantes, el primer segmento
     * también responde (los bloqueos por región suelen devolver 403 en este paso).
     * Si el stream es solo de audio y el canal no es musical, se descarta.
     */
    static boolean probe(Channel c) {
        String url = c.url;
        Map<String, String> h = c.headers();
        try {
            for (int depth = 0; depth < 3; depth++) {
                if (depth > 0) h.put("Range", "bytes=0-2047");
                HttpURLConnection con = Net.open(url, h, 7000, 8000);
                try {
                    String finalUrl = con.getURL().toString();
                    String ct = con.getContentType();
                    byte[] body = Net.readBytes(con.getInputStream(), 65536);
                    if (body.length == 0) return false;
                    String txt = new String(body, 0, Math.min(body.length, 65536), "UTF-8");
                    if (!txt.trim().startsWith("#EXTM3U")) return true; // datos de vídeo/audio
                    List<Hls.Variant> vars = Hls.parseMaster(finalUrl, txt);
                    if (!vars.isEmpty()) {
                        url = vars.get(0).url;
                        continue;
                    }
                    String next = firstUri(txt);
                    if (next == null) return false;
                    url = new URL(new URL(finalUrl), next).toString();
                } finally {
                    con.disconnect();
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String firstUri(String playlist) {
        for (String l : playlist.split("\n")) {
            l = l.trim();
            if (!l.isEmpty() && l.charAt(0) != '#') return l;
        }
        return null;
    }

    static byte[] readBytes(InputStream in, int max) throws java.io.IOException {
        byte[] b = new byte[max];
        int off = 0, n;
        while (off < max && (n = in.read(b, off, max - off)) > 0) off += n;
        in.close();
        byte[] r = new byte[off];
        System.arraycopy(b, 0, r, 0, off);
        return r;
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { }
    }

    private void load() {
        File seed = new File("/data/local/tmp/status.tsv");
        if (!file.exists() && seed.exists() && seed.canRead()) {
            try (InputStream in = new FileInputStream(seed);
                 FileOutputStream out = new FileOutputStream(file)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            } catch (Exception ignored) { }
        }
        if (!file.exists()) return;
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t", 3);
                if (p.length != 3) continue;
                try {
                    long ts = Long.parseLong(p[1]);
                    ok.put(p[2], "1".equals(p[0]));
                    time.put(p[2], ts);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception ignored) { }
    }

    private void saveAsync() { new Thread(this::save).start(); }

    private synchronized void save() {
        File tmp = new File(file.getPath() + ".tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8")) {
            for (Map.Entry<String, Boolean> e : ok.entrySet()) {
                Long t = time.get(e.getKey());
                if (t == null) continue;
                w.write(e.getValue() ? "1" : "0");
                w.write('\t');
                w.write(Long.toString(t));
                w.write('\t');
                w.write(e.getKey());
                w.write('\n');
            }
        } catch (Exception ignored) {
            return;
        }
        tmp.renameTo(file);
    }
}
