package com.mini.ledger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.Calendar;

/** 老版本升级：单档预算拆三档、数据库 v2 → v3 加列，都不能丢数据。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MigrationTest {

    /** v1.1.4 的单一预算（每 N 天）升级后应该落到「N 天」这一档。 */
    @Test
    public void budgetSplitsIntoSlots() {
        TestReset.run();
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("ledger", Context.MODE_PRIVATE);
        sp.edit().clear()
                .putLong("budget_amount", 300000L)
                .putInt("budget_type", 0)
                .putLong("budget_start", 1700000000000L)
                .putInt("budget_days", 7)
                .apply();

        Prefs.init(c);

        assertEquals(300000L, Prefs.budgetAmount(Prefs.BUDGET_DAYS));
        assertEquals(7, Prefs.budgetDays());
        assertEquals(1700000000000L, Prefs.budgetDaysStart());
        assertEquals(0L, Prefs.budgetAmount(Prefs.BUDGET_MONTH));
        assertEquals(0L, Prefs.budgetAmount(Prefs.BUDGET_YEAR));
        assertFalse("老键要清掉，避免重复迁移", sp.contains("budget_amount"));
        assertTrue(Budget.any());
    }

    /** 老版本按月 / 按年的单一预算，分别落到月 / 年一档，起算日也跟着搬过去。 */
    @Test
    public void monthYearBudgetsKeepSlot() {
        TestReset.run();
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("ledger", Context.MODE_PRIVATE);
        Calendar old = Calendar.getInstance();
        old.setTimeInMillis(1700000000000L);
        int oldMonth = old.get(Calendar.MONTH) + 1;
        int oldDay = old.get(Calendar.DAY_OF_MONTH);
        sp.edit().clear()
                .putLong("budget_amount", 100000L)
                .putInt("budget_type", 1)
                .putLong("budget_start", 1700000000000L)
                .apply();
        Prefs.init(c);
        assertEquals(100000L, Prefs.budgetAmount(Prefs.BUDGET_MONTH));
        assertEquals(0L, Prefs.budgetAmount(Prefs.BUDGET_YEAR));
        assertEquals("老「按月」的起算日要变成每月几号", oldDay, Prefs.budgetMonthStartDay());

        TestReset.run();
        sp.edit().clear()
                .putLong("budget_amount", 1200000L)
                .putInt("budget_type", 2)
                .putLong("budget_start", 1700000000000L)
                .apply();
        Prefs.init(c);
        assertEquals(1200000L, Prefs.budgetAmount(Prefs.BUDGET_YEAR));
        assertEquals(0L, Prefs.budgetAmount(Prefs.BUDGET_MONTH));
        assertEquals("老「按年」的起算日要变成每年几月", oldMonth, Prefs.budgetYearStartMonth());
        assertEquals("老「按年」的起算日要变成每年几号", oldDay, Prefs.budgetYearStartDay());
    }

    /** v1.1.5 的三档预算（没有起始日键）升级后仍是自然年 / 自然月。 */
    @Test
    public void threeSlotBudgetsStayNatural() {
        TestReset.run();
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("ledger", Context.MODE_PRIVATE);
        sp.edit().clear()
                .putLong("budget_year_amount", 1200000L)
                .putLong("budget_month_amount", 300000L)
                .putBoolean("budget_split_migrated", true)
                .apply();
        Prefs.init(c);
        assertEquals(1200000L, Prefs.budgetAmount(Prefs.BUDGET_YEAR));
        assertEquals(300000L, Prefs.budgetAmount(Prefs.BUDGET_MONTH));
        assertEquals(1, Prefs.budgetYearStartMonth());
        assertEquals(1, Prefs.budgetYearStartDay());
        assertEquals(1, Prefs.budgetMonthStartDay());
        assertTrue(Prefs.yearStartNatural());
        assertTrue(Prefs.monthStartNatural());
    }

    /** 数据库 v2 → v3：补 link / expire 两列，并把「退款」标成联动预算。 */
    @Test
    public void databaseUpgradeKeepsData() {
        TestReset.run();
        Context c = RuntimeEnvironment.getApplication();
        File f = c.getDatabasePath("ledger.db");
        File dir = f.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
        if (f.exists()) {
            f.delete();
        }

        SQLiteDatabase raw = SQLiteDatabase.openOrCreateDatabase(f, null);
        raw.execSQL("CREATE TABLE cat(_id INTEGER PRIMARY KEY AUTOINCREMENT, kind INTEGER NOT NULL,"
                + " name TEXT NOT NULL, icon TEXT NOT NULL, color INTEGER NOT NULL,"
                + " sort INTEGER NOT NULL DEFAULT 0)");
        raw.execSQL("CREATE TABLE rec(_id INTEGER PRIMARY KEY AUTOINCREMENT, amount INTEGER NOT NULL,"
                + " kind INTEGER NOT NULL, cat_id INTEGER NOT NULL, note TEXT, ts INTEGER NOT NULL)");
        raw.execSQL("CREATE TABLE card(_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " balance INTEGER NOT NULL, type TEXT, note TEXT, created INTEGER NOT NULL)");
        raw.execSQL("CREATE TABLE ctx(_id INTEGER PRIMARY KEY AUTOINCREMENT, card_id INTEGER NOT NULL,"
                + " delta INTEGER NOT NULL, after INTEGER NOT NULL, note TEXT, ts INTEGER NOT NULL)");
        raw.execSQL("CREATE TABLE ctype(_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " sort INTEGER NOT NULL DEFAULT 0)");
        raw.execSQL("INSERT INTO cat(kind,name,icon,color,sort) VALUES(1,'退款','refund',0,3)");
        raw.execSQL("INSERT INTO cat(kind,name,icon,color,sort) VALUES(0,'吃饭','food',0,0)");
        raw.execSQL("INSERT INTO card(name,balance,type,note,created)"
                + " VALUES('公司餐卡',10000,'餐卡','每月餐补',1700000000000)");
        raw.execSQL("INSERT INTO rec(amount,kind,cat_id,note,ts) VALUES(1250,0,2,'午饭',1700000000000)");
        raw.setVersion(2);
        raw.close();

        Db db = Db.get(c);
        Cat refund = db.cat(db.catIdByName(1, "退款"));
        assertTrue("升级后退款要自动联动预算", refund.link);
        assertFalse("支出分类不受影响", db.cat(db.catIdByName(0, "吃饭")).link);
        assertEquals("老记录不能丢", 1250L, db.recsBetween(0, Long.MAX_VALUE).get(0).amount);
        Card card = db.cards().get(0);
        assertEquals("老的卡不能丢", 10000L, card.balance);
        assertEquals("没设过到期就是长期", 0L, card.expire);

        // 新列可写
        db.updateCard(card.id, card.name, card.type, card.note, 1800000000000L);
        assertEquals(1800000000000L, db.card(card.id).expire);
        long id = db.addCat(1, "报销", "other", 0, true);
        assertTrue(db.cat(id).link);
    }
}
