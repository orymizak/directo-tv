package com.juan.iptvtv;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

/**
 * Cargador y aplicador recursivo de la tipografía OpenSans-Light.ttf en toda la interfaz,
 * con realce en negritas compensado (reducción de tracking/letterSpacing) en hover/foco
 * para evitar que las interfaces crezcan al cambiar de estado.
 */
final class Fonts {
    private static Typeface light;
    private static Typeface bold;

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

    /** Aplica OpenSans-Light a un View o recursivamente a toda una jerarquía ViewGroup. */
    static void apply(Context c, View root) {
        if (root == null) return;
        apply(c, get(c), getBold(c), root);
    }

    private static void apply(final Context c, final Typeface tf, final Typeface tfBold, View v) {
        if (v instanceof TextView) {
            final TextView tv = (TextView) v;
            int style = tv.getTypeface() != null ? tv.getTypeface().getStyle() : Typeface.NORMAL;
            tv.setTypeface(tf, style);
            if (tv instanceof Button || tv.isFocusable()) {
                attachHoverBold(tv, tf, tfBold);
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            int n = vg.getChildCount();
            for (int i = 0; i < n; i++) apply(c, tf, tfBold, vg.getChildAt(i));
            if (vg.isFocusable() && !(vg instanceof android.widget.AdapterView)) {
                attachGroupHoverBold(vg, tf, tfBold);
            }
        }
    }

    /** Aplica o quita negritas con compensación de espaciado horizontal (letterSpacing) para que no crezca el ancho. */
    static void setBoldState(TextView tv, Typeface tfNormal, Typeface tfBold, boolean active) {
        if (tv == null) return;
        if (active) {
            tv.setTypeface(tfBold, Typeface.BOLD);
            tv.setPaintFlags(tv.getPaintFlags() | Paint.FAKE_BOLD_TEXT_FLAG);
            tv.setLetterSpacing(-0.025f);
        } else {
            tv.setTypeface(tfNormal, Typeface.NORMAL);
            tv.setPaintFlags(tv.getPaintFlags() & ~Paint.FAKE_BOLD_TEXT_FLAG);
            tv.setLetterSpacing(0f);
        }
    }

    private static void attachHoverBold(final TextView tv, final Typeface tf, final Typeface tfBold) {
        final View.OnFocusChangeListener prev = tv.getOnFocusChangeListener();
        tv.setOnFocusChangeListener((v, hasFocus) -> {
            setBoldState(tv, tf, tfBold, hasFocus || v.isSelected() || v.isHovered());
            if (prev != null) prev.onFocusChange(v, hasFocus);
        });
        tv.setOnHoverListener((v, ev) -> {
            boolean hovered = ev.getAction() != android.view.MotionEvent.ACTION_HOVER_EXIT;
            setBoldState(tv, tf, tfBold, hovered || v.hasFocus() || v.isSelected());
            return false;
        });
    }

    private static void attachGroupHoverBold(final ViewGroup vg, final Typeface tf, final Typeface tfBold) {
        final View.OnFocusChangeListener prev = vg.getOnFocusChangeListener();
        vg.setOnFocusChangeListener((v, hasFocus) -> {
            applyGroupChildrenBold(vg, tf, tfBold, hasFocus || v.isSelected() || v.isHovered());
            if (prev != null) prev.onFocusChange(v, hasFocus);
        });
        vg.setOnHoverListener((v, ev) -> {
            boolean hovered = ev.getAction() != android.view.MotionEvent.ACTION_HOVER_EXIT;
            applyGroupChildrenBold(vg, tf, tfBold, hovered || v.hasFocus() || v.isSelected());
            return false;
        });
    }

    static void applyGroupChildrenBold(ViewGroup vg, Typeface tf, Typeface tfBold, boolean active) {
        int n = vg.getChildCount();
        for (int i = 0; i < n; i++) {
            View child = vg.getChildAt(i);
            if (child instanceof TextView) {
                setBoldState((TextView) child, tf, tfBold, active);
            }
        }
    }
}
