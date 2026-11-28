package com.mini.ledger;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** 全部数据落在应用私有目录的 SQLite 中，无网络、无同步。 */
public final class Db extends SQLiteOpenHelper {

    private static final String NAME = "ledger.db";
    private static final int VERSION = 3;

    private static volatile Db inst;

    private Db(Context c) {
        super(c, NAME, null, VERSION);
    }

    public static Db get(Context c) {
        if (inst == null) {
            synchronized (Db.class) {
                if (inst == null) {
                    inst = new Db(c.getApplicationContext());
                }
            }
        }
        return inst;
    }

    public static Db get() {
        return get(App.get());
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE cat(_id INTEGER PRIMARY KEY AUTOINCREMENT, kind INTEGER NOT NULL,"
                + " name TEXT NOT NULL, icon TEXT NOT NULL, color INTEGER NOT NULL,"
                + " sort INTEGER NOT NULL DEFAULT 0, link INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE rec(_id INTEGER PRIMARY KEY AUTOINCREMENT, amount INTEGER NOT NULL,"
                + " kind INTEGER NOT NULL, cat_id INTEGER NOT NULL, note TEXT, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE card(_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " balance INTEGER NOT NULL, type TEXT, note TEXT, created INTEGER NOT NULL,"
                + " expire INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE ctx(_id INTEGER PRIMARY KEY AUTOINCREMENT, card_id INTEGER NOT NULL,"
                + " delta INTEGER NOT NULL, after INTEGER NOT NULL, note TEXT, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE ctype(_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " sort INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX idx_rec_ts ON rec(ts)");
        db.execSQL("CREATE INDEX idx_rec_cat ON rec(cat_id)");
        db.execSQL("CREATE INDEX idx_ctx_ts ON ctx(ts)");
        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // 1.1.0：收入分类「兼职」改为「退款」
            ContentValues v = new ContentValues();
            v.put("name", "退款");
            v.put("icon", "refund");
            db.update("cat", v, "kind=1 AND name=?", new String[]{"兼职"});
        }
        if (oldVersion < 3) {
            // 1.1.5：收入分类可「联动预算」；福利卡可设到期日
            db.execSQL("ALTER TABLE cat ADD COLUMN link INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE card ADD COLUMN expire INTEGER NOT NULL DEFAULT 0");
            ContentValues link = new ContentValues();
            link.put("link", 1);
            db.update("cat", link, "kind=1 AND name=?", new String[]{"退款"});
        }
    }

    private static void seed(SQLiteDatabase db) {
        Object[][] exp = {
                {"吃饭", "food", 0xFFE9A15C}, {"出行", "transport", 0xFF6E9BE8},
                {"购物", "shopping", 0xFFE88AA6}, {"居家", "home", 0xFF7FB98A},
                {"娱乐", "fun", 0xFFA48BE0}, {"医疗", "medical", 0xFF5FB8B0},
                {"日用", "daily", 0xFFD9B75E}, {"其他", "other", 0xFF9AA0AE}
        };
        Object[][] inc = {
                {"工资", "salary", 0xFF4FB98A}, {"红包", "gift", 0xFFE2796F},
                {"理财", "finance", 0xFF6E9BE8}, {"退款", "refund", 0xFFD9A05B},
                {"其他", "other", 0xFF9AA0AE}
        };
        for (int i = 0; i < exp.length; i++) {
            insertCat(db, 0, (String) exp[i][0], (String) exp[i][1], (Integer) exp[i][2], i);
        }
        for (int i = 0; i < inc.length; i++) {
            insertCat(db, 1, (String) inc[i][0], (String) inc[i][1], (Integer) inc[i][2], i,
                    "退款".equals(inc[i][0]));
        }
        String[] types = {"餐卡", "购物卡", "交通卡", "其他"};
        for (int i = 0; i < types.length; i++) {
            ContentValues v = new ContentValues();
            v.put("name", types[i]);
            v.put("sort", i);
            db.insert("ctype", null, v);
        }
    }

    private static long insertCat(SQLiteDatabase db, int kind, String name, String icon, int color,
                                  int sort) {
        return insertCat(db, kind, name, icon, color, sort, false);
    }

    private static long insertCat(SQLiteDatabase db, int kind, String name, String icon, int color,
                                  int sort, boolean link) {
        ContentValues v = new ContentValues();
        v.put("kind", kind);
        v.put("name", name);
        v.put("icon", icon);
        v.put("color", (long) color);
        v.put("sort", sort);
        v.put("link", link ? 1 : 0);
        return db.insert("cat", null, v);
    }

    public void seedIfEmpty() {
        Cursor cu = getWritableDatabase().rawQuery("SELECT COUNT(*) FROM cat", null);
        boolean empty = cu.moveToFirst() && cu.getLong(0) == 0;
        cu.close();
        if (empty) {
            SQLiteDatabase db = getWritableDatabase();
            db.beginTransaction();
            try {
                seed(db);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    }

    // ---------------- 分类 ----------------

    public List<Cat> cats(int kind) {
        List<Cat> out = new ArrayList<>();
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id,kind,name,icon,color,sort,link FROM cat WHERE kind=? ORDER BY sort,_id",
                new String[]{String.valueOf(kind)});
        while (cu.moveToNext()) {
            out.add(readCat(cu));
        }
        cu.close();
        return out;
    }

    public Cat cat(long id) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id,kind,name,icon,color,sort,link FROM cat WHERE _id=?",
                new String[]{String.valueOf(id)});
        Cat c = null;
        if (cu.moveToFirst()) {
            c = readCat(cu);
        }
        cu.close();
        return c;
    }

    private static Cat readCat(Cursor cu) {
        Cat c = new Cat();
        c.id = cu.getLong(0);
        c.kind = cu.getInt(1);
        c.name = cu.getString(2);
        c.icon = cu.getString(3);
        c.color = (int) cu.getLong(4);
        c.sort = cu.getInt(5);
        c.link = cu.getInt(6) != 0;
        return c;
    }

    public long addCat(int kind, String name, String icon, int color) {
        return addCat(kind, name, icon, color, false);
    }

    public long addCat(int kind, String name, String icon, int color, boolean link) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT IFNULL(MAX(sort),0)+1 FROM cat WHERE kind=?", new String[]{String.valueOf(kind)});
        int sort = 0;
        if (cu.moveToFirst()) {
            sort = cu.getInt(0);
        }
        cu.close();
        return insertCat(getWritableDatabase(), kind, name, icon, color, sort, link);
    }

    public void updateCat(long id, String name, String icon, int color, boolean link) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("icon", icon);
        v.put("color", (long) color);
        v.put("link", link ? 1 : 0);
        getWritableDatabase().update("cat", v, "_id=?", new String[]{String.valueOf(id)});
    }

    /** 只改「联动预算」开关，不动名称 / 图标 / 颜色。 */
    public void setCatLink(long id, boolean link) {
        ContentValues v = new ContentValues();
        v.put("link", link ? 1 : 0);
        getWritableDatabase().update("cat", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public boolean catHasRecords(long id) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT COUNT(*) FROM rec WHERE cat_id=?", new String[]{String.valueOf(id)});
        boolean has = cu.moveToFirst() && cu.getLong(0) > 0;
        cu.close();
        return has;
    }

    public void deleteCat(long id) {
        getWritableDatabase().delete("cat", "_id=?", new String[]{String.valueOf(id)});
    }

    /** 按给定顺序重排分类（长按拖动后保存）。 */
    public void setCatOrder(int kind, List<Long> ids) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < ids.size(); i++) {
                ContentValues v = new ContentValues();
                v.put("sort", i);
                db.update("cat", v, "_id=? AND kind=?",
                        new String[]{String.valueOf(ids.get(i)), String.valueOf(kind)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public long catIdByName(int kind, String name) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id FROM cat WHERE kind=? AND name=? LIMIT 1",
                new String[]{String.valueOf(kind), name});
        long id = -1;
        if (cu.moveToFirst()) {
            id = cu.getLong(0);
        }
        cu.close();
        return id;
    }

    // ---------------- 记账 ----------------

    public long addRec(long amount, int kind, long catId, String note, long ts) {
        ContentValues v = new ContentValues();
        v.put("amount", amount);
        v.put("kind", kind);
        v.put("cat_id", catId);
        v.put("note", note);
        v.put("ts", ts);
        return getWritableDatabase().insert("rec", null, v);
    }

    public void deleteRec(long id) {
        getWritableDatabase().delete("rec", "_id=?", new String[]{String.valueOf(id)});
    }

    /** 单独改一笔记录的备注；传 null 表示清空。 */
    public void updateRecNote(long id, String note) {
        ContentValues v = new ContentValues();
        if (note == null || note.length() == 0) {
            v.putNull("note");
        } else {
            v.put("note", note);
        }
        getWritableDatabase().update("rec", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public List<Rec> recsBetween(long start, long end) {
        List<Rec> out = new ArrayList<>();
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT r._id,r.amount,r.kind,r.cat_id,r.note,r.ts,"
                        + "IFNULL(c.name,'其他'),IFNULL(c.icon,'other'),IFNULL(c.color,0) "
                        + "FROM rec r LEFT JOIN cat c ON c._id=r.cat_id "
                        + "WHERE r.ts>=? AND r.ts<? ORDER BY r.ts DESC, r._id DESC",
                new String[]{String.valueOf(start), String.valueOf(end)});
        while (cu.moveToNext()) {
            Rec r = new Rec();
            r.id = cu.getLong(0);
            r.amount = cu.getLong(1);
            r.kind = cu.getInt(2);
            r.catId = cu.getLong(3);
            r.note = cu.getString(4);
            r.ts = cu.getLong(5);
            r.catName = cu.getString(6);
            r.icon = cu.getString(7);
            r.color = (int) cu.getLong(8);
            out.add(r);
        }
        cu.close();
        return out;
    }

    public List<Rec> recsOfCat(long catId, long start, long end) {
        List<Rec> out = new ArrayList<>();
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT r._id,r.amount,r.kind,r.cat_id,r.note,r.ts,"
                        + "IFNULL(c.name,'其他'),IFNULL(c.icon,'other'),IFNULL(c.color,0) "
                        + "FROM rec r LEFT JOIN cat c ON c._id=r.cat_id "
                        + "WHERE r.cat_id=? AND r.ts>=? AND r.ts<? ORDER BY r.ts DESC, r._id DESC",
                new String[]{String.valueOf(catId), String.valueOf(start), String.valueOf(end)});
        while (cu.moveToNext()) {
            Rec r = new Rec();
            r.id = cu.getLong(0);
            r.amount = cu.getLong(1);
            r.kind = cu.getInt(2);
            r.catId = cu.getLong(3);
            r.note = cu.getString(4);
            r.ts = cu.getLong(5);
            r.catName = cu.getString(6);
            r.icon = cu.getString(7);
            r.color = (int) cu.getLong(8);
            out.add(r);
        }
        cu.close();
        return out;
    }

    public List<Rec> recsToday() {
        long now = System.currentTimeMillis();
        return recsBetween(TimeUtil.dayStart(now), TimeUtil.dayStart(now) + 24L * 3600 * 1000);
    }

    public long sum(int kind, long start, long end) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM rec WHERE kind=? AND ts>=? AND ts<?",
                new String[]{String.valueOf(kind), String.valueOf(start), String.valueOf(end)});
        long v = 0;
        if (cu.moveToFirst()) {
            v = cu.getLong(0);
        }
        cu.close();
        return v;
    }

    /**
     * 区间内「联动预算」的收入合计（退款等）。
     * 预算的已用 = 支出 − 这部分收入，开关一改，历史记录自动跟着算，不需要重录。
     */
    public long linkedIncome(long start, long end) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT IFNULL(SUM(r.amount),0) FROM rec r JOIN cat c ON c._id=r.cat_id "
                        + "WHERE r.kind=1 AND c.link=1 AND r.ts>=? AND r.ts<?",
                new String[]{String.valueOf(start), String.valueOf(end)});
        long v = 0;
        if (cu.moveToFirst()) {
            v = cu.getLong(0);
        }
        cu.close();
        return v;
    }

    public long minRecTs() {
        Cursor cu = getWritableDatabase().rawQuery("SELECT IFNULL(MIN(ts),0) FROM rec", null);
        long v = 0;
        if (cu.moveToFirst()) {
            v = cu.getLong(0);
        }
        cu.close();
        return v;
    }

    // ---------------- 福利卡 ----------------

    public List<Card> cards() {
        List<Card> out = new ArrayList<>();
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id,name,balance,type,note,created,expire FROM card ORDER BY _id", null);
        while (cu.moveToNext()) {
            out.add(readCard(cu));
        }
        cu.close();
        return out;
    }

    public Card card(long id) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id,name,balance,type,note,created,expire FROM card WHERE _id=?",
                new String[]{String.valueOf(id)});
        Card c = null;
        if (cu.moveToFirst()) {
            c = readCard(cu);
        }
        cu.close();
        return c;
    }

    private static Card readCard(Cursor cu) {
        Card c = new Card();
        c.id = cu.getLong(0);
        c.name = cu.getString(1);
        c.balance = cu.getLong(2);
        c.type = cu.getString(3);
        c.note = cu.getString(4);
        c.created = cu.getLong(5);
        c.expire = cu.getLong(6);
        return c;
    }

    public long cardIdByName(String name) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id FROM card WHERE name=? LIMIT 1", new String[]{name});
        long id = -1;
        if (cu.moveToFirst()) {
            id = cu.getLong(0);
        }
        cu.close();
        return id;
    }

    public long addCard(String name, long balance, String type, String note) {
        return addCard(name, balance, type, note, 0L);
    }

    public long addCard(String name, long balance, String type, String note, long expire) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("balance", balance);
        v.put("type", type);
        v.put("note", note);
        v.put("created", System.currentTimeMillis());
        v.put("expire", Math.max(0L, expire));
        return getWritableDatabase().insert("card", null, v);
    }

    public void updateCard(long id, String name, String type, String note, long expire) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("type", type);
        v.put("note", note);
        v.put("expire", Math.max(0L, expire));
        getWritableDatabase().update("card", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public void deleteCard(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("ctx", "card_id=?", new String[]{String.valueOf(id)});
            db.delete("card", "_id=?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** 写一条流水并同步卡内余额（delta 为负表示消费）。 */
    public void addTxn(long cardId, long delta, String note, long ts) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long bal = 0;
            Cursor cu = db.rawQuery("SELECT balance FROM card WHERE _id=?", new String[]{String.valueOf(cardId)});
            if (cu.moveToFirst()) {
                bal = cu.getLong(0);
            }
            cu.close();
            long after = bal + delta;
            ContentValues cv = new ContentValues();
            cv.put("balance", after);
            db.update("card", cv, "_id=?", new String[]{String.valueOf(cardId)});
            ContentValues tv = new ContentValues();
            tv.put("card_id", cardId);
            tv.put("delta", delta);
            tv.put("after", after);
            tv.put("note", note);
            tv.put("ts", ts);
            db.insert("ctx", null, tv);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void setBalance(long cardId, long newBalance, String note) {
        Card c = card(cardId);
        if (c != null && c.balance != newBalance) {
            addTxn(cardId, newBalance - c.balance, note, System.currentTimeMillis());
        }
    }

    /**
     * 删除一条卡流水：卡内余额按该笔金额反向回滚，并把这条之后所有流水的「余额」快照重排，
     * 保证明细里的余额仍然连贯。
     */
    public void deleteTxn(long txnId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long cardId = -1;
            long delta = 0;
            Cursor cu = db.rawQuery("SELECT card_id,delta FROM ctx WHERE _id=?",
                    new String[]{String.valueOf(txnId)});
            if (cu.moveToFirst()) {
                cardId = cu.getLong(0);
                delta = cu.getLong(1);
            }
            cu.close();
            if (cardId < 0) {
                return;
            }
            db.delete("ctx", "_id=?", new String[]{String.valueOf(txnId)});

            long bal = 0;
            Cursor bc = db.rawQuery("SELECT balance FROM card WHERE _id=?",
                    new String[]{String.valueOf(cardId)});
            if (bc.moveToFirst()) {
                bal = bc.getLong(0);
            }
            bc.close();
            ContentValues cv = new ContentValues();
            cv.put("balance", bal - delta);
            db.update("card", cv, "_id=?", new String[]{String.valueOf(cardId)});

            bal -= delta;
            ContentValues after = new ContentValues();
            Cursor tc = db.rawQuery(
                    "SELECT _id,delta FROM ctx WHERE card_id=? ORDER BY ts DESC,_id DESC",
                    new String[]{String.valueOf(cardId)});
            while (tc.moveToNext()) {
                after.clear();
                after.put("after", bal);
                db.update("ctx", after, "_id=?", new String[]{String.valueOf(tc.getLong(0))});
                bal -= tc.getLong(1);
            }
            tc.close();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** 单独改一条卡流水的备注；传 null 表示清空。 */
    public void updateTxnNote(long id, String note) {
        ContentValues v = new ContentValues();
        if (note == null || note.length() == 0) {
            v.putNull("note");
        } else {
            v.put("note", note);
        }
        getWritableDatabase().update("ctx", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public List<Txn> txns(long cardId) {
        List<Txn> out = new ArrayList<>();
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT _id,card_id,delta,after,note,ts FROM ctx WHERE card_id=? ORDER BY ts DESC, _id DESC",
                new String[]{String.valueOf(cardId)});
        while (cu.moveToNext()) {
            Txn t = new Txn();
            t.id = cu.getLong(0);
            t.cardId = cu.getLong(1);
            t.delta = cu.getLong(2);
            t.after = cu.getLong(3);
            t.note = cu.getString(4);
            t.ts = cu.getLong(5);
            out.add(t);
        }
        cu.close();
        return out;
    }

    public List<Txn> txnsBetween(long start, long end, boolean onlyOut) {
        List<Txn> out = new ArrayList<>();
        String sql = "SELECT t._id,t.card_id,t.delta,t.after,t.note,t.ts,IFNULL(c.name,'福利卡') "
                + "FROM ctx t LEFT JOIN card c ON c._id=t.card_id WHERE t.ts>=? AND t.ts<? "
                + (onlyOut ? "AND t.delta<0 " : "") + "ORDER BY t.ts DESC, t._id DESC";
        Cursor cu = getWritableDatabase().rawQuery(sql,
                new String[]{String.valueOf(start), String.valueOf(end)});
        while (cu.moveToNext()) {
            Txn t = new Txn();
            t.id = cu.getLong(0);
            t.cardId = cu.getLong(1);
            t.delta = cu.getLong(2);
            t.after = cu.getLong(3);
            t.note = cu.getString(4);
            t.ts = cu.getLong(5);
            t.cardName = cu.getString(6);
            out.add(t);
        }
        cu.close();
        return out;
    }

    public List<String> cardTypes() {
        List<String> out = new ArrayList<>();
        Cursor cu = getWritableDatabase().rawQuery("SELECT name FROM ctype ORDER BY sort,_id", null);
        while (cu.moveToNext()) {
            out.add(cu.getString(0));
        }
        cu.close();
        return out;
    }

    public void addCardType(String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("sort", cardTypes().size());
        getWritableDatabase().insert("ctype", null, v);
    }

    public void renameCardType(String from, String to) {
        ContentValues v = new ContentValues();
        v.put("name", to);
        getWritableDatabase().update("ctype", v, "name=?", new String[]{from});
        ContentValues v2 = new ContentValues();
        v2.put("type", to);
        getWritableDatabase().update("card", v2, "type=?", new String[]{from});
    }

    public boolean cardTypeUsed(String name) {
        Cursor cu = getWritableDatabase().rawQuery(
                "SELECT COUNT(*) FROM card WHERE type=?", new String[]{name});
        boolean used = cu.moveToFirst() && cu.getLong(0) > 0;
        cu.close();
        return used;
    }

    public void deleteCardType(String name) {
        getWritableDatabase().delete("ctype", "name=?", new String[]{name});
    }

    /** 按给定顺序重排卡类型。 */
    public void setCardTypeOrder(List<String> names) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < names.size(); i++) {
                ContentValues v = new ContentValues();
                v.put("sort", i);
                db.update("ctype", v, "name=?", new String[]{names.get(i)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ---------------- 导入 / 导出 ----------------

    public void clearAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("rec", null, null);
            db.delete("ctx", null, null);
            db.delete("card", null, null);
            db.delete("cat", null, null);
            db.delete("ctype", null, null);
            db.execSQL("DELETE FROM sqlite_sequence");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
