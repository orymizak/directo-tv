package com.juan.iptvtv;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Modales con la temática de la app: tarjeta oscura, cuerpo y barra inferior de acciones con acento.
 * Convención de botones: las acciones que confirman algo van a la izquierda; Cancelar/Cerrar a la
 * derecha y con el foco por defecto, para que un doble toque accidental no confirme nada.
 */
final class Modals {
    static final int BG = 0xFF161B24;
    static final int BAR_BG = 0xFF0E1118;
    static final int ACCENT = 0xFF00B4F5;
    static final int TEXT2 = 0xFF8E96A8;

    static final ColorStateList BTN_TEXT = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFFFFF }
    );

    interface IntCallback { void onPick(int index); }
    interface TextCallback { void onText(String text); }

    private Modals() { }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Ancho deseado en dp, limitado al 92% del ancho de pantalla. */
    static int widthFor(Context c, int wantedDp) {
        int screen = c.getResources().getDisplayMetrics().widthPixels;
        return Math.min(dp(c, wantedDp), Math.round(screen * 0.92f));
    }

    static final class Frame {
        final Context ctx;
        /** Tarjeta: cuerpo + barra inferior. */
        final LinearLayout card;
        final LinearLayout body;
        final LinearLayout bar;
        final LinearLayout barStart;
        final LinearLayout barEnd;
        /** Vista que se monta en el diálogo (por defecto la tarjeta; puede envolverla). */
        View root;
        int widthPx = 0;
        AlertDialog dialog;

        Frame(Context c, String title) {
            ctx = c;
            card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(BG);

            body = new LinearLayout(c);
            body.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(c, 18);
            body.setPadding(pad, pad, pad, dp(c, 14));
            card.addView(body, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            if (title != null && !title.isEmpty()) {
                TextView t = new TextView(c);
                t.setText(title);
                t.setTextSize(19);
                t.setTextColor(0xFFFFFFFF);
                t.setPadding(0, 0, 0, dp(c, 10));
                body.addView(t);
            }

            bar = new LinearLayout(c);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setBackground(barBackground(c));
            int barPadH = dp(c, 16);
            bar.setPadding(barPadH, dp(c, 12), barPadH, dp(c, 10));

            barStart = new LinearLayout(c);
            barStart.setOrientation(LinearLayout.HORIZONTAL);
            barStart.setGravity(Gravity.CENTER_VERTICAL);
            bar.addView(barStart, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            bar.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));

            barEnd = new LinearLayout(c);
            barEnd.setOrientation(LinearLayout.HORIZONTAL);
            barEnd.setGravity(Gravity.CENTER_VERTICAL);
            bar.addView(barEnd, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            card.addView(bar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            root = card;
        }

        Button addStart(String label) { return addTo(barStart, label); }
        Button addEnd(String label) { return addTo(barEnd, label); }

        private Button addTo(LinearLayout row, String label) {
            Button b = button(ctx, label);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 36));
            if (row.getChildCount() > 0) lp.setMarginStart(dp(ctx, 8));
            row.addView(b, lp);
            return b;
        }

        List<Button> barButtons() {
            List<Button> out = new ArrayList<>();
            for (LinearLayout row : new LinearLayout[] { barStart, barEnd }) {
                for (int i = 0; i < row.getChildCount(); i++) {
                    View v = row.getChildAt(i);
                    if (v instanceof Button && v.getVisibility() == View.VISIBLE) out.add((Button) v);
                }
            }
            return out;
        }

        /** Hace que ▲ desde cualquier botón de la barra vaya a la vista indicada. */
        void setBarUpTarget(View target) {
            if (target == null) return;
            if (target.getId() == View.NO_ID) target.setId(View.generateViewId());
            for (Button b : barButtons()) b.setNextFocusUpId(target.getId());
        }

        void dismiss() {
            if (dialog != null && dialog.isShowing()) {
                try { dialog.dismiss(); } catch (Throwable ignored) { }
            }
        }

        AlertDialog show() { return Modals.show(this); }
    }

    static Frame frame(Context ctx, String title) {
        return new Frame(ctx, title);
    }

    /** Barra inferior: fondo algo más claro con una línea de acento arriba para distinguir el nivel. */
    static Drawable barBackground(Context c) {
        GradientDrawable accent = new GradientDrawable();
        accent.setColor(ACCENT);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(BAR_BG);
        LayerDrawable ld = new LayerDrawable(new Drawable[] { accent, fill });
        ld.setLayerInset(1, 0, Math.max(2, dp(c, 2)), 0, 0);
        return ld;
    }

    static Button button(Context c, String label) {
        Button b = new Button(c);
        b.setId(View.generateViewId());
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(BTN_TEXT);
        b.setBackgroundResource(R.drawable.btn_bg);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setStateListAnimator(null);
        int p = dp(c, 14);
        b.setPadding(p, 0, p, 0);
        return b;
    }

    static AlertDialog show(final Frame f) {
        Fonts.apply(f.ctx, f.root);
        List<Button> btns = f.barButtons();
        for (int i = 0; i < btns.size(); i++) {
            Button b = btns.get(i);
            if (i > 0) b.setNextFocusLeftId(btns.get(i - 1).getId());
            if (i < btns.size() - 1) b.setNextFocusRightId(btns.get(i + 1).getId());
        }
        final AlertDialog dlg = new AlertDialog.Builder(f.ctx, android.R.style.Theme_Material_Dialog_Alert)
                .setView(f.root)
                .create();
        f.dialog = dlg;
        dlg.setOnKeyListener((d, code, ev) -> guardHorizontal(dlg, code, ev));
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            if (f.widthPx > 0) w.setLayout(f.widthPx, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dlg;
    }

    /**
     * Evita que ◀ ▶ salten a otra fila (p. ej. de un campo a las pestañas de arriba): el movimiento
     * lateral sólo se permite hacia una vista que comparte la misma franja vertical.
     */
    static boolean guardHorizontal(Dialog dlg, int code, KeyEvent ev) {
        if (code != KeyEvent.KEYCODE_DPAD_LEFT && code != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
        if (ev.getAction() != KeyEvent.ACTION_DOWN) return false;
        View cur = dlg.getCurrentFocus();
        if (cur == null) return false;
        boolean left = code == KeyEvent.KEYCODE_DPAD_LEFT;
        if (cur instanceof EditText) {
            EditText et = (EditText) cur;
            int len = et.getText() != null ? et.getText().length() : 0;
            if (left && et.getSelectionStart() > 0) return false;
            if (!left && et.getSelectionEnd() < len) return false;
        }
        View next = cur.focusSearch(left ? View.FOCUS_LEFT : View.FOCUS_RIGHT);
        if (next == null) return true;
        int[] a = new int[2];
        int[] b = new int[2];
        cur.getLocationOnScreen(a);
        next.getLocationOnScreen(b);
        int curTop = a[1], curBot = a[1] + cur.getHeight();
        int nTop = b[1], nBot = b[1] + next.getHeight();
        int curMid = (curTop + curBot) / 2;
        int nMid = (nTop + nBot) / 2;
        boolean sameRow = (nMid >= curTop && nMid <= curBot) || (curMid >= nTop && curMid <= nBot);
        return !sameRow;
    }

    // ---------------------------------------------------------------- Confirmación

    static AlertDialog confirm(Context c, String title, String msg, String confirmLabel, final Runnable onConfirm) {
        return confirm(c, title, msg, confirmLabel, onConfirm, false);
    }

    static AlertDialog confirmEnd(Context c, String title, String msg, String confirmLabel, final Runnable onConfirm) {
        return confirm(c, title, msg, confirmLabel, onConfirm, true);
    }

    private static AlertDialog confirm(Context c, String title, String msg, String confirmLabel,
                                       final Runnable onConfirm, boolean bothAtEnd) {
        final Frame f = frame(c, title);
        if (msg != null && !msg.isEmpty()) {
            TextView m = new TextView(c);
            m.setText(msg);
            m.setTextSize(14);
            m.setTextColor(0xFFD5DBE6);
            m.setLineSpacing(dp(c, 3), 1f);
            f.body.addView(m);
        }
        Button ok = bothAtEnd ? f.addEnd(confirmLabel) : f.addStart(confirmLabel);
        final Button cancel = f.addEnd(I18n.tr("cancel"));
        ok.setOnClickListener(v -> {
            f.dismiss();
            if (onConfirm != null) onConfirm.run();
        });
        cancel.setOnClickListener(v -> f.dismiss());
        f.widthPx = widthFor(c, 480);
        AlertDialog dlg = f.show();
        cancel.requestFocus();
        cancel.post(cancel::requestFocus);
        return dlg;
    }

    // ---------------------------------------------------------------- Entrada de texto

    static AlertDialog input(Context c, String title, String text, String hint, String saveLabel,
                             final TextCallback cb) {
        final Frame f = frame(c, title);
        final EditText field = new EditText(c);
        field.setId(View.generateViewId());
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        field.setText(text != null ? text : "");
        if (hint != null) field.setHint(hint);
        field.setHintTextColor(TEXT2);
        field.setTextColor(0xFFFFFFFF);
        field.setTextSize(14);
        field.setBackgroundResource(R.drawable.field_bg);
        int p = dp(c, 10);
        field.setPadding(p, p, p, p);
        field.setSelection(field.getText().length());
        f.body.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // Espacio inferior extra para que el teclado en pantalla no recorte el modal al empujarlo
        View bottomSpacer = new View(c);
        f.body.addView(bottomSpacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 56)));

        Button save = f.addStart(saveLabel);
        Button cancel = f.addEnd(I18n.tr("cancel"));
        final Runnable commit = () -> {
            f.dismiss();
            if (cb != null) cb.onText(field.getText().toString().trim());
        };
        save.setOnClickListener(v -> commit.run());
        cancel.setOnClickListener(v -> f.dismiss());
        field.setOnEditorActionListener((v, actionId, ev) -> {
            commit.run();
            return true;
        });
        field.setNextFocusDownId(cancel.getId());
        f.setBarUpTarget(field);
        f.widthPx = widthFor(c, 460);
        AlertDialog dlg = f.show();
        field.requestFocus();
        return dlg;
    }

    // ---------------------------------------------------------------- Selector de opciones

    static AlertDialog select(final Context c, String title, final List<String> items, final int selected,
                              final IntCallback cb) {
        if (items == null || items.isEmpty()) return null;
        final Frame f = frame(c, title);

        final ListView lv = new ListView(c);
        lv.setId(View.generateViewId());
        lv.setDivider(null);
        lv.setDividerHeight(dp(c, 4));
        lv.setSelector(android.R.color.transparent);
        lv.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        lv.setVerticalScrollBarEnabled(false);

        final BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() { return items.size(); }
            @Override public String getItem(int i) { return items.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup parent) {
                TextView tv;
                if (v instanceof TextView) {
                    tv = (TextView) v;
                } else {
                    tv = new TextView(c);
                    tv.setBackgroundResource(R.drawable.group_bg);
                    tv.setTextColor(BTN_TEXT);
                    tv.setTextSize(15);
                    int pH = dp(c, 14);
                    int pV = dp(c, 10);
                    tv.setPadding(pH, pV, pH, pV);
                    Fonts.apply(c, tv);
                }
                boolean isSel = i == selected;
                tv.setText((isSel ? "✓  " : "    ") + items.get(i));
                boolean isCursor = lv.hasFocus() && lv.getSelectedItemPosition() == i;
                tv.setSelected(isCursor);
                tv.setActivated(isSel && !isCursor);
                return tv;
            }
        };
        lv.setAdapter(adapter);
        lv.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                adapter.notifyDataSetChanged();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {
                adapter.notifyDataSetChanged();
            }
        });
        lv.setOnFocusChangeListener((v, has) -> adapter.notifyDataSetChanged());
        lv.setOnItemClickListener((p, v, pos, id) -> {
            f.dismiss();
            if (cb != null) cb.onPick(pos);
        });

        int maxListH = dp(c, 300);
        int estH = items.size() * dp(c, 46);
        f.body.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.min(maxListH, Math.max(dp(c, 96), estH))));

        Button close = f.addEnd(I18n.tr("close"));
        close.setOnClickListener(v -> f.dismiss());
        lv.setNextFocusDownId(close.getId());
        f.setBarUpTarget(lv);
        f.widthPx = widthFor(c, 420);

        AlertDialog dlg = f.show();
        final int start = Math.max(0, Math.min(items.size() - 1, selected));
        lv.setSelection(start);
        lv.requestFocus();
        lv.post(() -> {
            lv.setSelection(start);
            lv.requestFocus();
            adapter.notifyDataSetChanged();
        });
        return dlg;
    }

    static AlertDialog select(Context c, String title, String[] items, int selected, IntCallback cb) {
        List<String> l = new ArrayList<>(items.length);
        for (String s : items) l.add(s);
        return select(c, title, l, selected, cb);
    }
}
