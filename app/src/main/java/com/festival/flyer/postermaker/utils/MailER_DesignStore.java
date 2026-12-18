package com.festival.flyer.postermaker.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.components.MailER_StickerInfo;
import com.festival.flyer.postermaker.components.MailER_TemplateInfo;
import com.festival.flyer.postermaker.components.MailER_TextInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Stores editable designs: the ones the user saved (TYPE "USER") and automatic drafts (TYPE "DRAFT").
 *
 * Every save writes a complete new version into its own folder and only then swaps the database row, so the
 * previous version survives any failure (full storage, app killed, ...).
 *
 * Row ids change on every save and SQLite may reuse them, so a design is identified by the "uid" in {@link Meta},
 * which is kept as JSON in the SEEK_VALUE column (unused before; no database upgrade needed).
 */
public final class MailER_DesignStore {
    private static final String TAG = "DesignStore";

    public static final String TYPE_SAVED = "USER";
    public static final String TYPE_DRAFT = "DRAFT";

    private static final int MAX_DRAFTS = 5;
    private static final String FOLDER_PREFIX = "design_";
    private static final long STALE_FOLDER_MS = 2L * 24L * 60L * 60L * 1000L;

    /** All draft work runs here, one task at a time and in order. */
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private MailER_DesignStore() {
    }

    /** Extra data of one stored design. */
    public static final class Meta {
        /** Stable identity of the design. Empty for designs saved by older app versions. */
        public String uid = "";
        /** Draft only: uid of the saved design it was made from (saving the draft updates that design). */
        public String sourceUid = "";
        /** Draft only: uid of the older draft this one continues; that one is hidden while this exists. */
        public String baseUid = "";
        /** Free editing time used since the last rewarded ad. -1 = unknown (design from an older version). */
        public long usedMs = -1L;
        /** The design was made from content unlocked with an ad. */
        public boolean premium = false;
        /** When access to the premium content was last earned. */
        public long accessAt = 0L;
        /** File names of the posters (My Creation images) exported from this design. */
        public final List<String> images = new ArrayList<>();

        public static Meta parse(String json) {
            Meta m = new Meta();
            if (json == null || json.isEmpty()) return m;
            try {
                JSONObject o = new JSONObject(json);
                m.uid = o.optString("uid", "");
                m.sourceUid = o.optString("source", "");
                m.baseUid = o.optString("base", "");
                m.usedMs = o.optLong("used_ms", -1L);
                m.premium = o.optBoolean("premium", false);
                m.accessAt = o.optLong("access_at", 0L);
                JSONArray a = o.optJSONArray("images");
                if (a != null) {
                    for (int i = 0; i < a.length(); i++) m.images.add(a.optString(i));
                }
            } catch (Exception e) {
                Log.w(TAG, "Unreadable design data: " + e.getMessage());
            }
            return m;
        }

        public String toJson() {
            try {
                JSONObject o = new JSONObject();
                o.put("uid", uid);
                o.put("source", sourceUid);
                o.put("base", baseUid);
                o.put("used_ms", usedMs);
                o.put("premium", premium);
                o.put("access_at", accessAt);
                o.put("images", new JSONArray(images));
                return o.toString();
            } catch (Exception e) {
                return "";
            }
        }
    }

    /** Everything needed to store a design. Filled on the main thread, written in the background. */
    public static final class Snapshot {
        public Bitmap thumb;
        public Bitmap background;
        public String effectName = "";
        public int effectOpacity;
        public int width;
        public int height;
        /** MailER_TextInfo / MailER_StickerInfo in drawing order; stickers carry their bitmap. */
        public List<Object> children = new ArrayList<>();
    }

    public static String newUid() {
        return UUID.randomUUID().toString();
    }

    private static File foldersRoot(Context context) {
        File base = context.getExternalFilesDir(context.getString(R.string.app_name));
        if (base == null) base = context.getFilesDir();
        return new File(base, ".Poster_Maker_Stickers/category1");
    }

    /**
     * Stores {@code s} as a new version of the design {@code meta.uid}, replacing its previous version.
     * The replaced row is added to {@code replaced}; its files are left for the caller ({@link #deleteFiles}),
     * because an open editor may still need them for undo. Call from a background thread.
     *
     * @return the stored row (with its new id), or null if nothing was stored; the previous version is then intact
     */
    public static synchronized MailER_TemplateInfo save(Context context, Snapshot s, String type, Meta meta,
                                                       List<MailER_TemplateInfo> replaced) {
        File dir = new File(foldersRoot(context), FOLDER_PREFIX + UUID.randomUUID());
        try {
            if (s.background == null || s.background.isRecycled()) throw new IOException("no background");
            if (s.width <= 0 || s.height <= 0) throw new IOException("no canvas size");
            if (!dir.mkdirs() && !dir.isDirectory()) throw new IOException("cannot create folder");

            MailER_TemplateInfo row = new MailER_TemplateInfo();
            row.setFRAME_NAME(writePng(new File(dir, "background.png"), s.background));
            row.setTHUMB_URI(writePng(new File(dir, "thumb.png"), s.thumb != null ? s.thumb : s.background));
            row.setTYPE(type);
            row.setTEMP_PATH(dir.getName());
            row.setOVERLAY_NAME(s.effectName == null ? "" : s.effectName);
            row.setOVERLAY_OPACITY(s.effectOpacity);
            row.setRATIO(s.width + ":" + s.height);
            row.setSEEK_VALUE(meta.toJson());

            List<Object> children = new ArrayList<>();
            for (int i = 0; i < s.children.size(); i++) {
                Object child = s.children.get(i);
                if (child instanceof MailER_TextInfo) {
                    ((MailER_TextInfo) child).setORDER(i);
                    ((MailER_TextInfo) child).setTYPE("TEXT");
                    children.add(child);
                } else if (child instanceof MailER_StickerInfo) {
                    MailER_StickerInfo sticker = (MailER_StickerInfo) child;
                    Bitmap bitmap = sticker.getBITMAP();
                    if (bitmap == null || bitmap.isRecycled()) continue; // never loaded, so nothing was visible
                    sticker.setORDER(i);
                    sticker.setTYPE("STICKER");
                    sticker.setSTKR_PATH(writePng(new File(dir, "sticker" + i + ".png"), bitmap));
                    children.add(sticker);
                }
            }

            MailER_TemplateInfo previous = find(context, type, meta.uid);
            long id = MailER_DatabaseHandler.getDbHandler(context)
                    .replaceDesign(row, children, previous != null ? previous.getTEMPLATE_ID() : 0);
            row.setTEMPLATE_ID((int) id);
            if (previous != null) replaced.add(previous);
            return row;
        } catch (Exception | OutOfMemoryError e) {
            Log.e(TAG, "Design not saved: " + e.getMessage());
            if (dir.exists()) MailER_FileUtils.deleteRecursive(dir);
            return null;
        }
    }

    private static String writePng(File file, Bitmap bitmap) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            // compress() reports a full storage by returning false, not by throwing
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("cannot write " + file.getName());
            out.flush();
            out.getFD().sync();
        }
        return file.getAbsolutePath();
    }

    /** Finds a design by its stable uid, or null. */
    public static MailER_TemplateInfo find(Context context, String type, String uid) {
        if (uid == null || uid.isEmpty()) return null;
        for (MailER_TemplateInfo row : MailER_DatabaseHandler.getDbHandler(context).getTemplateListDes(type)) {
            if (uid.equals(Meta.parse(row.getSEEK_VALUE()).uid)) return row;
        }
        return null;
    }

    /** Finds a saved design or a draft by row id, or null. */
    public static MailER_TemplateInfo findById(Context context, int id) {
        MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(context);
        for (String type : new String[]{TYPE_SAVED, TYPE_DRAFT}) {
            for (MailER_TemplateInfo row : dh.getTemplateListDes(type)) {
                if (row.getTEMPLATE_ID() == id) return row;
            }
        }
        return null;
    }

    /** Drafts first (newest first), then saved designs. Drafts continued by a newer draft are left out. */
    public static ArrayList<MailER_TemplateInfo> listAll(Context context) {
        ArrayList<MailER_TemplateInfo> all = listDrafts(context);
        all.addAll(MailER_DatabaseHandler.getDbHandler(context).getTemplateListDes(TYPE_SAVED));
        return all;
    }

    /** The design the user worked on last, saved or draft, or null. Every save gets a new highest row id. */
    public static MailER_TemplateInfo latest(Context context) {
        MailER_TemplateInfo latest = null;
        for (MailER_TemplateInfo row : listAll(context)) {
            if (latest == null || row.getTEMPLATE_ID() > latest.getTEMPLATE_ID()) latest = row;
        }
        return latest;
    }

    public static ArrayList<MailER_TemplateInfo> listDrafts(Context context) {
        ArrayList<MailER_TemplateInfo> rows = MailER_DatabaseHandler.getDbHandler(context).getTemplateListDes(TYPE_DRAFT);
        Set<String> continued = new HashSet<>();
        for (MailER_TemplateInfo row : rows) continued.add(Meta.parse(row.getSEEK_VALUE()).baseUid);
        ArrayList<MailER_TemplateInfo> visible = new ArrayList<>();
        for (MailER_TemplateInfo row : rows) {
            if (!continued.contains(Meta.parse(row.getSEEK_VALUE()).uid)) visible.add(row);
        }
        return visible;
    }

    public static synchronized void delete(Context context, MailER_TemplateInfo row) {
        if (row == null) return;
        if (MailER_DatabaseHandler.getDbHandler(context).deleteTemplateInfo(row.getTEMPLATE_ID())) {
            deleteFiles(context, row);
            // A deleted draft must not bring back the older draft it was hiding
            if (TYPE_DRAFT.equals(row.getTYPE())) deleteDraft(context, Meta.parse(row.getSEEK_VALUE()).baseUid);
        }
    }

    public static void deleteDraft(Context context, String uid) {
        delete(context, find(context, TYPE_DRAFT, uid));
    }

    /** Keeps only the newest drafts, never touching the one in use or the draft it continues. */
    public static void trimDrafts(Context context, Meta inUse) {
        List<MailER_TemplateInfo> drafts = listDrafts(context);
        for (int i = MAX_DRAFTS; i < drafts.size(); i++) {
            Meta m = Meta.parse(drafts.get(i).getSEEK_VALUE());
            if (m.uid.equals(inUse.uid) || m.uid.equals(inUse.baseUid)) continue;
            deleteDraft(context, m.baseUid);
            delete(context, drafts.get(i));
        }
    }

    /** Updates the stored free-editing time of a design, so reopening it never gives new free time. */
    public static synchronized void updateAccess(Context context, String type, String uid, long usedMs, long accessAt) {
        MailER_TemplateInfo row = find(context, type, uid);
        if (row == null) return;
        Meta m = Meta.parse(row.getSEEK_VALUE());
        m.usedMs = usedMs;
        m.accessAt = accessAt;
        MailER_DatabaseHandler.getDbHandler(context).updateSeekValue(row.getTEMPLATE_ID(), m.toJson());
    }

    /** Deletes the files of a design version that is no longer in the database. */
    public static void deleteFiles(Context context, MailER_TemplateInfo row) {
        String folder = row.getTEMP_PATH();
        if (folder != null && !folder.trim().isEmpty() && !folder.contains("/") && !folder.contains("..")) {
            File dir = new File(foldersRoot(context), folder);
            if (dir.isDirectory()) MailER_FileUtils.deleteRecursive(dir);
        }
        // Older app versions kept the thumbnail and background outside the design's folder
        for (String file : new String[]{row.getTHUMB_URI(), row.getFRAME_NAME()}) {
            if (file != null && file.contains("/.Poster_Maker_Stickers/")) new File(file).delete();
        }
    }

    /** Removes version folders left behind when the app was killed: not used by any design and older than 2 days. */
    public static synchronized void deleteStaleFolders(Context context) {
        try {
            File[] dirs = foldersRoot(context).listFiles((d, name) -> name.startsWith(FOLDER_PREFIX));
            if (dirs == null || dirs.length == 0) return;
            Set<String> used = new HashSet<>();
            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(context);
            for (String type : new String[]{TYPE_SAVED, TYPE_DRAFT}) {
                for (MailER_TemplateInfo row : dh.getTemplateListDes(type)) used.add(row.getTEMP_PATH());
            }
            for (File dir : dirs) {
                if (!used.contains(dir.getName()) && System.currentTimeMillis() - dir.lastModified() > STALE_FOLDER_MS) {
                    MailER_FileUtils.deleteRecursive(dir);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Cleanup skipped: " + e.getMessage());
        }
    }
}
