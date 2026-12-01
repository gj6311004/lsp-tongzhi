package com.notivault.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/** 本地存档：SQLite。一张表存所有通知，图标另存文件。 */
public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "notivault.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "notifications";

    private static volatile DbHelper sInstance;

    public static DbHelper get(Context context) {
        if (sInstance == null) {
            synchronized (DbHelper.class) {
                if (sInstance == null) {
                    sInstance = new DbHelper(context.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    private DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "pkg TEXT NOT NULL,"
                + "app_label TEXT,"
                + "nkey TEXT,"
                + "title TEXT,"
                + "body TEXT,"
                + "sub_text TEXT,"
                + "category TEXT,"
                + "posted_at INTEGER NOT NULL,"
                + "icon_path TEXT)");
        db.execSQL("CREATE INDEX idx_noti_posted ON " + TABLE + " (posted_at DESC)");
        db.execSQL("CREATE INDEX idx_noti_pkg ON " + TABLE + " (pkg)");
        db.execSQL("CREATE INDEX idx_noti_key ON " + TABLE + " (nkey)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 暂无迁移
    }

    public long insert(Record r) {
        ContentValues v = new ContentValues();
        v.put("pkg", r.pkg);
        v.put("app_label", r.appLabel);
        v.put("nkey", r.nkey);
        v.put("title", r.title);
        v.put("body", r.body);
        v.put("sub_text", r.subText);
        v.put("category", r.category);
        v.put("posted_at", r.postedAt);
        v.put("icon_path", r.iconPath);
        return getWritableDatabase().insert(TABLE, null, v);
    }

    /** 取同一个通知 key 的最新一条，用于去重 */
    public Record findLatestByKey(String nkey) {
        if (TextUtils.isEmpty(nkey)) {
            return null;
        }
        Cursor c = getReadableDatabase().query(TABLE, null, "nkey=?",
                new String[]{nkey}, null, null, "posted_at DESC", "1");
        Record r = null;
        if (c.moveToFirst()) {
            r = read(c);
        }
        c.close();
        return r;
    }

    public void touch(long id, long postedAt) {
        ContentValues v = new ContentValues();
        v.put("posted_at", postedAt);
        getWritableDatabase().update(TABLE, v, "_id=?", new String[]{String.valueOf(id)});
    }

    /**
     * @param limit <=0 表示不限制条数（搜索历史时用，保证能翻到几年前的记录）
     */
    public List<Record> list(String query, int limit) {
        String selection = null;
        String[] args = null;
        if (!TextUtils.isEmpty(query)) {
            selection = "(title LIKE ? OR body LIKE ? OR app_label LIKE ? OR pkg LIKE ?)";
            String like = "%" + query + "%";
            args = new String[]{like, like, like, like};
        }
        Cursor c = getReadableDatabase().query(TABLE, null, selection, args,
                null, null, "posted_at DESC, _id DESC",
                limit > 0 ? String.valueOf(limit) : null);
        List<Record> out = new ArrayList<>();
        while (c.moveToNext()) {
            out.add(read(c));
        }
        c.close();
        return out;
    }

    public int count() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + TABLE, null);
        int n = 0;
        if (c.moveToFirst()) {
            n = c.getInt(0);
        }
        c.close();
        return n;
    }

    public void delete(long id) {
        getWritableDatabase().delete(TABLE, "_id=?", new String[]{String.valueOf(id)});
    }

    public void deleteAll() {
        getWritableDatabase().delete(TABLE, null, null);
    }

    private Record read(Cursor c) {
        Record r = new Record();
        r.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        r.pkg = c.getString(c.getColumnIndexOrThrow("pkg"));
        r.appLabel = c.getString(c.getColumnIndexOrThrow("app_label"));
        r.nkey = c.getString(c.getColumnIndexOrThrow("nkey"));
        r.title = c.getString(c.getColumnIndexOrThrow("title"));
        r.body = c.getString(c.getColumnIndexOrThrow("body"));
        r.subText = c.getString(c.getColumnIndexOrThrow("sub_text"));
        r.category = c.getString(c.getColumnIndexOrThrow("category"));
        r.postedAt = c.getLong(c.getColumnIndexOrThrow("posted_at"));
        r.iconPath = c.getString(c.getColumnIndexOrThrow("icon_path"));
        return r;
    }
}
