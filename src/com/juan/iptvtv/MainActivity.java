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
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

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
import java.util.TreeMap;

public class MainActivity extends Activity {
    static final String VERSION = "1.5";
    static final String DEFAULT_LANG = "eng";
    static final String DEFAULT_URL = "https://iptv-org.github.io/iptv/languages/eng.m3u";
    static final String REPO_ORIGEN = "https://github.com/orymizak/directo-tv";
    private static final long STALE_MS = 12L * 60 * 60 * 1000;

    private static final int[] TILE_PALETTE = {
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

    private static final int[] QUALITY_VALUES = { 0, 2160, 1080, 720, 480, 360 };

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

    private final Handler ui = new Handler(Looper.getMainLooper());
    /**
     * groups[0] = All
     * groups[1] = ★ (Favorites)
     * groups[2..] = Alphabetically sorted categories
     */
    private final List<Group> groups = new ArrayList<>();
    private List<Channel> all = new ArrayList<>();
    private Set<String> favs = new HashSet<>();

    private ListView groupsView;
    private View btnGroupTodos, btnGroupFav;
    private ImageView favGroupIcon;
    private TextView todosNameView, todosCountView;
    private LinearLayout groupsTabs;
    private HorizontalScrollView groupsScroll;
    private GridView grid;
    private MetroLoaderView progress;
    private TextView status, empty, checkView, footerHint;
    private Button filterBtn, refreshBtn, optionsBtn, aboutBtn;
    private EditText search;
    private View pipBox;
    private VideoView pipVideo;
    private TextView pipTitle, pipHint;
    private GroupAdapter groupAdapter;
    private ChannelAdapter channelAdapter;
    private ImageLoader images;
    private StreamChecker checker;
    private SharedPreferences prefs;

    private int currentGroup = 0; // 0 = All, 1 = ★ Favorites, >=2 = categories
    private boolean loading, suppressSearch, hideDead;
    private boolean initialFocusSet = false;
    private boolean pipLongPressHandled = false;
    private Runnable pendingGroup;

    private static final class Group {
        final String name;
        final List<Channel> items;
        final boolean isFavGroup;
        Group(String n, List<Channel> i, boolean fav) { name = n; items = i; isFavGroup = fav; }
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
        prefs = getSharedPreferences("iptv", Context.MODE_PRIVATE);
        I18n.init(this);
        images = ImageLoader.get(this);
        favs = new HashSet<>(prefs.getStringSet("favs", Collections.<String>emptySet()));
        hideDead = prefs.getBoolean("hideDead", true);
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

    private void setupViews(String keepQuery) {
        setContentView(R.layout.activity_main);
        Fonts.apply(this, findViewById(android.R.id.content));

        groupsView = findViewById(R.id.groups);
        btnGroupTodos = findViewById(R.id.btn_group_todos);
        btnGroupFav = findViewById(R.id.btn_group_fav);
        favGroupIcon = findViewById(R.id.fav_group_icon);
        todosNameView = findViewById(R.id.todos_name);
        todosCountView = findViewById(R.id.todos_count);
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
        aboutBtn = findViewById(R.id.btn_about);
        pipBox = findViewById(R.id.pip_box);
        pipVideo = findViewById(R.id.pip_video);
        pipTitle = findViewById(R.id.pip_title);
        pipHint = findViewById(R.id.pip_hint);

        search.clearFocus();
        applyUiStrings();
        setupPipView();

        filterBtn.setOnClickListener(v -> {
            hideDead = !hideDead;
            prefs.edit().putBoolean("hideDead", hideDead).apply();
            updateFilterButton();
            refreshVisible();
            toast(I18n.tr(hideDead ? "toast_only_active" : "toast_show_all"));
        });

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
        if (btnGroupFav != null) {
            btnGroupFav.setOnClickListener(v -> {
                showGroup(1);
                if (channelAdapter.getCount() > 0 && !v.isInTouchMode()) grid.requestFocus();
            });
            btnGroupFav.setOnFocusChangeListener((v, hasFocus) -> {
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
                showGroup(pos + 2);
                if (channelAdapter.getCount() > 0 && !v.isInTouchMode()) grid.requestFocus();
            });
        }

        grid.setOnItemClickListener((p, v, pos, id) -> play(pos));
        grid.setOnItemLongClickListener((p, v, pos, id) -> {
            toggleFav(channelAdapter.getItem(pos));
            return true;
        });
        grid.setOnKeyListener((v, code, ev) -> {
            if (ev.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_MENU) {
                Object c = grid.getSelectedItem();
                if (c != null) toggleFav((Channel) c);
                return true;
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
        aboutBtn.setOnKeyListener(topBarDownListener);

        refreshBtn.setOnClickListener(v -> download(true, false));
        optionsBtn.setOnClickListener(v -> showOptionsDialog());
        aboutBtn.setOnClickListener(v -> showAboutDialog());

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

    /**
     * Configura hacia dónde baja el foco desde TODA la barra superior (buscador y botones):
     * si hay texto en el buscador, bajar desde cualquier elemento superior lleva directo al grid filtrado;
     * si no hay texto, bajar coloca en "Todos" como es habitual.
     */
    private void updateTopBarFocusDown(String q) {
        boolean hasQuery = q != null && !q.isEmpty();
        int targetId;
        if (hasQuery && channelAdapter != null && channelAdapter.getCount() > 0) {
            targetId = R.id.grid;
        } else if (btnGroupTodos != null) {
            targetId = R.id.btn_group_todos;
        } else {
            targetId = View.NO_ID;
        }
        View[] topControls = { search, filterBtn, refreshBtn, optionsBtn, aboutBtn };
        for (View v : topControls) {
            if (v != null) v.setNextFocusDownId(targetId);
        }
    }

    // ---------------------------------------------------------------- PiP en Inicio (con audio)

    private void setupPipView() {
        if (pipBox == null || pipVideo == null) return;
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

        pipVideo.setOnPreparedListener(mp -> {
            try {
                // Con audio cuando está en el menú de inicio
                mp.setVolume(1.0f, 1.0f);
            } catch (Throwable ignored) { }
        });
        pipVideo.setOnErrorListener((mp, what, extra) -> true);
    }

    private void updatePipPlayback() {
        if (pipBox == null || pipVideo == null) return;
        Channel pip = Channel.pipChannel;
        if (pip == null) {
            pipVideo.stopPlayback();
            pipBox.setVisibility(View.GONE);
            if (groupsView != null) groupsView.setNextFocusDownId(View.NO_ID);
            if (grid != null) grid.setNextFocusDownId(View.NO_ID);
            return;
        }
        if (pipTitle != null) pipTitle.setText(pip.name);
        if (pipHint != null) {
            pipHint.setText(I18n.tr("pip_hint_home"));
            pipHint.setVisibility(pipBox.hasFocus() ? View.VISIBLE : View.GONE);
        }
        pipBox.setVisibility(View.VISIBLE);
        if (groupsView != null) groupsView.setNextFocusDownId(R.id.pip_box);
        pipVideo.stopPlayback();
        pipVideo.setVideoURI(Uri.parse(pip.url), pip.headers());
        pipVideo.start();
    }

    private void openPipFullscreen() {
        Channel pip = Channel.pipChannel;
        if (pip == null) return;
        Channel.pipChannel = null;
        if (pipVideo != null) pipVideo.stopPlayback();
        if (pipBox != null) pipBox.setVisibility(View.GONE);

        List<Channel> playList = channelAdapter != null && !channelAdapter.items.isEmpty()
                ? new ArrayList<>(channelAdapter.items)
                : new ArrayList<>(all);
        int idx = -1;
        for (int i = 0; i < playList.size(); i++) {
            if (playList.get(i).url.equals(pip.url)) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            playList.add(0, pip);
            idx = 0;
        }
        Channel.playing = playList;
        startActivity(new Intent(this, PlayerActivity.class).putExtra("index", idx));
    }

    private void closePip() {
        Channel.pipChannel = null;
        if (pipVideo != null) pipVideo.stopPlayback();
        if (pipBox != null) {
            boolean hadFocus = pipBox.hasFocus();
            pipBox.setVisibility(View.GONE);
            if (hadFocus && btnGroupTodos != null) btnGroupTodos.requestFocus();
        }
        if (groupsView != null) groupsView.setNextFocusDownId(View.NO_ID);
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
        if (aboutBtn != null) aboutBtn.setText(I18n.tr("about"));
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
        if (!all.isEmpty()) {
            favs = new HashSet<>(prefs.getStringSet("favs", Collections.<String>emptySet()));
            refreshFavorites();
        }
        updatePipPlayback();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pipVideo != null && pipVideo.isPlaying()) {
            pipVideo.stopPlayback();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        checker.setListener(null);
    }

    @Override
    public void onBackPressed() {
        if (search != null && search.getText().length() > 0) {
            search.setText("");
            if (btnGroupTodos != null) btnGroupTodos.requestFocus();
            return;
        }
        super.onBackPressed();
    }

    // ---------------------------------------------------------------- datos

    private String playlistUrl() { return prefs.getString("url", DEFAULT_URL); }

    private File cacheFile() { return new File(getFilesDir(), "playlist.m3u"); }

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
        final File cache = cacheFile();
        if (!cache.exists()) {
            setChannels(all);
            return;
        }
        new Thread(() -> {
            List<Channel> list = null;
            try { list = M3u.parse(cache); } catch (IOException ignored) { }
            final List<Channel> res = list;
            ui.post(() -> {
                if (isFinishing()) return;
                if (res != null && !res.isEmpty()) setChannels(res);
                else setChannels(all);
            });
        }).start();
    }

    private void download(final boolean manual, final boolean fallbackToDefaultOnFail) {
        if (loading) return;
        loading = true;
        showLoading(true, I18n.tr("downloading"));
        final String url = playlistUrl();
        new Thread(() -> {
            List<Channel> list = null;
            String err = null;
            boolean usedFallbackUrl = false;
            try {
                File tmp = new File(getFilesDir(), "playlist.tmp");
                Net.download(url, tmp);
                list = M3u.parse(tmp);
                if (list.isEmpty()) throw new IOException("0 channels");
                File f = cacheFile();
                f.delete();
                if (!tmp.renameTo(f)) throw new IOException("Write error");
                prefs.edit().putLong("updated", System.currentTimeMillis()).apply();
            } catch (Exception e) {
                err = e.getMessage() != null ? e.getMessage() : e.toString();
                if (fallbackToDefaultOnFail && !DEFAULT_URL.equals(url)) {
                    try {
                        File tmp = new File(getFilesDir(), "playlist.tmp");
                        Net.download(DEFAULT_URL, tmp);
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
                        }
                    } catch (Exception ignored) { }
                }
            }
            final List<Channel> res = list;
            final String error = err;
            final boolean fallbackTriggered = usedFallbackUrl;
            ui.post(() -> {
                if (isFinishing()) return;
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

    private void setChannels(List<Channel> list) {
        all = list;
        groups.clear();
        // Index 0: All | Index 1: ★ Favorites (to the right of All)
        groups.add(new Group(I18n.tr("all"), all, false));
        groups.add(new Group("★", favoriteList(), true));
        Map<String, List<Channel>> byGroup = new TreeMap<>(Collator.getInstance(new Locale(I18n.currentLang())));
        for (Channel c : all) {
            for (String g : c.groups) {
                List<Channel> l = byGroup.get(g);
                if (l == null) { l = new ArrayList<>(); byGroup.put(g, l); }
                l.add(c);
            }
        }
        for (Map.Entry<String, List<Channel>> e : byGroup.entrySet()) {
            groups.add(new Group(e.getKey(), e.getValue(), false));
        }
        groupAdapter.notifyDataSetChanged();
        if (!initialFocusSet || currentGroup >= groups.size()) {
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
        checker.start(all);
    }

    private void updateSidebarHeaderState() {
        if (groups.isEmpty()) return;
        if (todosNameView != null) todosNameView.setText(I18n.tr("all"));
        if (todosCountView != null) todosCountView.setText(String.valueOf(visibleCount(groups.get(0).items)));
        if (btnGroupTodos != null) btnGroupTodos.setActivated(currentGroup == 0);
        if (btnGroupFav != null) btnGroupFav.setActivated(currentGroup == 1);
        if (favGroupIcon != null) {
            favGroupIcon.setImageResource(R.drawable.ic_star);
        }
        if (groupsView != null) {
            if (currentGroup >= 2) {
                groupsView.setItemChecked(currentGroup - 2, true);
            } else {
                int checked = groupsView.getCheckedItemPosition();
                if (checked >= 0) groupsView.setItemChecked(checked, false);
            }
            if (currentGroup == 0) grid.setNextFocusLeftId(R.id.btn_group_todos);
            else if (currentGroup == 1) grid.setNextFocusLeftId(R.id.btn_group_fav);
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
        for (int i = 0; i < groups.size(); i++) {
            final int pos = i;
            Group g = groups.get(i);
            TextView tab = new TextView(this);
            tab.setTypeface(Fonts.get(this));
            tab.setText(g.isFavGroup ? "★" : (g.name + "  " + visibleCount(g.items)));
            tab.setTextSize(14);
            tab.setSingleLine(true);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(padH, padV, padH, padV);
            tab.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.setMarginStart(margin);
            tab.setLayoutParams(lp);
            styleHorizontalTab(this, tab, i == currentGroup, g.isFavGroup);
            tab.setOnClickListener(v -> showGroup(pos));
            groupsTabs.addView(tab);
        }
    }

    private void updateHorizontalTabsSelection() {
        if (groupsTabs == null) return;
        int n = Math.min(groupsTabs.getChildCount(), groups.size());
        for (int i = 0; i < n; i++) {
            TextView tab = (TextView) groupsTabs.getChildAt(i);
            Group g = groups.get(i);
            tab.setText(g.isFavGroup ? "★" : (g.name + "  " + visibleCount(g.items)));
            styleHorizontalTab(this, tab, i == currentGroup, g.isFavGroup);
            if (i == currentGroup && groupsScroll != null) {
                final View target = tab;
                groupsScroll.post(() -> {
                    int scrollX = target.getLeft() - (groupsScroll.getWidth() - target.getWidth()) / 2;
                    groupsScroll.smoothScrollTo(Math.max(0, scrollX), 0);
                });
            }
        }
    }

    private static void styleHorizontalTab(Context c, TextView tab, boolean active, boolean isFav) {
        tab.setBackgroundColor(active ? 0xFF00B4F5 : 0xFF1A1F2B);
        Fonts.setBoldState(tab, Fonts.get(c), Fonts.getBold(c), active);
        if (isFav) {
            tab.setTextColor(0xFFFFB900);
        } else {
            tab.setTextColor(active ? 0xFF000000 : 0xFF8E96A8);
        }
    }

    /** Canales que se muestran según el filtro «Active only». */
    private List<Channel> visible(List<Channel> l) {
        if (!hideDead) {
            return new ArrayList<>(l);
        }
        List<Channel> base = new ArrayList<>(l.size());
        for (Channel c : l) if (!checker.isDead(c.url)) base.add(c);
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
        filterBtn.setText(I18n.tr(hideDead ? "only_active" : "all"));
        filterBtn.setCompoundDrawablesWithIntrinsicBounds(
                hideDead ? R.drawable.ic_check : R.drawable.ic_filter, 0, 0, 0);
    }

    private void updateCheckSummary() {
        if (checkView == null || checker.isRunning()) return;
        int dead = 0;
        for (Channel c : all) if (checker.isDead(c.url)) dead++;
        checkView.setText(dead == 0 ? "" : (all.size() - dead) + I18n.tr("active_count")
                + dead + I18n.tr(hideDead ? "hidden_dead" : "no_signal"));
    }

    private void refreshVisible() {
        if (groups.isEmpty()) return;
        groups.set(0, new Group(I18n.tr("all"), all, false));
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

    private List<Channel> favoriteList() {
        List<Channel> l = new ArrayList<>();
        for (Channel c : all) if (favs.contains(c.url)) l.add(c);
        return l;
    }

    private void refreshFavorites() {
        if (groups.size() < 2) return;
        groups.set(1, new Group("★", favoriteList(), true));
        refreshVisible();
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
        refreshFavorites();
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
        String title = g.isFavGroup ? "★" : g.name.toLowerCase(Locale.ROOT);
        status.setText(title + "  ·  " + items.size() + I18n.tr("channels_word")
                + (hidden > 0 ? "  (" + hidden + I18n.tr("hidden_word") + ")" : ""));
        if (items.isEmpty()) {
            empty.setText(g.isFavGroup && g.items.isEmpty()
                    ? I18n.tr("empty_favs")
                    : hidden > 0 ? I18n.tr("empty_dead")
                    : I18n.tr("empty_group"));
            empty.setVisibility(View.VISIBLE);
        } else {
            empty.setVisibility(View.GONE);
        }
    }

    private void applySearch(String q) {
        if (q.isEmpty()) { showGroup(currentGroup); return; }
        String k = M3u.normalize(q);
        List<Channel> res = new ArrayList<>();
        for (Channel c : all) if (c.key.contains(k) && !(hideDead && checker.isDead(c.url))) res.add(c);
        channelAdapter.set(res);
        updateTopBarFocusDown(q);
        status.setText(I18n.tr("search_label") + q + "»  ·  " + res.size() + I18n.tr("results_word"));
        empty.setText(I18n.tr("no_results") + q + "».");
        empty.setVisibility(res.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void play(int pos) {
        if (pos < 0 || pos >= channelAdapter.getCount()) return;
        if (pipVideo != null && pipVideo.isPlaying()) pipVideo.stopPlayback();
        Channel.playing = new ArrayList<>(channelAdapter.items);
        startActivity(new Intent(this, PlayerActivity.class).putExtra("index", pos));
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

    // ---------------------------------------------------------------- Options & Settings (auto-save)

    private void showOptionsDialog() {
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);

        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(0xFF161B24);
        box.setPadding(pad, pad, pad, pad);
        scroll.addView(box);

        final TextView header = new TextView(this);
        header.setText(I18n.tr("opt_title"));
        header.setTextSize(20);
        header.setTextColor(0xFFFFFFFF);
        header.setPadding(0, 0, 0, (int) (14 * d));
        box.addView(header);

        // 1. Application language
        final TextView uiLangTitle = new TextView(this);
        uiLangTitle.setText(I18n.tr("opt_ui_lang"));
        uiLangTitle.setTextSize(13);
        uiLangTitle.setTextColor(0xFF00B4F5);
        box.addView(uiLangTitle);

        final Spinner uiLangSpinner = new Spinner(this);
        String[] uiLangLabels = new String[I18n.UI_LANGUAGES.length];
        String savedUiLang = prefs.getString("ui_lang", "en");
        int uiLangIdx = 0;
        for (int i = 0; i < I18n.UI_LANGUAGES.length; i++) {
            uiLangLabels[i] = I18n.UI_LANGUAGES[i][1];
            if (I18n.UI_LANGUAGES[i][0].equals(savedUiLang)) uiLangIdx = i;
        }
        ArrayAdapter<String> uiLangAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, uiLangLabels);
        uiLangSpinner.setAdapter(uiLangAdapter);
        uiLangSpinner.setSelection(uiLangIdx, false);
        box.addView(uiLangSpinner);

        // 2. Adaptive video quality
        final TextView qTitle = new TextView(this);
        qTitle.setText(I18n.tr("opt_quality"));
        qTitle.setTextSize(13);
        qTitle.setTextColor(0xFF00B4F5);
        qTitle.setPadding(0, (int) (14 * d), 0, 0);
        box.addView(qTitle);

        final Spinner qSpinner = new Spinner(this);
        String[] qualityLabels = {
            I18n.tr("opt_q_auto"),
            I18n.tr("opt_q_2160"),
            I18n.tr("opt_q_1080"),
            I18n.tr("opt_q_720"),
            I18n.tr("opt_q_480"),
            I18n.tr("opt_q_360")
        };
        final ArrayAdapter<String> qAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, qualityLabels);
        qSpinner.setAdapter(qAdapter);
        int savedQ = prefs.getInt("pref_quality", 1080);
        int qIdx = 2;
        for (int i = 0; i < QUALITY_VALUES.length; i++) {
            if (QUALITY_VALUES[i] == savedQ) { qIdx = i; break; }
        }
        qSpinner.setSelection(qIdx, false);
        box.addView(qSpinner);

        // 3. IPTV channel catalog: [Default, Custom URL]
        final TextView catTitle = new TextView(this);
        catTitle.setText(I18n.tr("opt_iptv_lang"));
        catTitle.setTextSize(13);
        catTitle.setTextColor(0xFF00B4F5);
        catTitle.setPadding(0, (int) (14 * d), 0, 0);
        box.addView(catTitle);

        final Spinner catModeSpinner = new Spinner(this);
        String[] catModeLabels = { I18n.tr("opt_cat_default"), I18n.tr("opt_cat_custom") };
        final ArrayAdapter<String> catModeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, catModeLabels);
        catModeSpinner.setAdapter(catModeAdapter);

        String currentUrl = playlistUrl();
        String savedLang = prefs.getString("iptv_lang", DEFAULT_LANG);
        int langIdx = 0;
        boolean matchesPredefined = false;
        for (int i = 0; i < IPTV_LANGUAGES.length; i++) {
            String code = IPTV_LANGUAGES[i][0];
            if (languageUrl(code).equals(currentUrl)) {
                langIdx = i;
                savedLang = code;
                matchesPredefined = true;
                break;
            } else if (code.equals(savedLang)) {
                langIdx = i;
            }
        }
        String savedCatMode = prefs.getString("cat_mode", matchesPredefined ? "default" : "custom");
        boolean isCustomMode = "custom".equals(savedCatMode) || !matchesPredefined;
        catModeSpinner.setSelection(isCustomMode ? 1 : 0, false);
        box.addView(catModeSpinner);

        // 3a. Default catalog language spinner
        final Spinner langSpinner = new Spinner(this);
        String[] langLabels = new String[IPTV_LANGUAGES.length];
        for (int i = 0; i < IPTV_LANGUAGES.length; i++) langLabels[i] = IPTV_LANGUAGES[i][1];
        ArrayAdapter<String> langAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, langLabels);
        langSpinner.setAdapter(langAdapter);
        langSpinner.setSelection(langIdx, false);
        LinearLayout.LayoutParams lsp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lsp.topMargin = (int) (8 * d);
        langSpinner.setLayoutParams(lsp);
        box.addView(langSpinner);

        // 3b. Custom URL container (input + Test button + status)
        final LinearLayout customBox = new LinearLayout(this);
        customBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cblp.topMargin = (int) (8 * d);
        customBox.setLayoutParams(cblp);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText customIpInput = new EditText(this);
        customIpInput.setSingleLine(true);
        customIpInput.setHint(I18n.tr("opt_custom_ip_hint"));
        customIpInput.setTextColor(0xFFFFFFFF);
        customIpInput.setHintTextColor(0xFF8E96A8);
        customIpInput.setBackgroundResource(R.drawable.field_bg);
        int fieldPad = (int) (8 * d);
        customIpInput.setPadding(fieldPad, fieldPad, fieldPad, fieldPad);
        String savedCustomIp = prefs.getString("custom_ip", "");
        if (isCustomMode && savedCustomIp.isEmpty() && !matchesPredefined) {
            savedCustomIp = currentUrl;
        }
        customIpInput.setText(savedCustomIp);
        LinearLayout.LayoutParams eilp = new LinearLayout.LayoutParams(0, (int) (36 * d), 1f);
        customIpInput.setLayoutParams(eilp);
        inputRow.addView(customIpInput);

        final Button testBtn = new Button(this);
        testBtn.setText(I18n.tr("opt_test_btn"));
        testBtn.setAllCaps(false);
        testBtn.setTextSize(13);
        testBtn.setTextColor(BTN_TEXT_COLORS);
        testBtn.setBackgroundResource(R.drawable.btn_bg);
        testBtn.setPadding((int) (12 * d), 0, (int) (12 * d), 0);
        LinearLayout.LayoutParams tblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, (int) (36 * d));
        tblp.setMarginStart((int) (8 * d));
        testBtn.setLayoutParams(tblp);
        inputRow.addView(testBtn);
        customBox.addView(inputRow);

        final TextView testResultView = new TextView(this);
        testResultView.setTextSize(12);
        testResultView.setPadding(0, (int) (4 * d), 0, 0);
        testResultView.setVisibility(View.GONE);
        customBox.addView(testResultView);
        box.addView(customBox);

        langSpinner.setVisibility(isCustomMode ? View.GONE : View.VISIBLE);
        customBox.setVisibility(isCustomMode ? View.VISIBLE : View.GONE);

        // 4. Automatically hide offline channels
        final CheckBox hideDeadCheck = new CheckBox(this);
        hideDeadCheck.setText(I18n.tr("opt_hide_dead"));
        hideDeadCheck.setTextColor(0xFFFFFFFF);
        hideDeadCheck.setChecked(hideDead);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = (int) (14 * d);
        hideDeadCheck.setLayoutParams(hlp);
        box.addView(hideDeadCheck);

        Fonts.apply(this, box);

        // Auto-save listeners
        uiLangSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean first = true;
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (first) { first = false; return; }
                String newUiLang = I18n.UI_LANGUAGES[pos][0];
                String prevLang = I18n.currentLang();
                prefs.edit().putString("ui_lang", newUiLang).apply();
                I18n.setLanguage(newUiLang);
                applyUiStrings();
                header.setText(I18n.tr("opt_title"));
                uiLangTitle.setText(I18n.tr("opt_ui_lang"));
                qTitle.setText(I18n.tr("opt_quality"));
                catTitle.setText(I18n.tr("opt_iptv_lang"));
                customIpInput.setHint(I18n.tr("opt_custom_ip_hint"));
                testBtn.setText(I18n.tr("opt_test_btn"));
                hideDeadCheck.setText(I18n.tr("opt_hide_dead"));
                if (!prevLang.equals(I18n.currentLang())) {
                    reloadCachedCategoriesForLanguage();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        qSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean first = true;
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (first) { first = false; return; }
                int selQ = QUALITY_VALUES[pos];
                prefs.edit().putInt("pref_quality", selQ).apply();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        catModeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean first = true;
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (first) { first = false; return; }
                boolean custom = (pos == 1);
                langSpinner.setVisibility(custom ? View.GONE : View.VISIBLE);
                customBox.setVisibility(custom ? View.VISIBLE : View.GONE);
                prefs.edit().putString("cat_mode", custom ? "custom" : "default").apply();
                if (!custom) {
                    int lPos = langSpinner.getSelectedItemPosition();
                    String code = IPTV_LANGUAGES[Math.max(0, lPos)][0];
                    String targetUrl = languageUrl(code);
                    boolean changed = !targetUrl.equals(playlistUrl());
                    prefs.edit()
                            .putString("iptv_lang", code)
                            .putString("url", targetUrl)
                            .apply();
                    if (changed) download(true, true);
                } else {
                    String raw = customIpInput.getText().toString().trim();
                    if (!raw.isEmpty()) {
                        String targetUrl = normalizeCustomAddress(raw);
                        boolean changed = !targetUrl.equals(playlistUrl());
                        prefs.edit()
                                .putString("custom_ip", raw)
                                .putString("url", targetUrl)
                                .apply();
                        if (changed) download(true, true);
                    }
                }
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        langSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean first = true;
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (first) { first = false; return; }
                if (catModeSpinner.getSelectedItemPosition() != 0) return;
                String code = IPTV_LANGUAGES[pos][0];
                String targetUrl = languageUrl(code);
                boolean changed = !targetUrl.equals(playlistUrl());
                prefs.edit()
                        .putString("cat_mode", "default")
                        .putString("iptv_lang", code)
                        .putString("url", targetUrl)
                        .apply();
                if (changed) download(true, true);
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        final Runnable saveCustomUrlAction = () -> {
            if (catModeSpinner.getSelectedItemPosition() != 1) return;
            String raw = customIpInput.getText().toString().trim();
            prefs.edit().putString("custom_ip", raw).apply();
            if (!raw.isEmpty()) {
                String targetUrl = normalizeCustomAddress(raw);
                boolean changed = !targetUrl.equals(playlistUrl());
                prefs.edit()
                        .putString("cat_mode", "custom")
                        .putString("url", targetUrl)
                        .apply();
                if (changed) download(true, true);
            }
        };

        customIpInput.setOnEditorActionListener((v, actionId, event) -> {
            hideKeyboard();
            saveCustomUrlAction.run();
            return true;
        });
        customIpInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) saveCustomUrlAction.run();
        });

        testBtn.setOnClickListener(v -> {
            String raw = customIpInput.getText().toString().trim();
            if (raw.isEmpty()) {
                testResultView.setTextColor(0xFFFF6B6B);
                testResultView.setText(I18n.tr("opt_test_fail"));
                testResultView.setVisibility(View.VISIBLE);
                return;
            }
            final String targetUrl = normalizeCustomAddress(raw);
            testResultView.setTextColor(0xFFFFB900);
            testResultView.setText(I18n.tr("opt_testing"));
            testResultView.setVisibility(View.VISIBLE);
            testBtn.setEnabled(false);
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
                    if (isFinishing()) return;
                    testBtn.setEnabled(true);
                    if (success) {
                        testResultView.setTextColor(0xFF4CD964);
                        testResultView.setText(I18n.tr("opt_test_ok") + msgDetail);
                        saveCustomUrlAction.run();
                    } else {
                        testResultView.setTextColor(0xFFFF6B6B);
                        testResultView.setText(I18n.tr("opt_test_fail") + msgDetail);
                    }
                });
            }).start();
        });

        hideDeadCheck.setOnCheckedChangeListener((btn, isChecked) -> {
            hideDead = isChecked;
            prefs.edit().putBoolean("hideDead", hideDead).apply();
            updateFilterButton();
            refreshVisible();
        });

        AlertDialog dlg = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setView(scroll)
                .setNeutralButton(I18n.tr("reset"), (d1, w) -> {
                    hideDead = true;
                    boolean urlChanged = !DEFAULT_URL.equals(playlistUrl());
                    prefs.edit()
                            .putInt("pref_quality", 1080)
                            .putBoolean("hideDead", true)
                            .putString("ui_lang", "en")
                            .putString("cat_mode", "default")
                            .putString("iptv_lang", DEFAULT_LANG)
                            .remove("custom_ip")
                            .putString("url", DEFAULT_URL)
                            .apply();
                    I18n.setLanguage("en");
                    applyUiStrings();
                    if (urlChanged) download(true, false);
                    else reloadCachedCategoriesForLanguage();
                    toast(I18n.tr("toast_reset"));
                })
                .create();
        dlg.setOnDismissListener(d1 -> saveCustomUrlAction.run());
        dlg.show();
    }

    // ---------------------------------------------------------------- About

    private void showAboutDialog() {
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (22 * d);
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackgroundColor(0xFF161B24);
        box.setPadding(pad, pad, pad, pad);
        scroll.addView(box);

        ImageView hero = new ImageView(this);
        hero.setImageResource(R.drawable.logo_acerca_de);
        hero.setAdjustViewBounds(true);
        hero.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (120 * d));
        hlp.bottomMargin = (int) (12 * d);
        hero.setLayoutParams(hlp);
        box.addView(hero);

        TextView title = new TextView(this);
        title.setText("IPTV");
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
        body.setFocusable(true);
        body.setBackgroundResource(R.drawable.group_bg);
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
        int qrSize = (int) (125 * d); // 20% smaller than 156dp
        LinearLayout.LayoutParams qrlp = new LinearLayout.LayoutParams(qrSize, qrSize);
        qrlp.topMargin = (int) (12 * d);
        qrlp.bottomMargin = (int) (4 * d);
        qr.setLayoutParams(qrlp);
        box.addView(qr);

        Fonts.apply(this, box);

        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setView(scroll)
                .setPositiveButton(I18n.tr("close"), null)
                .show();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && search != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // ---------------------------------------------------------------- adapters

    /** In the TV sidebar, groupsView shows categories from index 2 onwards (since All and ★ are at the top). */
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
            TextView gname = v.findViewById(R.id.gname);
            TextView gcount = v.findViewById(R.id.gcount);
            gname.setText(g.name);
            gcount.setText(String.valueOf(visibleCount(g.items)));
            boolean selected = groupsView != null && groupsView.hasFocus() && groupsView.getSelectedItemPosition() == i;
            Fonts.setBoldState(gname, Fonts.get(MainActivity.this), Fonts.getBold(MainActivity.this), selected);
            Fonts.setBoldState(gcount, Fonts.get(MainActivity.this), Fonts.getBold(MainActivity.this), selected);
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
                h.quality.setText(c.quality);
                h.quality.setVisibility(View.VISIBLE);
            } else {
                h.quality.setVisibility(View.GONE);
            }
            images.load(c.logo, h.logo, h.initials);
            return v;
        }
    }
}
