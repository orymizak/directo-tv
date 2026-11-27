package com.juan.iptvtv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Fullscreen video player with remote control (TV), touch gestures, and Picture-in-Picture (PiP) support. */
public class PlayerActivity extends Activity {
    private static final int LOAD_TIMEOUT_MS = 30000;
    private static final int OSD_MS = 6000;
    private static final long SLEEP_FADE_WINDOW_MS = 5L * 60 * 1000; // last 5 minutes
    private static final long SLEEP_FADE_STEP_MS = 30L * 1000;       // 10% every 30 seconds
    private static final int[] BRIGHTNESS_LEVELS = { 100, 50, 25, 0 };
    private static final int[] SLEEP_OPTIONS_MIN = { 0, 10, 30, 60, 90, 120 };

    private static final ColorStateList FAV_ACTIVE_TEXT_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFB900 }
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

    private final Handler ui = new Handler(Looper.getMainLooper());
    private VideoView video, pipVideo;
    private ImageView musicIcon, osdLogo;
    private MetroLoaderView progress;
    private View osd, root, brightnessOverlay, sleepBlackout, pipBox;
    private HorizontalScrollView topControls;
    private TextView error, osdNum, osdName, osdInfo, sleepBadge, pipTitle, pipHint;
    private TextClock osdClock;
    private Button backBtn, channelsBtn, pauseBtn, pipBtn, prevBtn, nextBtn, favBtn, sleepBtn, brightnessBtn, qualityBtn;
    private Button[] navButtons;
    private ListView side;
    private ArrayAdapter<String> sideAdapter;
    private final List<String> sideLabels = new ArrayList<>();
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
    private String currentStreamUrl = "";

    private List<Hls.Variant> variants = new ArrayList<>();
    private int currentVariant = -1;
    private String activeQualityLabel = "";
    private int playToken = 0;

    private int brightnessIdx = 0;

    private int sleepMinutes = 0;
    private long sleepEndElapsedMs = 0L;
    private boolean sleepCompleted = false;
    private float currentVolumeFactor = 1.0f;

    private final Runnable hideOsd = () -> setOsdVisible(false);
    private final Runnable timeout = () -> showError(I18n.tr("timeout_err"));

    private final Runnable sleepTick = new Runnable() {
        @Override
        public void run() {
            if (sleepEndElapsedMs <= 0L || sleepCompleted || isFinishing()) return;
            long rem = sleepEndElapsedMs - SystemClock.elapsedRealtime();
            if (rem <= 0L) {
                triggerSleepStandby();
                return;
            }
            float vol = computeSleepVolumeFactor(rem);
            if (Math.abs(vol - currentVolumeFactor) >= 0.01f) {
                currentVolumeFactor = vol;
                applyPlayerVolume();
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
        prefs = getSharedPreferences("iptv", MODE_PRIVATE);
        favs = new HashSet<>(prefs.getStringSet("favs", Collections.<String>emptySet()));

        root = findViewById(R.id.root);
        video = findViewById(R.id.video);
        musicIcon = findViewById(R.id.music_icon);
        progress = findViewById(R.id.progress);
        error = findViewById(R.id.error);
        osd = findViewById(R.id.osd);
        topControls = findViewById(R.id.top_controls);
        osdLogo = findViewById(R.id.osd_logo);
        osdNum = findViewById(R.id.osd_num);
        osdName = findViewById(R.id.osd_name);
        osdInfo = findViewById(R.id.osd_info);
        osdClock = findViewById(R.id.osd_clock);
        side = findViewById(R.id.side);
        brightnessOverlay = findViewById(R.id.brightness_overlay);
        sleepBadge = findViewById(R.id.sleep_badge);
        sleepBlackout = findViewById(R.id.sleep_blackout);
        pipBox = findViewById(R.id.pip_box);
        pipVideo = findViewById(R.id.pip_video);
        pipTitle = findViewById(R.id.pip_title);
        pipHint = findViewById(R.id.pip_hint);
        backBtn = findViewById(R.id.btn_back);
        channelsBtn = findViewById(R.id.btn_channels);
        pauseBtn = findViewById(R.id.btn_pause);
        pipBtn = findViewById(R.id.btn_pip);
        prevBtn = findViewById(R.id.btn_prev);
        nextBtn = findViewById(R.id.btn_next);
        favBtn = findViewById(R.id.btn_fav);
        sleepBtn = findViewById(R.id.btn_sleep);
        brightnessBtn = findViewById(R.id.btn_brightness);
        qualityBtn = findViewById(R.id.btn_quality);

        navButtons = new Button[] {
            backBtn, channelsBtn, pauseBtn, pipBtn, prevBtn, nextBtn, favBtn, sleepBtn, brightnessBtn, qualityBtn
        };

        backBtn.setText(I18n.tr("back"));
        channelsBtn.setText(I18n.tr("channels_btn"));
        pipBtn.setText(I18n.tr("pip_btn"));
        prevBtn.setText(I18n.tr("prev"));
        nextBtn.setText(I18n.tr("next"));
        sleepBtn.setText(I18n.tr("sleep_btn"));
        qualityBtn.setText(I18n.tr("quality_btn"));
        updatePauseButton();
        setupPipView();

        index = Math.max(0, Math.min(getIntent().getIntExtra("index", 0), list.size() - 1));

        int savedBr = prefs.getInt("player_brightness", 100);
        for (int i = 0; i < BRIGHTNESS_LEVELS.length; i++) {
            if (BRIGHTNESS_LEVELS[i] == savedBr) { brightnessIdx = i; break; }
        }
        applyBrightnessLevel(false);

        backBtn.setOnClickListener(v -> finish());
        channelsBtn.setOnClickListener(v -> {
            if (isSideOpen()) hideSide(); else showSide();
        });
        pauseBtn.setOnClickListener(v -> togglePause());
        pipBtn.setOnClickListener(v -> sendCurrentToPipAndExit());
        prevBtn.setOnClickListener(v -> zap(-1));
        nextBtn.setOnClickListener(v -> zap(1));
        favBtn.setOnClickListener(v -> toggleCurrentFav());
        sleepBtn.setOnClickListener(v -> showSleepDialog());
        brightnessBtn.setOnClickListener(v -> cycleBrightness());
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
                if (sleepCompleted) {
                    wakeFromSleepStandby();
                } else if (isSideOpen()) {
                    hideSide();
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

        video.setOnPreparedListener(mp -> {
            activePlayer = mp;
            isPaused = false;
            updatePauseButton();
            applyPlayerVolume();
            ui.removeCallbacks(timeout);
            progress.hideGracefully();
            final Channel c = list.get(index);
            final int token = playToken;
            StreamChecker.get(this).mark(c.url, true);
            if (mp.getVideoWidth() > 0 && mp.getVideoHeight() > 0) {
                videoRendered = true;
                if (musicIcon != null) musicIcon.setVisibility(View.GONE);
            }
            mp.setOnVideoSizeChangedListener((m, w, h) -> {
                if (h > 0 && token == playToken) {
                    videoRendered = true;
                    activeQualityLabel = h + "p";
                    if (musicIcon != null) musicIcon.setVisibility(View.GONE);
                    dismissPartialStreamModal();
                    updateOsdInfo();
                }
            });
            mp.setOnInfoListener((m, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
                    progress.show();
                } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END) {
                    progress.hideGracefully();
                } else if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    videoRendered = true;
                    progress.hideGracefully();
                    if (musicIcon != null) musicIcon.setVisibility(View.GONE);
                    dismissPartialStreamModal();
                }
                return false;
            });
            ui.postDelayed(() -> {
                if (token != playToken || isFinishing() || failed) return;
                checkStreamTracks(mp, c);
            }, 5500);
        });
        video.setOnErrorListener((mp, what, extra) -> {
            Channel c = list.get(index);
            if (currentVariant >= 0 && variants.size() > 1) {
                String failedLabel = variants.get(currentVariant).label;
                currentVariant = -1;
                activeQualityLabel = "Auto";
                updateOsdInfo();
                Toast.makeText(this,
                        failedLabel + I18n.tr("q_fallback_auto"),
                        Toast.LENGTH_SHORT).show();
                startUri(c.url, c);
                return true;
            }
            showError(I18n.tr("play_err") + " (" + what + "/" + extra + ").");
            return true;
        });
        video.setOnCompletionListener(mp -> showError(I18n.tr("stream_ended")));

        rebuildSideLabels();
        sideAdapter = new ArrayAdapter<String>(this, R.layout.item_side, sideLabels) {
            @Override
            public View getView(int pos, View convertView, android.view.ViewGroup parent) {
                View v = super.getView(pos, convertView, parent);
                if (convertView == null) Fonts.apply(PlayerActivity.this, v);
                if (v instanceof TextView) {
                    boolean sel = side != null && side.hasFocus() && side.getSelectedItemPosition() == pos;
                    Fonts.setBoldState((TextView) v, Fonts.get(PlayerActivity.this), Fonts.getBold(PlayerActivity.this), sel);
                }
                return v;
            }
        };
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

    // ---------------------------------------------------------------- PiP in Video (muted while watching another channel)

    private void setupPipView() {
        if (pipBox == null || pipVideo == null) return;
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

        pipVideo.setOnPreparedListener(mp -> {
            try {
                // Sin audio cuando se está reproduciendo otro canal en pantalla completa
                mp.setVolume(0.0f, 0.0f);
            } catch (Throwable ignored) { }
        });
        pipVideo.setOnErrorListener((mp, what, extra) -> true);
    }

    private void updatePipOverlay() {
        if (pipBox == null || pipVideo == null || list == null || list.isEmpty()) return;
        Channel pip = Channel.pipChannel;
        Channel current = list.get(index);
        if (pip == null || pip.url.equals(current.url)) {
            pipVideo.stopPlayback();
            pipBox.setVisibility(View.GONE);
            return;
        }
        if (pipTitle != null) pipTitle.setText(pip.name);
        if (pipHint != null) {
            pipHint.setText(I18n.tr("pip_hint_video"));
            pipHint.setVisibility(pipBox.hasFocus() ? View.VISIBLE : View.GONE);
        }
        pipBox.setVisibility(View.VISIBLE);
        pipVideo.stopPlayback();
        pipVideo.setVideoURI(Uri.parse(pip.url), pip.headers());
        pipVideo.start();
    }

    private void sendCurrentToPipAndExit() {
        if (list == null || index < 0 || index >= list.size()) return;
        Channel.pipChannel = list.get(index);
        finish();
    }

    private void swapPipWithMain() {
        Channel pip = Channel.pipChannel;
        if (pip == null || list == null || list.isEmpty()) return;
        Channel current = list.get(index);
        Channel.pipChannel = current;

        int newIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).url.equals(pip.url)) {
                newIdx = i;
                break;
            }
        }
        if (newIdx < 0) {
            list.add(pip);
            rebuildSideLabels();
            newIdx = list.size() - 1;
        }
        index = newIdx;
        play();
    }

    private void closePip() {
        Channel.pipChannel = null;
        if (pipVideo != null) pipVideo.stopPlayback();
        if (pipBox != null) {
            boolean hadFocus = pipBox.hasFocus();
            pipBox.setVisibility(View.GONE);
            if (hadFocus && osd != null && osd.getVisibility() == View.VISIBLE && backBtn != null) {
                backBtn.requestFocus();
            }
        }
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
                if (c.isMusic()) {
                    activeQualityLabel = I18n.tr("audio_only_label");
                    if (musicIcon != null) musicIcon.setVisibility(View.VISIBLE);
                    updateOsdInfo();
                } else {
                    showPartialStreamModal(true);
                }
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

    private void showPartialStreamModal(boolean audioOnly) {
        if (isFinishing()) return;
        dismissPartialStreamModal();

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (22 * d);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(0xFF161B24);
        box.setPadding(pad, pad, pad, pad);

        TextView msg = new TextView(this);
        msg.setText(I18n.tr(audioOnly ? "partial_audio_modal" : "partial_video_modal"));
        msg.setTextColor(0xFFFFFFFF);
        msg.setTextSize(16);
        msg.setLineSpacing(4f, 1f);
        box.addView(msg);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = (int) (18 * d);
        btnRow.setLayoutParams(rlp);

        Button playerBtn = new Button(this);
        playerBtn.setText(I18n.tr("player_btn"));
        playerBtn.setAllCaps(false);
        playerBtn.setTextSize(14);
        playerBtn.setTextColor(DEFAULT_BTN_TEXT_COLORS);
        playerBtn.setBackgroundResource(R.drawable.btn_bg);
        int bPadH = (int) (16 * d);
        int bPadV = (int) (8 * d);
        playerBtn.setPadding(bPadH, bPadV, bPadH, bPadV);
        playerBtn.setFocusable(true);

        Button okBtn = new Button(this);
        okBtn.setText(I18n.tr("ok_btn"));
        okBtn.setAllCaps(false);
        okBtn.setTextSize(14);
        okBtn.setTextColor(DEFAULT_BTN_TEXT_COLORS);
        okBtn.setBackgroundResource(R.drawable.btn_bg);
        okBtn.setPadding(bPadH, bPadV, bPadH, bPadV);
        okBtn.setFocusable(true);
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        okLp.setMarginStart((int) (10 * d));
        okBtn.setLayoutParams(okLp);

        btnRow.addView(playerBtn);
        btnRow.addView(okBtn);
        box.addView(btnRow);

        Fonts.apply(this, box);

        partialStreamDialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setView(box)
                .setCancelable(true)
                .create();

        playerBtn.setOnClickListener(v -> {
            dismissPartialStreamModal();
            openExternal();
        });
        okBtn.setOnClickListener(v -> dismissPartialStreamModal());

        partialStreamDialog.show();
        okBtn.requestFocus();
        okBtn.post(okBtn::requestFocus);
    }

    /**
     * Desplaza el selector por los botones superiores (con D-pad izquierda/derecha o gestos laterales)
     * sin cerrar nunca el visor OSD.
     */
    private void moveTopButtonFocus(int delta) {
        if (osd.getVisibility() != View.VISIBLE) {
            showOsd(true, true);
            return;
        }
        rescheduleOsdHide();
        if (navButtons == null || navButtons.length == 0) return;
        int cur = -1;
        for (int i = 0; i < navButtons.length; i++) {
            if (navButtons[i] != null && navButtons[i].hasFocus()) {
                cur = i;
                break;
            }
        }
        int next;
        if (cur < 0) {
            next = delta >= 0 ? 0 : navButtons.length - 1;
        } else {
            next = Math.max(0, Math.min(navButtons.length - 1, cur + delta));
        }
        Button target = navButtons[next];
        if (target != null) {
            target.requestFocusFromTouch();
            target.requestFocus();
        }
    }

    private void rebuildSideLabels() {
        sideLabels.clear();
        for (int i = 0; i < list.size(); i++) {
            Channel c = list.get(i);
            String star = favs.contains(c.url) ? "★ " : "";
            sideLabels.add(num(i) + "   " + star + c.name);
        }
        if (sideAdapter != null) sideAdapter.notifyDataSetChanged();
    }

    @Override protected void onStart() {
        super.onStart();
        StreamChecker.paused = true;
        if (list != null && !sleepCompleted) play();
    }

    @Override protected void onStop() {
        super.onStop();
        dismissPartialStreamModal();
        stop();
        if (pipVideo != null) pipVideo.stopPlayback();
        StreamChecker.paused = false;
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        dismissPartialStreamModal();
        ui.removeCallbacks(sleepTick);
    }

    private static String num(int i) { return String.format(Locale.ROOT, "%03d", i + 1); }

    private boolean isSideOpen() { return side != null && side.getVisibility() == View.VISIBLE; }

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
        if (osdClock != null) osdClock.setVisibility(v);
        if (sleepBadge != null) {
            sleepBadge.setVisibility(visible && sleepEndElapsedMs > 0L && !sleepCompleted ? View.VISIBLE : View.GONE);
        }
    }

    private void play() {
        final Channel c = list.get(index);
        final int token = ++playToken;
        failed = false;
        isPaused = false;
        videoRendered = false;
        dismissPartialStreamModal();
        if (musicIcon != null) {
            musicIcon.setVisibility(c.isMusic() ? View.VISIBLE : View.GONE);
        }
        updatePauseButton();
        activePlayer = null;
        variants.clear();
        currentVariant = -1;
        activeQualityLabel = c.quality;
        error.setVisibility(View.GONE);
        progress.show();
        video.stopPlayback();
        ui.removeCallbacks(timeout);
        ui.postDelayed(timeout, LOAD_TIMEOUT_MS);
        prefs.edit().putString("last", c.url).apply();
        updateFavButton();
        updatePipOverlay();
        showOsd(true, false);

        final int prefHeight = prefs.getInt("pref_quality", 1080);
        new Thread(() -> {
            final List<Hls.Variant> vars = Hls.fetchVariants(c);
            ui.post(() -> {
                if (token != playToken || isFinishing()) return;
                variants = vars;
                if (vars.size() == 1 && vars.get(0).audioOnly) {
                    if (c.isMusic()) {
                        activeQualityLabel = I18n.tr("audio_only_label");
                        if (musicIcon != null) musicIcon.setVisibility(View.VISIBLE);
                        updateOsdInfo();
                    }
                }
                if (!vars.isEmpty() && prefHeight > 0) {
                    Hls.PickResult pick = Hls.pickVariantWithFallback(vars, prefHeight);
                    if (pick.index >= 0) {
                        currentVariant = pick.index;
                        Hls.Variant v = vars.get(pick.index);
                        activeQualityLabel = v.label;
                        updateOsdInfo();
                        if (!pick.exactMatch && vars.size() > 1 && v.height > 0) {
                            Toast.makeText(this,
                                    prefHeight + I18n.tr("q_fallback_res") + v.height + "p",
                                    Toast.LENGTH_SHORT).show();
                        }
                        startUri(v.url, c);
                        return;
                    }
                }
                startUri(c.url, c);
            });
        }).start();
    }

    private void startUri(String url, Channel c) {
        currentStreamUrl = url;
        activePlayer = null;
        isPaused = false;
        videoRendered = false;
        updatePauseButton();
        video.stopPlayback();
        video.setVideoURI(Uri.parse(url), c.headers());
        video.start();
    }

    private void togglePause() {
        if (failed || list == null || list.isEmpty()) return;
        Channel c = list.get(index);
        if (!isPaused) {
            try {
                if (video.isPlaying()) {
                    video.pause();
                }
                isPaused = true;
                ui.removeCallbacks(timeout);
            } catch (Throwable t) {
                isPaused = true;
            }
        } else {
            isPaused = false;
            try {
                video.start();
                ui.postDelayed(() -> {
                    if (!isPaused && !failed && !video.isPlaying() && activePlayer == null) {
                        startUri(currentStreamUrl.isEmpty() ? c.url : currentStreamUrl, c);
                    }
                }, 700);
            } catch (Throwable t) {
                startUri(currentStreamUrl.isEmpty() ? c.url : currentStreamUrl, c);
            }
        }
        updatePauseButton();
        updateOsdInfo();
        rescheduleOsdHide();
    }

    private void updatePauseButton() {
        if (pauseBtn == null) return;
        pauseBtn.setText(I18n.tr(isPaused ? "resume_btn" : "pause_btn"));
        pauseBtn.setCompoundDrawablesWithIntrinsicBounds(
                isPaused ? R.drawable.ic_play : R.drawable.ic_pause, 0, 0, 0);
    }

    private void stop() {
        playToken++;
        activePlayer = null;
        isPaused = false;
        videoRendered = false;
        ui.removeCallbacks(timeout);
        if (video != null) video.stopPlayback();
    }

    private void zap(int delta) {
        index = (index + delta + list.size()) % list.size();
        play();
    }

    private void showError(String msg) {
        ui.removeCallbacks(timeout);
        failed = true;
        dismissPartialStreamModal();
        if (musicIcon != null) musicIcon.setVisibility(View.GONE);
        StreamChecker.get(this).mark(list.get(index).url, false);
        video.stopPlayback();
        progress.setVisibility(View.GONE);
        error.setText(msg + I18n.tr("err_controls_hint"));
        error.setVisibility(View.VISIBLE);
        showOsd(false, false);
    }

    private void updateFavButton() {
        if (favBtn == null || list == null || index < 0 || index >= list.size()) return;
        boolean isFav = favs.contains(list.get(index).url);
        favBtn.setText(I18n.tr("fav_btn"));
        favBtn.setCompoundDrawablesWithIntrinsicBounds(
                isFav ? R.drawable.ic_star : R.drawable.ic_star_white, 0, 0, 0);
        favBtn.setTextColor(isFav ? FAV_ACTIVE_TEXT_COLORS : DEFAULT_BTN_TEXT_COLORS);
    }

    private void toggleCurrentFav() {
        if (list == null || index < 0 || index >= list.size()) return;
        Channel c = list.get(index);
        if (favs.remove(c.url)) {
            Toast.makeText(this, I18n.tr("fav_removed") + c.name, Toast.LENGTH_SHORT).show();
        } else {
            favs.add(c.url);
            Toast.makeText(this, I18n.tr("fav_added") + c.name, Toast.LENGTH_SHORT).show();
        }
        prefs.edit().putStringSet("favs", new HashSet<>(favs)).apply();
        updateFavButton();
        updateOsdInfo();
        rebuildSideLabels();
        rescheduleOsdHide();
    }

    // ---------------------------------------------------------------- internal brightness (0 - 25 - 50 - 100)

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
        float overlayAlpha = (100 - pct) / 100.0f;
        if (brightnessOverlay != null) brightnessOverlay.setAlpha(overlayAlpha);
        if (notify) {
            Toast.makeText(this, I18n.tr("brightness_word") + ": " + pct + "%", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- internal sleep timer

    private void showSleepDialog() {
        String minWord = I18n.tr(" minutes");
        String[] labels = {
            I18n.tr("sleep_off"),
            "10" + minWord,
            "30" + minWord,
            "60" + minWord,
            "90" + minWord,
            "120" + minWord
        };
        int checked = 0;
        for (int i = 0; i < SLEEP_OPTIONS_MIN.length; i++) {
            if (SLEEP_OPTIONS_MIN[i] == sleepMinutes) { checked = i; break; }
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(I18n.tr("sleep_title"))
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    d.dismiss();
                    setSleepTimer(SLEEP_OPTIONS_MIN[which]);
                    rescheduleOsdHide();
                })
                .setNegativeButton(I18n.tr("close"), null)
                .show();
    }

    private void setSleepTimer(int minutes) {
        ui.removeCallbacks(sleepTick);
        sleepMinutes = minutes;
        sleepCompleted = false;
        if (sleepBlackout != null) sleepBlackout.setVisibility(View.GONE);
        currentVolumeFactor = 1.0f;
        applyPlayerVolume();

        if (minutes <= 0) {
            sleepEndElapsedMs = 0L;
            if (sleepBadge != null) sleepBadge.setVisibility(View.GONE);
            if (sleepBtn != null) sleepBtn.setText(I18n.tr("sleep_btn"));
            Toast.makeText(this, I18n.tr("sleep_off_toast"), Toast.LENGTH_SHORT).show();
            return;
        }
        sleepEndElapsedMs = SystemClock.elapsedRealtime() + minutes * 60_000L;
        if (sleepBtn != null) sleepBtn.setText(minutes + " min");
        updateSleepBadge(minutes * 60_000L);
        ui.postDelayed(sleepTick, 1000L);
        Toast.makeText(this,
                I18n.tr("sleep_on_toast") + minutes + " min",
                Toast.LENGTH_SHORT).show();
    }

    private void updateSleepBadge(long remainingMs) {
        if (sleepBadge == null) return;
        long totalMin = Math.max(1L, (remainingMs + 59_999L) / 60_000L);
        int volPct = Math.round(currentVolumeFactor * 100f);
        String text = totalMin + " min";
        if (volPct < 100) text += " · Vol " + volPct + "%";
        sleepBadge.setText(text);
        if (sleepBtn != null) sleepBtn.setText(totalMin + " min");
        boolean osdVisible = osd != null && osd.getVisibility() == View.VISIBLE;
        sleepBadge.setVisibility(osdVisible ? View.VISIBLE : View.GONE);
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
        sleepEndElapsedMs = 0L;
        sleepMinutes = 0;
        currentVolumeFactor = 0.0f;
        applyPlayerVolume();
        ui.removeCallbacks(sleepTick);
        ui.removeCallbacks(hideOsd);
        if (sleepBadge != null) sleepBadge.setVisibility(View.GONE);
        if (sleepBtn != null) sleepBtn.setText(I18n.tr("sleep_btn"));
        setOsdVisible(false);
        if (isSideOpen()) side.setVisibility(View.GONE);
        stop();
        if (pipVideo != null) pipVideo.stopPlayback();
        if (sleepBlackout != null) {
            sleepBlackout.setVisibility(View.VISIBLE);
            sleepBlackout.requestFocus();
        }
    }

    private void wakeFromSleepStandby() {
        if (!sleepCompleted) return;
        sleepCompleted = false;
        currentVolumeFactor = 1.0f;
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
        if (BRIGHTNESS_LEVELS[brightnessIdx] < 100) {
            info += "  ·  " + I18n.tr("brightness_word") + " " + BRIGHTNESS_LEVELS[brightnessIdx] + "%";
        }
        osdInfo.setText(info);
    }

    private void showOsd(boolean autoHide, boolean focusBackBtn) {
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
        if (autoHide) ui.postDelayed(hideOsd, OSD_MS);
    }

    private void rescheduleOsdHide() {
        if (osd != null && osd.getVisibility() == View.VISIBLE) {
            ui.removeCallbacks(hideOsd);
            ui.postDelayed(hideOsd, OSD_MS);
        }
    }

    private void showPlayerOptionsDialog() {
        Channel c = list.get(index);
        boolean isFav = favs.contains(c.url);
        String sleepLabel = sleepMinutes > 0
                ? I18n.tr("p_opt_sleep_active") + " (" + sleepMinutes + " min)"
                : I18n.tr("p_opt_sleep");
        String[] actions = {
            I18n.tr(isPaused ? "resume_btn" : "pause_btn"),
            I18n.tr("pip_btn"),
            I18n.tr("p_opt_quality") + " (" + (activeQualityLabel == null || activeQualityLabel.isEmpty() ? "Auto" : activeQualityLabel) + ")",
            sleepLabel,
            I18n.tr("p_opt_brightness") + " (" + BRIGHTNESS_LEVELS[brightnessIdx] + "%)",
            isFav ? I18n.tr("p_opt_fav_remove") : I18n.tr("p_opt_fav_add")
        };
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(c.name)
                .setItems(actions, (d, which) -> {
                    switch (which) {
                        case 0: togglePause(); break;
                        case 1: sendCurrentToPipAndExit(); break;
                        case 2: showQualityDialog(); break;
                        case 3: showSleepDialog(); break;
                        case 4: cycleBrightness(); break;
                        case 5: toggleCurrentFav(); break;
                    }
                })
                .setNegativeButton(I18n.tr("close"), null)
                .show();
    }

    private void showQualityDialog() {
        final Channel c = list.get(index);
        final List<String> opts = new ArrayList<>();
        opts.add(I18n.tr("sys_auto"));
        for (Hls.Variant v : variants) {
            opts.add(v.label);
        }
        int checked = currentVariant < 0 ? 0 : currentVariant + 1;
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(I18n.tr("quality_title") + c.name)
                .setSingleChoiceItems(opts.toArray(new String[0]), checked, (d, which) -> {
                    d.dismiss();
                    if (which == 0) {
                        currentVariant = -1;
                        prefs.edit().putInt("pref_quality", 0).apply();
                        activeQualityLabel = "Auto";
                        updateOsdInfo();
                        progress.show();
                        startUri(c.url, c);
                    } else {
                        int idx = which - 1;
                        if (idx >= 0 && idx < variants.size()) {
                            currentVariant = idx;
                            Hls.Variant v = variants.get(idx);
                            if (v.height > 0) prefs.edit().putInt("pref_quality", v.height).apply();
                            activeQualityLabel = v.label;
                            updateOsdInfo();
                            progress.show();
                            startUri(v.url, c);
                        }
                    }
                    showOsd(true, false);
                })
                .setNegativeButton(I18n.tr("close"), null)
                .show();
    }

    private void showSide() {
        setOsdVisible(false);
        side.setVisibility(View.VISIBLE);
        side.setItemChecked(index, true);
        side.setSelection(index);
        side.requestFocus();
        side.post(() -> {
            side.requestFocusFromTouch();
            side.requestFocus();
            side.setSelection(index);
        });
    }

    private void hideSide() {
        side.setVisibility(View.GONE);
    }

    private void openExternal() {
        Channel c = list.get(index);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Uri.parse(c.url), "video/*");
        i.putExtra("title", c.name);
        try {
            startActivity(Intent.createChooser(i, I18n.tr("open_with")));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, I18n.tr("no_ext_player"), Toast.LENGTH_LONG).show();
        }
    }

    private void activateTopSelectorOrToggleOsd() {
        if (failed) {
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
        if (pipBox != null && pipBox.getVisibility() == View.VISIBLE && pipBox.hasFocus()) {
            int code = ev.getKeyCode();
            if (code == KeyEvent.KEYCODE_DPAD_UP && ev.getAction() == KeyEvent.ACTION_DOWN) {
                showOsd(true, true);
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
                if (pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                    pipBox.requestFocus();
                } else {
                    zap(1);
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
        if (isSideOpen()) {
            return super.onKeyDown(code, ev);
        }
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
            case KeyEvent.KEYCODE_PAGE_UP:
                zap(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_CHANNEL_UP:
            case KeyEvent.KEYCODE_PAGE_DOWN:
                if (osd.getVisibility() == View.VISIBLE && pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                    pipBox.requestFocus();
                } else {
                    zap(1);
                }
                return true;
            case KeyEvent.KEYCODE_MENU:
                showPlayerOptionsDialog();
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
}
