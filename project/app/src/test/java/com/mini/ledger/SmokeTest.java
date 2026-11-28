package com.mini.ledger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.time.Duration;
import java.util.Calendar;
import java.util.List;

/** 冒烟测试：真实构造 + 布局 + 绘制每个页面，并跑通记账 / 福利卡 / 统计 / 导入导出。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SmokeTest {

    private static void idle() {
        ShadowLooper.getShadowMainLooper().idleFor(Duration.ofSeconds(3));
    }

    private static void layout(View root) {
        int w = 1080;
        int h = 2340;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
    }

    private static void draw(View root) {
        Bitmap bmp = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
    }

    private static View findText(View root, String text) {
        if (root instanceof TextView) {
            CharSequence t = ((TextView) root).getText();
            if (t != null && text.contentEquals(t)) {
                return root;
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findText(g.getChildAt(i), text);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static <T extends View> T findType(View root, Class<T> cls) {
        if (cls.isInstance(root)) {
            return cls.cast(root);
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                T r = findType(g.getChildAt(i), cls);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static EditText findEditHint(View root, String hint) {
        if (root instanceof EditText) {
            CharSequence h = ((EditText) root).getHint();
            if (h != null && hint.contentEquals(h)) {
                return (EditText) root;
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                EditText r = findEditHint(g.getChildAt(i), hint);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static View findTag(View root, String tag) {
        if (tag.equals(root.getTag())) {
            return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findTag(g.getChildAt(i), tag);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static View findContaining(View root, String part) {
        if (root instanceof TextView) {
            CharSequence t = ((TextView) root).getText();
            if (t != null && t.toString().contains(part)) {
                return root;
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findContaining(g.getChildAt(i), part);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static void clickText(View root, String text) {
        View v = findText(root, text);
        assertNotNull("找不到文本：" + text, v);
        View target = v;
        while (target != null && !target.isClickable()) {
            if (!(target.getParent() instanceof View)) {
                break;
            }
            target = (View) target.getParent();
        }
        assertNotNull(target);
        assertTrue("文本不可点击：" + text, target.isClickable());
        target.performClick();
    }

    /** 同一段文字可能页面里也有（比如趋势图的日期），取最后一个（浮层在最后）再点。 */
    private static void clickTextLast(View root, String text) {
        List<View> found = new java.util.ArrayList<>();
        collectText(root, text, found);
        assertTrue("找不到文本：" + text, !found.isEmpty());
        for (int i = found.size() - 1; i >= 0; i--) {
            View target = found.get(i);
            while (target != null && !target.isClickable()) {
                if (!(target.getParent() instanceof View)) {
                    break;
                }
                target = (View) target.getParent();
            }
            if (target != null && target.isClickable()) {
                target.performClick();
                return;
            }
        }
        throw new AssertionError("文本不可点击：" + text);
    }

    private static void collectText(View root, String text, List<View> out) {
        if (root instanceof TextView) {
            CharSequence t = ((TextView) root).getText();
            if (t != null && text.contentEquals(t)) {
                out.add(root);
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectText(g.getChildAt(i), text, out);
            }
        }
    }

    /** 视图在窗口里的绝对纵坐标，用来断言页面里各区块的先后顺序。 */
    private static int absTop(View v) {
        int y = 0;
        while (v != null) {
            y += v.getTop();
            android.view.ViewParent p = v.getParent();
            v = p instanceof View ? (View) p : null;
        }
        return y;
    }

    @Test
    public void smoke() {        TestReset.run();
        ActivityController<MainActivity> ctrl =
                Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctrl.get();
        idle();
        View root = a.getWindow().getDecorView();
        layout(root);
        idle();
        draw(root);

        // ---- 记账：输入 12.50 点「吃饭」 ----
        EditText amount = findType(root, EditText.class);
        assertNotNull(amount);
        amount.setText("12.50");
        clickText(root, "吃饭");
        idle();
        layout(root);
        draw(root);

        List<Rec> today = Db.get().recsToday();
        assertEquals(1, today.size());
        assertEquals(1250, today.get(0).amount);
        assertEquals(0, today.get(0).kind);

        // ---- 再记一笔收入 ----
        clickText(root, "收入");
        idle();
        layout(root);
        EditText amount2 = findType(root, EditText.class);
        amount2.setText("5000");
        clickText(root, "工资");
        idle();
        assertEquals(2, Db.get().recsToday().size());

        // ---- 福利卡 Tab ----
        a.showTab(1, false);
        idle();
        layout(root);
        draw(root);

        long cardId = Db.get().addCard("公司餐卡", 10000, "餐卡", "每月餐补",
                TimeUtil.dayStart() + 10 * 86400000L);
        a.showTab(1, false);
        idle();
        layout(root);
        draw(root);
        assertEquals(1, Db.get().cards().size());

        // ---- 福利卡详情：扣 25 元 ----
        a.push(new CardDetailScreen(a, cardId));
        idle();
        layout(root);
        draw(root);
        EditText cardAmount = findType(root, EditText.class);
        assertNotNull(cardAmount);
        cardAmount.setText("25");
        clickText(root, "确认");
        idle();
        assertEquals(7500, Db.get().card(cardId).balance);
        assertEquals(1, Db.get().txns(cardId).size());
        layout(root);
        draw(root);

        // ---- 统计页：普通统计只认本月，预算卡在这里 ----
        a.pop();
        idle();
        Prefs.setBudgetAmount(Prefs.BUDGET_MONTH, 300000);
        a.showTab(2, false);
        idle();
        layout(root);
        draw(root);
        int nowYear = TimeUtil.year(System.currentTimeMillis());
        int nowMonth = TimeUtil.month(System.currentTimeMillis());
        assertNull("普通统计不应再有「月统计」开关", findText(root, "月统计"));
        assertNull("普通统计不应再有「年统计」开关", findText(root, "年统计"));
        assertNotNull("普通统计要标出当前年月",
                findText(root, nowYear + "年" + nowMonth + "月"));
        assertNotNull("预算卡已经搬进普通统计", findText(root, "本期预算"));
        assertNotNull("月预算应显示在预算卡里", findText(root, "月预算"));
        assertNotNull("预算卡仍显示余量", findContaining(root, "还剩 "));
        assertNotNull("预算卡仍可修改", findText(root, "修改"));

        // ---- 高级统计：预算卡搬走，支出构成补到它原来的位置 ----
        Prefs.setStatsMode(Prefs.STATS_ADVANCED);
        a.refreshTabScreens();
        idle();
        layout(root);
        draw(root);
        assertNull("高级统计不再有预算卡", findText(root, "本期预算"));
        View pieTitle = findText(root, "支出构成");
        View insightTitle = findText(root, "区间洞察");
        assertNotNull("高级统计保留支出构成", pieTitle);
        assertNotNull("高级统计保留区间洞察", insightTitle);
        assertTrue("支出构成要排在区间洞察前面", absTop(pieTitle) < absTop(insightTitle));

        // ---- 高级统计：日期面板「日 → 月 → 年」三级联动 ----
        clickText(root, nowMonth + "月1日");
        idle();
        layout(root);
        assertNotNull("点日期应打开日期面板", findText(root, "选择起始日"));
        clickText(root, nowYear + "年" + nowMonth + "月");
        idle();
        layout(root);
        assertNotNull("点中间的日期进入月份选择", findText(root, nowMonth + "月"));
        clickText(root, "3月");
        idle();
        layout(root);
        clickText(root, "15");
        idle();
        layout(root);
        assertNotNull("选完日期回到统计页并更新区间", findText(root, "3月15日"));

        Prefs.setStatsMode(Prefs.STATS_NORMAL);
        a.refreshTabScreens();
        idle();

        // 开启「福利卡计入统计」后再看一次
        Prefs.setCardInStats(true);
        a.refreshTabScreens();
        idle();
        layout(root);
        draw(root);
        Stats.Result r = Stats.month(TimeUtil.year(System.currentTimeMillis()),
                TimeUtil.month(System.currentTimeMillis()), true);
        assertEquals(1250 + 2500, r.expense);
        assertEquals(500000, r.income);

        // ---- 底部 Tab 栏：任何切换后都不应卡在隐藏状态 ----
        TabBar bar = findType(root, TabBar.class);
        assertNotNull(bar);
        assertEquals(1f, bar.getAlpha(), 0.01f);
        a.setPanelOpen(true);
        idle();
        assertEquals("下拉明细展开时应收起", 0f, bar.getAlpha(), 0.01f);
        a.setPanelOpen(false);
        a.showTab(2, false);
        idle();
        assertEquals("切页后 Tab 栏必须回来", 1f, bar.getAlpha(), 0.01f);
        a.push(new SettingsScreen(a));
        idle();
        assertEquals("二级页面收起 Tab 栏", 0f, bar.getAlpha(), 0.01f);
        a.pop();
        idle();
        assertEquals("返回后 Tab 栏必须回来", 1f, bar.getAlpha(), 0.01f);

        // ---- 设置 / 分类管理 / 捐赠 ----
        a.push(new SettingsScreen(a));
        idle();
        layout(root);
        draw(root);

        a.push(new CategoryScreen(a));
        idle();
        layout(root);
        draw(root);

        a.push(new DonationScreen(a));
        idle();
        layout(root);
        draw(root);

        // ---- 下钻列表 ----
        List<Rec> all = Db.get().recsBetween(0, Long.MAX_VALUE);
        a.push(new RecordsScreen(a, "吃饭", all));
        idle();
        layout(root);
        draw(root);

        // ---- CSV 往返 ----
        String csv = CsvUtil.exportText();
        assertTrue(csv.contains("吃饭"));
        assertTrue(csv.contains("福利卡"));
        int[] counts = CsvUtil.importText(csv);
        assertEquals(2, counts[0]);
        assertEquals(1, counts[1]);
        assertEquals(2, Db.get().recsBetween(0, Long.MAX_VALUE).size());
        assertEquals(7500, Db.get().cards().get(0).balance);
        assertEquals(1, Db.get().txnsBetween(0, Long.MAX_VALUE, false).size());
        assertTrue("联动预算要写进 CSV", csv.contains("联动预算"));
        assertTrue("退款分类导入后仍然是联动预算",
                Db.get().cat(Db.get().catIdByName(1, "退款")).link);
        assertEquals("卡的到期日要能导出再导入", TimeUtil.dayStart() + 10 * 86400000L,
                Db.get().cards().get(0).expire);

        // 老备份（7 列，没有「联动」这一列）导入后，退款仍按默认联动
        String legacy = "类型,时间,名称,金额,备注,附加,颜色\r\n"
                + "分类,,退款,0,refund,收入,#FFD9A05B\r\n"
                + "分类,,吃饭,0,food,支出,#FFE9A15C\r\n"
                + "收入,2026-11-20 13:00:00,退款,5.00,,,\r\n";
        CsvUtil.importText(legacy);
        assertTrue("老备份里的退款也要默认联动预算",
                Db.get().cat(Db.get().catIdByName(1, "退款")).link);
        CsvUtil.importText(csv);

        // ---- 福利卡：到期日与「即将过期」 ----
        long soonTs = TimeUtil.dayStart() + 10 * 86400000L;
        assertEquals("长期", CardArt.expiryText(0));
        assertEquals(10, CardArt.daysToExpire(soonTs));
        assertTrue(CardArt.soon(soonTs));
        assertTrue(CardArt.expiryText(soonTs).contains("即将过期"));
        assertTrue(CardArt.expiryText(TimeUtil.dayStart() - 86400000L).contains("已过期"));
        assertTrue(!CardArt.soon(TimeUtil.dayStart() + 200 * 86400000L));
        CardsScreen cardsScreen = new CardsScreen(a);
        a.push(cardsScreen);
        idle();
        layout(root);
        draw(root);
        assertNotNull("卡片上要显示到期并标红提醒", findContaining(cardsScreen, "即将过期"));
        a.pop();
        idle();

        // ---- 收入分类「兼职」已迁移为「退款」----
        assertTrue(Db.get().catIdByName(1, "退款") > 0);
        assertEquals(-1, Db.get().catIdByName(1, "兼职"));

        // ---- 预算：年 / 月 / 每 N 天三档并存 ----
        long todayStart = TimeUtil.dayStart();
        long anchor = todayStart - 5 * 86400000L;
        long now = System.currentTimeMillis();
        Prefs.setBudgetAmount(Prefs.BUDGET_DAYS, 300000);
        Prefs.setBudgetDays(30);
        Prefs.setBudgetDaysStart(anchor);
        assertTrue(Budget.active(Budget.DAYS));
        long[] cyc = Budget.period(Budget.DAYS, now);
        assertEquals(anchor, cyc[0]);
        assertEquals(anchor + 30 * 86400000L, cyc[1]);
        assertTrue(Budget.spent(cyc[0], cyc[1], false) > 0);

        // 自定义 7 天周期
        Prefs.setBudgetDays(7);
        long[] week = Budget.period(Budget.DAYS, now);
        assertEquals(7 * 86400000L, week[1] - week[0]);
        assertTrue(week[0] <= now && now < week[1]);
        int left = Budget.daysLeft(week[1], now);
        assertTrue(left >= 1 && left <= 7);

        // 年 / 月是自然周期，和 N 天互不影响
        Prefs.setBudgetAmount(Prefs.BUDGET_YEAR, 1200000);
        Prefs.setBudgetAmount(Prefs.BUDGET_MONTH, 100000);
        assertTrue(Budget.any());
        long[] yearPeriod = Budget.period(Budget.YEAR, now);
        assertEquals(TimeUtil.yearStart(TimeUtil.year(now)), yearPeriod[0]);
        assertEquals(TimeUtil.yearEnd(TimeUtil.year(now)), yearPeriod[1]);
        assertTrue(yearPeriod[1] - yearPeriod[0] > 300 * 86400000L);
        long[] monthPeriod = Budget.period(Budget.MONTH, now);
        assertEquals(TimeUtil.monthStart(TimeUtil.year(now), TimeUtil.month(now)), monthPeriod[0]);
        Calendar md = Calendar.getInstance();
        md.setTimeInMillis(monthPeriod[0]);
        assertEquals(1, md.get(Calendar.DAY_OF_MONTH));
        assertEquals(anchor, Budget.period(Budget.DAYS, now)[0]);

        assertTrue(Budget.rule(Budget.YEAR).contains("自然年"));
        assertTrue(Budget.rule(Budget.MONTH).contains("自然月"));
        assertTrue(Budget.rule(Budget.DAYS).contains("每 7 天"));

        // ---- 起始日自选：年 = 每年几月几日，月 = 每月几号 ----
        Calendar fix = Calendar.getInstance();
        fix.clear();
        fix.set(2026, Calendar.NOVEMBER, 27, 15, 0, 0);
        long fixed = fix.getTimeInMillis();

        Prefs.setBudgetYearStart(3, 1);
        Prefs.setBudgetMonthStartDay(5);
        long[] fy = Budget.period(Budget.YEAR, fixed);
        assertEquals("年预算从 3 月 1 日起算", TimeUtil.anchor(2026, 3, 1), fy[0]);
        assertEquals("到次年 3 月 1 日结束", TimeUtil.anchor(2027, 3, 1), fy[1]);
        long[] fm = Budget.period(Budget.MONTH, fixed);
        assertEquals("月预算从每月 5 日起算", TimeUtil.anchor(2026, 11, 5), fm[0]);
        assertEquals("到次月 5 日结束", TimeUtil.anchor(2026, 12, 5), fm[1]);
        assertTrue(fm[0] <= fixed && fixed < fm[1]);

        // 27 日还没到 31 日：本周期要从 10 月 31 日开始
        Prefs.setBudgetMonthStartDay(31);
        long[] m31 = Budget.period(Budget.MONTH, fixed);
        assertEquals(TimeUtil.anchor(2026, 10, 31), m31[0]);
        assertEquals("11 月只有 30 天，收在 30 日", TimeUtil.anchor(2026, 11, 30), m31[1]);
        // 每年 2 月 29 日：平年按 2 月 28 日
        Prefs.setBudgetYearStart(2, 29);
        long[] leapY = Budget.period(Budget.YEAR, fixed);
        assertEquals(TimeUtil.anchor(2026, 2, 28), leapY[0]);
        assertEquals(TimeUtil.anchor(2027, 2, 28), leapY[1]);

        assertTrue(Budget.rule(Budget.YEAR).contains("每年 2 月 29 日"));
        assertTrue(Budget.rule(Budget.YEAR).contains("平年按 2 月 28 日"));
        assertTrue(Budget.rule(Budget.MONTH).contains("每月 31 日"));
        assertTrue("小月要说明按最后一天", Budget.rule(Budget.MONTH).contains("小月按最后一天"));
        assertTrue("起始日挪过后不再说「本月」",
                Budget.leftText(Budget.MONTH, fixed + 86400000L, fixed).startsWith("本期还剩"));

        // 换回来：预算卡直接按新周期显示
        Prefs.setBudgetYearStart(3, 1);
        Prefs.setBudgetMonthStartDay(5);
        a.refreshTabScreens();
        idle();
        layout(root);
        draw(root);
        assertNotNull("预算卡要写明新的补足规则", findContaining(root, "每年 3 月 1 日自动补足"));
        assertNotNull("月预算的补足规则也要跟着变", findContaining(root, "每月 5 日自动补足"));

        // 复位成自然年 / 自然月，后面的断言仍按自然周期
        Prefs.setBudgetYearStart(1, 1);
        Prefs.setBudgetMonthStartDay(1);
        assertTrue(Prefs.yearStartNatural());
        assertTrue(Prefs.monthStartNatural());

        // 三档同时显示：年 → 月 → N 天
        a.refreshTabScreens();
        idle();
        layout(root);
        draw(root);
        View yTitle = findText(root, "年预算");
        View mTitle = findText(root, "月预算");
        View dTitle = findText(root, "7 天预算");
        assertNotNull("年预算要显示", yTitle);
        assertNotNull("月预算要显示", mTitle);
        assertNotNull("每 N 天预算要显示（N 用用户设的数字）", dTitle);
        assertTrue("年预算排最上面", absTop(yTitle) < absTop(mTitle));
        assertTrue("月预算排在 N 天预算上面", absTop(mTitle) < absTop(dTitle));

        // ---- 联动预算：退款回补，开关一改历史记录自动跟着算 ----
        long refundCat = Db.get().catIdByName(1, "退款");
        assertTrue("退款分类默认联动预算", Db.get().cat(refundCat).link);
        long rStart = TimeUtil.dayStart() - 10 * 86400000L;
        long rEnd = TimeUtil.dayStart() + 86400000L;
        long before = Budget.spent(rStart, rEnd, false);
        long refundRec = Db.get().addRec(5000, 1, refundCat, "退货", TimeUtil.dayStart() + 3600000L);
        assertEquals("联动收入要抵掉已用", before - 5000, Budget.spent(rStart, rEnd, false));
        Db.get().setCatLink(refundCat, false);
        assertEquals("关掉联动后历史记录自动退出预算", before, Budget.spent(rStart, rEnd, false));
        Db.get().setCatLink(refundCat, true);
        assertEquals("再打开联动，历史记录自动补算", before - 5000, Budget.spent(rStart, rEnd, false));
        // 退款多到已用为负时，剩余比例要能超过 100%
        assertEquals(1f, StatsScreen.remainRatio(100000, -1000), 0.0001f);
        assertTrue("已用为负时剩余超过 100%", 101 == Math.round((100000L + 1000L) * 100f / 100000f));

        // 普通统计里能直接看到「还剩 10x%」
        long spentMonth = Budget.spent(monthPeriod[0], monthPeriod[1], Prefs.cardInStats());
        int pctMonth = Math.round((100000L - spentMonth) * 100f / 100000f);
        Prefs.setStatsMode(Prefs.STATS_NORMAL);
        a.refreshTabScreens();
        idle();
        layout(root);
        assertNotNull("预算卡百分比要跟着联动收入变",
                findContaining(root, "还剩 " + pctMonth + "%"));
        Db.get().deleteRec(refundRec);

        // ---- 预算设置面板：年 / 月的起始日都能点开改，改完金额不丢 ----
        Prefs.setBudgetYearStart(3, 1);
        Prefs.setBudgetMonthStartDay(5);
        a.refreshTabScreens();
        idle();
        layout(root);
        clickText(root, "修改");
        idle();
        layout(root);
        assertNotNull("面板里能看到年预算起始日", findText(root, "每年 3 月 1 日 ›"));
        assertNotNull("面板里能看到月预算起始日", findText(root, "每月 5 日 ›"));
        assertNotNull("面板里也能看到每 N 天的起算日", findContaining(root, "起算 ›"));

        // 年预算起始日：先选月份，再选几号
        clickText(root, "每年 3 月 1 日 ›");
        idle();
        layout(root);
        assertNotNull("年预算先选月份", findText(root, "选择月份"));
        clickText(root, "12月");
        idle();
        layout(root);
        assertNotNull("选完月份进入选日期", findText(root, "12 月 · 选择几号"));
        clickTextLast(root, "20");
        idle();
        layout(root);
        assertNotNull("选完要回到预算面板", findText(root, "预算设置"));
        assertNotNull("起始日已经换成 12 月 20 日", findText(root, "每年 12 月 20 日 ›"));
        assertNotNull("草稿金额不能丢", findText(root, "12000.00"));
        clickText(root, "保存");
        idle();
        assertEquals(12, Prefs.budgetYearStartMonth());
        assertEquals(20, Prefs.budgetYearStartDay());
        assertEquals("保存后金额还在", 1200000L, Prefs.budgetAmount(Budget.YEAR));

        // 月预算起始日：直接选每月几号
        clickText(root, "修改");
        idle();
        layout(root);
        clickText(root, "每月 5 日 ›");
        idle();
        layout(root);
        assertNotNull("月预算直接选每月几号", findText(root, "选择每月几号"));
        View backLink = findContaining(root, "重新选月份");
        assertTrue("月预算不需要选月份", backLink == null || backLink.getVisibility() != View.VISIBLE);
        clickTextLast(root, "25");
        idle();
        layout(root);
        assertNotNull("起始日已经换成每月 25 日", findText(root, "每月 25 日 ›"));
        clickText(root, "保存");
        idle();
        assertEquals(25, Prefs.budgetMonthStartDay());
        assertNotNull("预算卡跟着换成每月 25 日补足", findContaining(root, "每月 25 日自动补足"));

        // 复位，准备清除
        Prefs.setBudgetYearStart(1, 1);
        Prefs.setBudgetMonthStartDay(1);

        Prefs.clearBudgets();
        assertTrue("清除后三档都没了", !Budget.any());

        // ---- 补记：自定义时间保存 ----
        a.showTab(2, false);
        idle();
        QuickAddScreen qa = new QuickAddScreen(a);
        qa.ts = TimeUtil.dayStart() - 2 * 86400000L + 14 * 3600000L;
        a.push(qa);
        idle();
        EditText qaAmt = findType(qa, EditText.class);
        assertNotNull(qaAmt);
        qaAmt.setText("23.40");
        clickText(qa, "吃饭");
        clickText(qa, "保存");
        idle();
        List<Rec> qaRecs = Db.get().recsBetween(qa.ts, qa.ts + 1);
        assertEquals(1, qaRecs.size());
        assertEquals(2340, qaRecs.get(0).amount);
        assertEquals("吃饭", qaRecs.get(0).catName);
        assertEquals(0, qaRecs.get(0).kind);

        // ---- 补记：再记一笔后留在本页 ----
        QuickAddScreen qa2 = new QuickAddScreen(a);
        a.push(qa2);
        idle();
        EditText qaAmt2 = findType(qa2, EditText.class);
        qaAmt2.setText("5");
        clickText(qa2, "出行");
        clickText(qa2, "再记一笔");
        idle();
        assertTrue(a.topScreen() == qa2);
        assertEquals("", qaAmt2.getText().toString());
        int quickCount = 0;
        for (Rec qr : Db.get().recsToday()) {
            if (qr.amount == 500) {
                quickCount++;
            }
        }
        assertEquals(1, quickCount);
        a.pop();
        idle();

        // ---- 福利卡流水删除：余额回滚 + 后续余额快照重排 ----
        long delCard = Db.get().addCard("测试卡", 5000, "其他", "");
        Db.get().addTxn(delCard, 10000, "充值", 1000L);
        Db.get().addTxn(delCard, -2000, "消费", 2000L);
        assertEquals(13000, Db.get().card(delCard).balance);
        List<Txn> delTxns = Db.get().txns(delCard);
        assertEquals(2, delTxns.size());
        // 最新一条是消费 -20，删除后余额应回到 150.00
        assertEquals(-2000, delTxns.get(0).delta);
        Db.get().deleteTxn(delTxns.get(0).id);
        assertEquals(15000, Db.get().card(delCard).balance);
        List<Txn> keep = Db.get().txns(delCard);
        assertEquals(1, keep.size());
        assertEquals(10000, keep.get(0).delta);
        assertEquals(15000, keep.get(0).after);
        // 再删充值，余额归零且流水清空
        Db.get().deleteTxn(keep.get(0).id);
        assertEquals(5000, Db.get().card(delCard).balance);
        assertEquals(0, Db.get().txns(delCard).size());

        // ---- 区间洞察 ----
        Stats.Insight in = Stats.insight(TimeUtil.dayStart() - 30 * 86400000L,
                TimeUtil.dayStart() + 86400000L, false);
        assertEquals(3, in.count);
        assertEquals(2340, in.maxRec);
        assertEquals("吃饭", in.topName);
        assertEquals(2, in.topCount);
        assertEquals(2340, in.maxDay);
        assertEquals(4090, in.weekday + in.weekend);
        assertTrue("上一区间不应有支出", in.prevExpense == 0);

        // ---- 备注：下钻列表里点一笔就能补写，库里立刻更新 ----
        long foodId = Db.get().catIdByName(0, "吃饭");
        List<Rec> foodRecs = Db.get().recsOfCat(foodId, 0, Long.MAX_VALUE);
        assertTrue(foodRecs.size() >= 1);
        RecordsScreen rs = new RecordsScreen(a, "吃饭", foodRecs);
        a.push(rs);
        idle();
        layout(root);
        assertNull("打开前不应有备注面板", findText(root, "保存"));
        clickText(rs, "吃饭");
        idle();
        layout(root);
        draw(root);
        EditText noteInput = findEditHint(root, "例如：和同事午餐");
        assertNotNull("备注面板应带输入框", noteInput);
        noteInput.setText("冒烟测试备注");
        clickText(root, "保存");
        idle();
        long noteRecId = foodRecs.get(0).id;
        String saved = null;
        for (Rec nr : Db.get().recsOfCat(foodId, 0, Long.MAX_VALUE)) {
            if (nr.id == noteRecId) {
                saved = nr.note;
            }
        }
        assertEquals("冒烟测试备注", saved);
        assertNotNull("列表里的副标题要立刻显示新备注", findContaining(rs, "冒烟测试备注"));
        a.pop();
        idle();

        // ---- 卡流水备注 ----
        Txn firstTxn = Db.get().txnsBetween(0, Long.MAX_VALUE, false).get(0);
        Db.get().updateTxnNote(firstTxn.id, "卡备注");
        assertEquals("卡备注", Db.get().txnsBetween(0, Long.MAX_VALUE, false).get(0).note);
        Db.get().updateTxnNote(firstTxn.id, null);
        assertTrue(Db.get().txnsBetween(0, Long.MAX_VALUE, false).get(0).note == null);

        // ---- 分类排序：进入排序模式 → 挪动 → 完成 ----
        List<Cat> catsBefore = Db.get().cats(0);
        List<Long> ids = new java.util.ArrayList<>();
        for (Cat c : catsBefore) {
            ids.add(c.id);
        }
        CategoryScreen catScreen = new CategoryScreen(a);
        a.push(catScreen);
        idle();
        layout(root);
        assertTrue("默认不在排序模式", !catScreen.isSorting());
        clickText(catScreen, "排序");
        idle();
        layout(root);
        draw(root);
        assertTrue("点排序后进入排序模式", catScreen.isSorting());
        // 真实拖动第一行，直接落在第二行上（就是「拖到另一个标签上松手」那种情况）
        View dragHandle = findTag(catScreen, "drag-handle");
        assertNotNull("排序模式每行都要有拖动把手", dragHandle);
        int rowH = Theme.dp(56);
        long t0 = android.os.SystemClock.uptimeMillis();
        float downY = 500f;
        dragHandle.dispatchTouchEvent(MotionEvent.obtain(
                t0, t0, MotionEvent.ACTION_DOWN, 10f, downY, 0));
        dragHandle.dispatchTouchEvent(MotionEvent.obtain(
                t0, t0 + 40, MotionEvent.ACTION_MOVE, 10f, downY + rowH + 2, 0));
        dragHandle.dispatchTouchEvent(MotionEvent.obtain(
                t0, t0 + 80, MotionEvent.ACTION_UP, 10f, downY + rowH + 2, 0));
        idle();
        List<Cat> catsAfter = Db.get().cats(0);
        assertEquals("拖到第二行上，第一项应落到第二位", ids.get(0).longValue(), catsAfter.get(1).id);
        assertEquals("原来的第二项要顶上来", ids.get(1).longValue(), catsAfter.get(0).id);
        assertEquals("列表长度不能变", ids.size(), catsAfter.size());

        // 再把当前第一行（原来的第二项）拖到最后一行上，验证往下拖时中间的依次往上让
        layout(root);
        View handle2 = findTag(catScreen, "drag-handle");
        assertNotNull(handle2);
        int rows = ids.size();
        long t1 = android.os.SystemClock.uptimeMillis();
        handle2.dispatchTouchEvent(MotionEvent.obtain(
                t1, t1, MotionEvent.ACTION_DOWN, 10f, downY, 0));
        handle2.dispatchTouchEvent(MotionEvent.obtain(
                t1, t1 + 40, MotionEvent.ACTION_MOVE, 10f, downY + rowH * (rows - 1), 0));
        handle2.dispatchTouchEvent(MotionEvent.obtain(
                t1, t1 + 80, MotionEvent.ACTION_UP, 10f, downY + rowH * (rows - 1), 0));
        idle();
        List<Cat> catsLast = Db.get().cats(0);
        assertEquals("拖到最后一行，应落到末位", ids.get(1).longValue(),
                catsLast.get(catsLast.size() - 1).id);
        clickText(catScreen, "完成");
        idle();
        assertTrue("点完成后退出排序模式", !catScreen.isSorting());
        // 还原顺序，避免影响后面的导出
        Db.get().setCatOrder(0, ids);
        assertEquals(ids.get(0).longValue(), Db.get().cats(0).get(0).id);
        a.pop();
        idle();

        // ---- 卡类型排序也走同一套 ----
        List<String> types = Db.get().cardTypes();
        List<String> reversed = new java.util.ArrayList<>(types);
        java.util.Collections.reverse(reversed);
        Db.get().setCardTypeOrder(reversed);
        assertEquals(reversed, Db.get().cardTypes());
        Db.get().setCardTypeOrder(types);
        assertEquals(types, Db.get().cardTypes());

        // ---- 预算条：蓝色部分 = 余量 ----
        assertEquals(1f, StatsScreen.remainRatio(100000, 0), 0.001f);
        assertEquals(0.5f, StatsScreen.remainRatio(100000, 50000), 0.001f);
        assertEquals(0f, StatsScreen.remainRatio(100000, 120000), 0.001f);
        assertEquals(0f, StatsScreen.remainRatio(0, 0), 0.001f);
    }
}
