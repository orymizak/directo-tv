package com.juan.iptvtv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridView;
import android.widget.TextView;

/**
 * Cargador y aplicador recursivo de la tipografía OpenSans-Light.ttf en toda la interfaz
 * y escalado proporcional del tamaño de interfaz (Pequeño 0.8, Normal 1.0, Grande 1.1).
 */
final class Fonts {
    static final float[] UI_SCALE_VALUES = { 0.8f, 1.0f, 1.1f };
    private static final int TAG_BASE_TEXT_PX = 0x7F0B00A1;
    private static final int TAG_BASE_W = 0x7F0B00A2;
    private static final int TAG_BASE_H = 0x7F0B00A3;
    private static final int TAG_BASE_COL_W = 0x7F0B00A4;

    private static Typeface light;
    private static Typeface bold;

    static float getScale(Context c) {
        if (c == null) return 1.0f;
        try {
            SharedPreferences p = Profiles.getPrefs(c);
            int idx = p.getInt("ui_scale_idx", 1);
            if (idx < 0) idx = 0;
            if (idx >= UI_SCALE_VALUES.length) idx = UI_SCALE_VALUES.length - 1;
            return UI_SCALE_VALUES[idx];
        } catch (Throwable ignored) { }
        return 1.0f;
    }

    static synchronized Typeface get(Context c) {
        if (light == null) {
            try {
                light = Typeface.createFromAsset(c.getApplicationContext().getAssets(), "fonts/OpenSans-Light.ttf");
            } catch (Throwable t) {
                light = Typeface.create("sans-serif-light", Typeface.NORMAL);
            }
        }
        return light;
    }

    static synchronized Typeface getBold(Context c) {
        if (bold == null) {
            bold = Typeface.create(get(c), Typeface.BOLD);
        }
        return bold;
    }

    /** Aplica OpenSans-Light y el multiplicador de tamaño de interfaz a un View o jerarquía ViewGroup. */
    static void apply(Context c, View root) {
        if (root == null) return;
        apply(c, get(c), getBold(c), getScale(c), root);
    }

    private static void apply(final Context c, final Typeface tf, final Typeface tfBold, final float scale, View v) {
        scaleViewDimensions(v, scale);
        if (v instanceof TextView) {
            final TextView tv = (TextView) v;
            int style = tv.getTypeface() != null ? tv.getTypeface().getStyle() : Typeface.NORMAL;
            tv.setTypeface(tf, style);
            Object basePxObj = tv.getTag(TAG_BASE_TEXT_PX);
            float basePx;
            if (basePxObj instanceof Float) {
                basePx = (Float) basePxObj;
            } else {
                basePx = tv.getTextSize();
                tv.setTag(TAG_BASE_TEXT_PX, basePx);
            }
            if (Math.abs(scale - 1.0f) > 0.001f || basePxObj != null) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, basePx * scale);
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            if (vg instanceof GridView) {
                GridView gv = (GridView) vg;
                Object baseColObj = gv.getTag(TAG_BASE_COL_W);
                int baseCol;
                if (baseColObj instanceof Integer) {
                    baseCol = (Integer) baseColObj;
                } else {
                    baseCol = c.getResources().getDimensionPixelSize(R.dimen.tile_col_width);
                    gv.setTag(TAG_BASE_COL_W, baseCol);
                }
                gv.setColumnWidth(Math.round(baseCol * scale));
            }
            int n = vg.getChildCount();
            for (int i = 0; i < n; i++) apply(c, tf, tfBold, scale, vg.getChildAt(i));
        }
    }

    private static void scaleViewDimensions(View v, float scale) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null) return;
        boolean changed = false;
        if (lp.width > 0) {
            Object bwObj = v.getTag(TAG_BASE_W);
            int bw = (bwObj instanceof Integer) ? (Integer) bwObj : lp.width;
            if (bwObj == null) v.setTag(TAG_BASE_W, bw);
            int nw = Math.round(bw * scale);
            if (lp.width != nw) {
                lp.width = nw;
                changed = true;
            }
        }
        if (lp.height > 0 && !(v instanceof MetroLoaderView)) {
            Object bhObj = v.getTag(TAG_BASE_H);
            int bh = (bhObj instanceof Integer) ? (Integer) bhObj : lp.height;
            if (bhObj == null) v.setTag(TAG_BASE_H, bh);
            int nh = Math.round(bh * scale);
            if (lp.height != nh) {
                lp.height = nh;
                changed = true;
            }
        }
        if (changed) v.setLayoutParams(lp);
    }

    /** Mantiene la tipografía normal sin negritas para evitar desplazamientos de layout en hover/foco. */
    static void setBoldState(TextView tv, Typeface tfNormal, Typeface tfBold, boolean active) {
        if (tv == null) return;
        tv.setTypeface(tfNormal, Typeface.NORMAL);
        tv.setPaintFlags(tv.getPaintFlags() & ~Paint.FAKE_BOLD_TEXT_FLAG);
        tv.setLetterSpacing(0f);
    }
}
