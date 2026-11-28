package com.mini.ledger;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.Calendar;

/** 把每个页面渲染成 PNG，便于人工核对视觉。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class ScreenshotTest {

    private static void idle() {
        ShadowLooper.getShadowMainLooper().idleFor(Duration.ofSeconds(3));
    }

    private static void shot(View root, String name) {
        int w = root.getWidth();
        int h = root.getHeight();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Theme.bg);
        root.draw(c);
        try {
            File dir = new File("build/shots");
            dir.mkdirs();
            FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void settle(View root) {
        idle();
        root.measure(View.MeasureSpec.makeMeasureSpec(
                        root.getResources().getDisplayMetrics().widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(
                        root.getResources().getDisplayMetrics().heightPixels, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, root.getResources().getDisplayMetrics().widthPixels,
                root.getResources().getDisplayMetrics().heightPixels);
        idle();
    }

    @Test
    public void renderAll() {
        TestReset.run();
        ActivityController<MainActivity> ctrl =
                Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctrl.get();
        View decor = a.getWindow().getDecorView();
        settle(decor);
        View contentParent = a.findViewById(android.R.id.content);
        View root = ((android.view.ViewGroup) contentParent).getChildAt(0);
        StringBuilder sb = new StringBuilder();
        dump(decor, 0, sb);
        try {
            java.io.File dir = new java.io.File("build/shots");
            dir.mkdirs();
            java.io.FileOutputStream out = new java.io.FileOutputStream(
                    new java.io.File(dir, "hierarchy.txt"));
            out.write(sb.toString().getBytes("UTF-8"));
            out.close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        settle(root);

        Db db = Db.get();
        long now = System.currentTimeMillis();
        long base = TimeUtil.dayStart(now);
        db.addRec(2850, 0, db.catIdByName(0, "吃饭"), "和同事午餐", base + 12 * 3600000L);
        db.addRec(680, 0, db.catIdByName(0, "出行"), "地铁", base + 9 * 3600000L);
        db.addRec(12900, 0, db.catIdByName(0, "购物"), "卫衣", base - 2 * 86400000L);
        db.addRec(3200, 0, db.catIdByName(0, "居家"), "洗衣液", base - 3 * 86400000L);
        db.addRec(4800, 0, db.catIdByName(0, "娱乐"), "电影票", base - 4 * 86400000L);
        db.addRec(1560, 0, db.catIdByName(0, "医疗"), "感冒药", base - 5 * 86400000L);
        db.addRec(2380, 0, db.catIdByName(0, "日用"), "纸巾", base - 6 * 86400000L);
        db.addRec(1200, 0, db.catIdByName(0, "日用"), null, base + 15 * 3600000L);
        db.addRec(7600, 0, db.catIdByName(0, "其他"), "杂项", base - 7 * 86400000L);
        db.addRec(1800000, 1, db.catIdByName(1, "工资"), "11 月工资", base - 8 * 86400000L);
        db.addRec(20000, 1, db.catIdByName(1, "红包"), "朋友红包", base - 9 * 86400000L);
        // 上个月的记录：让"较上月"有对比数据
        long prevBase = base - 40 * 86400000L;
        db.addRec(4200, 0, db.catIdByName(0, "吃饭"), "上月聚餐", prevBase);
        db.addRec(9800, 0, db.catIdByName(0, "购物"), "上月买鞋", prevBase - 3 * 86400000L);

        long c1 = db.addCard("公司餐卡", 48650, "餐卡", "每月 600 餐补",
                base + 10 * 86400000L);
        db.addCard("山姆会员卡", 128000, "购物卡", "", base + 200 * 86400000L);
        db.addCard("公交地铁卡", 5600, "交通卡", "", 0L);
        db.addTxn(c1, -2850, "午餐", base - 86400000L);
        db.addTxn(c1, 60000, "充值", base - 5 * 86400000L);

        a.refreshTabScreens();
        settle(root);
        shot(root, "01_home");

        // 收入分类（退款）
        clickText(root, "收入");
        settle(root);
        shot(root, "01b_home_income");
        clickText(root, "支出");
        settle(root);

        // 今日明细面板：模拟下滑
        float x = root.getWidth() * 0.5f;
        long t0 = android.os.SystemClock.uptimeMillis();
        root.dispatchTouchEvent(MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, x, 400, 0));
        root.dispatchTouchEvent(MotionEvent.obtain(t0, t0 + 40, MotionEvent.ACTION_MOVE, x, 900, 0));
        root.dispatchTouchEvent(MotionEvent.obtain(t0, t0 + 80, MotionEvent.ACTION_MOVE, x, 1400, 0));
        root.dispatchTouchEvent(MotionEvent.obtain(t0, t0 + 120, MotionEvent.ACTION_UP, x, 1500, 0));
        settle(root);
        shot(root, "02_panel");

        a.onBackPressed();
        settle(root);

        a.showTab(1, false);
        settle(root);
        shot(root, "03_cards");

        a.push(new CardDetailScreen(a, c1));
        settle(root);
        shot(root, "04_card_detail");

        // 流水左右滑动删除：先拍滑开状态，再拍二次确认弹窗
        SwipeRow sw = findFirst(a.topScreen(), SwipeRow.class);
        if (sw != null) {
            int swW = Math.max(1, sw.getWidth());
            int swH = Math.max(1, sw.getHeight());
            float sx = swW * 0.68f;
            float sy = swH * 0.5f;
            long t = android.os.SystemClock.uptimeMillis();
            sw.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, sx, sy, 0));
            // 第一段 MOVE 只负责触发拦截（父容器会把它转成子视图的 CANCEL），第二段才真正跟手
            sw.dispatchTouchEvent(MotionEvent.obtain(
                    t, t + 30, MotionEvent.ACTION_MOVE, sx - 30, sy + 2, 0));
            sw.dispatchTouchEvent(MotionEvent.obtain(
                    t, t + 60, MotionEvent.ACTION_MOVE, sx - 260, sy + 4, 0));
            settle(root);
            shot(root, "04b_card_swipe");
            sw.dispatchTouchEvent(MotionEvent.obtain(
                    t, t + 90, MotionEvent.ACTION_UP, sx - 260, sy + 4, 0));
            settle(root);
            shot(root, "04c_card_delete_confirm");
            a.closeOverlay();
            settle(root);
        }

        a.pop();
        // 普通统计：只看本月，预算卡也在这里（三档都设上，看完整形态）
        Prefs.setStatsMode(Prefs.STATS_NORMAL);
        Prefs.setBudgetAmount(Prefs.BUDGET_YEAR, 1200000);
        Prefs.setBudgetAmount(Prefs.BUDGET_MONTH, 300000);
        Prefs.setBudgetAmount(Prefs.BUDGET_DAYS, 150000);
        Prefs.setBudgetDays(30);
        Prefs.setBudgetDaysStart(TimeUtil.dayStart(System.currentTimeMillis()) - 8 * 86400000L);
        Prefs.setBudgetYearStart(3, 1);
        Prefs.setBudgetMonthStartDay(5);
        a.showTab(0, false);
        settle(root);
        a.showTab(2, false);
        settle(root);
        shot(root, "05_stats_month");

        // 普通统计下半屏：支出构成 / 每日支出 / 分类明细
        android.widget.ScrollView svMonth = findScroll(root);
        if (svMonth != null) {
            svMonth.scrollTo(0, 640);
            settle(root);
            shot(root, "06_stats_month_tail");
            svMonth.scrollTo(0, 0);
            settle(root);
        }

        // 高级统计（自选区间 + 重置 + 快捷区间 + 构成 + 洞察 + 排行）
        Prefs.setStatsMode(Prefs.STATS_ADVANCED);
        a.showTab(0, false);
        settle(root);
        a.showTab(2, false);
        settle(root);
        shot(root, "13_stats_advanced");

        // 高级统计下半屏：趋势 / 构成 / 排行
        android.widget.ScrollView sv = findScroll(root);
        if (sv != null) {
            sv.scrollTo(0, 1000);
            settle(root);
            shot(root, "13b_stats_advanced_tail");
            sv.scrollTo(0, 0);
            settle(root);
        }

        // 日期选择：日 → 月 → 年三级联动（点中间的日期切换层级）
        int sy = TimeUtil.year(System.currentTimeMillis());
        int sm = TimeUtil.month(System.currentTimeMillis());
        clickText(root, sm + "月1日");
        settle(root);
        shot(root, "18_date_day");
        clickText(root, sy + "年" + sm + "月");
        settle(root);
        shot(root, "18b_date_month");
        clickText(root, sy + "年");
        settle(root);
        shot(root, "18c_date_year");
        a.closeOverlay();
        settle(root);

        // 补记页（可改时间）
        QuickAddScreen qa = new QuickAddScreen(a);
        a.push(qa);
        settle(root);
        shot(root, "14_quick_add");
        clickText(qa, "收入");
        settle(root);
        shot(root, "14b_quick_add_income");
        a.pop();
        settle(root);

        // 预算设置面板（每 N 天 / 按月 / 按年）：预算卡在普通统计里
        Prefs.setStatsMode(Prefs.STATS_NORMAL);
        a.showTab(0, false);
        settle(root);
        a.showTab(2, false);
        settle(root);
        clickText(root, "修改");
        settle(root);
        shot(root, "15_budget_sheet");

        // 起始日面板：年预算先选月份 → 再选几号；月预算直接选每月几号
        clickText(root, "每年 3 月 1 日 ›");
        settle(root);
        shot(root, "15b_budget_start_month");
        clickTextLast(root, "3月");
        settle(root);
        shot(root, "15c_budget_start_day");
        a.closeOverlay();
        settle(root);

        // 月预算的起始日：不用选月份，直接点每月几号
        clickText(root, "修改");
        settle(root);
        clickText(root, "每月 5 日 ›");
        settle(root);
        shot(root, "15d_budget_start_month_day");
        a.closeOverlay();
        settle(root);

        Prefs.setCardInStats(true);
        a.push(new SettingsScreen(a));
        settle(root);
        shot(root, "07_settings");

        a.push(new CategoryScreen(a));
        settle(root);
        shot(root, "08_category");

        // 收入分类：退款带「联动预算」标记
        clickText(root, "收入");
        settle(root);
        shot(root, "08b_category_income");
        clickText(root, "支出");
        settle(root);

        // 分类排序模式（长按 / 右上角「排序」进入）
        clickText(root, "排序");
        settle(root);
        shot(root, "16_category_sort");
        clickText(root, "完成");
        settle(root);
        a.pop();
        settle(root);

        // 备注面板：从下钻列表点一笔进入
        long foodId = db.catIdByName(0, "吃饭");
        RecordsScreen recs = new RecordsScreen(a, "吃饭 · " + TimeUtil.month(System.currentTimeMillis())
                + "月", db.recsOfCat(foodId, 0, Long.MAX_VALUE));
        a.push(recs);
        settle(root);
        clickText(recs, "吃饭");
        settle(root);
        shot(root, "17_note_sheet");
        a.closeOverlay();
        settle(root);
        a.pop();
        settle(root);

        a.push(new DonationScreen(a));
        settle(root);
        shot(root, "09_donation");

        // 深色模式
        Prefs.setThemeMode(Prefs.THEME_DARK);
        ActivityController<MainActivity> darkCtrl =
                Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity d = darkCtrl.get();
        View droot = ((android.view.ViewGroup) d.findViewById(android.R.id.content)).getChildAt(0);
        settle(droot);
        shot(droot, "10_dark_home");
        d.showTab(2, false);
        settle(droot);
        shot(droot, "11_dark_stats");

        // 使用教程
        Prefs.setThemeMode(Prefs.THEME_LIGHT);
        ActivityController<MainActivity> gctrl =
                Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity g = gctrl.get();
        View groot = ((android.view.ViewGroup) g.findViewById(android.R.id.content)).getChildAt(0);
        settle(groot);
        g.push(new GuideScreen(g));
        settle(groot);
        shot(groot, "12_guide");
        android.widget.ScrollView gsv = findScroll(g.topScreen());
        if (gsv != null) {
            // 教程下半屏：滚到「普通统计」这一节，能看到预算起始日那一步
            android.view.View anchor = findContaining(gsv, "普通统计");
            int y = 0;
            android.view.View v = anchor;
            while (v != null && v != gsv) {
                y += v.getTop();
                v = v.getParent() instanceof android.view.View ? (android.view.View) v.getParent() : null;
            }
            gsv.scrollTo(0, Math.max(0, y - Theme.dp(180)));
            settle(groot);
            shot(groot, "12b_guide_stats");
        }
    }

    private static void dump(View v, int depth, StringBuilder sb) {
        for (int i = 0; i < depth; i++) {
            sb.append("  ");
        }
        sb.append(v.getClass().getSimpleName()).append(" ").append(v.getWidth())
                .append("x").append(v.getHeight());
        if (v instanceof android.widget.TextView) {
            sb.append(" \"").append(((android.widget.TextView) v).getText()).append("\"");
        }
        sb.append('\n');
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < Math.min(12, g.getChildCount()); i++) {
                dump(g.getChildAt(i), depth + 1, sb);
            }
        }
    }

    private static void clickText(View root, String text) {
        View v = findText(root, text);
        if (v == null) {
            throw new RuntimeException("找不到文本：" + text);
        }
        View target = v;
        while (target != null && !target.isClickable()) {
            target = (View) target.getParent();
        }
        if (target == null) {
            throw new RuntimeException("文本不可点击：" + text);
        }
        target.performClick();
    }

    /** 页面里可能也有同样的文字（比如日期），浮层在最后，取最后一个再点。 */
    private static void clickTextLast(View root, String text) {
        java.util.List<View> found = new java.util.ArrayList<>();
        collectText(root, text, found);
        if (found.isEmpty()) {
            throw new RuntimeException("找不到文本：" + text);
        }
        for (int i = found.size() - 1; i >= 0; i--) {
            View target = found.get(i);
            while (target != null && !target.isClickable()) {
                target = target.getParent() instanceof View ? (View) target.getParent() : null;
            }
            if (target != null) {
                target.performClick();
                return;
            }
        }
        throw new RuntimeException("文本不可点击：" + text);
    }

    private static void collectText(View root, String text, java.util.List<View> out) {
        if (root instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) root).getText();
            if (t != null && text.contentEquals(t)) {
                out.add(root);
            }
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectText(g.getChildAt(i), text, out);
            }
        }
    }

    private static <T extends View> T findFirst(View root, Class<T> cls) {
        if (cls.isInstance(root)) {
            return cls.cast(root);
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                T r = findFirst(g.getChildAt(i), cls);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static android.widget.ScrollView findScroll(View root) {
        if (root instanceof android.widget.ScrollView) {
            return (android.widget.ScrollView) root;
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView r = findScroll(g.getChildAt(i));
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static View findContaining(View root, String part) {
        if (root instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) root).getText();
            if (t != null && t.toString().contains(part)) {
                return root;
            }
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findContaining(g.getChildAt(i), part);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    private static View findText(View root, String text) {
        if (root instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) root).getText();
            if (t != null && text.contentEquals(t)) {
                return root;
            }
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findText(g.getChildAt(i), text);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }
}
