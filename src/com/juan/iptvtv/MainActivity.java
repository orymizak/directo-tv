package com.juan.iptvtv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {
    static final String VERSION = "1.8.0";
    static final String DEFAULT_LANG = "eng";
    static final String DEFAULT_URL = "https://iptv-org.github.io/iptv/languages/eng.m3u";
    static final String REPO_ORIGEN = "https://github.com/orymizak/directo-tv";
    private static final long STALE_MS = 12L * 60 * 60 * 1000;
    private static final long BACK_DOUBLE_TAP_MS = 2200L;
    private static final long PIP_QUICK_BACK_CLOSE_MS = 1600L;
    static long lastAutoPipExitElapsedMs = 0L;

    static final int[] TILE_PALETTE = {
        0xFF00B4F5, 0xFF008272, 0xFFD13438, 0xFFCA5010, 0xFF5C2D91, 0xFF107C10, 0xFF003B8E
    };

    private static final String[][] IPTV_LANGUAGES = {
        { "eng", "English (eng)" },
        { "spa", "Español (spa)" },
        { "por", "Português (por)" },
        { "fra", "Français (fra)" },
        { "ita", "Italiano (ita)" },
        { "deu", "Deutsch (deu)" },
        { "cat", "Català (cat)" },
        { "eus", "Euskara (eus)" },
        { "glg", "Galego (glg)" },
        { "zho", "中文 (zho)" },
        { "jpn", "日本語 (jpn)" },
        { "kor", "한국어 (kor)" },
        { "ara", "العربية (ara)" },
        { "rus", "Русский (rus)" },
        { "hin", "हिन्दी (hin)" },
        { "tur", "Türkçe (tur)" },
        { "nld", "Nederlands (nld)" },
        { "pol", "Polski (pol)" },
        { "all", "All (index.m3u)" }
    };

    static final int[] QUALITY_VALUES = { 0, 2160, 1440, 1080, 720, 480, 360 };

    private static final ColorStateList LINK_TEXT_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFF00B4F5 }
    );

    private static final ColorStateList BTN_TEXT_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFFFFF }
    );

    private static final ColorStateList ORANGE_TEXT_COLORS = new ColorStateList(
            new int[][] {
                new int[] { android.R.attr.state_focused },
                new int[] { android.R.attr.state_pressed },
                new int[] { android.R.attr.state_hovered },
                new int[] { android.R.attr.state_selected },
                new int[] { }
            },
            new int[] { 0xFF9E2B00, 0xFF9E2B00, 0xFF9E2B00, 0xFF9E2B00, 0xFFFFB900 }
    );

    private final Handler ui = new Handler(Looper.getMainLooper());
    /**
     * groups[0] = All ("Todos")
     * groups[1] = Favorites ("Favoritos")
     * groups[2..] = Visible categories (ordered by user sectionOrder, or favorite sections first + alphabetical)
     */
    private final List<Group> groups = new ArrayList<>();
    /** All discovered categories before filtering out hiddenSections. */
    private final List<Group> allDiscoveredSections = new ArrayList<>();
    private List<Channel> all = new ArrayList<>();
    private Set<String> favs = new HashSet<>();
    private Set<String> favSections = new HashSet<>();
    private Set<String> hiddenSections = new HashSet<>();
    private List<String> sectionOrder = new ArrayList<>();

    private View mainRoot;
    private ListView groupsView;
    private View btnGroupTodos, btnGroupFavs;
    private TextView todosNameView, todosCountView, favsNameView, favsCountView;
    private LinearLayout groupsTabs;
    private HorizontalScrollView groupsScroll;
    private GridView grid;
    private MetroLoaderView progress;
    private TextView status, empty, checkView, footerHint;
    private Button filterBtn, refreshBtn, optionsBtn;
    private EditText search;
    private View pipBox, pipBrightnessOverlay;
    private FrameLayout pipVideoContainer;
    private TextView pipTitle, pipHint;
    private GroupAdapter groupAdapter;
    private ChannelAdapter channelAdapter;
    private ImageLoader images;
    private StreamChecker checker;
    private SharedPreferences prefs;

    private int currentGroup = 0; // 0 = All, 1 = Favorites, >=2 = categories
    private boolean loading, suppressSearch, hideDead, favsOnTop, autoHideDead;
    private boolean initialFocusSet = false;
    private boolean pipLongPressHandled = false;
    private boolean pipAnimating = false;
    /** Al volver del reproductor con un PiP activo, el PiP queda seleccionado. */
    private boolean focusPipOnReturn = false;
    private boolean sectionLongPressHandled = false;
    private boolean gridLongPressHandled = false;
    private int downloadToken = 0;
    private long lastBackPressElapsedMs = 0L;
    private Runnable pendingGroup;

    private static final class Group {
        final String key;
        final String name;
        final List<Channel> items;
        final boolean isFavSection;
        Group(String k, String n, List<Channel> i, boolean favSec) {
            key = k;
            name = n;
            items = i;
            isFavSection = favSec;
        }
    }

    static String languageUrl(String code) {
        if ("all".equals(code)) return "https://iptv-org.github.io/iptv/index.m3u";
        return "https://iptv-org.github.io/iptv/languages/" + code + ".m3u";
    }

    static String normalizeCustomAddress(String raw) {
        if (raw == null) return "";
        String u = raw.trim();
        if (u.isEmpty()) return "";
        String low = u.toLowerCase(Locale.ROOT);
        if (!low.startsWith("http://") && !low.startsWith("https://")
                && !low.startsWith("rtsp://") && !low.startsWith("mms://")) {
            u = "http://" + u;
        }
        return u;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        loadProfilePreferences();
        images = ImageLoader.get(this);
        checker = StreamChecker.get(this);
        checker.setListener(new StreamChecker.Listener() {
            private int lastRefreshedDead = 0;
            @Override public void onProgress(int done, int total, int dead) {
                if (checkView != null) {
                    checkView.setText(I18n.tr("checking") + done + "/" + total + "  ·  " + dead + I18n.tr("no_signal"));
                }
                if (hideDead && dead - lastRefreshedDead >= 40) {
                    lastRefreshedDead = dead;
                    refreshVisible();
                }
            }
            @Override public void onFinished(int checked, int dead) {
                lastRefreshedDead = 0;
                updateCheckSummary();
                refreshVisible();
            }
        });

        setupViews("");
        loadInitial();
    }

    private void loadProfilePreferences() {
        prefs = Profiles.getPrefs(this);
        I18n.init(this);
        favs = new HashSet<>(prefs.getStringSet("favs", Collections.<String>emptySet()));
        favSections = new HashSet<>(prefs.getStringSet("fav_sections", Collections.<String>emptySet()));
        hiddenSections = new HashSet<>(prefs.getStringSet("hidden_sections", Collections.<String>emptySet()));
        sectionOrder = parseOrderString(prefs.getString("section_order", ""));
        hideDead = prefs.getBoolean("hideDead", true);
        autoHideDead = prefs.getBoolean("auto_hide_dead", true);
        favsOnTop = prefs.getBoolean("favs_top", true);
    }

    private static List<String> parseOrderString(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return out;
        for (String p : raw.split(",")) {
            String k = p.trim();
            if (!k.isEmpty() && !out.contains(k)) out.add(k);
        }
        return out;
    }

    private static String serializeOrderList(List<String> order) {
        if (order == null || order.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (String k : order) {
            if (k == null || k.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(k.trim());
        }
        return sb.toString();
    }

    private void switchProfile(int newProfileIdx) {
        String prevUrl = playlistUrl();
        Profiles.setActiveIndex(this, newProfileIdx);
        loadProfilePreferences();
        applyUiStrings();
        String newUrl = playlistUrl();
        if (!newUrl.equals(prevUrl) || !cacheFile().exists()) {
            download(true, true);
        } else {
            reloadCachedCategoriesForLanguage();
        }
        toast(I18n.tr("profile_switched") + Profiles.getName(this, newProfileIdx));
    }

    private void setupViews(String keepQuery) {
        setContentView(R.layout.activity_main);
        Fonts.apply(this, findViewById(android.R.id.content));

        mainRoot = findViewById(R.id.main_root);
        groupsView = findViewById(R.id.groups);
        btnGroupTodos = findViewById(R.id.btn_group_todos);
        btnGroupFavs = findViewById(R.id.btn_group_favs);
        todosNameView = findViewById(R.id.todos_name);
        todosCountView = findViewById(R.id.todos_count);
        favsNameView = findViewById(R.id.favs_name);
        favsCountView = findViewById(R.id.favs_count);
        groupsTabs = findViewById(R.id.groups_tabs);
        groupsScroll = findViewById(R.id.groups_scroll);
        grid = findViewById(R.id.grid);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);
        empty = findViewById(R.id.empty);
        search = findViewById(R.id.search);
        checkView = findViewById(R.id.check);
        footerHint = findViewById(R.id.footer_hint);
        filterBtn = findViewById(R.id.btn_filter);
        refreshBtn = findViewById(R.id.btn_refresh);
        optionsBtn = findViewById(R.id.btn_options);
        pipBox = findViewById(R.id.pip_box);
        pipVideoContainer = findViewById(R.id.pip_video_container);
        pipBrightnessOverlay = findViewById(R.id.pip_brightness_overlay);
        pipTitle = findViewById(R.id.pip_title);
        pipHint = findViewById(R.id.pip_hint);

        search.clearFocus();
        applyUiStrings();
        setupPipView();

        filterBtn.setOnClickListener(v -> showFilterSectionsDialog());

        groupAdapter = new GroupAdapter();
        if (channelAdapter == null) channelAdapter = new ChannelAdapter();
        grid.setAdapter(channelAdapter);

        if (btnGroupTodos != null) {
            btnGroupTodos.setOnClickListener(v -> {
                showGroup(0);
                if (channelAdapter.getCount() > 0 && !v.isInTouchMode()) grid.requestFocus();
            });
            btnGroupTodos.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) scheduleShowGroup(0);
            });
        }
        if (btnGroupFavs != null) {
            btnGroupFavs.setOnClickListener(v -> {
                showGroup(1);
                if (channelAdapter.getCount() > 0 && !v.isInTouchMode()) grid.requestFocus();
            });
            btnGroupFavs.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) scheduleShowGroup(1);
            });
        }

        if (groupsView != null) {
            groupsView.setAdapter(groupAdapter);
            groupsView.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, final int pos, long id) {
                    groupAdapter.notifyDataSetChanged();
                    if (groupsView.hasFocus()) {
                        scheduleShowGroup(pos + 2);
                    }
                }
                @Override public void onNothingSelected(AdapterView<?> p) {
                    groupAdapter.notifyDataSetChanged();
                }
            });
            groupsView.setOnFocusChangeListener((v, hasFocus) -> {
                groupAdapter.notifyDataSetChanged();
                if (hasFocus) {
                    int pos = groupsView.getSelectedItemPosition();
                    if (pos < 0 && groupAdapter.getCount() > 0) pos = 0;
                    if (pos >= 0) scheduleShowGroup(pos + 2);
                }
            });
            groupsView.setOnItemClickListener((p, v, pos, id) -> {
                if (sectionLongPressHandled) {
                    sectionLongPressHandled = false;
                    return;
                }
                showGroup(pos + 2);
                if (channelAdapter.getCount() > 0 && !v.isInTouchMode()) grid.requestFocus();
            });
            groupsView.setOnItemLongClickListener((p, v, pos, id) -> {
                sectionLongPressHandled = true;
                toggleSectionFav(pos + 2);
                return true;
            });
            groupsView.setOnKeyListener((v, code, ev) -> {
                if (code == KeyEvent.KEYCODE_MENU && ev.getAction() == KeyEvent.ACTION_DOWN) {
                    int pos = groupsView.getSelectedItemPosition();
                    if (pos >= 0) toggleSectionFav(pos + 2);
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP && ev.getAction() == KeyEvent.ACTION_DOWN) {
                    int pos = groupsView.getSelectedItemPosition();
                    if (pos <= 0) {
                        if (currentGroup == 1 && btnGroupFavs != null) {
                            btnGroupFavs.requestFocus();
                            return true;
                        } else if (btnGroupTodos != null) {
                            btnGroupTodos.requestFocus();
                            return true;
                        }
                    }
                }
                boolean isOk = code == KeyEvent.KEYCODE_DPAD_CENTER
                        || code == KeyEvent.KEYCODE_ENTER
                        || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
                if (isOk) {
                    if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                        if (ev.getRepeatCount() == 0) {
                            sectionLongPressHandled = false;
                        } else if (ev.getRepeatCount() >= 1 && !sectionLongPressHandled) {
                            sectionLongPressHandled = true;
                            int pos = groupsView.getSelectedItemPosition();
                            if (pos >= 0) toggleSectionFav(pos + 2);
                            return true;
                        }
                    } else if (ev.getAction() == KeyEvent.ACTION_UP) {
                        if (sectionLongPressHandled) {
                            sectionLongPressHandled = false;
                            return true;
                        }
                    }
                }
                return false;
            });
        }

        grid.setOnItemClickListener((p, v, pos, id) -> {
            if (gridLongPressHandled) {
                gridLongPressHandled = false;
                return;
            }
            play(pos);
        });
        grid.setOnItemLongClickListener((p, v, pos, id) -> {
            gridLongPressHandled = true;
            toggleFav(channelAdapter.getItem(pos));
            return true;
        });
        grid.setOnKeyListener((v, code, ev) -> {
            // ▶ en el último recuadro de una fila (o el último canal) salta al PiP
            if (ev.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_DPAD_RIGHT
                    && pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                int pos = grid.getSelectedItemPosition();
                int cols = grid.getNumColumns();
                int count = channelAdapter != null ? channelAdapter.getCount() : 0;
                if (pos >= 0 && cols > 0 && (pos % cols == cols - 1 || pos == count - 1)) {
                    pipBox.requestFocus();
                    return true;
                }
            }
            if (ev.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_MENU) {
                Object c = grid.getSelectedItem();
                if (c != null) toggleFav((Channel) c);
                return true;
            }
            boolean isOk = code == KeyEvent.KEYCODE_DPAD_CENTER
                    || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
            if (isOk) {
                if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                    if (ev.getRepeatCount() == 0) {
                        gridLongPressHandled = false;
                    } else if (ev.getRepeatCount() >= 1 && !gridLongPressHandled) {
                        gridLongPressHandled = true;
                        Object c = grid.getSelectedItem();
                        if (c != null) toggleFav((Channel) c);
                        return true;
                    }
                } else if (ev.getAction() == KeyEvent.ACTION_UP) {
                    if (gridLongPressHandled) {
                        gridLongPressHandled = false;
                        return true;
                    }
                }
            }
            return false;
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                String q = s.toString().trim();
                updateTopBarFocusDown(q);
                if (!suppressSearch) applySearch(q);
            }
        });
        search.setOnEditorActionListener((v, action, ev) -> {
            hideKeyboard();
            if (channelAdapter.getCount() > 0) {
                grid.setSelection(0);
                grid.requestFocus();
            }
            return true;
        });

        View.OnKeyListener topBarDownListener = (v, code, ev) -> {
            if (ev.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_DPAD_DOWN) {
                String q = search != null ? search.getText().toString().trim() : "";
                if (!q.isEmpty() && channelAdapter != null && channelAdapter.getCount() > 0) {
                    hideKeyboard();
                    grid.setSelection(0);
                    grid.requestFocus();
                    return true;
                }
            }
            return false;
        };
        search.setOnKeyListener(topBarDownListener);
        filterBtn.setOnKeyListener(topBarDownListener);
        refreshBtn.setOnKeyListener(topBarDownListener);
        optionsBtn.setOnKeyListener(topBarDownListener);

        refreshBtn.setOnClickListener(v -> download(true, false));
        optionsBtn.setOnClickListener(v -> showOptionsDialog());

        if (!groups.isEmpty()) {
            rebuildHorizontalTabs();
            updateSidebarHeaderState();
            if (keepQuery != null && !keepQuery.isEmpty()) {
                suppressSearch = true;
                search.setText(keepQuery);
                suppressSearch = false;
                applySearch(keepQuery);
            } else {
                showGroup(currentGroup);
            }
            updateCheckSummary();
        }
        if (loading) showLoading(true, I18n.tr("downloading"));
    }

    private void updateTopBarFocusDown(String q) {
        boolean hasQuery = q != null && !q.isEmpty();
        int targetId;
        if (hasQuery && channelAdapter != null && channelAdapter.getCount() > 0) {
            targetId = R.id.grid;
        } else if (btnGroupFavs != null) {
            targetId = R.id.btn_group_favs;
        } else if (btnGroupTodos != null) {
            targetId = R.id.btn_group_todos;
        } else {
            targetId = View.NO_ID;
        }
        View[] topControls = { search, filterBtn, refreshBtn, optionsBtn };
        for (View v : topControls) {
            if (v != null) v.setNextFocusDownId(targetId);
        }
    }

    // ---------------------------------------------------------------- PiP en Inicio (abajo a la derecha, con audio, fluido)

    private void setupPipView() {
        if (pipBox == null || pipVideoContainer == null) return;
        pipBox.setOnFocusChangeListener((v, hasFocus) -> {
            if (pipHint != null) {
                pipHint.setText(I18n.tr("pip_hint_home"));
                pipHint.setVisibility(hasFocus || v.isHovered() ? View.VISIBLE : View.GONE);
            }
        });
        pipBox.setOnHoverListener((v, ev) -> {
            boolean hovered = ev.getAction() != MotionEvent.ACTION_HOVER_EXIT;
            if (pipHint != null) {
                pipHint.setText(I18n.tr("pip_hint_home"));
                pipHint.setVisibility(hovered || v.hasFocus() ? View.VISIBLE : View.GONE);
            }
            return false;
        });
        pipBox.setOnClickListener(v -> {
            if (pipLongPressHandled) {
                pipLongPressHandled = false;
                return;
            }
            openPipFullscreen();
        });
        pipBox.setOnLongClickListener(v -> {
            pipLongPressHandled = true;
            closePip();
            return true;
        });
        pipBox.setOnKeyListener((v, code, ev) -> {
            if (code == KeyEvent.KEYCODE_DPAD_LEFT && ev.getAction() == KeyEvent.ACTION_DOWN
                    && grid != null && channelAdapter != null && channelAdapter.getCount() > 0) {
                grid.requestFocus();
                return true;
            }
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
                    openPipFullscreen();
                }
                pipLongPressHandled = false;
                return true;
            }
            return false;
        });
    }

    private void resetPipBoxTransform() {
        if (pipBox == null) return;
        pipBox.animate().cancel();
        pipBox.setScaleX(1f);
        pipBox.setScaleY(1f);
        pipBox.setTranslationX(0f);
        pipBox.setTranslationY(0f);
        pipBox.setAlpha(1f);
    }

    private void applyPipBrightnessOverlay() {
        if (pipBrightnessOverlay == null) return;
        int pct = prefs != null ? prefs.getInt("player_brightness", 100) : 100;
        float eff = (pct / 100.0f) * PlayerActivity.getSleepFadeFactor();
        float alpha = Math.max(0f, Math.min(1f, 1.0f - eff));
        pipBrightnessOverlay.setAlpha(alpha);
    }

    private void updatePipPlayback() {
        if (pipBox == null || pipVideoContainer == null) return;
        pipAnimating = false;
        resetPipBoxTransform();
        applyPipBrightnessOverlay();
        Channel pip = Channel.pipChannel;
        if (pip == null) {
            PipController.stopAndRelease();
            pipBox.setVisibility(View.GONE);
            if (groupsView != null) groupsView.setNextFocusDownId(View.NO_ID);
            if (grid != null) grid.setNextFocusDownId(View.NO_ID);
            ensureValidFocusInMain();
            return;
        }
        if (pipTitle != null) pipTitle.setText(pip.name);
        if (pipHint != null) {
            pipHint.setText(I18n.tr("pip_hint_home"));
            pipHint.setVisibility(pipBox.hasFocus() ? View.VISIBLE : View.GONE);
        }
        pipBox.setVisibility(View.VISIBLE);
        if (groupsView != null) groupsView.setNextFocusDownId(R.id.pip_box);
        if (grid != null) grid.setNextFocusDownId(R.id.pip_box);
        PipController.attach(this, pipVideoContainer, pip, false);
    }

    private void ensureValidFocusInMain() {
        View currentFocus = getCurrentFocus();
        if (currentFocus != null && currentFocus != mainRoot
                && currentFocus.getVisibility() == View.VISIBLE && currentFocus.isShown()) {
            return;
        }
        forceValidFocusInMain();
    }

    private void forceValidFocusInMain() {
        final View target;
        if (grid != null && channelAdapter != null && channelAdapter.getCount() > 0) {
            target = grid;
        } else if (btnGroupTodos != null) {
            target = btnGroupTodos;
        } else if (groupsTabs != null && groupsTabs.getChildCount() > 0) {
            target = groupsTabs.getChildAt(0);
        } else if (search != null) {
            target = search;
        } else {
            return;
        }
        target.requestFocus();
        target.post(target::requestFocus);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        if (ev.getAction() == KeyEvent.ACTION_DOWN) {
            int code = ev.getKeyCode();
            if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                    || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                View cur = getCurrentFocus();
                if (cur == null || cur == mainRoot || !cur.isShown()
                        || (cur == pipBox && (pipBox == null || pipBox.getVisibility() != View.VISIBLE))) {
                    forceValidFocusInMain();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(ev);
    }

    private void openPipFullscreen() {
        final Channel pip = Channel.pipChannel;
        if (pip == null || pipAnimating) return;

        final List<Channel> playList = channelAdapter != null && !channelAdapter.items.isEmpty()
                ? new ArrayList<>(channelAdapter.items)
                : new ArrayList<>(all);
        int foundIdx = -1;
        for (int i = 0; i < playList.size(); i++) {
            if (playList.get(i).url.equals(pip.url)) {
                foundIdx = i;
                break;
            }
        }
        if (foundIdx < 0) {
            playList.add(0, pip);
            foundIdx = 0;
        }
        final int targetIdx = foundIdx;

        final Runnable launchPlayer = () -> {
            pipAnimating = false;
            Channel.pipChannel = null;
            if (groupsView != null) groupsView.setNextFocusDownId(View.NO_ID);
            if (grid != null) grid.setNextFocusDownId(View.NO_ID);
            Channel.playing = playList;
            focusPipOnReturn = true;
            // Mantenemos pipBox expandido y el MediaPlayer vivo hasta que PlayerActivity adopte la vista sin salto
            startActivity(new Intent(MainActivity.this, PlayerActivity.class).putExtra("index", targetIdx));
            overridePendingTransition(0, 0);
        };

        // Transición animada del PiP hasta ocupar el tamaño de pantalla completa
        if (pipBox != null && pipBox.getVisibility() == View.VISIBLE
                && mainRoot != null && pipBox.getWidth() > 0 && pipBox.getHeight() > 0
                && mainRoot.getWidth() > 0 && mainRoot.getHeight() > 0) {
            pipAnimating = true;
            if (pipHint != null) pipHint.setVisibility(View.GONE);
            if (pipTitle != null) pipTitle.setVisibility(View.GONE);
            float rw = mainRoot.getWidth();
            float rh = mainRoot.getHeight();
            float pw = pipBox.getWidth();
            float ph = pipBox.getHeight();
            float scale = Math.min(rw / pw, rh / ph);
            float pipCenterX = pipBox.getX() + pw * 0.5f;
            float pipCenterY = pipBox.getY() + ph * 0.5f;
            float tx = (rw * 0.5f) - pipCenterX;
            float ty = (rh * 0.5f) - pipCenterY;
            pipBox.bringToFront();
            pipBox.animate()
                    .translationX(tx)
                    .translationY(ty)
                    .scaleX(scale)
                    .scaleY(scale)
                    .setDuration(200L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .withEndAction(launchPlayer)
                    .start();
        } else {
            launchPlayer.run();
        }
    }

    private void closePip() {
        pipAnimating = false;
        Channel.pipChannel = null;
        PipController.stopAndRelease();
        if (groupsView != null) groupsView.setNextFocusDownId(View.NO_ID);
        if (grid != null) grid.setNextFocusDownId(View.NO_ID);
        if (pipBox != null) {
            pipBox.clearFocus();
            resetPipBoxTransform();
            pipBox.setVisibility(View.GONE);
        }
        forceValidFocusInMain();
    }

    private void scheduleShowGroup(final int groupIdx) {
        if (pendingGroup != null) ui.removeCallbacks(pendingGroup);
        pendingGroup = () -> showGroup(groupIdx);
        ui.postDelayed(pendingGroup, 140);
    }

    private void applyUiStrings() {
        updateFilterButton();
        if (refreshBtn != null) refreshBtn.setText(I18n.tr("refresh"));
        if (optionsBtn != null) optionsBtn.setText(I18n.tr("options"));
        if (search != null) search.setHint(I18n.tr("search_hint"));
        if (todosNameView != null) todosNameView.setText(I18n.tr("all"));
        if (footerHint != null) {
            footerHint.setText(I18n.tr(groupsView != null ? "footer_tv" : "footer_touch"));
        }
        if (pipHint != null) {
            pipHint.setText(I18n.tr("pip_hint_home"));
        }
    }

    /** Coloca el cursor y foco inicial en «Todos» (índice 0) al arrancar la app. */
    private void focusTodosCategory() {
        currentGroup = 0;
        if (search != null) search.clearFocus();
        hideKeyboard();
        if (btnGroupTodos != null) {
            btnGroupTodos.requestFocus();
            btnGroupTodos.post(btnGroupTodos::requestFocus);
        } else if (groupsTabs != null && groupsTabs.getChildCount() > 0) {
            final View tab = groupsTabs.getChildAt(0);
            tab.requestFocus();
            tab.post(tab::requestFocus);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        String q = search != null ? search.getText().toString().trim() : "";
        int firstPos = grid != null ? grid.getFirstVisiblePosition() : 0;
        setupViews(q);
        if (grid != null && firstPos > 0 && firstPos < channelAdapter.getCount()) {
            grid.setSelection(firstPos);
        }
        updatePipPlayback();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfilePreferences();
        applyUiStrings();
        if (!all.isEmpty()) {
            String preserveKey = (currentGroup >= 0 && currentGroup < groups.size())
                    ? groups.get(currentGroup).key
                    : null;
            rebuildGroupsList(preserveKey);
            refreshVisible();
        }
        updatePipPlayback();
        ensureValidFocusInMain();
        if (focusPipOnReturn) {
            focusPipOnReturn = false;
            if (Channel.pipChannel != null && pipBox != null && pipBox.getVisibility() == View.VISIBLE) {
                pipBox.requestFocus();
                pipBox.post(pipBox::requestFocus);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (pipBox != null && Channel.pipChannel == null) {
            resetPipBoxTransform();
            if (pipTitle != null) pipTitle.setVisibility(View.VISIBLE);
            pipBox.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        checker.setListener(null);
        if (isFinishing()) {
            Channel.pipChannel = null;
            PipController.stopAndRelease();
            PlayerActivity.clearGlobalSleep();
        }
    }

    @Override
    public void onBackPressed() {
        if (search != null && search.getText().length() > 0) {
            search.setText("");
            if (btnGroupTodos != null) btnGroupTodos.requestFocus();
            return;
        }
        // Si PiP está abierto en el menú: doble Back rápido tras salir del reproductor cierra el PiP;
        // si no, Back restaura el PiP a pantalla completa.
        if (Channel.pipChannel != null && !pipAnimating) {
            long now = SystemClock.elapsedRealtime();
            if (now - lastAutoPipExitElapsedMs < PIP_QUICK_BACK_CLOSE_MS) {
                lastAutoPipExitElapsedMs = 0L;
                closePip();
                return;
            }
            openPipFullscreen();
            return;
        }
        // Doble toque en Back para cerrar la aplicación
        long now = SystemClock.elapsedRealtime();
        if (now - lastBackPressElapsedMs < BACK_DOUBLE_TAP_MS) {
            super.onBackPressed();
            return;
        }
        lastBackPressElapsedMs = now;
        toast(I18n.tr("back_exit_toast"));
    }

    // ---------------------------------------------------------------- datos

    private String playlistUrl() { return prefs.getString("url", DEFAULT_URL); }

    private File cacheFile() {
        int pId = Profiles.getActiveId(this);
        return new File(getFilesDir(), pId <= 0 ? "playlist.m3u" : ("playlist_p" + pId + ".m3u"));
    }

    private void loadInitial() {
        final File cache = cacheFile();
        if (!cache.exists()) { download(false, false); return; }
        showLoading(true, I18n.tr("loading"));
        new Thread(() -> {
            List<Channel> list = null;
            try { list = M3u.parse(cache); } catch (IOException ignored) { }
            final List<Channel> res = list;
            ui.post(() -> {
                if (isFinishing()) return;
                showLoading(false, null);
                if (res != null && !res.isEmpty()) setChannels(res);
                long age = System.currentTimeMillis() - prefs.getLong("updated", 0);
                if (res == null || res.isEmpty() || age > STALE_MS) download(false, false);
            });
        }).start();
    }

    private void reloadCachedCategoriesForLanguage() {
        if (!all.isEmpty()) {
            for (Channel c : all) {
                c.groups = M3u.translateGroupKeys(c.groupKeys);
            }
            setChannels(all);
            return;
        }
        final File cache = cacheFile();
        if (!cache.exists()) return;
        new Thread(() -> {
            List<Channel> list = null;
            try { list = M3u.parse(cache); } catch (IOException ignored) { }
            final List<Channel> res = list;
            ui.post(() -> {
                if (isFinishing()) return;
                if (res != null && !res.isEmpty()) setChannels(res);
            });
        }).start();
    }

    private void download(final boolean manual, final boolean fallbackToDefaultOnFail) {
        final int token = ++downloadToken;
        loading = true;
        showLoading(true, I18n.tr("downloading"));
        final String url = playlistUrl();
        new Thread(() -> {
            List<Channel> list = null;
            String err = null;
            boolean usedFallbackUrl = false;
            try {
                File tmp = new File(getFilesDir(), "playlist_" + token + ".tmp");
                Net.download(url, tmp);
                if (token != downloadToken) {
                    tmp.delete();
                    return;
                }
                list = M3u.parse(tmp);
                if (list.isEmpty()) {
                    tmp.delete();
                    throw new IOException("0 channels");
                }
                File f = cacheFile();
                f.delete();
                if (!tmp.renameTo(f)) {
                    tmp.delete();
                    throw new IOException("Write error");
                }
                prefs.edit().putLong("updated", System.currentTimeMillis()).apply();
            } catch (Exception e) {
                if (token != downloadToken) return;
                err = e.getMessage() != null ? e.getMessage() : e.toString();
                if (fallbackToDefaultOnFail && !DEFAULT_URL.equals(url)) {
                    try {
                        File tmp = new File(getFilesDir(), "playlist_fb_" + token + ".tmp");
                        Net.download(DEFAULT_URL, tmp);
                        if (token != downloadToken) {
                            tmp.delete();
                            return;
                        }
                        list = M3u.parse(tmp);
                        if (!list.isEmpty()) {
                            File f = cacheFile();
                            f.delete();
                            tmp.renameTo(f);
                            prefs.edit()
                                    .putString("url", DEFAULT_URL)
                                    .putString("iptv_lang", DEFAULT_LANG)
                                    .putString("cat_mode", "default")
                                    .putLong("updated", System.currentTimeMillis())
                                    .apply();
                            usedFallbackUrl = true;
                        } else {
                            tmp.delete();
                        }
                    } catch (Exception ignored) { }
                }
            }
            final List<Channel> res = list;
            final String error = err;
            final boolean fallbackTriggered = usedFallbackUrl;
            ui.post(() -> {
                if (isFinishing() || token != downloadToken) return;
                loading = false;
                showLoading(false, null);
                if (res != null) {
                    if (manual || fallbackTriggered) checker.clear();
                    setChannels(res);
                    if (fallbackTriggered) {
                        toast(I18n.tr("toast_fallback_lang") + " (" + error + ")");
                    } else if (manual) {
                        toast(I18n.tr("toast_updated") + res.size() + I18n.tr("channels_word"));
                    }
                } else if (all.isEmpty()) {
                    empty.setText(I18n.tr("download_err") + error);
                    empty.setVisibility(View.VISIBLE);
                    if (refreshBtn != null) refreshBtn.requestFocus();
                } else {
                    toast(I18n.tr("toast_offline_cache") + " (" + error + ")");
                }
            });
        }).start();
    }

    private List<Channel> favChannelsList() {
        List<Channel> out = new ArrayList<>();
        for (Channel c : all) {
            if (favs.contains(c.url)) out.add(c);
        }
        return out;
    }

    /** Canales pertenecientes al menos a una sección visible (filtrada). */
    private List<Channel> filteredAllChannels() {
        if (hiddenSections.isEmpty()) return all;
        List<Channel> out = new ArrayList<>();
        for (Channel c : all) {
            String[] keys = (c.groupKeys != null && c.groupKeys.length > 0)
                    ? c.groupKeys
                    : M3u.parseGroupKeys(null);
            for (String k : keys) {
                if (!hiddenSections.contains(k.toLowerCase(Locale.ROOT))) {
                    out.add(c);
                    break;
                }
            }
        }
        return out;
    }

    private void rebuildGroupsList(String preserveGroupKey) {
        groups.clear();
        allDiscoveredSections.clear();
        // Index 0: All ("Todos") — sólo canales de las secciones visibles/filtradas
        groups.add(new Group("__all__", I18n.tr("all"), filteredAllChannels(), false));
        // Index 1: Favorites ("Favoritos")
        groups.add(new Group("__favs__", I18n.tr("favs_group"), favChannelsList(), false));

        Map<String, List<Channel>> byKey = new HashMap<>();
        Map<String, String> keyToDisplay = new HashMap<>();
        for (Channel c : all) {
            String[] keys = (c.groupKeys != null && c.groupKeys.length > 0)
                    ? c.groupKeys
                    : M3u.parseGroupKeys(null);
            for (String k : keys) {
                String normKey = k.toLowerCase(Locale.ROOT);
                String display = I18n.category(normKey);
                keyToDisplay.put(normKey, display);
                List<Channel> l = byKey.get(normKey);
                if (l == null) {
                    l = new ArrayList<>();
                    byKey.put(normKey, l);
                }
                l.add(c);
            }
        }

        final Collator collator = Collator.getInstance(new Locale(I18n.currentLang()));
        Map<String, Group> groupMap = new HashMap<>();
        List<Group> favSecList = new ArrayList<>();
        List<Group> normalSecList = new ArrayList<>();

        for (Map.Entry<String, List<Channel>> e : byKey.entrySet()) {
            String k = e.getKey();
            String disp = keyToDisplay.get(k);
            boolean isFavSec = favSections.contains(k);
            Group g = new Group(k, disp, e.getValue(), isFavSec);
            groupMap.put(k, g);
            if (isFavSec) favSecList.add(g);
            else normalSecList.add(g);
        }

        Collections.sort(favSecList, (a, b) -> collator.compare(a.name, b.name));
        Collections.sort(normalSecList, (a, b) -> collator.compare(a.name, b.name));

        // Si el usuario tiene un orden personalizado de secciones, lo respetamos primero
        Set<String> addedKeys = new HashSet<>();
        if (!sectionOrder.isEmpty()) {
            for (String k : sectionOrder) {
                Group g = groupMap.get(k);
                if (g != null && addedKeys.add(k)) {
                    allDiscoveredSections.add(g);
                }
            }
        }
        for (Group g : favSecList) {
            if (addedKeys.add(g.key)) allDiscoveredSections.add(g);
        }
        for (Group g : normalSecList) {
            if (addedKeys.add(g.key)) allDiscoveredSections.add(g);
        }

        for (Group g : allDiscoveredSections) {
            if (!hiddenSections.contains(g.key)) {
                groups.add(g);
            }
        }

        if (preserveGroupKey != null) {
            int found = -1;
            for (int i = 0; i < groups.size(); i++) {
                if (preserveGroupKey.equals(groups.get(i).key)) {
                    found = i;
                    break;
                }
            }
            currentGroup = found >= 0 ? found : 0;
        }
        if (currentGroup < 0 || currentGroup >= groups.size()) {
            currentGroup = 0;
        }
    }

    private void setChannels(List<Channel> list) {
        all = list;
        String preserveKey = (currentGroup >= 0 && currentGroup < groups.size())
                ? groups.get(currentGroup).key
                : null;
        rebuildGroupsList(preserveKey);
        if (groupAdapter != null) groupAdapter.notifyDataSetChanged();
        if (!initialFocusSet) {
            currentGroup = 0; // Always starts on "All"
        }
        rebuildHorizontalTabs();
        updateSidebarHeaderState();
        showGroup(currentGroup);
        if (!initialFocusSet) {
            initialFocusSet = true;
            focusTodosCategory();
        }
        updateCheckSummary();
        if (autoHideDead) {
            checker.start(all);
        }
    }

    /** Alterna una sección como favorita al mantener presionado OK (o pulsar MENU) y la sube justo debajo de Todos/Favoritos. */
    private void toggleSectionFav(int groupIdx) {
        if (groupIdx < 2 || groupIdx >= groups.size()) return;
        Group target = groups.get(groupIdx);
        String key = target.key;
        String displayName = target.name;
        if (favSections.remove(key)) {
            toast(I18n.tr("sec_fav_removed") + displayName);
        } else {
            favSections.add(key);
            toast(I18n.tr("sec_fav_added") + displayName);
            if (!sectionOrder.isEmpty()) {
                sectionOrder.remove(key);
                sectionOrder.add(0, key);
                prefs.edit().putString("section_order", serializeOrderList(sectionOrder)).apply();
            }
        }
        prefs.edit().putStringSet("fav_sections", new HashSet<>(favSections)).apply();

        rebuildGroupsList(key);
        if (groupAdapter != null) groupAdapter.notifyDataSetChanged();
        rebuildHorizontalTabs();

        int newGroupIdx = 0;
        for (int i = 2; i < groups.size(); i++) {
            if (key.equals(groups.get(i).key)) {
                newGroupIdx = i;
                break;
            }
        }
        if (newGroupIdx >= 2) {
            currentGroup = newGroupIdx;
            final int listPos = newGroupIdx - 2;
            showGroup(currentGroup);
            if (groupsView != null) {
                groupsView.setItemChecked(listPos, true);
                groupsView.setSelection(listPos);
                groupsView.requestFocus();
                groupsView.post(() -> {
                    groupsView.setSelection(listPos);
                    groupAdapter.notifyDataSetChanged();
                });
            }
        } else {
            updateSidebarHeaderState();
        }
    }

    private void updateSidebarHeaderState() {
        if (groups.size() < 2) return;
        if (favsNameView != null) favsNameView.setText(I18n.tr("favs_group"));
        if (favsCountView != null) favsCountView.setText(String.valueOf(visibleCount(groups.get(1).items)));
        if (todosNameView != null) todosNameView.setText(I18n.tr("all"));
        if (todosCountView != null) todosCountView.setText(String.valueOf(visibleCount(groups.get(0).items)));
        if (btnGroupTodos != null) btnGroupTodos.setActivated(currentGroup == 0);
        if (btnGroupFavs != null) btnGroupFavs.setActivated(currentGroup == 1);
        if (groupsView != null) {
            if (currentGroup >= 2) {
                groupsView.setItemChecked(currentGroup - 2, true);
            } else {
                int checked = groupsView.getCheckedItemPosition();
                if (checked >= 0) groupsView.setItemChecked(checked, false);
            }
            if (currentGroup == 0) grid.setNextFocusLeftId(R.id.btn_group_todos);
            else if (currentGroup == 1) grid.setNextFocusLeftId(R.id.btn_group_favs);
            else grid.setNextFocusLeftId(R.id.groups);
        }
    }

    private void rebuildHorizontalTabs() {
        if (groupsTabs == null) return;
        groupsTabs.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int padH = (int) (13 * d);
        int padV = (int) (7 * d);
        int margin = (int) (6 * d);

        // Favoritos primero, luego Todos, luego categorías visibles
        if (groups.size() >= 2) {
            addHorizontalCategoryTab(1, groups.get(1), padH, padV, 0);
            addHorizontalCategoryTab(0, groups.get(0), padH, padV, margin);
            for (int i = 2; i < groups.size(); i++) {
                addHorizontalCategoryTab(i, groups.get(i), padH, padV, margin);
            }
        } else {
            for (int i = 0; i < groups.size(); i++) {
                addHorizontalCategoryTab(i, groups.get(i), padH, padV, i == 0 ? 0 : margin);
            }
        }
    }

    private void addHorizontalCategoryTab(final int pos, Group g, int padH, int padV, int marginStart) {
        TextView tab = new TextView(this);
        tab.setTypeface(Fonts.get(this));
        String prefix = (pos == 1 || g.isFavSection) ? "★ " : "";
        tab.setText(prefix + g.name + "  " + visibleCount(g.items));
        tab.setTextSize(14);
        tab.setSingleLine(true);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(padH, padV, padH, padV);
        tab.setFocusable(true);
        tab.setTag(pos);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (marginStart > 0) lp.setMarginStart(marginStart);
        tab.setLayoutParams(lp);
        styleHorizontalTab(this, tab, pos == currentGroup, pos == 1 || g.isFavSection);
        tab.setOnClickListener(v -> showGroup(pos));
        if (pos >= 2) {
            tab.setOnLongClickListener(v -> {
                toggleSectionFav(pos);
                return true;
            });
        }
        groupsTabs.addView(tab);
    }

    private void updateHorizontalTabsSelection() {
        if (groupsTabs == null) return;
        int count = groupsTabs.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = groupsTabs.getChildAt(i);
            Object tag = child.getTag();
            if (!(tag instanceof Integer) || !(child instanceof TextView)) continue;
            int groupIdx = (Integer) tag;
            if (groupIdx < 0 || groupIdx >= groups.size()) continue;
            TextView tab = (TextView) child;
            Group g = groups.get(groupIdx);
            String prefix = (groupIdx == 1 || g.isFavSection) ? "★ " : "";
            tab.setText(prefix + g.name + "  " + visibleCount(g.items));
            styleHorizontalTab(this, tab, groupIdx == currentGroup, groupIdx == 1 || g.isFavSection);
            if (groupIdx == currentGroup && groupsScroll != null) {
                final View target = tab;
                groupsScroll.post(() -> {
                    int scrollX = target.getLeft() - (groupsScroll.getWidth() - target.getWidth()) / 2;
                    groupsScroll.smoothScrollTo(Math.max(0, scrollX), 0);
                });
            }
        }
    }

    private static void styleHorizontalTab(Context c, TextView tab, boolean active, boolean isFav) {
        tab.setBackgroundResource(R.drawable.group_bg);
        tab.setActivated(active);
        Fonts.setBoldState(tab, Fonts.get(c), Fonts.getBold(c), active || tab.hasFocus());
        if (isFav && !active) {
            tab.setTextColor(ORANGE_TEXT_COLORS);
        } else {
            tab.setTextColor(BTN_TEXT_COLORS);
        }
    }

    /** Canales que se muestran según el filtro «Sólo activos» y el toggle «Mostrar canales favoritos arriba». */
    private List<Channel> visible(List<Channel> l) {
        List<Channel> base;
        if (!hideDead) {
            base = new ArrayList<>(l);
        } else {
            base = new ArrayList<>(l.size());
            for (Channel c : l) if (!checker.isDead(c.url)) base.add(c);
        }
        if (favsOnTop && !favs.isEmpty() && base.size() > 1) {
            List<Channel> top = new ArrayList<>();
            List<Channel> rest = new ArrayList<>(base.size());
            for (Channel c : base) {
                if (favs.contains(c.url)) top.add(c);
                else rest.add(c);
            }
            if (!top.isEmpty() && !rest.isEmpty()) {
                top.addAll(rest);
                return top;
            }
        }
        return base;
    }

    private int visibleCount(List<Channel> l) {
        if (!hideDead) return l.size();
        int n = 0;
        for (Channel c : l) if (!checker.isDead(c.url)) n++;
        return n;
    }

    private void updateFilterButton() {
        if (filterBtn == null) return;
        filterBtn.setText(I18n.tr("filters"));
        filterBtn.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_filter, 0, 0, 0);
    }

    private void updateCheckSummary() {
        if (checkView == null || checker.isRunning()) return;
        int dead = 0;
        for (Channel c : all) if (checker.isDead(c.url)) dead++;
        checkView.setText(dead == 0 ? "" : (all.size() - dead) + I18n.tr("active_count")
                + dead + I18n.tr(hideDead ? "hidden_dead" : "no_signal"));
    }

    private void refreshVisible() {
        if (groups.size() < 2) return;
        groups.set(0, new Group("__all__", I18n.tr("all"), filteredAllChannels(), false));
        groups.set(1, new Group("__favs__", I18n.tr("favs_group"), favChannelsList(), false));
        groupAdapter.notifyDataSetChanged();
        updateSidebarHeaderState();
        updateHorizontalTabsSelection();
        Object sel = grid.getSelectedItem();
        boolean focused = grid.hasFocus();
        String q = search.getText().toString().trim();
        if (q.isEmpty()) showGroup(currentGroup); else applySearch(q);
        if (sel != null) {
            int i = channelAdapter.items.indexOf(sel);
            if (i >= 0) grid.setSelection(i);
        }
        if (focused && channelAdapter.getCount() == 0 && btnGroupTodos != null) btnGroupTodos.requestFocus();
        updateCheckSummary();
    }

    private void toggleFav(Channel c) {
        if (c == null) return;
        if (favs.remove(c.url)) {
            toast(I18n.tr("fav_removed") + c.name);
        } else {
            favs.add(c.url);
            toast(I18n.tr("fav_added") + c.name);
        }
        prefs.edit().putStringSet("favs", new HashSet<>(favs)).apply();
        int sel = grid.getSelectedItemPosition();
        refreshVisible();
        if (sel >= 0 && sel < channelAdapter.getCount()) grid.setSelection(sel);
    }

    // ---------------------------------------------------------------- vista

    private void showGroup(int pos) {
        if (pos < 0 || pos >= groups.size()) return;
        currentGroup = pos;
        updateSidebarHeaderState();
        updateHorizontalTabsSelection();
        if (search.getText().length() > 0) {
            suppressSearch = true;
            search.setText("");
            suppressSearch = false;
            updateTopBarFocusDown("");
        }
        Group g = groups.get(pos);
        List<Channel> items = visible(g.items);
        channelAdapter.set(items);
        int hidden = g.items.size() - items.size();
        String title = ((pos == 1 || g.isFavSection) ? "★ " : "") + g.name.toLowerCase(Locale.ROOT);
        status.setText(title + "  ·  " + items.size() + I18n.tr("channels_word")
                + (hidden > 0 ? "  (" + hidden + I18n.tr("hidden_word") + ")" : ""));
        if (items.isEmpty()) {
            if (pos == 1) {
                empty.setText(I18n.tr("empty_favs"));
            } else {
                empty.setText(hidden > 0 ? I18n.tr("empty_dead") : I18n.tr("empty_group"));
            }
            empty.setVisibility(View.VISIBLE);
        } else {
            empty.setVisibility(View.GONE);
        }
    }

    private void applySearch(String q) {
        if (q.isEmpty()) { showGroup(currentGroup); return; }
        String k = M3u.normalize(q);
        List<Channel> matched = new ArrayList<>();
        for (Channel c : all) if (c.key.contains(k)) matched.add(c);
        List<Channel> res = visible(matched);
        channelAdapter.set(res);
        updateTopBarFocusDown(q);
        status.setText(I18n.tr("search_label") + q + "»  ·  " + res.size() + I18n.tr("results_word"));
        empty.setText(I18n.tr("no_results") + q + "».");
        empty.setVisibility(res.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private List<Channel> buildPlayerList() {
        boolean inFavs = currentGroup == 1
                && (search == null || search.getText().toString().trim().isEmpty());
        if (inFavs && groups.size() > 1) {
            return new ArrayList<>(visible(groups.get(1).items));
        }
        if (!groups.isEmpty()) {
            return new ArrayList<>(visible(groups.get(0).items));
        }
        return new ArrayList<>(visible(all));
    }

    private void play(int pos) {
        if (pos < 0 || pos >= channelAdapter.getCount()) return;
        Channel target = channelAdapter.getItem(pos);
        // Si el usuario presiona el mismo canal que ya está en PiP, restauramos la transmisión sin duplicar audio
        if (target != null && Channel.pipChannel != null && target.url.equals(Channel.pipChannel.url)) {
            openPipFullscreen();
            return;
        }
        List<Channel> playList = buildPlayerList();
        int idx = 0;
        if (target != null) {
            int found = -1;
            for (int i = 0; i < playList.size(); i++) {
                if (playList.get(i).url.equals(target.url)) {
                    found = i;
                    break;
                }
            }
            if (found < 0) playList.add(0, target);
            else idx = found;
        }
        Channel.playing = playList;
        focusPipOnReturn = true;
        startActivity(new Intent(this, PlayerActivity.class).putExtra("index", idx));
    }

    private void showLoading(boolean on, String msg) {
        if (progress != null) {
            if (on) progress.show();
            else progress.hideGracefully();
        }
        if (on) {
            if (empty != null) empty.setVisibility(View.GONE);
            if (status != null) status.setText(msg);
        }
    }

    // ---------------------------------------------------------------- Metro Selector Component

    private static final class MetroSelector extends LinearLayout {
        private final TextView labelView;
        private List<String> items = new ArrayList<>();
        private int selectedIndex = 0;
        private String dialogTitle = "";
        private Runnable onChanged;
        private Runnable onLockedClick;
        private boolean locked;

        MetroSelector(Context ctx) {
            super(ctx);
            float d = ctx.getResources().getDisplayMetrics().density;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setBackgroundResource(R.drawable.field_bg);
            setFocusable(true);
            setClickable(true);
            int padH = (int) (10 * d);
            int padV = (int) (6 * d);
            setPadding(padH, padV, padH, padV);

            labelView = new TextView(ctx);
            labelView.setTextColor(0xFFFFFFFF);
            labelView.setTextSize(14);
            labelView.setSingleLine(true);
            addView(labelView, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView arrow = new TextView(ctx);
            arrow.setText("▾");
            arrow.setTextColor(0xFF00B4F5);
            arrow.setTextSize(14);
            LayoutParams alp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.setMarginStart((int) (6 * d));
            addView(arrow, alp);

            setOnClickListener(v -> {
                if (locked) {
                    if (onLockedClick != null) onLockedClick.run();
                } else {
                    openPopup();
                }
            });
        }

        void setItems(List<String> list, int selIdx, String title) {
            items = new ArrayList<>(list);
            dialogTitle = title != null ? title : "";
            setSelection(selIdx, false);
        }

        void setItems(String[] arr, int selIdx, String title) {
            List<String> l = new ArrayList<>(arr.length);
            Collections.addAll(l, arr);
            setItems(l, selIdx, title);
        }

        void setSelection(int idx, boolean fireCallback) {
            if (items.isEmpty()) {
                selectedIndex = 0;
                labelView.setText("");
                return;
            }
            selectedIndex = Math.max(0, Math.min(items.size() - 1, idx));
            labelView.setText(items.get(selectedIndex));
            if (fireCallback && onChanged != null) onChanged.run();
        }

        int getSelectedItemPosition() {
            return selectedIndex;
        }

        void setOnChangedListener(Runnable r) {
            onChanged = r;
        }

        /** Bloqueado: sigue siendo enfocable (para mostrar su ayuda) pero OK ejecuta onLockedClick. */
        void setLocked(boolean l) {
            locked = l;
            setAlpha(l ? 0.45f : 1f);
        }

        boolean isLocked() { return locked; }

        void setOnLockedClickListener(Runnable r) { onLockedClick = r; }

        private void openPopup() {
            if (items.isEmpty()) return;
            Modals.select(getContext(), dialogTitle, items, selectedIndex, pos -> {
                if (pos != selectedIndex) setSelection(pos, true);
            });
        }
    }

    private MetroSelector toggleSelector(String title, boolean on) {
        MetroSelector s = new MetroSelector(this);
        s.setId(View.generateViewId());
        s.setItems(new String[] { I18n.tr("disabled"), I18n.tr("enabled") }, on ? 1 : 0, title);
        return s;
    }

    private static boolean isOn(MetroSelector s) {
        return s.getSelectedItemPosition() == 1;
    }

    // ---------------------------------------------------------------- Diálogo Filtros (Secciones)

    private boolean sectionsSelectionIsMixed(List<Group> order) {
        boolean anyShown = false, anyHidden = false;
        for (Group g : order) {
            if (hiddenSections.contains(g.key)) anyHidden = true;
            else anyShown = true;
        }
        return anyShown && anyHidden;
    }

    private void showFilterSectionsDialog() {
        if (allDiscoveredSections.isEmpty()) return;
        float d = getResources().getDisplayMetrics().density;

        final Modals.Frame frame = Modals.frame(this, I18n.tr("filter_sections_title"));
        LinearLayout rootBox = frame.body;

        TextView sub = new TextView(this);
        sub.setText(I18n.tr("filter_sections_sub"));
        sub.setTextSize(12);
        sub.setTextColor(0xFF8E96A8);
        sub.setPadding(0, 0, 0, (int) (10 * d));
        rootBox.addView(sub);

        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        quickRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        quickRow.setPadding(0, 0, 0, (int) (10 * d));

        final Button btnAll = Modals.button(this, I18n.tr("select_all"));
        btnAll.setTextSize(12);
        quickRow.addView(btnAll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, (int) (34 * d)));

        final Button btnNone = Modals.button(this, I18n.tr("deselect_all"));
        btnNone.setTextSize(12);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, (int) (34 * d));
        nlp.setMarginStart((int) (8 * d));
        quickRow.addView(btnNone, nlp);
        btnAll.setNextFocusRightId(btnNone.getId());
        btnNone.setNextFocusLeftId(btnAll.getId());

        rootBox.addView(quickRow);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        final LinearLayout listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        rootBox.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (260 * d)));

        // Barra inferior: Restablecer (izquierda, pide confirmación) | Cerrar (derecha)
        final Button resetSecBtn = frame.addStart(I18n.tr("reset"));
        final Button closeSecBtn = frame.addEnd(I18n.tr("close"));

        // Tarjeta de ayuda lateral para Filtros
        final HintPanel hp = attachHintCardToFrame(frame, 880, 560);

        final List<Group> workingOrder = new ArrayList<>(allDiscoveredSections);

        final Runnable persistAndRebuild = () -> {
            sectionOrder.clear();
            for (Group g : workingOrder) sectionOrder.add(g.key);
            prefs.edit()
                    .putString("section_order", serializeOrderList(sectionOrder))
                    .putStringSet("hidden_sections", new HashSet<>(hiddenSections))
                    .apply();
            String preserveKey = (currentGroup >= 0 && currentGroup < groups.size())
                    ? groups.get(currentGroup).key
                    : null;
            rebuildGroupsList(preserveKey);
            if (groupAdapter != null) groupAdapter.notifyDataSetChanged();
            rebuildHorizontalTabs();
            updateSidebarHeaderState();
            showGroup(currentGroup);
        };

        final Runnable[] renderRows = new Runnable[1];
        renderRows[0] = () -> {
            listContainer.removeAllViews();
            int n = workingOrder.size();
            int[] cbIds = new int[n];
            int[] upIds = new int[n];
            int[] downIds = new int[n];
            CheckBox[] cbs = new CheckBox[n];
            Button[] ups = new Button[n];
            Button[] downs = new Button[n];

            for (int i = 0; i < n; i++) {
                cbIds[i] = View.generateViewId();
                upIds[i] = View.generateViewId();
                downIds[i] = View.generateViewId();
            }

            for (int i = 0; i < n; i++) {
                final int idx = i;
                final Group g = workingOrder.get(i);

                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, (int) (3 * d), 0, (int) (3 * d));

                CheckBox cb = new CheckBox(MainActivity.this);
                cb.setId(cbIds[i]);
                cb.setText((g.isFavSection ? "★ " : "") + g.name + " (" + visibleCount(g.items) + ")");
                cb.setTextColor(0xFFFFFFFF);
                cb.setTextSize(14);
                cb.setChecked(!hiddenSections.contains(g.key));
                cb.setOnCheckedChangeListener((b, checked) -> {
                    if (checked) hiddenSections.remove(g.key);
                    else hiddenSections.add(g.key);
                    persistAndRebuild.run();
                });
                cbs[i] = cb;
                row.addView(cb, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                Button upBtn = new Button(MainActivity.this);
                upBtn.setId(upIds[i]);
                upBtn.setText("▲");
                upBtn.setTextSize(12);
                upBtn.setTextColor(BTN_TEXT_COLORS);
                upBtn.setBackgroundResource(R.drawable.btn_bg);
                upBtn.setEnabled(idx > 0);
                upBtn.setFocusable(idx > 0);
                upBtn.setAlpha(idx > 0 ? 1f : 0.35f);
                upBtn.setPadding(0, 0, 0, 0);
                LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams((int) (36 * d), (int) (32 * d));
                ulp.setMarginStart((int) (6 * d));
                upBtn.setOnClickListener(v -> {
                    if (idx > 0) {
                        Collections.swap(workingOrder, idx, idx - 1);
                        persistAndRebuild.run();
                        final int newIdx = idx - 1;
                        renderRows[0].run();
                        listContainer.post(() -> {
                            if (newIdx >= 0 && newIdx < listContainer.getChildCount()) {
                                View targetRow = listContainer.getChildAt(newIdx);
                                if (targetRow instanceof ViewGroup && ((ViewGroup) targetRow).getChildCount() > 1) {
                                    View targetUp = ((ViewGroup) targetRow).getChildAt(1);
                                    View targetDown = ((ViewGroup) targetRow).getChildAt(2);
                                    if (targetUp.isEnabled()) targetUp.requestFocus();
                                    else if (targetDown.isEnabled()) targetDown.requestFocus();
                                }
                            }
                        });
                    }
                });
                ups[i] = upBtn;
                row.addView(upBtn, ulp);

                Button downBtn = new Button(MainActivity.this);
                downBtn.setId(downIds[i]);
                downBtn.setText("▼");
                downBtn.setTextSize(12);
                downBtn.setTextColor(BTN_TEXT_COLORS);
                downBtn.setBackgroundResource(R.drawable.btn_bg);
                downBtn.setEnabled(idx < n - 1);
                downBtn.setFocusable(idx < n - 1);
                downBtn.setAlpha(idx < n - 1 ? 1f : 0.35f);
                downBtn.setPadding(0, 0, 0, 0);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (36 * d), (int) (32 * d));
                dlp.setMarginStart((int) (4 * d));
                downBtn.setOnClickListener(v -> {
                    if (idx < workingOrder.size() - 1) {
                        Collections.swap(workingOrder, idx, idx + 1);
                        persistAndRebuild.run();
                        final int newIdx = idx + 1;
                        renderRows[0].run();
                        listContainer.post(() -> {
                            if (newIdx >= 0 && newIdx < listContainer.getChildCount()) {
                                View targetRow = listContainer.getChildAt(newIdx);
                                if (targetRow instanceof ViewGroup && ((ViewGroup) targetRow).getChildCount() > 2) {
                                    View targetDown = ((ViewGroup) targetRow).getChildAt(2);
                                    View targetUp = ((ViewGroup) targetRow).getChildAt(1);
                                    if (targetDown.isEnabled()) targetDown.requestFocus();
                                    else if (targetUp.isEnabled()) targetUp.requestFocus();
                                }
                            }
                        });
                    }
                });
                downs[i] = downBtn;
                row.addView(downBtn, dlp);

                listContainer.addView(row);
            }

            // Foco explícito; bajar desde la última fila prioriza «Cerrar»
            for (int i = 0; i < n; i++) {
                int prevCb = i > 0 ? cbIds[i - 1] : btnAll.getId();
                int nextCb = i < n - 1 ? cbIds[i + 1] : closeSecBtn.getId();
                cbs[i].setNextFocusUpId(prevCb);
                cbs[i].setNextFocusDownId(nextCb);
                cbs[i].setNextFocusRightId(ups[i].isEnabled() ? upIds[i] : downIds[i]);

                int prevUp = (i > 0 && ups[i - 1].isEnabled()) ? upIds[i - 1] : (i > 0 ? downIds[i - 1] : btnNone.getId());
                int nextUp = (i < n - 1 && ups[i + 1].isEnabled()) ? upIds[i + 1] : closeSecBtn.getId();
                ups[i].setNextFocusUpId(prevUp);
                ups[i].setNextFocusDownId(nextUp);
                ups[i].setNextFocusLeftId(cbIds[i]);
                if (downs[i].isEnabled()) ups[i].setNextFocusRightId(downIds[i]);

                int prevDown = (i > 0 && downs[i - 1].isEnabled()) ? downIds[i - 1] : btnNone.getId();
                int nextDown = (i < n - 1 && downs[i + 1].isEnabled()) ? downIds[i + 1] : (i < n - 1 ? upIds[i + 1] : closeSecBtn.getId());
                downs[i].setNextFocusUpId(prevDown);
                downs[i].setNextFocusDownId(nextDown);
                downs[i].setNextFocusLeftId(ups[i].isEnabled() ? upIds[i] : cbIds[i]);
            }
            if (n > 0) {
                btnAll.setNextFocusDownId(cbIds[0]);
                btnNone.setNextFocusDownId(cbIds[0]);
                resetSecBtn.setNextFocusUpId(cbIds[n - 1]);
                closeSecBtn.setNextFocusUpId(cbIds[n - 1]);
            }

            Fonts.apply(MainActivity.this, listContainer);
            for (int i = 0; i < n; i++) {
                final Group g = workingOrder.get(i);
                attachHint(cbs[i], hp, g.name, I18n.tr("hint_filter_section"));
                attachHint(ups[i], hp, I18n.tr("filter_sections_title"), I18n.tr("hint_filter_reorder"));
                attachHint(downs[i], hp, I18n.tr("filter_sections_title"), I18n.tr("hint_filter_reorder"));
            }
        };

        final Runnable selectAll = () -> {
            hiddenSections.clear();
            persistAndRebuild.run();
            renderRows[0].run();
        };
        final Runnable selectNone = () -> {
            for (Group g : workingOrder) hiddenSections.add(g.key);
            persistAndRebuild.run();
            renderRows[0].run();
        };
        // «Todas» / «Ninguna» piden confirmación sólo si hay secciones marcadas y desmarcadas a la vez
        btnAll.setOnClickListener(v -> {
            if (sectionsSelectionIsMixed(workingOrder)) {
                Modals.confirmEnd(this, I18n.tr("select_all"), I18n.tr("confirm_select_all"),
                        I18n.tr("mark_btn"), selectAll);
            } else {
                selectAll.run();
            }
        });
        btnNone.setOnClickListener(v -> {
            if (sectionsSelectionIsMixed(workingOrder)) {
                Modals.confirmEnd(this, I18n.tr("deselect_all"), I18n.tr("confirm_deselect_all"),
                        I18n.tr("unmark_btn"), selectNone);
            } else {
                selectNone.run();
            }
        });

        resetSecBtn.setOnClickListener(v -> Modals.confirm(this, I18n.tr("reset_confirm_title"),
                I18n.tr("reset_filters_confirm"), I18n.tr("reset"), () -> {
                    hiddenSections.clear();
                    sectionOrder.clear();
                    favSections.clear();
                    prefs.edit()
                            .remove("hidden_sections")
                            .remove("section_order")
                            .remove("fav_sections")
                            .apply();
                    rebuildGroupsList("__all__");
                    if (groupAdapter != null) groupAdapter.notifyDataSetChanged();
                    rebuildHorizontalTabs();
                    updateSidebarHeaderState();
                    showGroup(0);
                    workingOrder.clear();
                    workingOrder.addAll(allDiscoveredSections);
                    renderRows[0].run();
                    toast(I18n.tr("toast_reset"));
                }));

        closeSecBtn.setOnClickListener(v -> frame.dismiss());

        renderRows[0].run();
        frame.show();

        hp.show(I18n.tr("filter_sections_title"), I18n.tr("hint_filter_section"), null);
        attachHint(btnAll, hp, I18n.tr("select_all"), I18n.tr("hint_filter_mark_all"));
        attachHint(btnNone, hp, I18n.tr("deselect_all"), I18n.tr("hint_filter_unmark_all"));
        attachHint(resetSecBtn, hp, I18n.tr("reset"), I18n.tr("hint_filter_reset"));
        attachHint(closeSecBtn, hp, I18n.tr("close"), I18n.tr("hint_close"));
    }

    private HintPanel attachHintCardToFrame(Modals.Frame frame, int wideDp, int narrowDp) {
        final HintPanel hp = new HintPanel();
        LinearLayout hintCard = new LinearLayout(this);
        hintCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable hintBg = new GradientDrawable();
        hintBg.setColor(Modals.BG);
        hintBg.setStroke(Math.max(1, Modals.dp(this, 1)), 0xFF2B3548);
        hintCard.setBackground(hintBg);
        int hPad = Modals.dp(this, 16);
        hintCard.setPadding(hPad, hPad, hPad, hPad);

        hp.title = new TextView(this);
        hp.title.setTextSize(15);
        hp.title.setTextColor(0xFF00B4F5);
        hp.title.setPadding(0, 0, 0, Modals.dp(this, 8));
        hintCard.addView(hp.title);

        hp.body = new TextView(this);
        hp.body.setTextSize(13);
        hp.body.setTextColor(0xFFB8C0D0);
        hp.body.setLineSpacing(Modals.dp(this, 3), 1f);
        hintCard.addView(hp.body);

        hp.warn = new TextView(this);
        hp.warn.setTextSize(13);
        hp.warn.setTextColor(0xFFFF8C00);
        hp.warn.setLineSpacing(Modals.dp(this, 3), 1f);
        hp.warn.setPadding(0, Modals.dp(this, 10), 0, 0);
        hp.warn.setVisibility(View.GONE);
        hintCard.addView(hp.warn);

        LinearLayout root = new LinearLayout(this);
        float screenWdp = getResources().getConfiguration().screenWidthDp;
        if (screenWdp >= 600) {
            root.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(frame.card, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.65f));
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            hlp.setMarginStart(Modals.dp(this, 12));
            root.addView(hintCard, hlp);
            frame.widthPx = Modals.widthFor(this, wideDp);
        } else {
            root.setOrientation(LinearLayout.VERTICAL);
            root.addView(frame.card, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.topMargin = Modals.dp(this, 10);
            root.addView(hintCard, hlp);
            frame.widthPx = Modals.widthFor(this, narrowDp);
        }
        frame.root = root;
        return hp;
    }

    // ---------------------------------------------------------------- Opciones (General | Reproducción | Avanzado) + tarjeta de ayuda aparte

    private static final int FOCUS_NONE = 0;
    private static final int FOCUS_UI_LANG = 1;
    private static final int FOCUS_UI_SIZE = 2;
    private static final int FOCUS_PROFILE = 3;

    private interface WarnSource { String get(); }

    private static final class HintPanel {
        TextView title, body, warn;

        void show(String t, String b, String w) {
            title.setText(t);
            body.setText(b);
            if (w == null || w.isEmpty()) {
                warn.setVisibility(View.GONE);
            } else {
                warn.setText(w);
                warn.setVisibility(View.VISIBLE);
            }
        }
    }

    private void attachHint(View v, HintPanel hp, String t, String b) {
        attachHint(v, hp, t, b, null);
    }

    private void attachHint(View v, final HintPanel hp, final String t, final String b, final WarnSource warn) {
        if (v == null) return;
        final View.OnFocusChangeListener prev = v.getOnFocusChangeListener();
        v.setOnFocusChangeListener((view, hasFocus) -> {
            if (prev != null) prev.onFocusChange(view, hasFocus);
            if (hasFocus) hp.show(t, b, warn != null ? warn.get() : null);
        });
        v.setOnHoverListener((view, ev) -> {
            if (ev.getAction() != MotionEvent.ACTION_HOVER_EXIT) {
                hp.show(t, b, warn != null ? warn.get() : null);
            }
            return false;
        });
    }

    private TextView optLabel(String text, boolean first) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(0xFF00B4F5);
        t.setPadding(0, first ? 0 : Modals.dp(this, 10), 0, Modals.dp(this, 4));
        return t;
    }

    private LinearLayout.LayoutParams fieldLp() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Modals.dp(this, 36));
    }

    private void showOptionsDialog() {
        showOptionsDialog(0, FOCUS_NONE);
    }

    private void showOptionsDialog(final int initialTab, final int focusKey) {
        final Modals.Frame frame = Modals.frame(this, I18n.tr("opt_title"));
        final int dp6 = Modals.dp(this, 6);
        final int dp36 = Modals.dp(this, 36);

        // Pestañas: General | Reproducción | Avanzado (cambian al enfocarlas, sin confirmar)
        LinearLayout tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setPadding(0, 0, 0, Modals.dp(this, 12));
        final String[] tabNames = { I18n.tr("tab_general"), I18n.tr("tab_playback"), I18n.tr("tab_advanced") };
        final Button[] tabs = new Button[3];
        for (int i = 0; i < 3; i++) {
            Button tb = Modals.button(this, tabNames[i]);
            tb.setBackgroundResource(R.drawable.group_bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp36);
            if (i > 0) lp.setMarginStart(dp6);
            tabsRow.addView(tb, lp);
            tabs[i] = tb;
        }
        frame.body.addView(tabsRow);

        final int fixedScrollH = Math.min(Modals.dp(this, 320),
                Math.round(getResources().getDisplayMetrics().heightPixels * 0.54f));
        final ScrollView scroll = new ScrollView(this) {
            @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int mode = MeasureSpec.getMode(heightMeasureSpec);
                int size = MeasureSpec.getSize(heightMeasureSpec);
                int target = (mode == MeasureSpec.UNSPECIFIED) ? fixedScrollH : Math.min(fixedScrollH, size);
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(target, MeasureSpec.EXACTLY));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, 0, Modals.dp(this, 16));
        scroll.addView(col);
        frame.body.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final LinearLayout[] secs = new LinearLayout[3];
        for (int i = 0; i < 3; i++) {
            secs[i] = new LinearLayout(this);
            secs[i].setOrientation(LinearLayout.VERTICAL);
            col.addView(secs[i], new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // ================================================================ GENERAL
        // Perfil: «Perfil n» + última opción «Añadir perfil»
        secs[0].addView(optLabel(I18n.tr("profile_label"), true));
        LinearLayout profRow = new LinearLayout(this);
        profRow.setOrientation(LinearLayout.HORIZONTAL);
        profRow.setGravity(Gravity.CENTER_VERTICAL);

        final MetroSelector profileSelector = new MetroSelector(this);
        profileSelector.setId(View.generateViewId());
        List<String> profItems = new ArrayList<>();
        Collections.addAll(profItems, Profiles.getAllNames(this));
        profItems.add(I18n.tr("profile_add_item"));
        profileSelector.setItems(profItems, Profiles.getActiveIndex(this), I18n.tr("profile_label"));
        profRow.addView(profileSelector, new LinearLayout.LayoutParams(0, dp36, 1f));

        final Button renameProfileBtn = Modals.button(this, I18n.tr("profile_rename"));
        renameProfileBtn.setTextSize(12);
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp36);
        rblp.setMarginStart(dp6);
        profRow.addView(renameProfileBtn, rblp);

        final Button delProfileBtn = Modals.button(this, I18n.tr("profile_delete"));
        delProfileBtn.setTextSize(12);
        delProfileBtn.setVisibility(Profiles.getCount(this) > 1 ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams dblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp36);
        dblp.setMarginStart(dp6);
        profRow.addView(delProfileBtn, dblp);
        secs[0].addView(profRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Idioma de la aplicación
        secs[0].addView(optLabel(I18n.tr("opt_ui_lang"), false));
        final MetroSelector uiLangSelector = new MetroSelector(this);
        uiLangSelector.setId(View.generateViewId());
        String[] uiLangLabels = new String[I18n.UI_LANGUAGES.length];
        final String initialUiLang = prefs.getString("ui_lang", I18n.currentLang());
        int uiLangIdx = 0;
        for (int i = 0; i < I18n.UI_LANGUAGES.length; i++) {
            uiLangLabels[i] = I18n.UI_LANGUAGES[i][1];
            if (I18n.UI_LANGUAGES[i][0].equals(initialUiLang)) uiLangIdx = i;
        }
        uiLangSelector.setItems(uiLangLabels, uiLangIdx, I18n.tr("opt_ui_lang"));
        secs[0].addView(uiLangSelector, fieldLp());

        // Tamaño de la interfaz (Pequeño 0.8 | Normal 1.0 | Grande 1.1)
        secs[0].addView(optLabel(I18n.tr("ui_size_label"), false));
        final MetroSelector uiSizeSelector = new MetroSelector(this);
        uiSizeSelector.setId(View.generateViewId());
        int savedScaleIdx = Math.max(0, Math.min(Fonts.UI_SCALE_VALUES.length - 1, prefs.getInt("ui_scale_idx", 1)));
        uiSizeSelector.setItems(new String[] {
                I18n.tr("ui_size_small"), I18n.tr("ui_size_normal"), I18n.tr("ui_size_large")
        }, savedScaleIdx, I18n.tr("ui_size_label"));
        secs[0].addView(uiSizeSelector, fieldLp());

        // Catálogo de canales IPTV (bloqueado si «Usar URL personalizada» está activo en Avanzado)
        secs[0].addView(optLabel(I18n.tr("opt_iptv_lang"), false));
        String currentUrl = playlistUrl();
        String savedLang = prefs.getString("iptv_lang", DEFAULT_LANG);
        int langIdx = 0;
        boolean matchesPredefined = false;
        for (int i = 0; i < IPTV_LANGUAGES.length; i++) {
            String code = IPTV_LANGUAGES[i][0];
            if (languageUrl(code).equals(currentUrl)) {
                langIdx = i;
                matchesPredefined = true;
                break;
            } else if (code.equals(savedLang)) {
                langIdx = i;
            }
        }
        String savedCatMode = prefs.getString("cat_mode", matchesPredefined ? "default" : "custom");
        final boolean customMode = "custom".equals(savedCatMode) || !matchesPredefined;

        final MetroSelector langSelector = new MetroSelector(this);
        langSelector.setId(View.generateViewId());
        String[] langLabels = new String[IPTV_LANGUAGES.length];
        for (int i = 0; i < IPTV_LANGUAGES.length; i++) langLabels[i] = IPTV_LANGUAGES[i][1];
        langSelector.setItems(langLabels, langIdx, I18n.tr("opt_iptv_lang"));
        secs[0].addView(langSelector, fieldLp());

        // ================================================================ REPRODUCCIÓN
        secs[1].addView(optLabel(I18n.tr("auto_pip_label"), true));
        final MetroSelector autoPipSel = toggleSelector(I18n.tr("auto_pip_label"), prefs.getBoolean("auto_pip", true));
        secs[1].addView(autoPipSel, fieldLp());

        secs[1].addView(optLabel(I18n.tr("opt_quality"), false));
        final MetroSelector qSelector = new MetroSelector(this);
        qSelector.setId(View.generateViewId());
        int savedQ = prefs.getInt("pref_quality", 0);
        int qIdx = 0;
        for (int i = 0; i < QUALITY_VALUES.length; i++) {
            if (QUALITY_VALUES[i] == savedQ) { qIdx = i; break; }
        }
        qSelector.setItems(new String[] {
                I18n.tr("opt_q_auto"), I18n.tr("opt_q_2160"), I18n.tr("opt_q_1440"), I18n.tr("opt_q_1080"),
                I18n.tr("opt_q_720"), I18n.tr("opt_q_480"), I18n.tr("opt_q_360")
        }, qIdx, I18n.tr("opt_quality"));
        secs[1].addView(qSelector, fieldLp());

        secs[1].addView(optLabel(I18n.tr("cc_default_label"), false));
        final MetroSelector ccSel = toggleSelector(I18n.tr("cc_default_label"), prefs.getBoolean("cc_default_on", false));
        secs[1].addView(ccSel, fieldLp());

        // ================================================================ AVANZADO
        secs[2].addView(optLabel(I18n.tr("opt_show_only_active"), true));
        final MetroSelector onlyActiveSel = toggleSelector(I18n.tr("opt_show_only_active"), hideDead);
        secs[2].addView(onlyActiveSel, fieldLp());

        secs[2].addView(optLabel(I18n.tr("opt_hide_dead"), false));
        final MetroSelector autoHideSel = toggleSelector(I18n.tr("opt_hide_dead"), autoHideDead);
        secs[2].addView(autoHideSel, fieldLp());

        secs[2].addView(optLabel(I18n.tr("opt_favs_top"), false));
        final MetroSelector favsTopSel = toggleSelector(I18n.tr("opt_favs_top"), favsOnTop);
        secs[2].addView(favsTopSel, fieldLp());

        secs[2].addView(optLabel(I18n.tr("opt_custom_url_label"), false));
        final MetroSelector customUrlSel = toggleSelector(I18n.tr("opt_custom_url_label"), customMode);
        secs[2].addView(customUrlSel, fieldLp());

        final LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);
        urlRow.setPadding(0, dp6, 0, 0);

        final EditText customIpInput = new EditText(this);
        customIpInput.setId(View.generateViewId());
        customIpInput.setSingleLine(true);
        customIpInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        customIpInput.setHint(I18n.tr("opt_custom_ip_hint"));
        customIpInput.setTextColor(0xFFFFFFFF);
        customIpInput.setHintTextColor(0xFF8E96A8);
        customIpInput.setTextSize(14);
        customIpInput.setBackgroundResource(R.drawable.field_bg);
        int fieldPad = Modals.dp(this, 8);
        customIpInput.setPadding(fieldPad, 0, fieldPad, 0);
        String savedCustomIp = prefs.getString("custom_ip", "");
        if (customMode && savedCustomIp.isEmpty() && !matchesPredefined) savedCustomIp = currentUrl;
        customIpInput.setText(savedCustomIp);
        urlRow.addView(customIpInput, new LinearLayout.LayoutParams(0, dp36, 1f));

        final Button testBtn = Modals.button(this, I18n.tr("opt_test_btn"));
        testBtn.setTextSize(12);
        LinearLayout.LayoutParams tblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp36);
        tblp.setMarginStart(dp6);
        urlRow.addView(testBtn, tblp);
        secs[2].addView(urlRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView testResultView = new TextView(this);
        testResultView.setTextSize(13);
        testResultView.setPadding(0, Modals.dp(this, 6), 0, 0);
        testResultView.setVisibility(View.GONE);
        secs[2].addView(testResultView);

        // ================================================================ BARRA INFERIOR: Acerca de | Reestablecer ··· Cerrar
        final Button aboutBtn = frame.addStart(I18n.tr("about"));
        final Button resetBtn = frame.addStart(I18n.tr("reset"));
        final Button closeBtn = frame.addEnd(I18n.tr("close"));

        // ================================================================ Tarjeta de ayuda (modal aparte, a la derecha)
        final HintPanel hp = attachHintCardToFrame(frame, 940, 560);

        // ================================================================ Estado y navegación
        final int[] activeTab = { Math.max(0, Math.min(2, initialTab)) };
        final boolean[] reopening = { false };
        final View[] firstOf = { profileSelector, autoPipSel, onlyActiveSel };
        final View[] lastOf = new View[3];

        final android.text.method.KeyListener customIpKeyListener = customIpInput.getKeyListener();

        final WarnSource catalogWarn = () -> langSelector.isLocked()
                ? I18n.tr("custom_url_locked_hint") + "\n\n" + I18n.tr("custom_url_empty_fallback_hint")
                : null;
        final WarnSource customUrlWarn = () -> !isOn(customUrlSel)
                ? I18n.tr("custom_url_disabled_hint")
                : null;

        final Runnable updateCustomUrlState = () -> {
            boolean custom = isOn(customUrlSel);
            langSelector.setLocked(custom);
            // Input y botón Prueba siguen enfocables cuando están desactivados; OK los activa
            customIpInput.setEnabled(true);
            customIpInput.setFocusable(true);
            customIpInput.setFocusableInTouchMode(custom);
            customIpInput.setClickable(true);
            customIpInput.setCursorVisible(custom);
            customIpInput.setKeyListener(custom ? customIpKeyListener : null);
            customIpInput.setAlpha(custom ? 1f : 0.45f);
            testBtn.setEnabled(true);
            testBtn.setFocusable(true);
            testBtn.setAlpha(custom ? 1f : 0.45f);
            if (!custom) testResultView.setVisibility(View.GONE);
        };

        final Runnable refreshNav = () -> {
            lastOf[0] = langSelector;
            lastOf[1] = ccSel;
            lastOf[2] = customIpInput;
            customUrlSel.setNextFocusDownId(customIpInput.getId());
            customIpInput.setNextFocusUpId(customUrlSel.getId());
            customIpInput.setNextFocusRightId(testBtn.getId());
            customIpInput.setNextFocusDownId(closeBtn.getId());
            testBtn.setNextFocusLeftId(customIpInput.getId());
            testBtn.setNextFocusUpId(customUrlSel.getId());
            testBtn.setNextFocusDownId(closeBtn.getId());
            frame.setBarUpTarget(lastOf[activeTab[0]]);
            for (int i = 0; i < 3; i++) {
                tabs[i].setNextFocusDownId(firstOf[i].getId());
                firstOf[i].setNextFocusUpId(tabs[i].getId());
            }
        };

        final Runnable applyCatalog = () -> {
            boolean custom = isOn(customUrlSel);
            String raw = customIpInput.getText().toString().trim();
            // La URL se recuerda aunque se desactive el modo personalizado
            SharedPreferences.Editor ed = prefs.edit()
                    .putString("cat_mode", custom ? "custom" : "default")
                    .putString("custom_ip", raw);
            String target;
            if (custom) {
                if (raw.isEmpty()) {
                    ed.apply();
                    return;
                }
                target = normalizeCustomAddress(raw);
            } else {
                String code = IPTV_LANGUAGES[Math.max(0, langSelector.getSelectedItemPosition())][0];
                ed.putString("iptv_lang", code);
                target = languageUrl(code);
            }
            boolean changed = !target.equals(playlistUrl());
            ed.putString("url", target).apply();
            if (changed) download(true, true);
        };

        final Modals.IntCallback reopen = focus -> {
            reopening[0] = true;
            frame.dismiss();
            showOptionsDialog(activeTab[0], focus);
        };

        final Runnable showSectionHint = () -> {
            int t = activeTab[0];
            if (t == 0) hp.show(I18n.tr("profile_label"), I18n.tr("hint_profile"), null);
            else if (t == 1) hp.show(I18n.tr("auto_pip_label"), I18n.tr("hint_auto_pip"), null);
            else hp.show(I18n.tr("opt_show_only_active"), I18n.tr("hint_only_active"), null);
        };

        final Runnable switchTab = () -> {
            int t = activeTab[0];
            for (int i = 0; i < 3; i++) {
                tabs[i].setActivated(i == t);
                secs[i].setVisibility(i == t ? View.VISIBLE : View.GONE);
            }
            showSectionHint.run();
            refreshNav.run();
        };

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            tabs[i].setOnClickListener(v -> {
                if (activeTab[0] != idx) {
                    activeTab[0] = idx;
                    switchTab.run();
                }
            });
            tabs[i].setOnFocusChangeListener((v, has) -> {
                if (!has) return;
                if (activeTab[0] != idx) {
                    activeTab[0] = idx;
                    switchTab.run();
                } else {
                    showSectionHint.run();
                }
            });
        }

        // Bajar desde el último control de la sección lleva a «Cerrar» (y desde URL personalizada al input)
        View.OnKeyListener downToClose = (v, code, ev) -> {
            if (ev.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (v == customIpInput && !isOn(customUrlSel)
                    && (code == KeyEvent.KEYCODE_DPAD_CENTER
                    || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                customUrlSel.setSelection(1, true);
                return true;
            }
            if (code != KeyEvent.KEYCODE_DPAD_DOWN) return false;
            if (v == customUrlSel) {
                customIpInput.requestFocus();
                return true;
            }
            closeBtn.requestFocus();
            return true;
        };
        langSelector.setOnKeyListener(downToClose);
        ccSel.setOnKeyListener(downToClose);
        customUrlSel.setOnKeyListener(downToClose);
        customIpInput.setOnKeyListener(downToClose);
        testBtn.setOnKeyListener(downToClose);

        // ================================================================ Acciones
        profileSelector.setOnChangedListener(() -> {
            int pos = profileSelector.getSelectedItemPosition();
            int target;
            if (pos >= Profiles.getCount(this)) {
                target = Profiles.addProfile(this);
            } else if (pos != Profiles.getActiveIndex(this)) {
                target = pos;
            } else {
                return;
            }
            switchProfile(target);
            setupViews(search != null ? search.getText().toString().trim() : "");
            updatePipPlayback();
            reopen.onPick(FOCUS_PROFILE);
        });

        renameProfileBtn.setOnClickListener(v -> {
            final int activeIdx = Profiles.getActiveIndex(this);
            boolean hasCustom = Profiles.hasCustomName(this, activeIdx);
            Modals.input(this, I18n.tr("profile_rename_title"),
                    hasCustom ? Profiles.getName(this, activeIdx) : "",
                    hasCustom ? null : Profiles.getName(this, activeIdx),
                    I18n.tr("save"), text -> {
                        Profiles.setName(this, activeIdx, text);
                        toast(I18n.tr("profile_renamed") + Profiles.getName(this, activeIdx));
                        reopen.onPick(FOCUS_PROFILE);
                    });
        });

        delProfileBtn.setOnClickListener(v -> {
            if (Profiles.getCount(this) <= 1) return;
            Modals.confirm(this, I18n.tr("profile_delete"), I18n.tr("profile_delete_confirm"),
                    I18n.tr("profile_delete"), () -> {
                        int newIdx = Profiles.removeActiveProfile(this);
                        switchProfile(newIdx);
                        setupViews(search != null ? search.getText().toString().trim() : "");
                        updatePipPlayback();
                        toast(I18n.tr("profile_deleted"));
                        reopen.onPick(FOCUS_PROFILE);
                    });
        });

        uiLangSelector.setOnChangedListener(() -> {
            String code = I18n.UI_LANGUAGES[Math.max(0, uiLangSelector.getSelectedItemPosition())][0];
            prefs.edit().putString("ui_lang", code).apply();
            I18n.setLanguage(code);
            applyUiStrings();
            reloadCachedCategoriesForLanguage();
            reopen.onPick(FOCUS_UI_LANG);
        });

        uiSizeSelector.setOnChangedListener(() -> {
            int idx = Math.max(0, Math.min(Fonts.UI_SCALE_VALUES.length - 1, uiSizeSelector.getSelectedItemPosition()));
            prefs.edit().putInt("ui_scale_idx", idx).apply();
            setupViews(search != null ? search.getText().toString().trim() : "");
            updatePipPlayback();
            reopen.onPick(FOCUS_UI_SIZE);
        });

        langSelector.setOnChangedListener(applyCatalog);
        // Si el catálogo está bloqueado por el modo URL, OK sobre él vuelve al catálogo
        langSelector.setOnLockedClickListener(() -> customUrlSel.setSelection(0, true));

        customUrlSel.setOnChangedListener(() -> {
            updateCustomUrlState.run();
            refreshNav.run();
            applyCatalog.run();
            if (langSelector.hasFocus()) {
                hp.show(I18n.tr("opt_iptv_lang"), I18n.tr("hint_iptv_catalog"), catalogWarn.get());
            } else if (customIpInput.hasFocus()) {
                hp.show(I18n.tr("opt_custom_ip"), I18n.tr("hint_custom_url"), customUrlWarn.get());
            } else if (testBtn.hasFocus()) {
                hp.show(I18n.tr("opt_test_btn"), I18n.tr("hint_custom_url"), customUrlWarn.get());
            }
        });

        autoPipSel.setOnChangedListener(() -> prefs.edit().putBoolean("auto_pip", isOn(autoPipSel)).apply());
        qSelector.setOnChangedListener(() -> {
            int qPos = Math.max(0, Math.min(QUALITY_VALUES.length - 1, qSelector.getSelectedItemPosition()));
            prefs.edit().putInt("pref_quality", QUALITY_VALUES[qPos]).apply();
        });
        ccSel.setOnChangedListener(() -> prefs.edit().putBoolean("cc_default_on", isOn(ccSel)).apply());

        onlyActiveSel.setOnChangedListener(() -> {
            hideDead = isOn(onlyActiveSel);
            prefs.edit().putBoolean("hideDead", hideDead).apply();
            refreshVisible();
            toast(I18n.tr(hideDead ? "toast_only_active" : "toast_show_all"));
        });
        autoHideSel.setOnChangedListener(() -> {
            autoHideDead = isOn(autoHideSel);
            hideDead = autoHideDead;
            onlyActiveSel.setSelection(hideDead ? 1 : 0, false);
            prefs.edit()
                    .putBoolean("auto_hide_dead", autoHideDead)
                    .putBoolean("hideDead", hideDead)
                    .apply();
            if (autoHideDead && !all.isEmpty()) checker.start(all);
            refreshVisible();
        });
        favsTopSel.setOnChangedListener(() -> {
            favsOnTop = isOn(favsTopSel);
            prefs.edit().putBoolean("favs_top", favsOnTop).apply();
            refreshVisible();
        });

        final Runnable scrollUrlIntoView = () -> scroll.post(() ->
                scroll.smoothScrollTo(0, Math.max(0, urlRow.getTop() - Modals.dp(this, 8))));
        scroll.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if ((b - t) < (ob - ot) && (customIpInput.hasFocus() || testBtn.hasFocus())) {
                scrollUrlIntoView.run();
            }
        });

        customIpInput.setOnClickListener(v -> {
            if (!isOn(customUrlSel)) customUrlSel.setSelection(1, true);
        });
        customIpInput.setOnEditorActionListener((v, actionId, event) -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
            applyCatalog.run();
            return true;
        });
        customIpInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) scrollUrlIntoView.run();
            else applyCatalog.run();
        });

        final boolean[] testing = { false };
        testBtn.setOnClickListener(v -> {
            if (!isOn(customUrlSel)) {
                customUrlSel.setSelection(1, true);
                return;
            }
            if (testing[0]) return;
            String raw = customIpInput.getText().toString().trim();
            if (raw.isEmpty()) {
                testResultView.setTextColor(0xFFFF6B6B);
                testResultView.setText(I18n.tr("opt_test_fail"));
                testResultView.setVisibility(View.VISIBLE);
                scroll.post(() -> scroll.smoothScrollTo(0, col.getBottom()));
                return;
            }
            final String targetUrl = normalizeCustomAddress(raw);
            testing[0] = true;
            // No deshabilitamos testBtn para evitar que Android mueva el foco a la pestaña General
            testBtn.setAlpha(0.55f);
            testResultView.setTextColor(0xFFFFB900);
            testResultView.setText(I18n.tr("opt_testing"));
            testResultView.setVisibility(View.VISIBLE);
            scroll.post(() -> scroll.smoothScrollTo(0, col.getBottom()));
            new Thread(() -> {
                boolean ok = false;
                String detail = "";
                try {
                    HttpURLConnection con = Net.open(targetUrl, new HashMap<String, String>(), 6000, 7000);
                    try {
                        int code = con.getResponseCode();
                        byte[] body = Net.readBytes(con.getInputStream(), 8192);
                        ok = (code >= 200 && code < 400) && body.length > 0;
                        detail = " (HTTP " + code + ")";
                    } finally {
                        con.disconnect();
                    }
                } catch (Exception e) {
                    detail = " (" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()) + ")";
                }
                final boolean success = ok;
                final String msgDetail = detail;
                ui.post(() -> {
                    testing[0] = false;
                    if (isFinishing()) return;
                    testBtn.setAlpha(isOn(customUrlSel) ? 1f : 0.45f);
                    if (success) {
                        testResultView.setTextColor(0xFF4CD964);
                        testResultView.setText(I18n.tr("opt_test_ok") + msgDetail);
                        applyCatalog.run();
                    } else {
                        testResultView.setTextColor(0xFFFF6B6B);
                        testResultView.setText(I18n.tr("opt_test_fail") + msgDetail);
                    }
                    testResultView.setVisibility(View.VISIBLE);
                    scroll.post(() -> scroll.smoothScrollTo(0, col.getBottom()));
                });
            }).start();
        });

        // Acerca de: cierra Opciones detrás, para no tener que cerrar dos modales
        aboutBtn.setOnClickListener(v -> {
            frame.dismiss();
            showAboutDialog();
        });

        resetBtn.setOnClickListener(v -> Modals.confirm(this, I18n.tr("reset_confirm_title"),
                I18n.tr(activeTab[0] == 0 ? "reset_general_confirm" : "reset_section_confirm"), I18n.tr("reset"), () -> {
                    int tab = activeTab[0];
                    if (tab == 0) {
                        // General: idioma, tamaño y catálogo (la URL personalizada vive en Avanzado)
                        boolean custom = "custom".equals(prefs.getString("cat_mode", "default"));
                        boolean urlChanged = false;
                        SharedPreferences.Editor ed = prefs.edit()
                                .putString("ui_lang", "en")
                                .putInt("ui_scale_idx", 1)
                                .putString("iptv_lang", DEFAULT_LANG);
                        if (!custom) {
                            urlChanged = !DEFAULT_URL.equals(playlistUrl());
                            ed.putString("url", DEFAULT_URL);
                        }
                        ed.apply();
                        I18n.setLanguage("en");
                        setupViews(search != null ? search.getText().toString().trim() : "");
                        updatePipPlayback();
                        if (urlChanged) download(true, false);
                        else reloadCachedCategoriesForLanguage();
                    } else if (tab == 1) {
                        // Reproducción: PiP automático ON, calidad automática, CC OFF
                        prefs.edit()
                                .putBoolean("auto_pip", true)
                                .putInt("pref_quality", 0)
                                .putBoolean("cc_default_on", false)
                                .apply();
                    } else {
                        // Avanzado: toggles activados y catálogo en lugar de URL personalizada
                        hideDead = true;
                        autoHideDead = true;
                        favsOnTop = true;
                        String target = languageUrl(prefs.getString("iptv_lang", DEFAULT_LANG));
                        boolean urlChanged = !target.equals(playlistUrl());
                        prefs.edit()
                                .putBoolean("hideDead", true)
                                .putBoolean("auto_hide_dead", true)
                                .putBoolean("favs_top", true)
                                .putString("cat_mode", "default")
                                .remove("custom_ip")
                                .putString("url", target)
                                .apply();
                        if (!all.isEmpty()) checker.start(all);
                        refreshVisible();
                        if (urlChanged) download(true, false);
                    }
                    toast(I18n.tr("toast_reset"));
                    reopen.onPick(FOCUS_NONE);
                }));

        closeBtn.setOnClickListener(v -> frame.dismiss());

        updateCustomUrlState.run();
        switchTab.run();

        AlertDialog dlg = frame.show();
        // Al cerrar se guarda lo que se haya escrito en la URL (salvo si el modal se está reabriendo)
        dlg.setOnDismissListener(di -> {
            if (!reopening[0]) applyCatalog.run();
        });

        // Ayudas (después de show, para no perder los listeners de hover)
        attachHint(profileSelector, hp, I18n.tr("profile_label"), I18n.tr("hint_profile"));
        attachHint(renameProfileBtn, hp, I18n.tr("profile_rename"), I18n.tr("hint_profile"));
        attachHint(delProfileBtn, hp, I18n.tr("profile_delete"), I18n.tr("hint_profile"));
        attachHint(uiLangSelector, hp, I18n.tr("opt_ui_lang"), I18n.tr("hint_ui_lang"));
        attachHint(uiSizeSelector, hp, I18n.tr("ui_size_label"), I18n.tr("hint_ui_size"));
        attachHint(langSelector, hp, I18n.tr("opt_iptv_lang"), I18n.tr("hint_iptv_catalog"), catalogWarn);
        attachHint(autoPipSel, hp, I18n.tr("auto_pip_label"), I18n.tr("hint_auto_pip"));
        attachHint(qSelector, hp, I18n.tr("opt_quality"), I18n.tr("hint_quality"));
        attachHint(ccSel, hp, I18n.tr("cc_default_label"), I18n.tr("hint_cc"));
        attachHint(onlyActiveSel, hp, I18n.tr("opt_show_only_active"), I18n.tr("hint_only_active"));
        attachHint(autoHideSel, hp, I18n.tr("opt_hide_dead"), I18n.tr("hint_auto_hide_dead"));
        attachHint(favsTopSel, hp, I18n.tr("opt_favs_top"), I18n.tr("hint_favs_top"));
        attachHint(customUrlSel, hp, I18n.tr("opt_custom_url_label"), I18n.tr("hint_custom_url"));
        attachHint(customIpInput, hp, I18n.tr("opt_custom_ip"), I18n.tr("hint_custom_url"), customUrlWarn);
        attachHint(testBtn, hp, I18n.tr("opt_test_btn"), I18n.tr("hint_custom_url"), customUrlWarn);
        attachHint(aboutBtn, hp, I18n.tr("about"), I18n.tr("hint_about"));
        final View.OnFocusChangeListener prevResetFocus = resetBtn.getOnFocusChangeListener();
        resetBtn.setOnFocusChangeListener((view, hasFocus) -> {
            if (prevResetFocus != null) prevResetFocus.onFocusChange(view, hasFocus);
            if (hasFocus) {
                hp.show(I18n.tr("reset"),
                        I18n.tr(activeTab[0] == 0 ? "hint_reset_general" : "hint_reset_section"), null);
            }
        });
        resetBtn.setOnHoverListener((view, ev) -> {
            if (ev.getAction() != MotionEvent.ACTION_HOVER_EXIT) {
                hp.show(I18n.tr("reset"),
                        I18n.tr(activeTab[0] == 0 ? "hint_reset_general" : "hint_reset_section"), null);
            }
            return false;
        });
        attachHint(closeBtn, hp, I18n.tr("close"), I18n.tr("hint_close"));

        final View focusTarget;
        if (focusKey == FOCUS_UI_LANG) focusTarget = uiLangSelector;
        else if (focusKey == FOCUS_UI_SIZE) focusTarget = uiSizeSelector;
        else if (focusKey == FOCUS_PROFILE) focusTarget = profileSelector;
        else focusTarget = tabs[activeTab[0]];
        focusTarget.requestFocus();
        focusTarget.post(focusTarget::requestFocus);
    }

    // ---------------------------------------------------------------- About

    private void showAboutDialog() {
        float d = getResources().getDisplayMetrics().density;
        final Modals.Frame frame = Modals.frame(this, null);
        LinearLayout box = frame.body;
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView hero = new ImageView(this);
        hero.setImageResource(R.drawable.logo_acerca_de);
        hero.setAdjustViewBounds(true);
        hero.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (120 * d));
        hlp.bottomMargin = (int) (12 * d);
        box.addView(hero, hlp);

        TextView title = new TextView(this);
        title.setText("Directo TV");
        title.setTextSize(22);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(I18n.tr("about_sub") + VERSION);
        sub.setTextSize(13);
        sub.setTextColor(0xFF00B4F5);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 4, 0, (int) (12 * d));
        box.addView(sub);

        TextView body = new TextView(this);
        body.setTextSize(13);
        body.setTextColor(LINK_TEXT_COLORS);
        body.setPaintFlags(body.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        body.setGravity(Gravity.CENTER);
        body.setPadding((int) (10 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
        body.setText(REPO_ORIGEN);
        body.setClickable(true);
        body.setFocusable(false);
        body.setFocusableInTouchMode(false);
        body.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(REPO_ORIGEN)));
            } catch (ActivityNotFoundException ignored) { }
        });
        box.addView(body);

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.qr_repo);
        qr.setAdjustViewBounds(true);
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int qrSize = (int) (125 * d);
        LinearLayout.LayoutParams qrlp = new LinearLayout.LayoutParams(qrSize, qrSize);
        qrlp.topMargin = (int) (12 * d);
        qrlp.bottomMargin = (int) (4 * d);
        box.addView(qr, qrlp);

        // Barra inferior: REESTABLECER TODO (izquierda, confirma) ··· Cerrar (derecha)
        final Button resetAllBtn = frame.addStart(I18n.tr("reset_all_btn"));
        final Button closeAboutBtn = frame.addEnd(I18n.tr("close"));

        resetAllBtn.setOnClickListener(v -> Modals.confirm(this, I18n.tr("reset_all_title"),
                I18n.tr("reset_all_warn"), I18n.tr("reset_all_btn"), () -> {
                    Profiles.resetAllProfilesAndPreferences(this);
                    loadProfilePreferences();
                    setupViews(search != null ? search.getText().toString().trim() : "");
                    updatePipPlayback();
                    frame.dismiss();
                    download(true, false);
                    toast(I18n.tr("toast_reset_all"));
                }));
        closeAboutBtn.setOnClickListener(v -> frame.dismiss());

        frame.widthPx = Modals.widthFor(this, 460);
        frame.show();
        closeAboutBtn.requestFocus();
        closeAboutBtn.post(closeAboutBtn::requestFocus);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && search != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private void toast(String s) { CustomToast.show(this, s, false); }

    // ---------------------------------------------------------------- adapters

    /** In the TV sidebar, groupsView shows categories from index 2 onwards (0=All, 1=Favorites). */
    private final class GroupAdapter extends BaseAdapter {
        @Override public int getCount() { return Math.max(0, groups.size() - 2); }
        @Override public Group getItem(int i) { return groups.get(i + 2); }
        @Override public long getItemId(int i) { return i + 2; }

        @Override public View getView(int i, View v, ViewGroup parent) {
            if (v == null) {
                v = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_group, parent, false);
                Fonts.apply(MainActivity.this, v);
            }
            Group g = getItem(i);
            ImageView gstar = v.findViewById(R.id.gstar);
            TextView gname = v.findViewById(R.id.gname);
            TextView gcount = v.findViewById(R.id.gcount);
            if (gstar != null) {
                gstar.setVisibility(g.isFavSection ? View.VISIBLE : View.GONE);
            }
            gname.setText(g.name);
            gcount.setText(String.valueOf(visibleCount(g.items)));

            boolean isCursorHere = groupsView != null && groupsView.hasFocus() && groupsView.getSelectedItemPosition() == i;
            boolean isActiveGroup = (currentGroup == i + 2);
            // Cuando el selector (cursor) está sobre el mismo ítem que está seleccionado, gana el color claro del selector
            v.setSelected(isCursorHere);
            v.setActivated(isActiveGroup && !isCursorHere);
            Fonts.setBoldState(gname, Fonts.get(MainActivity.this), Fonts.getBold(MainActivity.this), isCursorHere || isActiveGroup);
            Fonts.setBoldState(gcount, Fonts.get(MainActivity.this), Fonts.getBold(MainActivity.this), isCursorHere || isActiveGroup);
            return v;
        }
    }

    private static final class Holder {
        ImageView logo;
        View fav;
        TextView initials, name, quality;
    }

    private final class ChannelAdapter extends BaseAdapter {
        List<Channel> items = new ArrayList<>();

        void set(List<Channel> l) {
            items = l;
            notifyDataSetChanged();
            if (grid != null) grid.setSelection(0);
        }

        @Override public int getCount() { return items.size(); }
        @Override public Channel getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View v, ViewGroup parent) {
            Holder h;
            if (v == null) {
                v = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_channel, parent, false);
                Fonts.apply(MainActivity.this, v);
                h = new Holder();
                h.logo = v.findViewById(R.id.logo);
                h.initials = v.findViewById(R.id.initials);
                h.name = v.findViewById(R.id.name);
                h.fav = v.findViewById(R.id.fav);
                h.quality = v.findViewById(R.id.quality);
                v.setTag(h);
            } else {
                h = (Holder) v.getTag();
            }
            Channel c = items.get(i);
            h.name.setText(c.name);
            h.initials.setText(c.initials());
            int tileColor = TILE_PALETTE[(c.name.hashCode() & 0x7fffffff) % TILE_PALETTE.length];
            h.initials.setBackgroundColor(tileColor);
            h.fav.setVisibility(favs.contains(c.url) ? View.VISIBLE : View.GONE);
            if (c.quality != null && !c.quality.isEmpty()) {
                h.quality.setText(Hls.normalizeChannelQualityLabel(c.quality));
                h.quality.setVisibility(View.VISIBLE);
            } else {
                h.quality.setVisibility(View.GONE);
            }
            images.load(c.logo, h.logo, h.initials);
            return v;
        }
    }
}
