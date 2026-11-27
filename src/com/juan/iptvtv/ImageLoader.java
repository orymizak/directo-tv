package com.juan.iptvtv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Cargador de logos mínimo: caché en memoria (LRU) + caché en disco, reducido a tamaño miniatura. */
final class ImageLoader {
    private static ImageLoader instance;

    private final LruCache<String, Bitmap> mem;
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> failed = Collections.synchronizedSet(new HashSet<String>());
    private final File dir;
    private final int target;

    static synchronized ImageLoader get(Context c) {
        if (instance == null) instance = new ImageLoader(c.getApplicationContext());
        return instance;
    }

    private ImageLoader(Context c) {
        int max = (int) Math.min(Runtime.getRuntime().maxMemory() / 8, 24L * 1024 * 1024);
        mem = new LruCache<String, Bitmap>(max) {
            @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
        };
        dir = new File(c.getCacheDir(), "logos");
        dir.mkdirs();
        target = (int) (150 * c.getResources().getDisplayMetrics().density);
    }

    void load(final String url, final ImageView iv, final View placeholder) {
        iv.setTag(url);
        iv.setImageDrawable(null);
        if (placeholder != null) placeholder.setVisibility(View.VISIBLE);
        if (url == null || url.isEmpty() || failed.contains(url)) return;
        Bitmap cached = mem.get(url);
        if (cached != null) {
            show(iv, placeholder, cached);
            return;
        }
        pool.execute(() -> {
            if (!url.equals(iv.getTag())) return; // la celda ya se recicló
            final Bitmap bm = fetch(url);
            main.post(() -> {
                if (bm == null) { failed.add(url); return; }
                mem.put(url, bm);
                if (url.equals(iv.getTag())) show(iv, placeholder, bm);
            });
        });
    }

    private static void show(ImageView iv, View placeholder, Bitmap b) {
        iv.setImageBitmap(b);
        if (placeholder != null) placeholder.setVisibility(View.INVISIBLE);
    }

    private Bitmap fetch(String url) {
        try {
            File f = new File(dir, md5(url));
            byte[] data;
            if (f.exists()) {
                data = readFile(f);
            } else {
                data = Net.bytes(url, 3 * 1024 * 1024);
                try (FileOutputStream os = new FileOutputStream(f)) { os.write(data); }
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            if (o.outWidth <= 0) return null;
            int s = 1;
            while (o.outWidth / (s * 2) >= target && o.outHeight / (s * 2) >= target / 2) s *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = s;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o);
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] readFile(File f) throws java.io.IOException {
        byte[] b = new byte[(int) f.length()];
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
            int off = 0, n;
            while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
        }
        return b;
    }

    private static String md5(String s) throws Exception {
        byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder();
        for (byte x : d) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
