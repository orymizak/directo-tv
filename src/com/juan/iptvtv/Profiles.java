package com.juan.iptvtv;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic multi-profile preference manager.
 * Defaults to 1 profile (ID 0, using "iptv" SharedPreferences).
 * Users can dynamically add and delete profiles (preserving at least 1 profile).
 */
final class Profiles {
    private static final String META_PREFS = "iptv_profiles_meta";
    private static final String KEY_ACTIVE_ID = "active_profile_id";
    private static final String KEY_IDS = "profile_ids";
    private static final String KEY_NEXT_ID = "next_profile_id";

    static SharedPreferences meta(Context ctx) {
        return ctx.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE);
    }

    static List<Integer> getIds(Context ctx) {
        String raw = meta(ctx).getString(KEY_IDS, "0");
        List<Integer> list = new ArrayList<>();
        if (raw != null && !raw.trim().isEmpty()) {
            for (String p : raw.split(",")) {
                try {
                    int id = Integer.parseInt(p.trim());
                    if (!list.contains(id)) list.add(id);
                } catch (NumberFormatException ignored) { }
            }
        }
        if (list.isEmpty()) list.add(0);
        return list;
    }

    private static void saveIds(Context ctx, List<Integer> ids) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(ids.get(i));
        }
        meta(ctx).edit().putString(KEY_IDS, sb.toString()).apply();
    }

    static int getCount(Context ctx) {
        return getIds(ctx).size();
    }

    static int getActiveId(Context ctx) {
        List<Integer> ids = getIds(ctx);
        int id = meta(ctx).getInt(KEY_ACTIVE_ID, ids.get(0));
        if (!ids.contains(id)) {
            id = ids.get(0);
            meta(ctx).edit().putInt(KEY_ACTIVE_ID, id).apply();
        }
        return id;
    }

    static int getActiveIndex(Context ctx) {
        List<Integer> ids = getIds(ctx);
        int activeId = getActiveId(ctx);
        int idx = ids.indexOf(activeId);
        return idx >= 0 ? idx : 0;
    }

    static void setActiveIndex(Context ctx, int idx) {
        List<Integer> ids = getIds(ctx);
        if (idx < 0 || idx >= ids.size()) idx = 0;
        meta(ctx).edit().putInt(KEY_ACTIVE_ID, ids.get(idx)).apply();
    }

    static int addProfile(Context ctx) {
        List<Integer> ids = getIds(ctx);
        int maxId = 0;
        for (int id : ids) if (id > maxId) maxId = id;
        int nextId = Math.max(maxId + 1, meta(ctx).getInt(KEY_NEXT_ID, maxId + 1));
        while (ids.contains(nextId)) nextId++;
        ids.add(nextId);
        saveIds(ctx, ids);
        meta(ctx).edit()
                .putInt(KEY_NEXT_ID, nextId + 1)
                .putInt(KEY_ACTIVE_ID, nextId)
                .apply();
        // Ensure clean preferences for new profile
        ctx.getSharedPreferences(prefsFileNameForId(nextId), Context.MODE_PRIVATE).edit().clear().apply();
        return ids.size() - 1;
    }

    static int removeActiveProfile(Context ctx) {
        List<Integer> ids = getIds(ctx);
        if (ids.size() <= 1) return 0;
        int activeIdx = getActiveIndex(ctx);
        int removedId = ids.remove(activeIdx);
        saveIds(ctx, ids);
        meta(ctx).edit().remove("name_id_" + removedId).remove("name_" + removedId).apply();
        ctx.getSharedPreferences(prefsFileNameForId(removedId), Context.MODE_PRIVATE).edit().clear().apply();
        File cache = new File(ctx.getFilesDir(), removedId <= 0 ? "playlist.m3u" : ("playlist_p" + removedId + ".m3u"));
        if (cache.exists()) cache.delete();
        int newIdx = Math.max(0, Math.min(activeIdx, ids.size() - 1));
        meta(ctx).edit().putInt(KEY_ACTIVE_ID, ids.get(newIdx)).apply();
        return newIdx;
    }

    static String prefsFileNameForId(int id) {
        return id <= 0 ? "iptv" : ("iptv_p" + id);
    }

    static SharedPreferences getPrefs(Context ctx) {
        return ctx.getSharedPreferences(prefsFileNameForId(getActiveId(ctx)), Context.MODE_PRIVATE);
    }

    static boolean hasCustomName(Context ctx, int idx) {
        List<Integer> ids = getIds(ctx);
        if (idx < 0 || idx >= ids.size()) return false;
        int id = ids.get(idx);
        String custom = meta(ctx).getString("name_id_" + id, meta(ctx).getString("name_" + id, null));
        return custom != null && !custom.trim().isEmpty();
    }

    static String getName(Context ctx, int idx) {
        List<Integer> ids = getIds(ctx);
        if (idx < 0 || idx >= ids.size()) idx = 0;
        int id = ids.get(idx);
        String custom = meta(ctx).getString("name_id_" + id, meta(ctx).getString("name_" + id, null));
        if (custom != null && !custom.trim().isEmpty()) {
            return custom.trim();
        }
        return I18n.tr("profile_default_name") + (idx + 1);
    }

    static void setName(Context ctx, int idx, String name) {
        List<Integer> ids = getIds(ctx);
        if (idx < 0 || idx >= ids.size()) return;
        int id = ids.get(idx);
        if (name == null || name.trim().isEmpty()) {
            meta(ctx).edit().remove("name_id_" + id).remove("name_" + id).apply();
        } else {
            meta(ctx).edit().putString("name_id_" + id, name.trim()).apply();
        }
    }

    static String[] getAllNames(Context ctx) {
        List<Integer> ids = getIds(ctx);
        String[] out = new String[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            out[i] = getName(ctx, i);
        }
        return out;
    }

    static void resetAllProfilesAndPreferences(Context ctx) {
        List<Integer> ids = getIds(ctx);
        for (int id : ids) {
            ctx.getSharedPreferences(prefsFileNameForId(id), Context.MODE_PRIVATE).edit().clear().apply();
            File f = new File(ctx.getFilesDir(), id <= 0 ? "playlist.m3u" : ("playlist_p" + id + ".m3u"));
            if (f.exists()) f.delete();
        }
        for (int id = 0; id <= 20; id++) {
            ctx.getSharedPreferences(prefsFileNameForId(id), Context.MODE_PRIVATE).edit().clear().apply();
        }
        meta(ctx).edit().clear().apply();
    }
}
