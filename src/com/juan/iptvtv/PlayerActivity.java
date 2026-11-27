package com.juan.iptvtv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Fullscreen video player with remote control (TV), touch gestures, CC subtitles, and fluid Picture-in-Picture (PiP). */
public class PlayerActivity extends Activity {
    private static final int LOAD_TIMEOUT_MS = 30000;
    private static final int OSD_MS = 6000;
    private static final long PIP_CLOSE_COOLDOWN_MS = 750L;
    private static final long SLEEP_FADE_WINDOW_MS = 5L * 60 * 1000; // last 5 minutes
    private static final long SLEEP_FADE_STEP_MS = 30L * 1000;       // 10% every 30 seconds
    private static final int[] BRIGHTNESS_LEVELS = { 100, 50, 25, 10, 0 };
    private static final int[] SLEEP_OPTIONS_MIN = { 0, 10, 30, 60, 90, 120 };

    private static final ColorStateList ACTIVE_YELLOW_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF9E2B00, 0xFF9E2B00, 0xFF9E2B00, 0xFF9E2B00, 0xFFFFB900 }
    );

    private static final ColorStateList DEFAULT_BTN_TEXT_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFFFFF }
    );

    private static final ColorStateList DISABLED_GRAY_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF444444, 0xFF444444, 0xFF444444, 0xFF444444, 0xFF707888 }
    );

    // Estado de Sleep general compartido mientras la aplicación esté abierta (solo en la sesión)
    private static int globalSleepMinutes = 0;
    private static long globalSleepEndElapsedMs = 0L;

    static void clearGlobalSleep() {
        globalSleepMinutes = 0;
        globalSleepEndElapsedMs = 0L;
    }

    static float getSleepFadeFactor() {
        if (globalSleepEndElapsedMs <= 0L) return 1.0f;
        long rem = globalSleepEndElapsedMs - SystemClock.elapsedRealtime();
        if (rem <= 0L) return 0.0f;
        return computeSleepVolumeFactor(rem);
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout videoContainer;
    private TextureView mainTextureView;
    private SurfaceTexture mainSurfaceTexture;
    private Surface mainSurface;
    private boolean mainPrepared = false;
    private int mainVideoWidth = 0;
    private int mainVideoHeight = 0;
    private int zoomMode = ZOOM_ORIGINAL;
    private FrameLayout pipVideoContainer;
    private ImageView musicIcon, osdLogo, bigPlayIcon;
    private MetroLoaderView progress;
    private View osd, osdClockBox, bottomRightHud, root, brightnessOverlay, pipBrightnessOverlay, sleepBlackout, pipBox, bigPlayBtn, sidePanel;
    private HorizontalScrollView topControls;
    private TextView error, osdNum, osdName, osdInfo, sleepBadge, pipTitle, pipHint, sideCloseHint, ccSubtitleView;
    private TextClock osdClock;
    private static final int ZOOM_ORIGINAL = 0;
    private static final int ZOOM_FILL = 1;
    private static final int ZOOM_STRETCH = 2;
    private static final int ZOOM_16_9 = 3;
    private static final int ZOOM_4_3 = 4;
    private static final int ZOOM_1_5X = 5;
    private static final int ZOOM_2X = 6;
    private static final int ZOOM_COUNT = 7;

    private Button backBtn, channelsBtn, pauseBtn, pipBtn, favBtn, sleepBtn, brightnessBtn, zoomBtn, audioLangBtn, ccBtn, qualityBtn;
    private Button[] navButtons;
    private ListView side;
    private SideChannelAdapter sideAdapter;
    private List<Channel> list;
    private Set<String> favs = new HashSet<>();
    private SharedPreferences prefs;
    private GestureDetector gestures;
    private MediaPlayer activePlayer;
    private AlertDialog partialStreamDialog;
    private int index;
    private boolean failed;
    private boolean isPaused = false;
    private boolean videoRendered = false;
    private boolean pipLongPressHandled = false;
    private boolean userLeavingWithAutoPip = false;
    private boolean exitingToPip = false;
    private long pipDismissCooldownUntil = 0L;
    private String currentStreamUrl = "";

    private List<Hls.Variant> variants = new ArrayList<>();
    private int currentVariant = -1;
    /** Session-only quality override: >=0 height or 0=auto, -1=audio-only, Integer.MIN_VALUE = use global setting */
    private int sessionQualityHeight = Integer.MIN_VALUE;
    private int activeQualityHeight = 720;
    private String activeQualityLabel = "";
    private int playToken = 0;

    // Pistas de audio y subtítulos / Closed Captions (CC) reales detectadas en MediaPlayer
    private static final class MediaTrackItem {
        final int trackIndex;
        final String label;
        MediaTrackItem(int idx, String lbl) { trackIndex = idx; label = lbl; }
    }
    private final List<MediaTrackItem> audioTracks = new ArrayList<>();
    private int selectedAudioTrackIndex = -1;
    private final List<MediaTrackItem> ccTracks = new ArrayList<>();
    private int selectedCcTrackIndex = -1;
    /** Última pista CC usada, para que el toggle la recupere al reactivar. */
    private int lastCcTrackIndex = -1;
    private boolean ccDefaultAppliedForChannel = false;

    private int brightnessIdx = 0;

    private boolean sleepCompleted = false;
    private float currentVolumeFactor = 1.0f;

    private final Runnable hideOsd = () -> setOsdVisible(false);
    private final Runnable timeout = () -> showError(I18n.tr("timeout_err"));

    private final Runnable sleepTick = new Runnable() {
        @Override
        public void run() {
            if (globalSleepEndElapsedMs <= 0L || sleepCompleted || isFinishing()) return;
            long rem = globalSleepEndElapsedMs - SystemClock.elapsedRealtime();
            if (rem <= 0L) {
                triggerSleepStandby();
                return;
            }
            float vol = computeSleepVolumeFactor(rem);
            if (Math.abs(vol - currentVolumeFactor) >= 0.01f) {
                currentVolumeFactor = vol;
                applyPlayerVolume();
                applyBrightnessLevel(false);
            }
            updateSleepBadge(rem);
            ui.postDelayed(this, 1000L);
        }
    };

    static float computeSleepVolumeFactor(long remainingMs) {
        if (remainingMs <= 0L) return 0.0f;
        if (remainingMs > SLEEP_FADE_WINDOW_MS) return 1.0f;
        long elapsedInFade = SLEEP_FADE_WINDOW_MS - remainingMs;
        int steps = (int) (elapsedInFade / SLEEP_FADE_STEP_MS);
        int pct = Math.max(0, 90 - steps * 10);
        return pct / 100.0f;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        I18n.init(this);
        list = Channel.playing;
        if (list == null || list.isEmpty()) { finish(); return; }
        setContentView(R.layout.activity_player);
        Fonts.apply(this, findViewById(android.R.id.content));
        prefs = Profiles.getPrefs(this);
        favs = new HashSet<>(prefs.getStringSet("favs", Collections.<String>emptySet()));

        root = findViewById(R.id.root);
        videoContainer = findViewById(R.id.video);
        videoContainer.addOnLayoutChangeListener((v, l, t, r, bot, ol, ot, or, ob) ->
                updateVideoAspectRatio(mainVideoWidth, mainVideoHeight));
        musicIcon = findViewById(R.id.music_icon);
        progress = findViewById(R.id.progress);
        error = findViewById(R.id.error);
        osd = findViewById(R.id.osd);
        osdClockBox = findViewById(R.id.osd_clock_box);
        bottomRightHud = findViewById(R.id.bottom_right_hud);
        topControls = findViewById(R.id.top_controls);
        osdLogo = findViewById(R.id.osd_logo);
        osdNum = findViewById(R.id.osd_num);
        osdName = findViewById(R.id.osd_name);
        osdInfo = findViewById(R.id.osd_info);
        osdClock = findViewById(R.id.osd_clock);
        sidePanel = findViewById(R.id.side_panel);
        sideCloseHint = findViewById(R.id.side_close_hint);
        side = findViewById(R.id.side);
        brightnessOverlay = findViewById(R.id.brightness_overlay);
        pipBrightnessOverlay = findViewById(R.id.pip_brightness_overlay);
        bigPlayBtn = findViewById(R.id.big_play_btn);
        bigPlayIcon = findViewById(R.id.big_play_icon);
        sleepBadge = findViewById(R.id.sleep_badge);
        sleepBlackout = findViewById(R.id.sleep_blackout);
        pipBox = findViewById(R.id.pip_box);
        pipVideoContainer = findViewById(R.id.pip_video_container);
        pipTitle = findViewById(R.id.pip_title);
        pipHint = findViewById(R.id.pip_hint);
        ccSubtitleView = findViewById(R.id.cc_subtitle_view);
        backBtn = findViewById(R.id.btn_back);
        channelsBtn = findViewById(R.id.btn_channels);
        pauseBtn = findViewById(R.id.btn_pause);
        pipBtn = findViewById(R.id.btn_pip);
        favBtn = findViewById(R.id.btn_fav);
        sleepBtn = findViewById(R.id.btn_sleep);
        brightnessBtn = findViewById(R.id.btn_brightness);
        zoomBtn = findViewById(R.id.btn_zoom);
        audioLangBtn = findViewById(R.id.btn_audio_lang);
        ccBtn = findViewById(R.id.btn_cc);
        qualityBtn = findViewById(R.id.btn_quality);

        navButtons = new Button[] {
            backBtn, channelsBtn, pauseBtn, pipBtn, favBtn, sleepBtn, brightnessBtn, zoomBtn, qualityBtn, ccBtn, audioLangBtn
        };

        backBtn.setText(I18n.tr("back"));
        channelsBtn.setText(I18n.tr("channels_btn"));
        pipBtn.setText(I18n.tr("pip_btn"));
        sleepBtn.setText(I18n.tr("sleep_btn"));
        if (zoomBtn != null) zoomBtn.setText(I18n.tr("zoom_btn"));
        if (audioLangBtn != null) audioLangBtn.setText(I18n.tr("audio_lang_btn"));
        if (ccBtn != null) ccBtn.setText(I18n.tr("cc_btn"));
        setupSideCloseHint();
        updatePauseButton();
        setupPipView();
        setupBigPlayButton();
        resumeGlobalSleepTimerIfActive();

        index = Math.max(0, Math.min(getIntent().getIntExtra("index", 0), list.size() - 1));

        int savedBr = prefs.getInt("player_brightness", 100);
        for (int i = 0; i < BRIGHTNESS_LEVELS.length; i++) {
            if (BRIGHTNESS_LEVELS[i] == savedBr) { brightnessIdx = i; break; }
        }
        applyBrightnessLevel(false);

        backBtn.setOnClickListener(v -> exitToMenuWithAutoPip());
        channelsBtn.setOnClickListener(v -> {
            if (isSideOpen()) hideSide(); else showSide();
        });
        pauseBtn.setOnClickListener(v -> togglePause());
        pipBtn.setOnClickListener(v -> openPipAndReturnToMenu());
        favBtn.setOnClickListener(v -> toggleCurrentFav());
        sleepBtn.setOnClickListener(v -> cycleSleepTimer());
        brightnessBtn.setOnClickListener(v -> cycleBrightness());
        if (zoomBtn != null) zoomBtn.setOnClickListener(v -> cycleZoom());
        if (audioLangBtn != null) audioLangBtn.setOnClickListener(v -> showAudioLangDialog());
        if (ccBtn != null) ccBtn.setOnClickListener(v -> onCcButtonClicked());
        qualityBtn.setOnClickListener(v -> showQualityDialog());
        error.setOnClickListener(v -> { if (failed) openExternal(); });
        sleepBlackout.setOnClickListener(v -> wakeFromSleepStandby());

        for (final Button btn : navButtons) {
            if (btn == null) continue;
            final View.OnFocusChangeListener prevListener = btn.getOnFocusChangeListener();
            btn.setOnFocusChangeListener((v, hasFocus) -> {
                if (prevListener != null) prevListener.onFocusChange(v, hasFocus);
                if (hasFocus && topControls != null) {
                    rescheduleOsdHide();
                    topControls.post(() -> {
                        int sx = v.getLeft() - (topControls.getWidth() - v.getWidth()) / 2;
                        topControls.smoothScrollTo(Math.max(0, sx), 0);
                    });
                }
            });
        }

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (SystemClock.elapsedRealtime() < pipDismissCooldownUntil) {
                    return true;
                }
                if (sleepCompleted) {
                    wakeFromSleepStandby();
                } else if (isSideOpen()) {
                    hideSide();
                } else if (isPaused) {
                    togglePause();
                } else if (failed) {
                    openExternal();
                } else if (osd.getVisibility() == View.VISIBLE) {
                    ui.removeCallbacks(hideOsd);
                    setOsdVisible(false);
                } else {
                    showOsd(true, false);
                }
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null || isSideOpen() || sleepCompleted) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                float minSwipe = 70f * getResources().getDisplayMetrics().density;
                if (Math.abs(dy) > Math.abs(dx) * 1.3f && Math.abs(dy) > minSwipe) {
                    zap(dy < 0 ? 1 : -1);
                    return true;
                } else if (Math.abs(dx) > Math.abs(dy) * 1.3f && Math.abs(dx) > minSwipe) {
                    moveTopButtonFocus(dx > 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });
        root.setOnTouchListener((v, ev) -> gestures.onTouchEvent(ev));

        sideAdapter = new SideChannelAdapter();
        side.setAdapter(sideAdapter);
        side.setItemsCanFocus(false);
        side.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                sideAdapter.notifyDataSetChanged();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {
                sideAdapter.notifyDataSetChanged();
            }
        });
        side.setOnFocusChangeListener((v, hasFocus) -> sideAdapter.notifyDataSetChanged());
        side.setOnItemClickListener((p, v, pos, id) -> {
            hideSide();
            if (pos != index || failed) { index = pos; play(); }
        });
        side.setOnKeyListener((v, code, ev) -> {
            if (ev.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_DPAD_RIGHT
                    || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_MENU) {
                hideSide();
                return true;
            }
            return false;
        });
    }

    private void toast(String msg) {
        CustomToast.show(this, msg, true);
    }

    /**
     * Colorea en amarillo texto e ícono de los botones superiores cuando:
     * - Favorito está activo
     * - Pausa está activa
     * - PiP está activo
     * - Sleep tiene un valor diferente de 0
     * - Brillo es diferente de 100%
     * - Calidad seleccionada en el reproductor es diferente de la configuración global
     * - CC está activo
     */
    private void styleTopButtonHighlight(Button btn, boolean highlight) {
        if (btn == null) return;
        ColorStateList csl = highlight ? ACTIVE_YELLOW_COLORS : DEFAULT_BTN_TEXT_COLORS;
        btn.setTextColor(csl);
        btn.setCompoundDrawableTintList(csl);
    }

    private void updateTopBarHighlightColors() {
        boolean isFav = list != null && index >= 0 && index < list.size() && favs.contains(list.get(index).url);
        if (favBtn != null) {
            favBtn.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_star_white, 0, 0, 0);
            styleTopButtonHighlight(favBtn, isFav);
        }
        styleTopButtonHighlight(pauseBtn, isPaused);
        styleTopButtonHighlight(pipBtn, Channel.pipChannel != null);
        styleTopButtonHighlight(sleepBtn, globalSleepMinutes > 0 && globalSleepEndElapsedMs > SystemClock.elapsedRealtime());
        styleTopButtonHighlight(brightnessBtn, BRIGHTNESS_LEVELS[brightnessIdx] != 100);
        styleTopButtonHighlight(zoomBtn, zoomMode != ZOOM_ORIGINAL);
        styleTopButtonHighlight(audioLangBtn, selectedAudioTrackIndex >= 0);

        if (ccBtn != null) {
            boolean hasRealCc = !ccTracks.isEmpty();
            if (!hasRealCc) {
                ccBtn.setTextColor(DISABLED_GRAY_COLORS);
                ccBtn.setCompoundDrawableTintList(DISABLED_GRAY_COLORS);
                ccBtn.setAlpha(0.65f);
            } else {
                ccBtn.setAlpha(1.0f);
                styleTopButtonHighlight(ccBtn, selectedCcTrackIndex >= 0);
            }
        }

        int globalPrefQ = prefs != null ? prefs.getInt("pref_quality", 0) : 0;
        boolean qualityDiffers = (sessionQualityHeight != Integer.MIN_VALUE && sessionQualityHeight != globalPrefQ);
        styleTopButtonHighlight(qualityBtn, qualityDiffers);
    }

    private void updateQualityButtonDisplay() {
        if (qualityBtn == null) return;
        boolean isSd = (activeQualityHeight > 0 && activeQualityHeight < 720)
                || (activeQualityLabel != null && (activeQualityLabel.contains("480")
                    || activeQualityLabel.contains("360") || activeQualityLabel.contains("SD")));
        qualityBtn.setCompoundDrawablesWithIntrinsicBounds(
                isSd ? R.drawable.ic_sd : R.drawable.ic_hd, 0, 0, 0);
        // El texto siempre es «Calidad»; lo que cambia es el ícono (HD / SD) según la transmisión
        qualityBtn.setText(I18n.tr("quality_btn"));
        updateTopBarHighlightColors();
    }

    /** Pinta el ícono con una sombra difuminada alrededor (sin desplazamiento) sobre un bitmap. */
    private void applySoftShadow(ImageView target, int drawableRes) {
        if (target == null) return;
        try {
            ViewGroup.LayoutParams lp = target.getLayoutParams();
            int size = lp != null && lp.width > 0 ? lp.width : (int) (176 * getResources().getDisplayMetrics().density);
            float blur = size * 0.09f;
            Drawable dr = getDrawable(drawableRes);
            if (dr == null) return;
            Bitmap icon = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas ic = new Canvas(icon);
            int inset = Math.round(blur * 1.4f);
            dr.setBounds(inset, inset, size - inset, size - inset);
            dr.draw(ic);

            Paint blurPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            blurPaint.setMaskFilter(new BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL));
            int[] offset = new int[2];
            Bitmap shadowAlpha = icon.extractAlpha(blurPaint, offset);

            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            shadowPaint.setColor(0xCC000000);
            oc.drawBitmap(shadowAlpha, offset[0], offset[1], shadowPaint);
            oc.drawBitmap(icon, 0, 0, null);
            shadowAlpha.recycle();
            icon.recycle();
            target.setImageBitmap(out);
        } catch (Throwable ignored) { }
    }

    private void setupSideCloseHint() {
        if (sideCloseHint == null) return;
        sideCloseHint.setText(I18n.tr("side_close_hint_text"));
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2161B24);
        bg.setStroke(Math.max(1, (int) (1.5f * d)), 0xFF00B4F5);
        sideCloseHint.setBackground(bg);
        ViewGroup.LayoutParams raw = sideCloseHint.getLayoutParams();
        if (raw instanceof FrameLayout.LayoutParams && sidePanel != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) raw;
            ViewGroup.LayoutParams sp = sidePanel.getLayoutParams();
            int panelW = sp != null && sp.width > 0 ? sp.width : getResources().getDimensionPixelSize(R.dimen.side_panel_w);
            lp.setMarginStart(panelW + (int) (14 * d));
            sideCloseHint.setLayoutParams(lp);
        }
    }

    private void setupBigPlayButton() {
        applySoftShadow(bigPlayIcon, R.drawable.ic_big_play);
        applySoftShadow(musicIcon, R.drawable.ic_music);
        if (bigPlayBtn == null) return;
        bigPlayBtn.setOnClickListener(v -> {
            if (isPaused) togglePause();
        });
        bigPlayBtn.setOnFocusChangeListener((v, hasFocus) -> {
            if (bigPlayIcon != null) {
                bigPlayIcon.setScaleX(hasFocus ? 1.12f : 1.0f);
                bigPlayIcon.setScaleY(hasFocus ? 1.12f : 1.0f);
            }
        });
    }

    // ---------------------------------------------------------------- PiP in Video (right-bottom, fluid TextureView, muted)

    private void setupPipView() {
        if (pipBox == null || pipVideoContainer == null) return;
        pipBox.setOnFocusChangeListener((v, hasFocus) -> {
            if (pipHint != null) {
                pipHint.setText(I18n.tr("pip_hint_video"));
                pipHint.setVisibility(hasFocus || v.isHovered() ? View.VISIBLE : View.GONE);
            }
        });
        pipBox.setOnHoverListener((v, ev) -> {
            boolean hovered = ev.getAction() != MotionEvent.ACTION_HOVER_EXIT;
            if (pipHint != null) {
                pipHint.setText(I18n.tr("pip_hint_video"));
                pipHint.setVisibility(hovered || v.hasFocus() ? View.VISIBLE : View.GONE);
            }
            return false;
        });
        pipBox.setOnClickListener(v -> {
            if (pipLongPressHandled) {
                pipLongPressHandled = false;
                return;
            }
            swapPipWithMain();
        });
        pipBox.setOnLongClickListener(v -> {
            pipLongPressHandled = true;
            closePip();
            return true;
        });
        pipBox.setOnKeyListener((v, code, ev) -> {
            boolean isOk = code == KeyEvent.KEYCODE_DPAD_CENTER
                    || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
            if (!isOk) return false;
            if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                if (ev.getRepeatCount() == 0) {
                    pipLongPressHandled = false;
                } else if (ev.getRepeatCount() >= 1 && !pipLongPressHandled) {
                    pipLongPressHandled = true;
                    closePip();
                }
                return true;
            } else if (ev.getAction() == KeyEvent.ACTION_UP) {
                if (!pipLongPressHandled) {
                    swapPipWithMain();
                }
                pipLongPressHandled = false;
                return true;
            }
            return false;
        });
    }

    /**
     * Si hay PiP y la interfaz (OSD) está visible, sube el contenedor del PiP para que no quede detrás
     * ni tape la barra inferior. Si hay PiP y CC, desplaza el CC para que nunca quede detrás del PiP.
     */
    private void updatePipAndCcPositions() {
        float d = getResources().getDisplayMetrics().density;
        boolean osdVisible = osd != null && osd.getVisibility() == View.VISIBLE;
        boolean pipVisible = pipBox != null && pipBox.getVisibility() == View.VISIBLE;

        if (bottomRightHud != null) {
            int baseBottom = getResources().getDimensionPixelSize(R.dimen.osd_pad_v);
            // El PiP tiene su espacio reservado: no se desplaza aunque la interfaz esté visible
            int lift = 0;
            ViewGroup.LayoutParams rawLp = bottomRightHud.getLayoutParams();
            if (rawLp instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams flp = (FrameLayout.LayoutParams) rawLp;
                int targetBottom = baseBottom + lift;
                if (flp.bottomMargin != targetBottom) {
                    flp.bottomMargin = targetBottom;
                    bottomRightHud.setLayoutParams(flp);
                }
            }
        }

        if (ccSubtitleView != null) {
            ViewGroup.LayoutParams rawCcLp = ccSubtitleView.getLayoutParams();
            if (rawCcLp instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams clp = (FrameLayout.LayoutParams) rawCcLp;
                int pipW = getResources().getDimensionPixelSize(R.dimen.pip_w);
                int pipH = getResources().getDimensionPixelSize(R.dimen.pip_h);
                int padH = getResources().getDimensionPixelSize(R.dimen.osd_pad_h);
                int padV = getResources().getDimensionPixelSize(R.dimen.osd_pad_v);
                int endMargin = pipVisible ? (pipW + padH + (int) (16 * d)) : (int) (48 * d);
                int bottomMargin;
                if (osdVisible) {
                    bottomMargin = padV + getResources().getDimensionPixelSize(R.dimen.osd_logo_h) + (int) (18 * d);
                } else if (pipVisible) {
                    bottomMargin = Math.max((int) (40 * d), padV + (int) (12 * d));
                } else {
                    bottomMargin = (int) (40 * d);
                }
                if (clp.getMarginEnd() != endMargin || clp.bottomMargin != bottomMargin) {
                    clp.setMarginEnd(endMargin);
                    clp.bottomMargin = bottomMargin;
                    ccSubtitleView.setLayoutParams(clp);
                }
            }
        }
    }

    private void updatePipOverlay() {
        if (pipBox == null || pipVideoContainer == null || list == null || list.isEmpty()) return;
        Channel pip = Channel.pipChannel;
        Channel current = (index >= 0 && index < list.size()) ? list.get(index) : null;
        updateTopBarHighlightColors();
        // Si no hay PiP o el PiP es el mismo canal que ya está en pantalla principal, ocultamos el recuadro en el reproductor
        if (pip == null || (current != null && pip.url.equals(current.url))) {
            PipController.detachFromContainer(pipVideoContainer);
            pipBox.setVisibility(View.GONE);
            updatePipAndCcPositions();
            return;
        }
        if (pipTitle != null) pipTitle.setText(pip.name);
        if (pipHint != null) {
            pipHint.setText(I18n.tr("pip_hint_video"));
            pipHint.setVisibility(pipBox.hasFocus() ? View.VISIBLE : View.GONE);
        }
        pipBox.setVisibility(View.VISIBLE);
        updatePipAndCcPositions();
        // En el reproductor de vídeo, el PiP se mantiene silenciado (muted = true) sin desconectar el MediaPlayer
        PipController.attach(this, pipVideoContainer, pip, true);
    }

    /**
     * Al presionar el botón PiP en el reproductor:
     * - Si ya hay un PiP activo debajo viendo otra transmisión, cierra el PiP y mantiene la transmisión actual.
     * - Si no hay PiP activo, manda la transmisión actual a PiP y regresa al menú.
     */
    private void openPipAndReturnToMenu() {
        if (list == null || index < 0 || index >= list.size()) return;
        Channel current = list.get(index);
        Channel oldPip = Channel.pipChannel;
        if (oldPip != null && !oldPip.url.equals(current.url)) {
            Channel.pipChannel = null;
            if (pipVideoContainer != null) PipController.detachFromContainer(pipVideoContainer);
            PipController.stopAndRelease();
            if (pipBox != null) {
                pipBox.clearFocus();
                pipBox.setVisibility(View.GONE);
            }
            updatePipAndCcPositions();
            updateTopBarHighlightColors();
            rescheduleOsdHide();
            return;
        }
        userLeavingWithAutoPip = true;
        Channel.pipChannel = current;
        animateExitToPip(current);
    }

    private void exitToMenuWithAutoPip() {
        if (exitingToPip) return;
        Channel handoffChannel = null;
        if (!failed && list != null && index >= 0 && index < list.size()) {
            boolean autoPip = prefs == null || prefs.getBoolean("auto_pip", true);
            if (autoPip && Channel.pipChannel == null) {
                Channel cur = list.get(index);
                Channel.pipChannel = cur;
                handoffChannel = cur;
            }
        }
        if (Channel.pipChannel != null) {
            MainActivity.lastAutoPipExitElapsedMs = SystemClock.elapsedRealtime();
        }
        userLeavingWithAutoPip = true;
        if (handoffChannel != null) {
            animateExitToPip(handoffChannel);
        } else {
            finish();
        }
    }

    /** Anima el video desde pantalla completa hasta la posición y tamaño del PiP antes de regresar al menú. */
    private void animateExitToPip(final Channel current) {
        if (exitingToPip) return;
        exitingToPip = true;
        ui.removeCallbacks(hideOsd);
        setOsdVisible(false);
        if (sidePanel != null) sidePanel.setVisibility(View.GONE);
        if (sideCloseHint != null) sideCloseHint.setVisibility(View.GONE);
        if (ccSubtitleView != null) ccSubtitleView.setVisibility(View.GONE);
        if (bigPlayBtn != null) bigPlayBtn.setVisibility(View.GONE);
        if (progress != null) progress.setVisibility(View.GONE);
        CustomToast.dismissPersistent();

        float rw = root != null ? root.getWidth() : 0;
        float rh = root != null ? root.getHeight() : 0;
        if (videoContainer != null && rw > 0 && rh > 0 && activePlayer != null && mainTextureView != null) {
            float d = getResources().getDisplayMetrics().density;
            float pipW = getResources().getDimensionPixelSize(R.dimen.pip_w);
            float pipH = getResources().getDimensionPixelSize(R.dimen.pip_h);
            float marginEnd = getResources().getDimensionPixelSize(R.dimen.screen_pad_h);
            float marginBottom = (getResources().getConfiguration().smallestScreenWidthDp >= 540 ? 36f : 32f) * d;
            float targetCx = rw - marginEnd - pipW * 0.5f;
            float targetCy = rh - marginBottom - pipH * 0.5f;
            float tx = targetCx - rw * 0.5f;
            float ty = targetCy - rh * 0.5f;
            float sx = pipW / rw;
            float sy = pipH / rh;
            videoContainer.animate()
                    .translationX(tx)
                    .translationY(ty)
                    .scaleX(sx)
                    .scaleY(sy)
                    .setDuration(200L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .withEndAction(() -> {
                        handoffCurrentToPip(current, false);
                        finish();
                        overridePendingTransition(0, 0);
                    })
                    .start();
            return;
        }
        handoffCurrentToPip(current, false);
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    public void onBackPressed() {
        exitToMenuWithAutoPip();
    }

    private void swapPipWithMain() {
        Channel pip = Channel.pipChannel;
        if (pip == null || list == null || list.isEmpty()) return;
        Channel current = list.get(index);
        if (pip.url.equals(current.url)) {
            rescheduleOsdHide();
            return;
        }
        int newIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).url.equals(pip.url)) {
                newIdx = i;
                break;
            }
        }
        if (newIdx < 0) {
            list.add(pip);
            if (sideAdapter != null) sideAdapter.notifyDataSetChanged();
            newIdx = list.size() - 1;
        }
        boolean keepPipFocused = pipBox != null && pipBox.hasFocus();
        Channel.pipChannel = current;
        index = newIdx;

        // Intercambio instantáneo sin reconectar ninguno de los dos canales si ambos MediaPlayer están vivos
        if (!failed && activePlayer != null && mainTextureView != null && PipController.canAdopt(pip.url)) {
            PipController.Session adopted = PipController.swapWithPlayer(
                    current.url, activePlayer, mainSurfaceTexture, mainSurface, mainTextureView, mainPrepared, true);
            activePlayer = null;
            mainSurfaceTexture = null;
            mainSurface = null;
            mainTextureView = null;
            mainPrepared = false;
            if (adopted != null) {
                playAdopted(pip, adopted);
                if (keepPipFocused && pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                    pipBox.requestFocus();
                    pipBox.post(pipBox::requestFocus);
                }
                return;
            }
        }

        play();
        if (keepPipFocused && pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
            pipBox.requestFocus();
            pipBox.post(pipBox::requestFocus);
        }
    }

    private void closePip() {
        pipDismissCooldownUntil = SystemClock.elapsedRealtime() + PIP_CLOSE_COOLDOWN_MS;
        Channel.pipChannel = null;
        PipController.stopAndRelease();
        if (pipBox != null) {
            pipBox.clearFocus();
            pipBox.setVisibility(View.GONE);
        }
        updatePipAndCcPositions();
        updateTopBarHighlightColors();
        // Damos un respiro tras cerrar el PiP con OK sostenido para que el reproductor no parpadee mostrando/ocultando el OSD
        ui.removeCallbacks(hideOsd);
        setOsdVisible(false);
    }

    // ---------------------------------------------------------------- Audio Language & Subtitles / Closed Captions (CC)

    private void discoverTracks(MediaPlayer mp) {
        audioTracks.clear();
        ccTracks.clear();
        if (mp != null) {
            try {
                MediaPlayer.TrackInfo[] tracks = mp.getTrackInfo();
                if (tracks != null) {
                    int audioNum = 1;
                    int ccNum = 1;
                    for (int i = 0; i < tracks.length; i++) {
                        MediaPlayer.TrackInfo t = tracks[i];
                        if (t == null) continue;
                        int type = t.getTrackType();
                        String lang = "";
                        try { lang = t.getLanguage(); } catch (Throwable ignored) { }
                        if (lang != null) lang = lang.trim();
                        boolean hasLangCode = lang != null && !lang.isEmpty() && !"und".equalsIgnoreCase(lang);

                        if (type == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) {
                            String lbl = hasLangCode
                                    ? formatLanguageDisplay(lang)
                                    : (I18n.tr("audio_lang_btn") + " " + audioNum);
                            audioTracks.add(new MediaTrackItem(i, lbl));
                            audioNum++;
                        } else if (type == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_TIMEDTEXT
                                || type == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE
                                || type == 4) {
                            String lbl = hasLangCode
                                    ? formatLanguageDisplay(lang)
                                    : (I18n.tr("cc_track") + ccNum);
                            ccTracks.add(new MediaTrackItem(i, lbl));
                            ccNum++;
                        }
                    }
                }
            } catch (Throwable ignored) { }
        }

        // Si la configuración global tiene CC activado por defecto y el canal tiene pistas reales de subtítulos
        if (!ccDefaultAppliedForChannel && !ccTracks.isEmpty()) {
            ccDefaultAppliedForChannel = true;
            if (prefs != null && prefs.getBoolean("cc_default_on", false)) {
                MediaTrackItem firstCc = ccTracks.get(0);
                selectedCcTrackIndex = firstCc.trackIndex;
                try {
                    if (mp != null) mp.selectTrack(firstCc.trackIndex);
                } catch (Throwable ignored) { }
            }
        }

        updateAudioAndCcButtons();
    }

    private static String formatLanguageDisplay(String code) {
        if (code == null || code.trim().isEmpty()) return "";
        String clean = code.trim();
        try {
            Locale loc = new Locale(clean);
            String disp = loc.getDisplayLanguage(new Locale(I18n.currentLang()));
            if (disp != null && !disp.isEmpty() && !disp.equalsIgnoreCase(clean)) {
                return Character.toUpperCase(disp.charAt(0)) + disp.substring(1) + " (" + clean.toUpperCase(Locale.ROOT) + ")";
            }
        } catch (Throwable ignored) { }
        return clean.toUpperCase(Locale.ROOT);
    }

    private void updateAudioAndCcButtons() {
        boolean hasAudioChoice = audioTracks.size() > 1;
        if (audioLangBtn != null) {
            audioLangBtn.setVisibility(hasAudioChoice ? View.VISIBLE : View.GONE);
        }
        if (ccBtn != null) {
            ccBtn.setVisibility(View.VISIBLE);
        }
        if (brightnessBtn != null) {
            brightnessBtn.setNextFocusRightId(R.id.btn_zoom);
        }
        if (zoomBtn != null) {
            zoomBtn.setNextFocusLeftId(R.id.btn_brightness);
            zoomBtn.setNextFocusRightId(R.id.btn_quality);
        }
        if (qualityBtn != null) {
            qualityBtn.setNextFocusLeftId(R.id.btn_zoom);
            qualityBtn.setNextFocusRightId(R.id.btn_cc);
        }
        if (ccBtn != null) {
            ccBtn.setNextFocusLeftId(R.id.btn_quality);
            ccBtn.setNextFocusRightId(hasAudioChoice ? R.id.btn_audio_lang : View.NO_ID);
        }
        if (audioLangBtn != null) {
            audioLangBtn.setNextFocusLeftId(R.id.btn_cc);
            audioLangBtn.setNextFocusRightId(View.NO_ID);
        }
        updateTopBarHighlightColors();
    }

    private void showAudioLangDialog() {
        if (audioTracks.size() <= 1) return;
        String[] labels = new String[audioTracks.size()];
        int checked = 0;
        for (int i = 0; i < audioTracks.size(); i++) {
            MediaTrackItem t = audioTracks.get(i);
            labels[i] = t.label;
            if (t.trackIndex == selectedAudioTrackIndex) {
                checked = i;
            }
        }
        Modals.select(this, I18n.tr("audio_lang_title"), labels, checked, which -> {
                    if (which >= 0 && which < audioTracks.size()) {
                        MediaTrackItem chosen = audioTracks.get(which);
                        selectedAudioTrackIndex = chosen.trackIndex;
                        try {
                            if (activePlayer != null) activePlayer.selectTrack(chosen.trackIndex);
                        } catch (Throwable ignored) { }
                        toast(I18n.tr("audio_lang_btn") + ": " + chosen.label);
                        updateTopBarHighlightColors();
                        rescheduleOsdHide();
                    }
                });
    }

    /** CC como toggle: alterna entre apagado y la última pista usada (o la primera disponible). */
    private void onCcButtonClicked() {
        if (ccTracks.isEmpty()) {
            toast(I18n.tr("cc_unavailable"));
            rescheduleOsdHide();
            return;
        }
        try {
            if (selectedCcTrackIndex >= 0) {
                if (activePlayer != null) activePlayer.deselectTrack(selectedCcTrackIndex);
                lastCcTrackIndex = selectedCcTrackIndex;
                selectedCcTrackIndex = -1;
                if (ccSubtitleView != null) {
                    ccSubtitleView.setText("");
                    ccSubtitleView.setVisibility(View.GONE);
                }
                toast(I18n.tr("cc_off_toast"));
            } else {
                MediaTrackItem chosen = ccTracks.get(0);
                for (MediaTrackItem t : ccTracks) {
                    if (t.trackIndex == lastCcTrackIndex) { chosen = t; break; }
                }
                selectedCcTrackIndex = chosen.trackIndex;
                if (activePlayer != null) activePlayer.selectTrack(chosen.trackIndex);
                toast(I18n.tr("cc_on_toast") + (ccTracks.size() > 1 ? " · " + chosen.label : ""));
            }
        } catch (Throwable ignored) { }
        updateAudioAndCcButtons();
        updateOsdInfo();
        rescheduleOsdHide();
    }

    private void checkStreamTracks(MediaPlayer mp, Channel c) {
        try {
            int vw = 0, vh = 0;
            try {
                vw = mp.getVideoWidth();
                vh = mp.getVideoHeight();
            } catch (Throwable ignored) { }

            boolean hasVideoSize = (vw > 0 && vh > 0) || videoRendered;
            boolean hasVideoTrack = false;
            boolean hasAudioTrack = false;
            boolean hasUnknownTrack = false;
            int totalTracks = 0;

            MediaPlayer.TrackInfo[] tracks = null;
            try {
                tracks = mp.getTrackInfo();
            } catch (Throwable ignored) { }

            if (tracks != null) {
                totalTracks = tracks.length;
                for (MediaPlayer.TrackInfo t : tracks) {
                    if (t == null) continue;
                    int type = t.getTrackType();
                    if (type == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_VIDEO) {
                        hasVideoTrack = true;
                    } else if (type == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) {
                        hasAudioTrack = true;
                    } else if (type == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_UNKNOWN) {
                        hasUnknownTrack = true;
                    }
                }
            }

            boolean hasVideo = hasVideoSize || hasVideoTrack;
            boolean hlsVariantHasAudio = true;
            if (!variants.isEmpty()) {
                int vIdx = currentVariant >= 0 && currentVariant < variants.size() ? currentVariant : 0;
                Hls.Variant v = variants.get(vIdx);
                if (v.audioOnly) {
                    hasAudioTrack = true;
                }
            }

            boolean definitelyAudioOnly = !hasVideo && (hasAudioTrack || mp.isPlaying());
            boolean definitelyVideoOnly = hasVideo && totalTracks > 0 && !hasAudioTrack && !hasUnknownTrack && !hlsVariantHasAudio;

            if (definitelyAudioOnly) {
                activeQualityLabel = I18n.tr("audio_only_label");
                if (musicIcon != null) musicIcon.setVisibility(View.VISIBLE);
                updateOsdInfo();
                if (!c.isMusic()) showPartialStreamModal(true);
            } else if (definitelyVideoOnly && !c.isMusic()) {
                showPartialStreamModal(false);
            }
        } catch (Throwable ignored) { }
    }

    private void dismissPartialStreamModal() {
        if (partialStreamDialog != null) {
            try {
                if (partialStreamDialog.isShowing()) partialStreamDialog.dismiss();
            } catch (Throwable ignored) { }
            partialStreamDialog = null;
        }
    }

    private void showPartialStreamModal(final boolean audioOnly) {
        if (isFinishing()) return;
        dismissPartialStreamModal();

        Modals.Frame frame = Modals.frame(this,
                I18n.tr(audioOnly ? "audio_only_label" : "video_only_title"));
        TextView msg = new TextView(this);
        msg.setText(I18n.tr(audioOnly ? "partial_audio_modal" : "partial_video_modal"));
        msg.setTextColor(0xFFD5DBE6);
        msg.setTextSize(15);
        msg.setLineSpacing(4f, 1f);
        frame.body.addView(msg);

        // Acción alternativa a la izquierda; «Entendido» a la derecha y con el foco
        Button playerBtn = frame.addStart(I18n.tr("player_btn"));
        final Button okBtn = frame.addEnd(I18n.tr("ok_btn"));
        playerBtn.setOnClickListener(v -> {
            dismissPartialStreamModal();
            openExternal();
        });
        okBtn.setOnClickListener(v -> {
            dismissPartialStreamModal();
            if (audioOnly) {
                // Aviso persistente por si el usuario no lo leyó: se quita al cambiar de canal
                CustomToast.showPersistent(this, I18n.tr("audio_only_persist"));
            }
        });
        frame.widthPx = Modals.widthFor(this, 520);
        partialStreamDialog = frame.show();
        okBtn.requestFocus();
        okBtn.post(okBtn::requestFocus);
    }

    private void moveTopButtonFocus(int delta) {
        if (osd.getVisibility() != View.VISIBLE) {
            showOsd(true, true);
            return;
        }
        rescheduleOsdHide();
        if (navButtons == null || navButtons.length == 0) return;
        List<Button> visibleBtns = new ArrayList<>();
        for (Button b : navButtons) {
            if (b != null && b.getVisibility() == View.VISIBLE) visibleBtns.add(b);
        }
        if (visibleBtns.isEmpty()) return;
        int cur = -1;
        for (int i = 0; i < visibleBtns.size(); i++) {
            if (visibleBtns.get(i).hasFocus()) {
                cur = i;
                break;
            }
        }
        int next;
        if (cur < 0) {
            next = delta >= 0 ? 0 : visibleBtns.size() - 1;
        } else {
            next = Math.max(0, Math.min(visibleBtns.size() - 1, cur + delta));
        }
        Button target = visibleBtns.get(next);
        if (target != null) {
            target.requestFocusFromTouch();
            target.requestFocus();
        }
    }

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (!userLeavingWithAutoPip && !failed && list != null && index >= 0 && index < list.size()) {
            boolean autoPip = prefs == null || prefs.getBoolean("auto_pip", true);
            if (autoPip && Channel.pipChannel == null) {
                Channel cur = list.get(index);
                Channel.pipChannel = cur;
                handoffCurrentToPip(cur, false);
            }
        }
    }

    @Override protected void onStart() {
        super.onStart();
        userLeavingWithAutoPip = false;
        StreamChecker.paused = true;
        resumeGlobalSleepTimerIfActive();
        if (list != null && !sleepCompleted) play();
    }

    @Override protected void onStop() {
        super.onStop();
        dismissPartialStreamModal();
        CustomToast.dismissPersistent();
        stop();
        if (pipVideoContainer != null) {
            PipController.detachFromContainer(pipVideoContainer);
        }
        if (Channel.pipChannel != null) {
            // Al volver al menú principal, reactivamos el audio del PiP sin cortar la reproducción
            PipController.setMuted(false);
        }
        StreamChecker.paused = false;
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        dismissPartialStreamModal();
        ui.removeCallbacks(sleepTick);
    }

    private static String num(int i) { return String.format(Locale.ROOT, "%03d", i + 1); }

    private boolean isSideOpen() { return sidePanel != null && sidePanel.getVisibility() == View.VISIBLE; }

    private boolean isTopBarFocused() {
        if (topControls == null || topControls.getVisibility() != View.VISIBLE) return false;
        if (topControls.hasFocus()) return true;
        if (navButtons != null) {
            for (Button b : navButtons) {
                if (b != null && b.hasFocus()) return true;
            }
        }
        return false;
    }

    private void setOsdVisible(boolean visible) {
        int v = visible ? View.VISIBLE : View.GONE;
        osd.setVisibility(v);
        if (topControls != null) topControls.setVisibility(v);
        if (osdClockBox != null) osdClockBox.setVisibility(v);
        if (osdClock != null) osdClock.setVisibility(v);
        // Sin indicador de sleep bajo el reloj: el botón Sleep ya muestra los minutos restantes
        if (sleepBadge != null) sleepBadge.setVisibility(View.GONE);
        updatePipAndCcPositions();
    }

    private void play() {
        final Channel c = list.get(index);
        if (PipController.canAdopt(c.url)) {
            PipController.Session adopted = PipController.adoptIntoPlayer(c.url);
            if (adopted != null) {
                playAdopted(c, adopted);
                return;
            }
        }
        final int token = ++playToken;
        resetChannelState(c);
        error.setVisibility(View.GONE);
        progress.show();
        releaseMainPlayerOnly();
        ui.removeCallbacks(timeout);
        ui.postDelayed(timeout, LOAD_TIMEOUT_MS);
        prefs.edit().putString("last", c.url).apply();
        updateFavButton();
        updatePipOverlay();
        updateTopBarHighlightColors();
        showOsd(true, false);

        final int prefHeight = prefs.getInt("pref_quality", 0);
        new Thread(() -> {
            final List<Hls.Variant> vars = Hls.fetchVariants(c);
            ui.post(() -> {
                if (token != playToken || isFinishing()) return;
                variants = vars;
                discoverTracks(activePlayer);
                if (vars.size() == 1 && vars.get(0).audioOnly) {
                    if (c.isMusic()) {
                        activeQualityLabel = I18n.tr("audio_only_label");
                        if (musicIcon != null) musicIcon.setVisibility(View.VISIBLE);
                        updateQualityButtonDisplay();
                        updateOsdInfo();
                    }
                }
                if (!vars.isEmpty() && prefHeight > 0) {
                    Hls.PickResult pick = Hls.pickVariantWithFallback(vars, prefHeight);
                    if (pick.index >= 0) {
                        currentVariant = pick.index;
                        Hls.Variant v = vars.get(pick.index);
                        activeQualityLabel = v.label;
                        if (v.height > 0) activeQualityHeight = v.height;
                        updateQualityButtonDisplay();
                        updateOsdInfo();
                        if (!pick.exactMatch && vars.size() > 1 && v.height > 0) {
                            toast(Hls.standardQualityLabel(prefHeight, 0L, false) + I18n.tr("q_fallback_res") + v.label);
                        }
                        startUri(v.url, c);
                        return;
                    }
                }
                startUri(c.url, c);
            });
        }).start();
    }

    /** Adopta una sesión MediaPlayer + SurfaceTexture en curso desde PiP sin reconectar ni pausar. */
    private void playAdopted(final Channel c, PipController.Session adopted) {
        final int token = ++playToken;
        resetChannelState(c);
        releaseMainPlayerAndView();
        error.setVisibility(View.GONE);
        ui.removeCallbacks(timeout);

        currentStreamUrl = c.url;
        activePlayer = adopted.player;
        mainSurfaceTexture = adopted.surfaceTexture;
        mainSurface = adopted.surface;
        mainTextureView = adopted.view;
        mainPrepared = adopted.prepared;
        mountMainTextureView();
        attachPlayerListeners(activePlayer, c, token);

        prefs.edit().putString("last", c.url).apply();
        updateFavButton();
        updatePipOverlay();
        updateTopBarHighlightColors();
        showOsd(true, false);

        if (mainPrepared) {
            onPlayerReady(activePlayer, c, token);
        } else {
            progress.show();
            ui.postDelayed(timeout, LOAD_TIMEOUT_MS);
        }

        // Obtenemos variantes HLS en segundo plano solo para el menú de Calidad (sin reiniciar la emisión)
        new Thread(() -> {
            final List<Hls.Variant> vars = Hls.fetchVariants(c);
            ui.post(() -> {
                if (token != playToken || isFinishing()) return;
                variants = vars;
                discoverTracks(activePlayer);
            });
        }).start();
    }

    private void resetChannelState(Channel c) {
        failed = false;
        isPaused = false;
        videoRendered = false;
        mainVideoWidth = 0;
        mainVideoHeight = 0;
        zoomMode = ZOOM_ORIGINAL;
        updateZoomButton();
        sessionQualityHeight = Integer.MIN_VALUE;
        audioTracks.clear();
        selectedAudioTrackIndex = -1;
        ccTracks.clear();
        selectedCcTrackIndex = -1;
        ccDefaultAppliedForChannel = false;
        if (ccSubtitleView != null) {
            ccSubtitleView.setText("");
            ccSubtitleView.setVisibility(View.GONE);
        }
        lastCcTrackIndex = -1;
        updateAudioAndCcButtons();
        dismissPartialStreamModal();
        CustomToast.dismissPersistent();
        if (musicIcon != null) {
            musicIcon.setVisibility(c.isMusic() ? View.VISIBLE : View.GONE);
        }
        updatePauseButton();
        variants.clear();
        currentVariant = -1;
        activeQualityLabel = Hls.normalizeChannelQualityLabel(c.quality);
        activeQualityHeight = (activeQualityLabel != null && (activeQualityLabel.contains("480") || activeQualityLabel.contains("360") || activeQualityLabel.contains("SD"))) ? 480 : 720;
        updateQualityButtonDisplay();
    }

    private void handoffCurrentToPip(Channel current, boolean muted) {
        if (failed || current == null || activePlayer == null || mainTextureView == null) return;
        PipController.handoffFromPlayer(
                current.url, activePlayer, mainSurfaceTexture, mainSurface, mainTextureView, mainPrepared, muted);
        activePlayer = null;
        mainSurfaceTexture = null;
        mainSurface = null;
        mainTextureView = null;
        mainPrepared = false;
    }

    private void mountMainTextureView() {
        if (videoContainer == null) return;
        if (mainTextureView == null) {
            mainTextureView = new TextureView(getApplicationContext());
            mainTextureView.setFocusable(false);
            mainTextureView.setClickable(false);
        }
        mainTextureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
                if (mainSurfaceTexture != null && mainSurfaceTexture != st && mainTextureView != null) {
                    try {
                        mainTextureView.setSurfaceTexture(mainSurfaceTexture);
                        return;
                    } catch (Throwable ignored) {
                        mainSurfaceTexture = st;
                    }
                } else {
                    mainSurfaceTexture = st;
                }
                bindMainSurface(mainSurfaceTexture);
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) { }

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
                return activePlayer == null;
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture st) { }
        });

        if (mainTextureView.getParent() != videoContainer) {
            if (mainTextureView.getParent() instanceof ViewGroup) {
                ((ViewGroup) mainTextureView.getParent()).removeView(mainTextureView);
            }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER);
            videoContainer.addView(mainTextureView, 0, lp);
        }
        if (mainTextureView.isAvailable()) {
            SurfaceTexture st = mainTextureView.getSurfaceTexture();
            if (st != null && st != mainSurfaceTexture) {
                if (mainSurfaceTexture != null) {
                    try {
                        mainTextureView.setSurfaceTexture(mainSurfaceTexture);
                    } catch (Throwable ignored) {
                        mainSurfaceTexture = st;
                        bindMainSurface(st);
                    }
                } else {
                    mainSurfaceTexture = st;
                    bindMainSurface(st);
                }
            } else if (st != null && mainSurface == null) {
                bindMainSurface(st);
            }
        }
        updateVideoAspectRatio(mainVideoWidth, mainVideoHeight);
    }

    private void bindMainSurface(SurfaceTexture st) {
        if (st == null || activePlayer == null) return;
        try {
            if (mainSurface != null) {
                try { mainSurface.release(); } catch (Throwable ignored) { }
            }
            mainSurface = new Surface(st);
            activePlayer.setSurface(mainSurface);
        } catch (Throwable ignored) { }
    }

    private void cycleZoom() {
        zoomMode = (zoomMode + 1) % ZOOM_COUNT;
        updateZoomButton();
        updateVideoAspectRatio(mainVideoWidth, mainVideoHeight);
        toast(I18n.tr("zoom_btn") + ": " + zoomModeLabel(zoomMode));
        rescheduleOsdHide();
    }

    private void updateZoomButton() {
        if (zoomBtn != null) {
            zoomBtn.setText(zoomMode == ZOOM_ORIGINAL ? I18n.tr("zoom_btn") : zoomModeLabel(zoomMode));
        }
        updateTopBarHighlightColors();
    }

    private String zoomModeLabel(int mode) {
        switch (mode) {
            case ZOOM_FILL: return I18n.tr("zoom_fill");
            case ZOOM_STRETCH: return I18n.tr("zoom_stretch");
            case ZOOM_16_9: return "16:9";
            case ZOOM_4_3: return "4:3";
            case ZOOM_1_5X: return "1.5x";
            case ZOOM_2X: return "2x";
            default: return I18n.tr("zoom_original");
        }
    }

    private void updateVideoAspectRatio(int vw, int vh) {
        if (mainTextureView == null || videoContainer == null) return;
        int cw = videoContainer.getWidth();
        int ch = videoContainer.getHeight();
        int targetW = ViewGroup.LayoutParams.MATCH_PARENT;
        int targetH = ViewGroup.LayoutParams.MATCH_PARENT;
        float scale = 1f;

        if (cw > 0 && ch > 0) {
            float boxRatio = (float) cw / (float) ch;
            float baseRatio = (vw > 0 && vh > 0) ? ((float) vw / (float) vh) : boxRatio;
            if (zoomMode == ZOOM_STRETCH) {
                targetW = cw;
                targetH = ch;
            } else {
                float ratio = baseRatio;
                if (zoomMode == ZOOM_16_9) ratio = 16f / 9f;
                else if (zoomMode == ZOOM_4_3) ratio = 4f / 3f;

                if (ratio > boxRatio) {
                    targetW = cw;
                    targetH = Math.max(1, Math.round(cw / ratio));
                } else {
                    targetH = ch;
                    targetW = Math.max(1, Math.round(ch * ratio));
                }

                if (zoomMode == ZOOM_FILL) {
                    scale = Math.max((float) cw / targetW, (float) ch / targetH);
                } else if (zoomMode == ZOOM_1_5X) {
                    scale = 1.5f;
                } else if (zoomMode == ZOOM_2X) {
                    scale = 2.0f;
                }
            }
        }
        ViewGroup.LayoutParams cur = mainTextureView.getLayoutParams();
        if (cur instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams flp = (FrameLayout.LayoutParams) cur;
            if (flp.width != targetW || flp.height != targetH || flp.gravity != Gravity.CENTER) {
                flp.width = targetW;
                flp.height = targetH;
                flp.gravity = Gravity.CENTER;
                mainTextureView.setLayoutParams(flp);
            }
        } else {
            mainTextureView.setLayoutParams(new FrameLayout.LayoutParams(targetW, targetH, Gravity.CENTER));
        }
        mainTextureView.setScaleX(scale);
        mainTextureView.setScaleY(scale);
    }

    private void attachPlayerListeners(final MediaPlayer mp, final Channel c, final int token) {
        if (mp == null) return;
        mp.setOnPreparedListener(m -> {
            if (token != playToken || m != activePlayer || isFinishing()) return;
            onPlayerReady(m, c, token);
        });
        mp.setOnTimedTextListener((m, text) -> {
            if (ccSubtitleView == null || token != playToken) return;
            if (selectedCcTrackIndex < 0 || text == null || text.getText() == null || text.getText().trim().isEmpty()) {
                ccSubtitleView.setText("");
                ccSubtitleView.setVisibility(View.GONE);
            } else {
                ccSubtitleView.setText(text.getText().trim());
                ccSubtitleView.setVisibility(View.VISIBLE);
                updatePipAndCcPositions();
            }
        });
        mp.setOnVideoSizeChangedListener((m, w, h) -> {
            if (h > 0 && token == playToken) {
                videoRendered = true;
                mainVideoWidth = w;
                mainVideoHeight = h;
                updateVideoAspectRatio(w, h);
                activeQualityHeight = h;
                if (sessionQualityHeight == Integer.MIN_VALUE && currentVariant < 0) {
                    activeQualityLabel = Hls.standardQualityLabel(h, 0L, false);
                }
                if (musicIcon != null) musicIcon.setVisibility(View.GONE);
                dismissPartialStreamModal();
                discoverTracks(m);
                updateQualityButtonDisplay();
                updateOsdInfo();
            }
        });
        mp.setOnInfoListener((m, what, extra) -> {
            if (token != playToken) return false;
            if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
                progress.show();
            } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END) {
                progress.hideGracefully();
            } else if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                videoRendered = true;
                progress.hideGracefully();
                if (musicIcon != null) musicIcon.setVisibility(View.GONE);
                dismissPartialStreamModal();
                CustomToast.dismissPersistent();
                discoverTracks(m);
            } else if (what == MediaPlayer.MEDIA_INFO_METADATA_UPDATE
                    || what == MediaPlayer.MEDIA_INFO_SUBTITLE_TIMED_OUT) {
                discoverTracks(m);
            }
            return false;
        });
        mp.setOnErrorListener((m, what, extra) -> {
            if (token != playToken || m != activePlayer) return true;
            if (currentVariant >= 0 && variants.size() > 1) {
                String failedLabel = variants.get(currentVariant).label;
                currentVariant = -1;
                sessionQualityHeight = Integer.MIN_VALUE;
                activeQualityLabel = I18n.tr("opt_q_auto");
                updateOsdInfo();
                updateTopBarHighlightColors();
                toast(failedLabel + I18n.tr("q_fallback_auto"));
                startUri(c.url, c);
                return true;
            }
            showError(I18n.tr("play_err") + " (" + what + "/" + extra + ").");
            return true;
        });
        mp.setOnCompletionListener(m -> {
            if (token != playToken || m != activePlayer) return;
            showError(I18n.tr("stream_ended"));
        });
    }

    private void onPlayerReady(final MediaPlayer mp, final Channel c, final int token) {
        mainPrepared = true;
        isPaused = false;
        updatePauseButton();
        applyPlayerVolume();
        ui.removeCallbacks(timeout);
        progress.hideGracefully();
        StreamChecker.get(this).mark(c.url, true);
        try {
            if (!mp.isPlaying()) mp.start();
        } catch (Throwable ignored) { }
        int vw = 0, vh = 0;
        try {
            vw = mp.getVideoWidth();
            vh = mp.getVideoHeight();
        } catch (Throwable ignored) { }
        if (vw > 0 && vh > 0) {
            videoRendered = true;
            mainVideoWidth = vw;
            mainVideoHeight = vh;
            updateVideoAspectRatio(vw, vh);
            activeQualityHeight = vh;
            if (sessionQualityHeight == Integer.MIN_VALUE && currentVariant < 0) {
                activeQualityLabel = Hls.standardQualityLabel(vh, 0L, false);
            }
            if (musicIcon != null) musicIcon.setVisibility(View.GONE);
            updateQualityButtonDisplay();
            updateOsdInfo();
        }
        discoverTracks(mp);
        ui.postDelayed(() -> {
            if (token != playToken || isFinishing() || failed || activePlayer != mp) return;
            discoverTracks(mp);
        }, 2200);
        ui.postDelayed(() -> {
            if (token != playToken || isFinishing() || failed || activePlayer != mp) return;
            discoverTracks(mp);
            checkStreamTracks(mp, c);
        }, 5500);
    }

    private void startUri(String url, Channel c) {
        currentStreamUrl = url;
        releaseMainPlayerOnly();
        isPaused = false;
        videoRendered = false;
        mainPrepared = false;
        updatePauseButton();
        mountMainTextureView();
        final int token = playToken;
        try {
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            activePlayer = mp;
            attachPlayerListeners(mp, c, token);
            if (mainSurfaceTexture != null) {
                bindMainSurface(mainSurfaceTexture);
            }
            mp.setDataSource(this, Uri.parse(url), c.headers());
            mp.prepareAsync();
        } catch (Throwable t) {
            showError(I18n.tr("play_err") + ".");
        }
    }

    private void releaseMainPlayerOnly() {
        mainPrepared = false;
        if (activePlayer != null) {
            try { activePlayer.setSurface(null); } catch (Throwable ignored) { }
            try { activePlayer.stop(); } catch (Throwable ignored) { }
            try { activePlayer.release(); } catch (Throwable ignored) { }
            activePlayer = null;
        }
        if (mainSurface != null) {
            try { mainSurface.release(); } catch (Throwable ignored) { }
            mainSurface = null;
        }
    }

    private void releaseMainPlayerAndView() {
        releaseMainPlayerOnly();
        if (mainTextureView != null && mainTextureView.getParent() instanceof ViewGroup) {
            ((ViewGroup) mainTextureView.getParent()).removeView(mainTextureView);
        }
        mainTextureView = null;
        if (mainSurfaceTexture != null) {
            try { mainSurfaceTexture.release(); } catch (Throwable ignored) { }
            mainSurfaceTexture = null;
        }
    }

    private void togglePause() {
        if (failed || list == null || list.isEmpty()) return;
        Channel c = list.get(index);
        if (!isPaused) {
            try {
                if (activePlayer != null && activePlayer.isPlaying()) {
                    activePlayer.pause();
                }
                isPaused = true;
                ui.removeCallbacks(timeout);
            } catch (Throwable t) {
                isPaused = true;
            }
            updatePauseButton();
            updateOsdInfo();
            showOsd(false, false);
            if (bigPlayBtn != null) {
                bigPlayBtn.requestFocus();
                bigPlayBtn.post(bigPlayBtn::requestFocus);
            }
        } else {
            isPaused = false;
            try {
                if (activePlayer != null && mainPrepared) {
                    activePlayer.start();
                } else {
                    startUri(currentStreamUrl.isEmpty() ? c.url : currentStreamUrl, c);
                }
                ui.postDelayed(() -> {
                    if (!isPaused && !failed && (activePlayer == null || !activePlayer.isPlaying())) {
                        startUri(currentStreamUrl.isEmpty() ? c.url : currentStreamUrl, c);
                    }
                }, 700);
            } catch (Throwable t) {
                startUri(currentStreamUrl.isEmpty() ? c.url : currentStreamUrl, c);
            }
            updatePauseButton();
            updateOsdInfo();
            rescheduleOsdHide();
        }
    }

    private void updatePauseButton() {
        if (pauseBtn != null) {
            pauseBtn.setText(I18n.tr(isPaused ? "resume_btn" : "pause_btn"));
            pauseBtn.setCompoundDrawablesWithIntrinsicBounds(
                    isPaused ? R.drawable.ic_play : R.drawable.ic_pause, 0, 0, 0);
        }
        if (bigPlayBtn != null) {
            bigPlayBtn.setVisibility(isPaused && !failed ? View.VISIBLE : View.GONE);
        }
        updateTopBarHighlightColors();
    }

    private void stop() {
        playToken++;
        isPaused = false;
        videoRendered = false;
        updatePauseButton();
        ui.removeCallbacks(timeout);
        releaseMainPlayerAndView();
    }

    private void zap(int delta) {
        index = (index + delta + list.size()) % list.size();
        play();
    }

    private void showError(String msg) {
        ui.removeCallbacks(timeout);
        failed = true;
        isPaused = false;
        updatePauseButton();
        dismissPartialStreamModal();
        if (musicIcon != null) musicIcon.setVisibility(View.GONE);
        StreamChecker.get(this).mark(list.get(index).url, false);
        releaseMainPlayerOnly();
        progress.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
        showOsd(false, false);
        showPlaybackErrorModal(msg);
    }

    private void showPlaybackErrorModal(final String msg) {
        if (isFinishing()) return;
        dismissPartialStreamModal();

        final String title = I18n.tr("play_err_title");
        Modals.Frame frame = Modals.frame(this, title);
        TextView body = new TextView(this);
        body.setText(msg + "\n\n" + I18n.tr("play_err_modal_hint"));
        body.setTextColor(0xFFD5DBE6);
        body.setTextSize(15);
        body.setLineSpacing(4f, 1f);
        frame.body.addView(body);

        // Acción alternativa a la izquierda; OK a la derecha y con el foco
        Button playerBtn = frame.addStart(I18n.tr("player_btn"));
        final Button okBtn = frame.addEnd(I18n.tr("ok_btn"));
        final boolean[] openedExternal = { false };
        final String persistMsg = title + " · " + msg;
        playerBtn.setOnClickListener(v -> {
            openedExternal[0] = true;
            dismissPartialStreamModal();
            openExternal();
        });
        okBtn.setOnClickListener(v -> {
            dismissPartialStreamModal();
            CustomToast.showPersistent(this, persistMsg);
        });
        frame.widthPx = Modals.widthFor(this, 520);
        AlertDialog dlg = frame.show();
        dlg.setOnCancelListener(d -> {
            if (!openedExternal[0] && failed && !isFinishing()) {
                CustomToast.showPersistent(this, persistMsg);
            }
        });
        partialStreamDialog = dlg;
        okBtn.requestFocus();
        okBtn.post(okBtn::requestFocus);
    }

    private void updateFavButton() {
        if (favBtn == null || list == null || index < 0 || index >= list.size()) return;
        favBtn.setText(I18n.tr("fav_btn"));
        updateTopBarHighlightColors();
    }

    private void toggleCurrentFav() {
        if (list == null || index < 0 || index >= list.size()) return;
        Channel c = list.get(index);
        if (favs.remove(c.url)) {
            toast(I18n.tr("fav_removed") + c.name);
        } else {
            favs.add(c.url);
            toast(I18n.tr("fav_added") + c.name);
        }
        prefs.edit().putStringSet("favs", new HashSet<>(favs)).apply();
        updateFavButton();
        updateOsdInfo();
        if (sideAdapter != null) sideAdapter.notifyDataSetChanged();
        rescheduleOsdHide();
    }

    // ---------------------------------------------------------------- internal brightness (100 - 50 - 25 - 10 - 0, affects PiP too)

    private void cycleBrightness() {
        brightnessIdx = (brightnessIdx + 1) % BRIGHTNESS_LEVELS.length;
        prefs.edit().putInt("player_brightness", BRIGHTNESS_LEVELS[brightnessIdx]).apply();
        applyBrightnessLevel(true);
        updateOsdInfo();
        rescheduleOsdHide();
    }

    private void applyBrightnessLevel(boolean notify) {
        int pct = BRIGHTNESS_LEVELS[brightnessIdx];
        if (brightnessBtn != null) brightnessBtn.setText(pct + "%");
        float effectiveBrightness = (pct / 100.0f) * currentVolumeFactor;
        float overlayAlpha = Math.max(0f, Math.min(1f, 1.0f - effectiveBrightness));
        if (brightnessOverlay != null) brightnessOverlay.setAlpha(overlayAlpha);
        // El brillo afecta también al PiP
        if (pipBrightnessOverlay != null) pipBrightnessOverlay.setAlpha(overlayAlpha);
        updateTopBarHighlightColors();
        if (notify) {
            toast(I18n.tr("brightness_word") + ": " + pct + "%");
        }
    }

    // ---------------------------------------------------------------- global & incrementable sleep timer

    private void resumeGlobalSleepTimerIfActive() {
        ui.removeCallbacks(sleepTick);
        if (globalSleepEndElapsedMs > 0L) {
            long rem = globalSleepEndElapsedMs - SystemClock.elapsedRealtime();
            if (rem > 0L) {
                currentVolumeFactor = computeSleepVolumeFactor(rem);
                applyPlayerVolume();
                applyBrightnessLevel(false);
                updateSleepBadge(rem);
                updateTopBarHighlightColors();
                ui.postDelayed(sleepTick, 1000L);
                return;
            } else {
                globalSleepEndElapsedMs = 0L;
                globalSleepMinutes = 0;
            }
        }
        currentVolumeFactor = 1.0f;
        applyBrightnessLevel(false);
        if (sleepBadge != null) sleepBadge.setVisibility(View.GONE);
        if (sleepBtn != null) sleepBtn.setText(I18n.tr("sleep_btn"));
        updateTopBarHighlightColors();
    }

    private void cycleSleepTimer() {
        int curIdx = 0;
        for (int i = 0; i < SLEEP_OPTIONS_MIN.length; i++) {
            if (SLEEP_OPTIONS_MIN[i] == globalSleepMinutes) {
                curIdx = i;
                break;
            }
        }
        int nextIdx = (curIdx + 1) % SLEEP_OPTIONS_MIN.length;
        setSleepTimer(SLEEP_OPTIONS_MIN[nextIdx]);
        rescheduleOsdHide();
    }

    private void setSleepTimer(int minutes) {
        ui.removeCallbacks(sleepTick);
        globalSleepMinutes = minutes;
        sleepCompleted = false;
        if (sleepBlackout != null) sleepBlackout.setVisibility(View.GONE);
        currentVolumeFactor = 1.0f;
        applyPlayerVolume();
        applyBrightnessLevel(false);

        if (minutes <= 0) {
            globalSleepEndElapsedMs = 0L;
            if (sleepBadge != null) sleepBadge.setVisibility(View.GONE);
            if (sleepBtn != null) sleepBtn.setText(I18n.tr("sleep_btn"));
            updateTopBarHighlightColors();
            toast(I18n.tr("sleep_off_toast"));
            return;
        }
        globalSleepEndElapsedMs = SystemClock.elapsedRealtime() + minutes * 60_000L;
        if (sleepBtn != null) sleepBtn.setText(minutes + " min");
        updateSleepBadge(minutes * 60_000L);
        updateTopBarHighlightColors();
        ui.postDelayed(sleepTick, 1000L);
        toast(I18n.tr("sleep_on_toast") + minutes + " min");
    }

    private void updateSleepBadge(long remainingMs) {
        if (sleepBadge == null) return;
        long totalMin = Math.max(1L, (remainingMs + 59_999L) / 60_000L);
        int volPct = Math.round(currentVolumeFactor * 100f);
        String text = totalMin + " min";
        if (volPct < 100) text += " · Vol " + volPct + "%";
        sleepBadge.setText(text);
        if (sleepBtn != null) sleepBtn.setText(totalMin + " min");
        sleepBadge.setVisibility(View.GONE);
    }

    private void applyPlayerVolume() {
        if (activePlayer != null) {
            try {
                activePlayer.setVolume(currentVolumeFactor, currentVolumeFactor);
            } catch (Throwable ignored) { }
        }
    }

    private void triggerSleepStandby() {
        sleepCompleted = true;
        globalSleepEndElapsedMs = 0L;
        globalSleepMinutes = 0;
        currentVolumeFactor = 0.0f;
        applyPlayerVolume();
        ui.removeCallbacks(sleepTick);
        ui.removeCallbacks(hideOsd);
        if (sleepBadge != null) sleepBadge.setVisibility(View.GONE);
        if (sleepBtn != null) sleepBtn.setText(I18n.tr("sleep_btn"));
        updateTopBarHighlightColors();
        setOsdVisible(false);
        if (isSideOpen()) hideSide();
        stop();
        PipController.stopAndRelease();
        if (sleepBlackout != null) {
            sleepBlackout.setVisibility(View.VISIBLE);
            sleepBlackout.requestFocus();
        }
    }

    private void wakeFromSleepStandby() {
        if (!sleepCompleted) return;
        sleepCompleted = false;
        currentVolumeFactor = 1.0f;
        applyBrightnessLevel(false);
        if (sleepBlackout != null) sleepBlackout.setVisibility(View.GONE);
        play();
    }

    // ---------------------------------------------------------------- OSD and dialogs

    private void updateOsdInfo() {
        Channel c = list.get(index);
        String info = (favs.contains(c.url) ? "★  ·  " : "") + c.groupLabel();
        if (isPaused) info += "  ·  " + I18n.tr("paused_label");
        if (activeQualityLabel != null && !activeQualityLabel.isEmpty()) info += "  ·  " + activeQualityLabel;
        if (variants.size() > 1) info += "  (" + variants.size() + I18n.tr("qualities_word") + ")";
        if (selectedCcTrackIndex >= 0) info += "  ·  CC";
        if (BRIGHTNESS_LEVELS[brightnessIdx] < 100) {
            info += "  ·  " + I18n.tr("brightness_word") + " " + BRIGHTNESS_LEVELS[brightnessIdx] + "%";
        }
        osdInfo.setText(info);
    }

    private void showOsd(boolean autoHide, boolean focusBackBtn) {
        if (SystemClock.elapsedRealtime() < pipDismissCooldownUntil) {
            return;
        }
        Channel c = list.get(index);
        osdNum.setText(num(index));
        osdName.setText(c.name);
        updateFavButton();
        updatePauseButton();
        updateOsdInfo();
        ImageLoader.get(this).load(c.logo, osdLogo, null);
        setOsdVisible(true);
        if (focusBackBtn && backBtn != null) {
            backBtn.requestFocus();
            backBtn.post(backBtn::requestFocus);
        }
        ui.removeCallbacks(hideOsd);
        if (autoHide && !isPaused) ui.postDelayed(hideOsd, OSD_MS);
    }

    private void rescheduleOsdHide() {
        if (osd != null && osd.getVisibility() == View.VISIBLE) {
            ui.removeCallbacks(hideOsd);
            if (!isPaused) ui.postDelayed(hideOsd, OSD_MS);
        }
    }

    private void showPlayerOptionsDialog() {
        Channel c = list.get(index);
        boolean isFav = favs.contains(c.url);
        String sleepLabel = globalSleepMinutes > 0
                ? I18n.tr("p_opt_sleep_active") + " (" + globalSleepMinutes + " min)"
                : I18n.tr("p_opt_sleep");
        List<String> actionList = new ArrayList<>();
        actionList.add(I18n.tr(isPaused ? "resume_btn" : "pause_btn"));
        actionList.add(I18n.tr("pip_btn"));
        actionList.add(I18n.tr("p_opt_quality") + " (" + (activeQualityLabel == null || activeQualityLabel.isEmpty() ? I18n.tr("opt_q_auto") : activeQualityLabel) + ")");
        actionList.add(I18n.tr("cc_title"));
        actionList.add(sleepLabel);
        actionList.add(I18n.tr("p_opt_brightness") + " (" + BRIGHTNESS_LEVELS[brightnessIdx] + "%)");
        actionList.add(isFav ? I18n.tr("p_opt_fav_remove") : I18n.tr("p_opt_fav_add"));

        Modals.select(this, c.name, actionList, -1, which -> {
                    switch (which) {
                        case 0: togglePause(); break;
                        case 1: openPipAndReturnToMenu(); break;
                        case 2: showQualityDialog(); break;
                        case 3: onCcButtonClicked(); break;
                        case 4: cycleSleepTimer(); break;
                        case 5: cycleBrightness(); break;
                        case 6: toggleCurrentFav(); break;
                    }
                });
    }

    /**
     * Incrementa / cicla la calidad de vídeo durante la visita actual al canal.
     * Quita el título del canal sobre calidad, usa ícono HD o SD según la resolución,
     * y persiste solo durante la visita actual sin alterar la preferencia global.
     */
    private void showQualityDialog() {
        final int[] stdHeights = { 0, 2160, 1440, 1080, 720, 480, 360 };
        final String[] stdLabels = {
            I18n.tr("opt_q_auto"),
            I18n.tr("opt_q_2160"),
            I18n.tr("opt_q_1440"),
            I18n.tr("opt_q_1080"),
            I18n.tr("opt_q_720"),
            I18n.tr("opt_q_480"),
            I18n.tr("opt_q_360")
        };

        final List<Integer> choiceHeights = new ArrayList<>();
        final List<String> choiceLabels = new ArrayList<>();
        choiceHeights.add(0);
        choiceLabels.add(stdLabels[0]);

        Set<Integer> availableBuckets = new HashSet<>();
        boolean hasAudioOnly = false;
        for (Hls.Variant v : variants) {
            if (v.audioOnly) {
                hasAudioOnly = true;
                continue;
            }
            int h = v.height > 0 ? v.height : Hls.estimateHeightFromBandwidth(v.bandwidth);
            if (h >= 2160) availableBuckets.add(2160);
            else if (h >= 1440) availableBuckets.add(1440);
            else if (h >= 1080) availableBuckets.add(1080);
            else if (h >= 720) availableBuckets.add(720);
            else if (h >= 480) availableBuckets.add(480);
            else if (h > 0) availableBuckets.add(360);
        }

        boolean filterByAvailable = availableBuckets.size() > 1;
        for (int i = 1; i < stdHeights.length; i++) {
            if (!filterByAvailable || availableBuckets.contains(stdHeights[i])) {
                choiceHeights.add(stdHeights[i]);
                choiceLabels.add(stdLabels[i]);
            }
        }
        if (hasAudioOnly) {
            choiceHeights.add(-1);
            choiceLabels.add(I18n.tr("audio_only_label"));
        }

        int activePref = sessionQualityHeight != Integer.MIN_VALUE
                ? sessionQualityHeight
                : prefs.getInt("pref_quality", 0);
        int curIdx = 0;
        if (activePref == -1 || (currentVariant >= 0 && currentVariant < variants.size() && variants.get(currentVariant).audioOnly)) {
            curIdx = choiceHeights.indexOf(-1);
            if (curIdx < 0) curIdx = 0;
        } else {
            for (int i = 0; i < choiceHeights.size(); i++) {
                if (choiceHeights.get(i) == activePref) {
                    curIdx = i;
                    break;
                }
            }
        }

        final int current = curIdx;
        Modals.select(this, I18n.tr("p_opt_quality"), choiceLabels, curIdx, pos -> {
            if (pos == current || pos < 0 || pos >= choiceHeights.size()) {
                rescheduleOsdHide();
                return;
            }
            applyQualityChoice(choiceHeights.get(pos), choiceLabels.get(pos));
        });
    }

    private void applyQualityChoice(int targetH, String targetLabel) {
        final Channel c = list.get(index);
        sessionQualityHeight = targetH;

        if (targetH == 0) {
            currentVariant = -1;
            activeQualityLabel = I18n.tr("opt_q_auto");
            activeQualityHeight = 720;
            updateQualityButtonDisplay();
            updateOsdInfo();
            toast(I18n.tr("p_opt_quality") + ": " + activeQualityLabel);
            progress.show();
            startUri(c.url, c);
        } else if (targetH == -1) {
            for (int i = 0; i < variants.size(); i++) {
                if (variants.get(i).audioOnly) {
                    currentVariant = i;
                    activeQualityLabel = I18n.tr("audio_only_label");
                    activeQualityHeight = 360;
                    updateQualityButtonDisplay();
                    updateOsdInfo();
                    toast(I18n.tr("p_opt_quality") + ": " + activeQualityLabel);
                    progress.show();
                    startUri(variants.get(i).url, c);
                    break;
                }
            }
        } else {
            activeQualityHeight = targetH;
            if (!variants.isEmpty()) {
                Hls.PickResult pick = Hls.pickVariantWithFallback(variants, targetH);
                if (pick.index >= 0) {
                    currentVariant = pick.index;
                    Hls.Variant v = variants.get(pick.index);
                    activeQualityLabel = v.label;
                    if (v.height > 0) activeQualityHeight = v.height;
                    updateQualityButtonDisplay();
                    updateOsdInfo();
                    toast(I18n.tr("p_opt_quality") + ": " + activeQualityLabel);
                    progress.show();
                    startUri(v.url, c);
                    showOsd(true, false);
                    return;
                }
            }
            activeQualityLabel = targetLabel;
            updateQualityButtonDisplay();
            updateOsdInfo();
            toast(I18n.tr("p_opt_quality") + ": " + activeQualityLabel);
            progress.show();
            startUri(c.url, c);
        }
        showOsd(true, false);
    }

    private void showSide() {
        setOsdVisible(false);
        if (sidePanel != null) sidePanel.setVisibility(View.VISIBLE);
        if (sideCloseHint != null) sideCloseHint.setVisibility(View.VISIBLE);
        side.setItemChecked(index, true);
        side.setSelection(index);
        side.requestFocus();
        side.post(() -> {
            side.requestFocusFromTouch();
            side.requestFocus();
            side.setSelection(index);
            if (sideAdapter != null) sideAdapter.notifyDataSetChanged();
        });
    }

    private void hideSide() {
        if (sidePanel != null) sidePanel.setVisibility(View.GONE);
        if (sideCloseHint != null) sideCloseHint.setVisibility(View.GONE);
    }

    private void openExternal() {
        Channel c = list.get(index);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Uri.parse(c.url), "video/*");
        i.putExtra("title", c.name);
        try {
            startActivity(Intent.createChooser(i, I18n.tr("open_with")));
        } catch (ActivityNotFoundException e) {
            toast(I18n.tr("no_ext_player"));
        }
    }

    private void activateTopSelectorOrToggleOsd() {
        if (SystemClock.elapsedRealtime() < pipDismissCooldownUntil) {
            return;
        }
        if (isPaused) {
            togglePause();
        } else if (failed) {
            openExternal();
        } else if (osd.getVisibility() != View.VISIBLE) {
            showOsd(true, true);
        } else if (!isTopBarFocused() && backBtn != null) {
            backBtn.requestFocus();
            rescheduleOsdHide();
        } else {
            ui.removeCallbacks(hideOsd);
            setOsdVisible(false);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        if (SystemClock.elapsedRealtime() < pipDismissCooldownUntil) {
            return true;
        }
        if (sleepCompleted) {
            if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                if (ev.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                    finish();
                } else {
                    wakeFromSleepStandby();
                }
            }
            return true;
        }
        if (isSideOpen()) {
            int code = ev.getKeyCode();
            if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_DPAD_RIGHT
                    || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_MENU) {
                if (ev.getAction() == KeyEvent.ACTION_DOWN) hideSide();
                return true;
            }
            if (!side.hasFocus()) side.requestFocus();
            return side.dispatchKeyEvent(ev) || super.dispatchKeyEvent(ev);
        }
        if (isPaused && bigPlayBtn != null && bigPlayBtn.getVisibility() == View.VISIBLE) {
            int code = ev.getKeyCode();
            boolean isOk = code == KeyEvent.KEYCODE_DPAD_CENTER
                    || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
            if (bigPlayBtn.hasFocus()) {
                if (isOk) {
                    if (ev.getAction() == KeyEvent.ACTION_UP) togglePause();
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP && ev.getAction() == KeyEvent.ACTION_DOWN) {
                    showOsd(false, true);
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_DOWN && ev.getAction() == KeyEvent.ACTION_DOWN) {
                    if (pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                        pipBox.requestFocus();
                    } else {
                        zap(-1);
                    }
                    return true;
                }
            } else if (isOk && !isTopBarFocused() && (pipBox == null || !pipBox.hasFocus())) {
                if (ev.getAction() == KeyEvent.ACTION_UP) togglePause();
                return true;
            }
        }
        if (pipBox != null && pipBox.getVisibility() == View.VISIBLE && pipBox.hasFocus()) {
            int code = ev.getKeyCode();
            if (code == KeyEvent.KEYCODE_DPAD_UP && ev.getAction() == KeyEvent.ACTION_DOWN) {
                if (isPaused && bigPlayBtn != null && bigPlayBtn.getVisibility() == View.VISIBLE) {
                    bigPlayBtn.requestFocus();
                } else {
                    showOsd(true, true);
                }
                return true;
            }
            return super.dispatchKeyEvent(ev);
        }
        if (isTopBarFocused()) {
            int code = ev.getKeyCode();
            rescheduleOsdHide();
            if (code == KeyEvent.KEYCODE_BACK) {
                if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                    ui.removeCallbacks(hideOsd);
                    setOsdVisible(false);
                }
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                    moveTopButtonFocus(code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
                }
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_DOWN && ev.getAction() == KeyEvent.ACTION_DOWN) {
                if (isPaused && bigPlayBtn != null && bigPlayBtn.getVisibility() == View.VISIBLE) {
                    bigPlayBtn.requestFocus();
                } else if (pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                    pipBox.requestFocus();
                } else {
                    zap(-1);
                }
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                return super.dispatchKeyEvent(ev);
            }
        }
        return super.dispatchKeyEvent(ev);
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent ev) {
        if (SystemClock.elapsedRealtime() < pipDismissCooldownUntil) {
            return true;
        }
        if (isSideOpen()) {
            return super.onKeyDown(code, ev);
        }
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_CHANNEL_UP:
            case KeyEvent.KEYCODE_PAGE_UP:
                zap(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
            case KeyEvent.KEYCODE_PAGE_DOWN:
                if (osd.getVisibility() == View.VISIBLE && pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                    pipBox.requestFocus();
                } else {
                    zap(-1);
                }
                return true;
            case KeyEvent.KEYCODE_MENU:
                showPlayerOptionsDialog();
                return true;
            case KeyEvent.KEYCODE_CAPTIONS:
                onCcButtonClicked();
                return true;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
                togglePause();
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                moveTopButtonFocus(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                moveTopButtonFocus(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_INFO:
                activateTopSelectorOrToggleOsd();
                return true;
            default:
                return super.onKeyDown(code, ev);
        }
    }

    // ---------------------------------------------------------------- Side channel list adapter with left icon

    private static final class SideHolder {
        ImageView logo;
        TextView initials;
        TextView text;
    }

    private final class SideChannelAdapter extends BaseAdapter {
        @Override public int getCount() { return list != null ? list.size() : 0; }
        @Override public Channel getItem(int i) { return list.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View v, ViewGroup parent) {
            SideHolder h;
            if (v == null) {
                v = LayoutInflater.from(PlayerActivity.this).inflate(R.layout.item_side, parent, false);
                Fonts.apply(PlayerActivity.this, v);
                h = new SideHolder();
                h.logo = v.findViewById(R.id.side_logo);
                h.initials = v.findViewById(R.id.side_initials);
                h.text = v.findViewById(R.id.side_text);
                v.setTag(h);
            } else {
                h = (SideHolder) v.getTag();
            }
            Channel c = getItem(pos);
            String star = favs.contains(c.url) ? "★ " : "";
            h.text.setText(num(pos) + "   " + star + c.name);
            h.initials.setText(c.initials());
            int tileColor = MainActivity.TILE_PALETTE[(c.name.hashCode() & 0x7fffffff) % MainActivity.TILE_PALETTE.length];
            h.initials.setBackgroundColor(tileColor);
            ImageLoader.get(PlayerActivity.this).load(c.logo, h.logo, h.initials);

            boolean isCursorHere = side != null && side.hasFocus() && side.getSelectedItemPosition() == pos;
            boolean isCurrentPlaying = (pos == index);
            // Cuando el selector (cursor) está sobre el mismo canal seleccionado, gana el color claro del selector
            v.setSelected(isCursorHere);
            v.setActivated(isCurrentPlaying && !isCursorHere);
            Fonts.setBoldState(h.text, Fonts.get(PlayerActivity.this), Fonts.getBold(PlayerActivity.this), isCursorHere || isCurrentPlaying);
            return v;
        }
    }
}
