package com.juan.iptvtv;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.TextureView;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Reproductor Picture-in-Picture (PiP) compartido basado en TextureView + MediaPlayer persistente.
 * A diferencia de un segundo VideoView (SurfaceView), TextureView se integra en la jerarquía
 * acelerada por hardware sin provocar colisión de Surface ("punch-hole") con el VideoView
 * principal, y mantiene el MediaPlayer vivo al pasar entre MainActivity y PlayerActivity
 * sin desconexiones ni reconexiones.
 */
final class PipController {
    private static MediaPlayer player;
    private static SurfaceTexture savedSurfaceTexture;
    private static Surface activeSurface;
    private static TextureView currentView;
    private static String loadedUrl;
    private static boolean prepared;
    private static boolean desiredMuted;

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
            currentView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
                    synchronized (PipController.class) {
                        if (savedSurfaceTexture != null && savedSurfaceTexture != st) {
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
                    // Retornamos false si el reproductor sigue vivo para conservar el SurfaceTexture sin parpadeos
                    synchronized (PipController.class) {
                        return player == null;
                    }
                }

                @Override
                public void onSurfaceTextureUpdated(SurfaceTexture st) { }
            });
        }

        if (currentView.getParent() != container) {
            if (currentView.getParent() instanceof ViewGroup) {
                ((ViewGroup) currentView.getParent()).removeView(currentView);
            }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            container.addView(currentView, 0, lp);
        }

        if (sameChannel) {
            applyVolume();
            if (prepared && !player.isPlaying()) {
                try { player.start(); } catch (Throwable ignored) { }
            }
            if (currentView.isAvailable()) {
                SurfaceTexture st = currentView.getSurfaceTexture();
                if (st != null) bindSurface(st);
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
