package com.juan.iptvtv;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Custom themed toast notification matching the app's dark Metro / TV design (#161B24 background,
 * uniform #00B4F5 border, OpenSans-Light typography).
 * In PlayerActivity (or when inPlayer is true), renders at the bottom-left right above the channel logo icon,
 * flush with the left edge of the icon.
 */
final class CustomToast {
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static View activeOverlay;
    private static Runnable dismissTask;

    static void show(Context ctx, String message) {
        boolean isPlayer = ctx instanceof PlayerActivity;
        show(ctx, message, isPlayer);
    }

    static void show(Context ctx, String message, boolean inPlayer) {
        if (ctx == null || message == null || message.trim().isEmpty()) return;
        if (Looper.myLooper() != Looper.getMainLooper()) {
            UI.post(() -> show(ctx, message, inPlayer));
            return;
        }
        float d = ctx.getResources().getDisplayMetrics().density;

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setColor(0xF2161B24);
        bg.setStroke(Math.max(1, (int) (1.5f * d)), 0xFF00B4F5);
        card.setBackground(bg);

        TextView tv = new TextView(ctx);
        tv.setText(message);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(14);
        int padH = (int) (14 * d);
        int padV = (int) (10 * d);
        tv.setPadding(padH, padV, padH, padV);
        card.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Fonts.apply(ctx, card);

        int padHRes = ctx.getResources().getDimensionPixelSize(R.dimen.osd_pad_h);
        int padVRes = ctx.getResources().getDimensionPixelSize(R.dimen.osd_pad_v);
        int logoHRes = ctx.getResources().getDimensionPixelSize(R.dimen.osd_logo_h);
        int playerBottomOffset = padVRes + logoHRes + (int) (8 * d);

        if (ctx instanceof Activity) {
            Activity act = (Activity) ctx;
            if (!act.isFinishing()) {
                View content = act.findViewById(android.R.id.content);
                if (content instanceof FrameLayout) {
                    showInContainer((FrameLayout) content, card, inPlayer, d, padHRes, playerBottomOffset);
                    return;
                }
            }
        }

        // Fallback to system Toast with custom view
        try {
            Toast t = new Toast(ctx.getApplicationContext());
            t.setDuration(Toast.LENGTH_SHORT);
            t.setView(card);
            if (inPlayer) {
                t.setGravity(Gravity.BOTTOM | Gravity.START, padHRes, playerBottomOffset);
            } else {
                t.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, (int) (44 * d));
            }
            t.show();
        } catch (Throwable ignored) {
            Toast.makeText(ctx.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private static View persistentOverlay;

    /**
     * Aviso que permanece en pantalla (arriba, centrado, borde naranja) hasta dismissPersistent():
     * p. ej. «sólo audio» tras cerrar el modal, por si el usuario no llegó a leerlo.
     */
    static void showPersistent(Activity act, String message) {
        if (act == null || act.isFinishing() || message == null || message.trim().isEmpty()) return;
        dismissPersistent();
        View content = act.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) return;
        float d = act.getResources().getDisplayMetrics().density;

        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setColor(0xF2161B24);
        bg.setStroke(Math.max(1, (int) (1.5f * d)), 0xFFFF8C00);
        card.setBackground(bg);
        card.setClickable(false);
        card.setFocusable(false);

        TextView tv = new TextView(act);
        tv.setText(message);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(14);
        int padH = (int) (16 * d);
        int padV = (int) (10 * d);
        tv.setPadding(padH, padV, padH, padV);
        card.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Fonts.apply(act, card);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.topMargin = (int) (64 * d);
        lp.setMarginStart((int) (24 * d));
        lp.setMarginEnd((int) (24 * d));
        card.setAlpha(0f);
        ((FrameLayout) content).addView(card, lp);
        card.animate().alpha(1f).setDuration(180).start();
        persistentOverlay = card;
    }

    static void dismissPersistent() {
        final View v = persistentOverlay;
        persistentOverlay = null;
        if (v != null && v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
    }

    private static void showInContainer(final FrameLayout container, final View card, boolean inPlayer,
                                        float d, int playerMarginStart, int playerBottomOffset) {
        if (dismissTask != null) {
            UI.removeCallbacks(dismissTask);
            dismissTask = null;
        }
        if (activeOverlay != null && activeOverlay.getParent() instanceof ViewGroup) {
            ((ViewGroup) activeOverlay.getParent()).removeView(activeOverlay);
            activeOverlay = null;
        }

        card.setClickable(false);
        card.setFocusable(false);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (inPlayer) {
            lp.gravity = Gravity.BOTTOM | Gravity.START;
            lp.setMarginStart(playerMarginStart);
            lp.bottomMargin = playerBottomOffset;
            lp.setMarginEnd((int) (24 * d));
        } else {
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            lp.bottomMargin = (int) (42 * d);
            lp.setMarginStart((int) (24 * d));
            lp.setMarginEnd((int) (24 * d));
        }

        card.setAlpha(0f);
        container.addView(card, lp);
        activeOverlay = card;
        card.animate().alpha(1f).setDuration(150).start();

        dismissTask = () -> {
            if (activeOverlay == card) {
                card.animate().alpha(0f).setDuration(180).withEndAction(() -> {
                    if (card.getParent() instanceof ViewGroup) {
                        ((ViewGroup) card.getParent()).removeView(card);
                    }
                    if (activeOverlay == card) activeOverlay = null;
                }).start();
            }
        };
        UI.postDelayed(dismissTask, 2600L);
    }
}
