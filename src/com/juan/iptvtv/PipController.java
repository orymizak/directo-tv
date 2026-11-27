package com.juan.iptvtv;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Reproductor Picture-in-Picture (PiP) compartido basado en TextureView + MediaPlayer persistente.
 * Soporta transferencia sin corte (handoff/adopt/swap) entre PlayerActivity y MainActivity:
 * el mismo MediaPlayer + SurfaceTexture sigue decodificando sin reconexión ni pausa al entrar o salir de PiP.
 */
final class PipController {
    static final class Session {
        final MediaPlayer player;
        final SurfaceTexture surfaceTexture;
        final Surface surface;
        final TextureView view;
        final String url;
        final boolean prepared;

        Session(MediaPlayer player, SurfaceTexture surfaceTexture, Surface surface,
                TextureView view, String url, boolean prepared) {
            this.player = player;
            this.surfaceTexture = surfaceTexture;
            this.surface = surface;
            this.view = view;
            this.url = url;
            this.prepared = prepared;
        }
    }

    private static MediaPlayer player;
    private static SurfaceTexture savedSurfaceTexture;
    private static Surface activeSurface;
    private static TextureView currentView;
    private static String loadedUrl;
    private static boolean prepared;
    private static boolean desiredMuted;

    private static TextureView.SurfaceTextureListener createListener() {
        return new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
                synchronized (PipController.class) {
                    if (savedSurfaceTexture != null && savedSurfaceTexture != st && currentView != null) {
                        try {
                            currentView.setSurfaceTexture(savedSurfaceTexture);
                            return;
                        } catch (Throwable ignored) {
                            savedSurfaceTexture = st;
                        }
                    } else {
                        savedSurfaceTexture = st;
                    }
                    bindSurface(savedSurfaceTexture);
                }
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) { }

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
                // Retornamos false si el reproductor sigue vivo para conservar el SurfaceTexture sin cortes
                synchronized (PipController.class) {
                    return player == null;
                }
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture st) { }
        };
    }

    static synchronized boolean canAdopt(String url) {
        return url != null && url.equals(loadedUrl) && player != null && currentView != null;
    }

    /** Transfiere el MediaPlayer + SurfaceTexture del PiP al reproductor a pantalla completa sin reconectar. */
    static synchronized Session adoptIntoPlayer(String url) {
        if (!canAdopt(url)) return null;
        return takeSessionLocked();
    }

    /** Recibe el MediaPlayer + SurfaceTexture activo de pantalla completa para continuar en PiP sin cortes. */
    static synchronized void handoffFromPlayer(String url, MediaPlayer mp, SurfaceTexture st,
                                               Surface surf, TextureView view, boolean isPrepared, boolean muted) {
        if (url == null || mp == null || view == null) return;
        stopAndRelease();
        installSessionLocked(url, mp, st, surf, view, isPrepared, muted);
    }

    /** Intercambia atómicamente el stream de pantalla completa con el stream activo en PiP sin reconectar ninguno. */
    static synchronized Session swapWithPlayer(String url, MediaPlayer mp, SurfaceTexture st,
                                               Surface surf, TextureView view, boolean isPrepared, boolean newPipMuted) {
        if (url == null || mp == null || view == null) return null;
        Session oldPip = player != null && currentView != null ? takeSessionLocked() : null;
        installSessionLocked(url, mp, st, surf, view, isPrepared, newPipMuted);
        return oldPip;
    }

    private static Session takeSessionLocked() {
        TextureView v = currentView;
        if (v != null && v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
        if (v != null) v.setSurfaceTextureListener(null);
        MediaPlayer mp = player;
        if (mp != null) {
            try {
                mp.setOnPreparedListener(null);
                mp.setOnErrorListener(null);
            } catch (Throwable ignored) { }
        }
        Session s = new Session(mp, savedSurfaceTexture, activeSurface, v, loadedUrl, prepared);
        player = null;
        savedSurfaceTexture = null;
        activeSurface = null;
        currentView = null;
        loadedUrl = null;
        prepared = false;
        return s;
    }

    private static void installSessionLocked(String url, final MediaPlayer mp, SurfaceTexture st,
                                             Surface surf, TextureView view, boolean isPrepared, boolean muted) {
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        player = mp;
        savedSurfaceTexture = st;
        activeSurface = surf;
        currentView = view;
        loadedUrl = url;
        prepared = isPrepared;
        desiredMuted = muted;

        view.setFocusable(false);
        view.setClickable(false);
        view.setOpaque(false);
        view.setSurfaceTextureListener(createListener());

        try {
            mp.setOnInfoListener(null);
            mp.setOnCompletionListener(null);
            mp.setOnVideoSizeChangedListener(null);
            mp.setOnTimedTextListener(null);
            mp.setOnErrorListener((m, what, extra) -> true);
            if (!isPrepared) {
                mp.setOnPreparedListener(m -> {
                    synchronized (PipController.class) {
                        if (m != player) return;
                        prepared = true;
                        applyVolume();
                        if (currentView != null && currentView.isAvailable()) {
                            SurfaceTexture curSt = currentView.getSurfaceTexture();
                            if (curSt != null) bindSurface(curSt);
                        }
                        try { m.start(); } catch (Throwable ignored) { }
                    }
                });
            } else {
                mp.setOnPreparedListener(null);
                applyVolume();
                if (!mp.isPlaying()) {
                    try { mp.start(); } catch (Throwable ignored) { }
                }
            }
        } catch (Throwable ignored) { }
    }

    static synchronized void attach(Context ctx, FrameLayout container, Channel ch, boolean muted) {
        if (container == null || ch == null) return;
        desiredMuted = muted;
        Context appCtx = ctx.getApplicationContext();

        boolean sameChannel = ch.url != null && ch.url.equals(loadedUrl) && player != null;

        if (currentView == null) {
            currentView = new TextureView(appCtx);
            currentView.setFocusable(false);
            currentView.setClickable(false);
            currentView.setOpaque(false);
            currentView.setSurfaceTextureListener(createListener());
        }

        if (currentView.getParent() != container) {
            if (currentView.getParent() instanceof ViewGroup) {
                ((ViewGroup) currentView.getParent()).removeView(currentView);
            }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER);
            container.addView(currentView, 0, lp);
        }

        if (sameChannel) {
            applyVolume();
            if (prepared && !player.isPlaying()) {
                try { player.start(); } catch (Throwable ignored) { }
            }
            if (currentView.isAvailable()) {
                SurfaceTexture st = currentView.getSurfaceTexture();
                if (st != null && st != savedSurfaceTexture) {
                    if (savedSurfaceTexture != null) {
                        try {
                            currentView.setSurfaceTexture(savedSurfaceTexture);
                        } catch (Throwable ignored) {
                            savedSurfaceTexture = st;
                            bindSurface(st);
                        }
                    } else {
                        savedSurfaceTexture = st;
                        bindSurface(st);
                    }
                } else if (st != null && activeSurface == null) {
                    bindSurface(st);
                }
            }
            return;
        }

        startChannel(appCtx, ch);
    }

    private static synchronized void bindSurface(SurfaceTexture st) {
        if (st == null || player == null) return;
        try {
            if (activeSurface != null) {
                try { activeSurface.release(); } catch (Throwable ignored) { }
            }
            activeSurface = new Surface(st);
            player.setSurface(activeSurface);
        } catch (Throwable ignored) { }
    }

    private static synchronized void startChannel(Context appCtx, Channel ch) {
        releasePlayerOnly();
        loadedUrl = ch.url;
        prepared = false;
        try {
            player = new MediaPlayer();
            player.setAudioStreamType(AudioManager.STREAM_MUSIC);
            player.setOnPreparedListener(mp -> {
                synchronized (PipController.class) {
                    if (mp != player) return;
                    prepared = true;
                    applyVolume();
                    if (currentView != null && currentView.isAvailable()) {
                        SurfaceTexture st = currentView.getSurfaceTexture();
                        if (st != null) bindSurface(st);
                    }
                    try { mp.start(); } catch (Throwable ignored) { }
                }
            });
            player.setOnErrorListener((mp, what, extra) -> true);
            if (currentView != null && currentView.isAvailable()) {
                SurfaceTexture st = currentView.getSurfaceTexture();
                if (st != null) bindSurface(st);
            }
            player.setDataSource(appCtx, Uri.parse(ch.url), ch.headers());
            player.prepareAsync();
        } catch (Throwable ignored) { }
    }

    static synchronized void setMuted(boolean muted) {
        desiredMuted = muted;
        applyVolume();
    }

    private static synchronized void applyVolume() {
        if (player != null && prepared) {
            try {
                float v = desiredMuted ? 0.0f : 1.0f;
                player.setVolume(v, v);
            } catch (Throwable ignored) { }
        }
    }

    static synchronized void detachFromContainer(FrameLayout container) {
        if (currentView != null && container != null && currentView.getParent() == container) {
            container.removeView(currentView);
        }
    }

    private static synchronized void releasePlayerOnly() {
        prepared = false;
        loadedUrl = null;
        if (player != null) {
            try { player.setSurface(null); } catch (Throwable ignored) { }
            try { player.stop(); } catch (Throwable ignored) { }
            try { player.release(); } catch (Throwable ignored) { }
            player = null;
        }
        if (activeSurface != null) {
            try { activeSurface.release(); } catch (Throwable ignored) { }
            activeSurface = null;
        }
    }

    static synchronized void stopAndRelease() {
        releasePlayerOnly();
        if (currentView != null && currentView.getParent() instanceof ViewGroup) {
            ((ViewGroup) currentView.getParent()).removeView(currentView);
        }
        currentView = null;
        if (savedSurfaceTexture != null) {
            try { savedSurfaceTexture.release(); } catch (Throwable ignored) { }
            savedSurfaceTexture = null;
        }
    }
}
