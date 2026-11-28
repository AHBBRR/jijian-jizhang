package com.mini.ledger;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * 统计。
 * <p>普通：只看本月（不再有月 / 年切换）：总览、本期预算、构成、每日趋势，分类可下钻。
 * <p>高级：自选区间（可重置 / 快捷区间）、区间洞察、聚合趋势与支出排行。
 * 模式选择会记住（Prefs.statsMode）。
 */
public class StatsScreen extends Screen {

    private static final long DAY_MS = 86400000L;
    private static final SimpleDateFormat DAY = new SimpleDateFormat("M月d日", Locale.CHINA);
    private static final SimpleDateFormat MD = new SimpleDateFormat("M/d", Locale.CHINA);

    private static final int PRESET_7 = 0;
    private static final int PRESET_30 = 1;
    private static final int PRESET_MONTH = 2;
    private static final int PRESET_LAST = 3;
    private static final int PRESET_YEAR = 4;

    private int year;
    private int month;
    private boolean advanced;
    private boolean catExpanded;

    private TextView modeNormal;
    private TextView modeAdv;
    private LinearLayout body;
    private TextView periodLabel;

    private long rangeStart;
    private long rangeEnd;

    public StatsScreen(MainActivity a) {
        super(a, "统计", false);
        installScroll();
        setBottomInset(act.tabHeight());
        syncNow();
        advanced = Prefs.statsMode() == Prefs.STATS_ADVANCED;
        rangeStart = TimeUtil.monthStart(year, month);
        rangeEnd = TimeUtil.monthEnd(year, month);
        build();
    }

    /** 普通统计固定看「本月」：每次进页面 / 刷新都以当前日期为准，跨月也不会停在旧月份。 */
    private void syncNow() {
        Calendar now = Calendar.getInstance();
        year = now.get(Calendar.YEAR);
        month = now.get(Calendar.MONTH) + 1;
    }

    private void build() {
        column.removeAllViews();

        LinearLayout modeWrap = Ui.hbox(act);
        modeWrap.setGravity(Gravity.CENTER);
        LinearLayout seg = Ui.hbox(act);
        seg.setBackground(Theme.round(Theme.card2, 16f));
        seg.setPadding(Theme.dp(3), Theme.dp(3), Theme.dp(3), Theme.dp(3));
        modeNormal = Ui.tvM(act, "普通", 14f, Theme.text2);
        modeNormal.setGravity(Gravity.CENTER);
        modeAdv = Ui.tvM(act, "高级", 14f, Theme.text2);
        modeAdv.setGravity(Gravity.CENTER);
        seg.addView(modeNormal, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        seg.addView(modeAdv, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        modeWrap.addView(seg, new LinearLayout.LayoutParams(Theme.dp(180), Theme.dp(34)));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Theme.dp(2);
        column.addView(modeWrap, mlp);

        modeNormal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setAdvanced(false);
            }
        });
        modeAdv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setAdvanced(true);
            }
        });

        body = Ui.vbox(act);
        column.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        updateModeSeg();
        rebuild();
    }

    private void setAdvanced(boolean value) {
        if (advanced == value) {
            return;
        }
        advanced = value;
        Prefs.setStatsMode(value ? Prefs.STATS_ADVANCED : Prefs.STATS_NORMAL);
        updateModeSeg();
        rebuild();
    }

    private void updateModeSeg() {
        modeNormal.setTextColor(advanced ? Theme.text2 : Theme.text);
        modeAdv.setTextColor(advanced ? Theme.text : Theme.text2);
        modeNormal.setTypeface(advanced ? Theme.fontRegular() : Theme.fontMedium());
        modeAdv.setTypeface(advanced ? Theme.fontMedium() : Theme.fontRegular());
        modeNormal.setBackground(advanced ? null : Theme.round(Theme.card, 13f));
        modeAdv.setBackground(advanced ? Theme.round(Theme.card, 13f) : null);
    }

    private void rebuild() {
        if (body == null) {
            return;
        }
        body.removeAllViews();
        if (advanced) {
            buildAdvanced();
        } else {
            buildNormal();
        }
    }

    private boolean cardOn() {
        return Prefs.cardInStats();
    }

    // ================= 普通统计：只看本月 =================

    private void buildNormal() {
        // 不再有「月统计 / 年统计」开关，也没有翻月份的箭头：普通统计就是本月这一页。
        LinearLayout nav = Ui.hbox(act);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(Theme.dp(12), Theme.dp(14), Theme.dp(12), Theme.dp(2));
        body.addView(nav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        periodLabel = Ui.tvM(act, "", 15f, Theme.text2);
        periodLabel.setGravity(Gravity.CENTER);
        nav.addView(periodLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        normalSections();
    }

    private void normalSections() {
        periodLabel.setText(year + "年" + month + "月");

        long start = TimeUtil.monthStart(year, month);
        long end = TimeUtil.monthEnd(year, month);
        Stats.Result res = Stats.range(start, end, cardOn());

        long avg = res.expense / activeDays(start, end);
        int count = countOf(res);
        long prevExpense = Stats.month(month == 1 ? year - 1 : year,
                month == 1 ? 12 : month - 1, cardOn()).expense;

        addHero(res, metaLine(count, avg, compare(res.expense, prevExpense, "较上月 "), null));
        // 预算从高级统计搬到这里：看本月支出的同时就能看到本期还能花多少
        body.addView(buildBudgetCard(), cardLp(16));
        addPie(res, "支出构成");
        addTrend(res);
        addSectionTitle("分类明细", res.slices.isEmpty() ? "" : "共 " + res.slices.size() + " 类");
        addCategoryList(res, 6);
    }

    // ================= 高级统计：区间 + 洞察 =================

    private void buildAdvanced() {
        final Stats.Result res = Stats.range(rangeStart, rangeEnd, cardOn());

        body.addView(buildRangeCard(), cardLp(4));
        int count = countOf(res);
        long avg = res.expense / activeDays(rangeStart, rangeEnd);
        Stats.Insight in = Stats.insight(rangeStart, rangeEnd, cardOn());
        addHero(res, metaLine(count, avg,
                compare(res.expense, in.prevExpense, "较上期 "), null));

        // 预算卡搬走后，这里由原本排在下面的「支出构成」补位
        addPie(res, "支出构成");
        body.addView(buildInsightCard(res, in), cardLp(16));

        addSectionTitle("支出趋势", bucketTitle());
        addRangeTrend();

        addSectionTitle("支出排行", res.expense > 0 ? Money.yuan(res.expense) : "");
        addRanking(res);
    }

    private LinearLayout buildRangeCard() {
        LinearLayout card = Ui.vbox(act);
        card.setBackground(Theme.round(Theme.card, 18f));
        card.setElevation(Theme.dpf(1.5f));
        Ui.pad(card, 18, 16, 18, 14);

        LinearLayout head = Ui.hbox(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.tvM(act, "统计区间", 14f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int days = (int) Math.max(1, (rangeEnd - rangeStart) / DAY_MS);
        TextView daysTv = Ui.tv(act, "共 " + days + " 天", 11.5f, Theme.text3);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.rightMargin = Theme.dp(10);
        head.addView(daysTv, dlp);

        TextView reset = Ui.tvM(act, "重置", 12f, Theme.accent);
        reset.setGravity(Gravity.CENTER);
        reset.setBackground(Theme.round(Theme.accentSoft, 9f));
        reset.setPadding(Theme.dp(11), Theme.dp(5), Theme.dp(11), Theme.dp(5));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetRange();
            }
        });
        Ui.press(reset);
        head.addView(reset, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(head);

        LinearLayout pick = Ui.hbox(act);
        pick.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Theme.dp(12);
        card.addView(pick, plp);

        TextView startChip = chip(DAY.format(rangeStart));
        startChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(true);
            }
        });
        pick.addView(startChip);
        TextView arrowTv = Ui.tv(act, "→", 14f, Theme.text3);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.leftMargin = Theme.dp(10);
        alp.rightMargin = Theme.dp(10);
        pick.addView(arrowTv, alp);
        TextView endChip = chip(DAY.format(rangeEnd - DAY_MS));
        endChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(false);
            }
        });
        pick.addView(endChip);

        LinearLayout presets = Ui.hbox(act);
        presets.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = Theme.dp(12);
        card.addView(presets, prlp);

        int active = activePreset();
        presets.addView(presetChip("近7天", PRESET_7, active));
        presets.addView(presetChip("近30天", PRESET_30, active));
        presets.addView(presetChip("本月", PRESET_MONTH, active));
        presets.addView(presetChip("上月", PRESET_LAST, active));
        presets.addView(presetChip("今年", PRESET_YEAR, active));
        return card;
    }

    private TextView presetChip(String text, final int preset, int active) {
        boolean on = active == preset;
        TextView t = Ui.tvM(act, text, 11.5f, on ? Theme.accent : Theme.text2);
        t.setGravity(Gravity.CENTER);
        t.setBackground(on ? Theme.round(Theme.accentSoft, 9f) : Theme.round(Theme.card2, 9f));
        t.setPadding(0, Theme.dp(7), 0, Theme.dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = preset == PRESET_7 ? 0 : Theme.dp(3);
        lp.rightMargin = preset == PRESET_YEAR ? 0 : Theme.dp(3);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyPreset(preset);
            }
        });
        Ui.press(t);
        return t;
    }

    private int activePreset() {
        if (rangeStart == presetStart(PRESET_7) && rangeEnd == presetEnd(PRESET_7)) {
            return PRESET_7;
        }
        if (rangeStart == presetStart(PRESET_30) && rangeEnd == presetEnd(PRESET_30)) {
            return PRESET_30;
        }
        if (rangeStart == presetStart(PRESET_MONTH) && rangeEnd == presetEnd(PRESET_MONTH)) {
            return PRESET_MONTH;
        }
        if (rangeStart == presetStart(PRESET_LAST) && rangeEnd == presetEnd(PRESET_LAST)) {
            return PRESET_LAST;
        }
        if (rangeStart == presetStart(PRESET_YEAR) && rangeEnd == presetEnd(PRESET_YEAR)) {
            return PRESET_YEAR;
        }
        return -1;
    }

    private long presetStart(int preset) {
        long today = TimeUtil.dayStart();
        switch (preset) {
            case PRESET_7:
                return today - 6 * DAY_MS;
            case PRESET_30:
                return today - 29 * DAY_MS;
            case PRESET_MONTH:
                return TimeUtil.monthStart(year, month);
            case PRESET_LAST:
                return month == 1 ? TimeUtil.monthStart(year - 1, 12)
                        : TimeUtil.monthStart(year, month - 1);
            default:
                return TimeUtil.yearStart(year);
        }
    }

    private long presetEnd(int preset) {
        long today = TimeUtil.dayStart();
        switch (preset) {
            case PRESET_7:
            case PRESET_30:
                return today + DAY_MS;
            case PRESET_MONTH:
                return TimeUtil.monthEnd(year, month);
            case PRESET_LAST:
                return month == 1 ? TimeUtil.monthEnd(year - 1, 12)
                        : TimeUtil.monthEnd(year, month - 1);
            default:
                return TimeUtil.yearEnd(year);
        }
    }

    private void applyPreset(int preset) {
        long s = presetStart(preset);
        long e = presetEnd(preset);
        if (s == rangeStart && e == rangeEnd) {
            return;
        }
        rangeStart = s;
        rangeEnd = e;
        rebuild();
    }

    private void resetRange() {
        long s = TimeUtil.monthStart(year, month);
        long e = TimeUtil.monthEnd(year, month);
        if (s == rangeStart && e == rangeEnd) {
            act.toast("已经是本月区间");
            return;
        }
        rangeStart = s;
        rangeEnd = e;
        rebuild();
        act.toast("已重置为本月");
    }

    private View buildInsightCard(Stats.Result res, Stats.Insight in) {
        LinearLayout card = Ui.vbox(act);
        card.setBackground(Theme.round(Theme.card, 18f));
        card.setElevation(Theme.dpf(1.5f));
        Ui.pad(card, 18, 16, 18, 16);
        card.addView(Ui.tvM(act, "区间洞察", 14f, Theme.text));

        if (in.count == 0) {
            TextView empty = Ui.tv(act, "这段区间还没有支出记录", 13f, Theme.text2);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Theme.dp(10);
            card.addView(empty, elp);
            return card;
        }

        String cmpText;
        int cmpColor;
        if (in.prevExpense > 0) {
            long d = res.expense - in.prevExpense;
            float pct = Math.abs(d) * 100f / in.prevExpense;
            cmpText = Money.signed(d) + "（" + (d >= 0 ? "+" : "-") + one(pct) + "%）";
            cmpColor = d > 0 ? Theme.expense : Theme.income;
        } else {
            cmpText = "上一区间还没有支出";
            cmpColor = Theme.text3;
        }
        card.addView(insightRow("比上一等长区间", cmpText, cmpColor));

        if (in.maxRec > 0) {
            card.addView(insightRow("最大单笔",
                    in.maxRecName + " " + Money.yuan(in.maxRec) + " · " + DAY.format(in.maxRecTs),
                    Theme.text));
        }
        if (in.maxDay > 0) {
            card.addView(insightRow("花得最多的一天",
                    DAY.format(in.maxDayTs) + " " + Money.yuan(in.maxDay), Theme.text));
        }
        long weekend = in.weekend + in.weekday;
        if (weekend > 0) {
            card.addView(insightRow("周末支出占比",
                    one(in.weekend * 100f / weekend) + "%"
                            + (in.weekday > 0 ? "　工作日 " + one(in.weekday * 100f / weekend) + "%" : ""),
                    Theme.text));
        }
        if (in.topCount > 0) {
            card.addView(insightRow("最常记的分类",
                    in.topName + " · " + in.topCount + " 笔", Theme.text));
        }
        if (cardOn()) {
            TextView foot = Ui.tv(act, "洞察只统计记账记录，不含福利卡流水", 10.5f, Theme.text3);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.topMargin = Theme.dp(10);
            card.addView(foot, flp);
        }
        return card;
    }

    private View insightRow(String label, String value, int valueColor) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(11);
        row.setLayoutParams(lp);
        TextView l = Ui.tv(act, label, 12.5f, Theme.text2);
        row.addView(l, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = Ui.tvM(act, value, 12.5f, valueColor);
        v.setSingleLine(true);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.leftMargin = Theme.dp(12);
        row.addView(v, vlp);
        return row;
    }

    private String bucketTitle() {
        int days = (int) Math.max(1, (rangeEnd - rangeStart) / DAY_MS);
        if (days <= 31) {
            return "按天";
        }
        return days <= 120 ? "按周" : "按月";
    }

    private String bucketNoun() {
        int days = (int) Math.max(1, (rangeEnd - rangeStart) / DAY_MS);
        if (days <= 31) {
            return "天";
        }
        return days <= 120 ? "周" : "个月";
    }

    private void addRangeTrend() {
        int days = (int) Math.max(1, (rangeEnd - rangeStart) / DAY_MS);
        int bucketDays = days <= 31 ? 1 : (days <= 120 ? 7 : 30);
        int n = (int) Math.ceil(days / (double) bucketDays);
        long[] vals = new long[n];
        String[] labels = new String[n];
        for (int i = 0; i < n; i++) {
            long bs = rangeStart + i * (long) bucketDays * DAY_MS;
            long be = Math.min(rangeEnd, bs + (long) bucketDays * DAY_MS);
            vals[i] = Stats.range(bs, be, cardOn()).expense;
            labels[i] = MD.format(bs);
        }

        LinearLayout chartCard = Ui.vbox(act);
        chartCard.setBackground(Theme.round(Theme.card, 18f));
        chartCard.setElevation(Theme.dpf(1.5f));
        chartCard.setPadding(Theme.dp(14), Theme.dp(14), Theme.dp(14), Theme.dp(10));
        body.addView(chartCard, cardLp(0));

        Charts.Series series = new Charts.Series(act);
        series.setData(vals, labels);
        chartCard.addView(series, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(132)));

        long peak = 0;
        int active = 0;
        for (long v : vals) {
            peak = Math.max(peak, v);
            if (v > 0) {
                active++;
            }
        }
        LinearLayout foot = Ui.hbox(act);
        foot.setPadding(Theme.dp(2), Theme.dp(4), Theme.dp(2), 0);
        chartCard.addView(foot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        foot.addView(Ui.tv(act, "峰值 " + Money.yuan(peak), 11f, Theme.text3),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        foot.addView(Ui.tv(act, "有支出 " + active + " " + bucketNoun(), 11f, Theme.text3));
    }

    private void addRanking(Stats.Result res) {
        LinearLayout list = Ui.vbox(act);
        list.setBackground(Theme.round(Theme.card, 18f));
        list.setElevation(Theme.dpf(1.5f));
        list.setPadding(0, Theme.dp(4), 0, Theme.dp(4));
        body.addView(list, cardLp(0));

        if (res.slices.isEmpty()) {
            TextView empty = Ui.tv(act, "该区间还没有支出记录", 13f, Theme.text3);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(24), 0, Theme.dp(24));
            list.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        for (int i = 0; i < res.slices.size(); i++) {
            final Stats.Slice s = res.slices.get(i);
            long pct10 = Math.round(s.sum * 1000f / Math.max(1, res.expense));
            LinearLayout row = Ui.vbox(act);
            row.setPadding(Theme.dp(16), Theme.dp(11), Theme.dp(16), Theme.dp(11));
            row.setClickable(true);

            LinearLayout top = Ui.hbox(act);
            top.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(top);

            top.addView(Ui.badge(act, Icons.res(s.icon), s.color, 30, 10f),
                    new LinearLayout.LayoutParams(Theme.dp(30), Theme.dp(30)));

            LinearLayout texts = Ui.vbox(act);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = Theme.dp(11);
            top.addView(texts, tlp);
            texts.addView(Ui.tv(act, s.name, 14f, Theme.text));
            TextView sub = Ui.tv(act, s.count + " 笔 · " + (pct10 / 10) + "." + (pct10 % 10) + "%",
                    11f, Theme.text3);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Theme.dp(2);
            texts.addView(sub, slp);

            top.addView(Ui.tvM(act, Money.fmt(s.sum), 14.5f, Theme.text));

            Bar bar = new Bar(act);
            bar.set(pct10 / 1000f, s.color);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(5));
            blp.topMargin = Theme.dp(9);
            row.addView(bar, blp);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDrill(s, res);
                }
            });
            Ui.press(row);
            list.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (i < res.slices.size() - 1) {
                list.addView(Ui.hairline(act, 16));
            }
        }
    }

    private TextView chip(String text) {
        TextView t = Ui.tvM(act, text, 13.5f, Theme.text);
        t.setBackground(Theme.round(Theme.card2, 10f));
        t.setPadding(Theme.dp(14), Theme.dp(9), Theme.dp(14), Theme.dp(9));
        Ui.press(t);
        return t;
    }

    /** 统计区间的起止日：走三级联动的日期面板（日 → 月 → 年）。 */
    private void pickDate(final boolean isStart) {
        long selected = isStart ? rangeStart : rangeEnd - DAY_MS;
        // 不限制先后：选反了就自动把另一端挪开一天，避免「只能选一半」的死角
        DatePickSheet.show(act, isStart ? "选择起始日" : "选择结束日", selected, 0, 0,
                new DatePickSheet.OnPick() {
                    @Override
                    public void onPick(long dayStart) {
                        if (isStart) {
                            rangeStart = dayStart;
                            if (rangeEnd <= rangeStart) {
                                rangeEnd = rangeStart + DAY_MS;
                            }
                        } else {
                            rangeEnd = dayStart + DAY_MS;
                            if (rangeEnd <= rangeStart) {
                                rangeStart = rangeEnd - DAY_MS;
                            }
                        }
                        rebuild();
                    }
                });
    }

    // ================= 预算：年 / 月 / 每 N 天，三档并存 =================

    private View buildBudgetCard() {
        LinearLayout card = Ui.vbox(act);
        card.setBackground(Theme.round(Theme.card, 18f));
        card.setElevation(Theme.dpf(1.5f));
        Ui.pad(card, 18, 16, 18, 16);

        LinearLayout head = Ui.hbox(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.tvM(act, "本期预算", 14f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(head);

        if (!Budget.any()) {
            // 什么都没设：卡片保持矮，只留一行「月预算 · 暂未设置」
            LinearLayout row = Ui.hbox(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Theme.dp(10);
            card.addView(row, rlp);
            row.addView(Ui.tv(act, "月预算", 13f, Theme.text2),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.tv(act, "暂未设置", 13f, Theme.text3));

            TextView hint = Ui.tv(act,
                    "年预算 / 月预算 / 每 N 天预算可以分别设置，设了哪档就显示哪档。",
                    11.5f, Theme.text3);
            hint.setLineSpacing(Theme.dpf(4), 1f);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.topMargin = Theme.dp(6);
            card.addView(hint, hlp);

            TextView set = Ui.primaryButton(act, "设置预算");
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(46));
            slp.topMargin = Theme.dp(14);
            card.addView(set, slp);
            set.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showBudgetSheet();
                }
            });
            return card;
        }

        TextView edit = Ui.textButton(act, "修改");
        edit.setTextColor(Theme.accent);
        edit.setPadding(0, 0, 0, 0);
        head.addView(edit, new LinearLayout.LayoutParams(
                Theme.dp(52), Theme.dp(26)));
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showBudgetSheet();
            }
        });

        int[] order = {Budget.YEAR, Budget.MONTH, Budget.DAYS};
        boolean first = true;
        for (int i = 0; i < order.length; i++) {
            int kind = order[i];
            if (!Budget.active(kind)) {
                continue;
            }
            if (!first) {
                View line = Ui.hairline(act, 0);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(0.6f)));
                llp.topMargin = Theme.dp(16);
                card.addView(line, llp);
            }
            addBudgetBlock(card, kind, first);
            first = false;
        }
        return card;
    }

    /** 一档预算：标题 / 剩余 + 百分比 / 进度条 / 预算·已用 / 日均可用·剩余天数 / 补足规则。 */
    private void addBudgetBlock(LinearLayout card, int kind, boolean first) {
        long now = System.currentTimeMillis();
        long[] cyc = Budget.period(kind, now);
        long amount = Budget.amount(kind);
        long spent = Budget.spent(cyc[0], cyc[1], cardOn());
        long remain = amount - spent;
        boolean over = remain < 0;
        int pct = amount > 0 ? Math.round(remain * 100f / amount) : 0;

        LinearLayout sec = Ui.vbox(act);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = first ? Theme.dp(12) : 0;
        card.addView(sec, slp);

        LinearLayout title = Ui.hbox(act);
        title.setGravity(Gravity.CENTER_VERTICAL);
        sec.addView(title);
        title.addView(Ui.tvM(act, Budget.label(kind), 13.5f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView period = Ui.tv(act, Budget.cycleLabel(cyc[0], cyc[1]), 10.5f, Theme.text3);
        period.setSingleLine(true);
        title.addView(period);

        LinearLayout nums = Ui.hbox(act);
        nums.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Theme.dp(6);
        sec.addView(nums, nlp);
        nums.addView(Ui.tv(act, "剩余", 12f, Theme.text2),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView remainTv = Ui.tvM(act, Money.yuan(remain), 23f,
                over ? Theme.danger : Theme.text);
        remainTv.setLetterSpacing(-0.02f);
        LinearLayout.LayoutParams rmlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rmlp.leftMargin = Theme.dp(7);
        nums.addView(remainTv, rmlp);

        TextView pctTv = Ui.tv(act, over ? "已超支" : "还剩 " + pct + "%", 11.5f,
                over ? Theme.danger : (pct > 100 ? Theme.income : Theme.text3));
        pctTv.setGravity(Gravity.END);
        nums.addView(pctTv, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // 进度条按「余量」画：没花时整条蓝，花得越多越短；退款回补到 100% 以上时保持满格。
        Bar bar = new Bar(act);
        bar.set(remainRatio(amount, spent), Theme.accent);
        if (over) {
            bar.setTrack(Theme.alpha(Theme.danger, 0.16f));
        }
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(8));
        blp.topMargin = Theme.dp(10);
        sec.addView(bar, blp);

        TextView detail = Ui.tv(act,
                "预算 " + Money.yuan(amount) + " · " + usedText(spent), 11.5f, Theme.text3);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Theme.dp(8);
        sec.addView(detail, dlp);

        TextView daily = Ui.tv(act, dailyText(kind, remain, cyc[1], now), 11.5f,
                over ? Theme.danger : Theme.text2);
        LinearLayout.LayoutParams ddlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ddlp.topMargin = Theme.dp(3);
        sec.addView(daily, ddlp);

        TextView rule = Ui.tv(act, Budget.rule(kind), 10.5f,
                Theme.alpha(Theme.text3, 0.95f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Theme.dp(3);
        sec.addView(rule, rlp);
    }

    /** 「已用」可能是负的（退款比支出多），负号放在 ¥ 前面。 */
    private static String usedText(long spent) {
        return "已用 " + (spent < 0 ? "-" : "") + Money.yuan(Math.abs(spent));
    }

    private static String dailyText(int kind, long remain, long cycleEnd, long now) {
        int left = Budget.daysLeft(cycleEnd, now);
        String leftText = Budget.leftText(kind, cycleEnd, now);
        if (remain < 0) {
            return "已超支 " + Money.yuan(-remain) + " · " + leftText;
        }
        return "日均可用 " + Money.yuan(remain / Math.max(1, left)) + " · " + leftText;
    }

    /**
     * 设置面板的草稿：换起始日会重建面板，还没保存的输入靠它带回来。
     */
    private static final class Draft {
        String year = "";
        String month = "";
        String days = "";
        String n = "";
        long daysStart;
        int yearMonth = 1;
        int yearDay = 1;
        int monthDay = 1;
    }

    private void showBudgetSheet() {
        Draft d = new Draft();
        long y = Prefs.budgetAmount(Budget.YEAR);
        long m = Prefs.budgetAmount(Budget.MONTH);
        long daysAmount = Prefs.budgetAmount(Budget.DAYS);
        d.year = y > 0 ? Money.plain(y) : "";
        d.month = m > 0 ? Money.plain(m) : "";
        d.days = daysAmount > 0 ? Money.plain(daysAmount) : "";
        d.n = String.valueOf(Prefs.budgetDays());
        d.daysStart = Prefs.budgetDaysStart() > 0 ? Prefs.budgetDaysStart() : TimeUtil.dayStart();
        d.yearMonth = Prefs.budgetYearStartMonth();
        d.yearDay = Prefs.budgetYearStartDay();
        d.monthDay = Prefs.budgetMonthStartDay();
        showBudgetSheet(d);
    }

    private void showBudgetSheet(final Draft d) {
        LinearLayout box = Ui.vbox(act);
        box.setBackground(Ui.roundCorners(Theme.card, 24f, 0f));
        Ui.pad(box, 22, 16, 22, 22);

        box.addView(Ui.tvM(act, "预算设置", 16.5f, Theme.text));
        TextView intro = Ui.tv(act,
                "三档可以都设，也可以只设一档；金额留空表示不设置这一档。右侧的起始日可以改成任意一天。",
                11.5f, Theme.text3);
        intro.setLineSpacing(Theme.dpf(4), 1f);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = Theme.dp(6);
        box.addView(intro, ilp);

        final EditText yearInput = amountField(d.year);
        final EditText monthInput = amountField(d.month);
        final EditText daysAmountInput = amountField(d.days);
        final EditText daysInput = daysField(d.n);

        // ---- 年预算：每年几月几日 ----
        box.addView(sheetHead("年预算",
                Budget.startText(Budget.YEAR, d.yearMonth, d.yearDay, d.monthDay, d.daysStart),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        captureDraft(d, yearInput, monthInput, daysAmountInput, daysInput);
                        act.hideKeyboard();
                        StartDaySheet.show(act, "年预算起始日", true, d.yearMonth, d.yearDay,
                                new StartDaySheet.OnPick() {
                                    @Override
                                    public void onPick(int month1, int day) {
                                        d.yearMonth = month1;
                                        d.yearDay = day;
                                        showBudgetSheet(d);
                                    }
                                });
                    }
                }));
        box.addView(yearInput, sheetFieldLp());
        box.addView(sheetRule(Budget.rule(Budget.YEAR, d.yearMonth, d.yearDay, d.monthDay,
                Budget.days(), d.daysStart)));

        // ---- 月预算：每月几号 ----
        box.addView(sheetHead("月预算",
                Budget.startText(Budget.MONTH, d.yearMonth, d.yearDay, d.monthDay, d.daysStart),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        captureDraft(d, yearInput, monthInput, daysAmountInput, daysInput);
                        act.hideKeyboard();
                        StartDaySheet.show(act, "月预算起始日", false, 1, d.monthDay,
                                new StartDaySheet.OnPick() {
                                    @Override
                                    public void onPick(int month1, int day) {
                                        d.monthDay = day;
                                        showBudgetSheet(d);
                                    }
                                });
                    }
                }));
        box.addView(monthInput, sheetFieldLp());
        box.addView(sheetRule(Budget.rule(Budget.MONTH, d.yearMonth, d.yearDay, d.monthDay,
                Budget.days(), d.daysStart)));

        // ---- 每 N 天：从哪天起算 ----
        box.addView(sheetHead("每 N 天预算",
                Budget.startText(Budget.DAYS, d.yearMonth, d.yearDay, d.monthDay, d.daysStart),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        captureDraft(d, yearInput, monthInput, daysAmountInput, daysInput);
                        act.hideKeyboard();
                        DatePickSheet.show(act, "每 N 天的起算日", d.daysStart, 0, 0,
                                new DatePickSheet.OnPick() {
                                    @Override
                                    public void onPick(long dayStart) {
                                        d.daysStart = dayStart;
                                        showBudgetSheet(d);
                                    }
                                });
                    }
                }));
        box.addView(daysAmountInput, sheetFieldLp());

        LinearLayout daysRow = Ui.hbox(act);
        daysRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams drlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        drlp.topMargin = Theme.dp(8);
        box.addView(daysRow, drlp);
        daysRow.addView(daysInput, new LinearLayout.LayoutParams(
                Theme.dp(64), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView unit = Ui.tv(act, "天", 13f, Theme.text2);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = Theme.dp(6);
        daysRow.addView(unit, ulp);
        TextView daysHint = Ui.tv(act, "7 = 每周 · 14 = 每两周", 10.5f, Theme.text3);
        LinearLayout.LayoutParams dhlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dhlp.leftMargin = Theme.dp(10);
        daysRow.addView(daysHint, dhlp);

        int draftN = parseInt(daysInput);
        if (draftN < 1 || draftN > 366) {
            draftN = Budget.days();
        }
        box.addView(sheetRule(Budget.rule(Budget.DAYS, d.yearMonth, d.yearDay, d.monthDay,
                draftN, d.daysStart)));

        TextView tip = Ui.tv(act,
                "想让退款回补预算：分类管理 → 收入 → 打开该分类的「联动预算」（「退款」默认已打开）。",
                10.5f, Theme.text3);
        tip.setLineSpacing(Theme.dpf(4), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Theme.dp(14);
        box.addView(tip, tlp);

        TextView save = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams savelp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(50));
        savelp.topMargin = Theme.dp(16);
        box.addView(save, savelp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long y = parseAmount(yearInput);
                long m = parseAmount(monthInput);
                long dAmt = parseAmount(daysAmountInput);
                if (y < 0 || m < 0 || dAmt < 0) {
                    act.toast("金额请填数字，例如 3000 或 3000.00");
                    return;
                }
                int n = parseInt(daysInput);
                if (dAmt > 0 && (n < 1 || n > 366)) {
                    act.toast("周期天数请填 1–366");
                    return;
                }
                Prefs.setBudgetYearStart(d.yearMonth, d.yearDay);
                Prefs.setBudgetMonthStartDay(d.monthDay);
                Prefs.setBudgetAmount(Budget.YEAR, y);
                Prefs.setBudgetAmount(Budget.MONTH, m);
                Prefs.setBudgetAmount(Budget.DAYS, dAmt);
                if (dAmt > 0) {
                    Prefs.setBudgetDays(n);
                    Prefs.setBudgetDaysStart(d.daysStart);
                }
                act.closeOverlay();
                act.hideKeyboard();
                rebuild();
                act.refreshTabScreens();
                act.toast("预算已保存");
            }
        });

        if (Budget.any()) {
            TextView clear = Ui.textButton(act, "清除全部预算");
            clear.setTextColor(Theme.danger);
            LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(40));
            box.addView(clear, clp2);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.clearBudgets();
                    act.closeOverlay();
                    rebuild();
                    act.refreshTabScreens();
                    act.toast("已清除全部预算");
                }
            });
        }

        // 三档加起来比较高，放在可滚动的容器里，超出屏幕时可以滑动
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.addView(box, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout wrap = new FrameLayout(act);
        wrap.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        act.showSheet(wrap);
    }

    /** 换起始日之前，把面板里已经填的内容存进草稿，回来时原样恢复。 */
    private static void captureDraft(Draft d, EditText year, EditText month,
                                     EditText daysAmount, EditText daysCount) {
        d.year = year.getText().toString().trim();
        d.month = month.getText().toString().trim();
        d.days = daysAmount.getText().toString().trim();
        d.n = daysCount.getText().toString().trim();
    }

    /** 区块标题：左边名称，右边是一颗可以点的「起始日」胶囊。 */
    private LinearLayout sheetHead(String label, String startText, View.OnClickListener onClick) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Ui.setMargins(row, 0, 18, 0, 0);
        row.addView(Ui.tvM(act, label, 13f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView pill = Ui.tv(act, startText + " ›", 11f, Theme.accent);
        pill.setBackground(Theme.round(Theme.accentSoft, 10f));
        pill.setPadding(Theme.dp(10), Theme.dp(6), Theme.dp(10), Theme.dp(6));
        pill.setClickable(true);
        pill.setOnClickListener(onClick);
        Ui.press(pill);
        row.addView(pill);
        return row;
    }

    private TextView sheetRule(String text) {
        TextView t = Ui.tv(act, text, 10.5f, Theme.text3);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(6);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout.LayoutParams sheetFieldLp() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private EditText amountField(String text) {
        EditText et = new EditText(act);
        et.setHint("0.00");
        et.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15.5f);
        et.setTextColor(Theme.text);
        et.setHintTextColor(Theme.text3);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setBackground(Theme.round(Theme.card2, 12f));
        et.setPadding(Theme.dp(14), Theme.dp(11), Theme.dp(14), Theme.dp(11));
        et.setSingleLine(true);
        if (text != null && text.length() > 0) {
            et.setText(text);
            et.setSelection(et.getText().length());
        }
        return et;
    }

    /** 「每 N 天」的 N。 */
    private EditText daysField(String text) {
        EditText et = new EditText(act);
        et.setText(text == null ? "" : text);
        if (et.getText().length() > 0) {
            et.setSelection(et.getText().length());
        }
        et.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f);
        et.setTextColor(Theme.text);
        et.setGravity(Gravity.CENTER);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(3)});
        et.setBackground(Theme.round(Theme.card2, 10f));
        et.setPadding(Theme.dp(10), Theme.dp(7), Theme.dp(10), Theme.dp(7));
        et.setSingleLine(true);
        return et;
    }

    /** 空 = 0（不设置）；格式不对 = -1。 */
    private static long parseAmount(EditText input) {
        String raw = input.getText().toString().trim();
        if (raw.length() == 0) {
            return 0;
        }
        long cents = Money.parse(raw);
        return cents < 0 ? -1 : cents;
    }

    private static int parseInt(EditText input) {
        try {
            return Integer.parseInt(input.getText().toString().trim());
        } catch (Exception e) {
            return 0;
        }
    }

    // ================= 复用区块 =================

    private LinearLayout.LayoutParams cardLp(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(18);
        lp.rightMargin = Theme.dp(18);
        lp.topMargin = Theme.dp(topDp);
        return lp;
    }

    private void addHero(Stats.Result res, CharSequence meta) {
        LinearLayout card = Ui.vbox(act);
        card.setBackground(Theme.round(Theme.card, 18f));
        card.setElevation(Theme.dpf(1.5f));
        card.setPadding(Theme.dp(6), Theme.dp(16), Theme.dp(6), Theme.dp(14));

        LinearLayout cols = Ui.hbox(act);
        cols.addView(totalCol("总支出", Money.yuan(res.expense), Theme.expense),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cols.addView(totalCol("总收入", Money.yuan(res.income), Theme.income),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cols.addView(totalCol("结余", Money.yuan(res.balance()), Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(cols);

        if (meta != null && meta.length() > 0) {
            View line = Ui.hairline(act, 0);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(0.6f)));
            llp.leftMargin = Theme.dp(14);
            llp.rightMargin = Theme.dp(14);
            llp.topMargin = Theme.dp(12);
            card.addView(line, llp);
            TextView m = Ui.tv(act, meta, 11.5f, Theme.text3);
            m.setGravity(Gravity.CENTER);
            m.setSingleLine(true);
            m.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mlp.topMargin = Theme.dp(9);
            card.addView(m, mlp);
        }
        body.addView(card, cardLp(topGapMargin()));
    }

    private int topGapMargin() {
        return advanced ? 16 : 10;
    }

    /** 一行副信息：笔数 · 日均 · 环比（环比数字带颜色）。 */
    private CharSequence metaLine(int count, long avg, Cmp cmp, String extra) {
        StringBuilder sb = new StringBuilder();
        sb.append(count).append(" 笔 · 日均 ").append(Money.yuan(avg));
        if (extra != null && extra.length() > 0) {
            sb.append(" · ").append(extra);
        }
        String head = sb.toString();
        if (cmp == null || cmp.text.length() == 0) {
            return head;
        }
        String all = head + " · " + cmp.text;
        SpannableString s = new SpannableString(all);
        s.setSpan(new ForegroundColorSpan(cmp.up ? Theme.expense : Theme.income),
                head.length() + 3, all.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** 环比的文案与涨跌方向。 */
    private static class Cmp {
        String text = "";
        boolean up;
    }

    /** 生成"较上期 ↑12.4%"，无可比数据时返回空文案。 */
    private Cmp compare(long cur, long prev, String prefix) {
        Cmp cmp = new Cmp();
        if (prev <= 0) {
            return cmp;
        }
        long d = cur - prev;
        cmp.up = d > 0;
        if (d == 0) {
            cmp.text = prefix + "持平";
            return cmp;
        }
        float pct = Math.abs(d) * 100f / prev;
        cmp.text = prefix + (d > 0 ? "↑" : "↓") + one(pct) + "%";
        return cmp;
    }

    private static String one(float v) {
        long x = Math.round(v * 10);
        return (x / 10) + "." + (x % 10);
    }

    private void addPie(Stats.Result res, String title) {
        addSectionTitle(title, res.expense > 0 ? Money.yuan(res.expense) : "");

        LinearLayout pieCard = Ui.hbox(act);
        pieCard.setBackground(Theme.round(Theme.card, 18f));
        pieCard.setElevation(Theme.dpf(1.5f));
        pieCard.setPadding(Theme.dp(16), Theme.dp(14), Theme.dp(16), Theme.dp(14));
        body.addView(pieCard, cardLp(0));

        if (res.expense <= 0) {
            TextView empty = Ui.tv(act, "该周期还没有支出记录", 13f, Theme.text3);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(24), 0, Theme.dp(24));
            pieCard.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }

        int n = Math.min(6, res.slices.size());
        long[] vals = new long[n];
        int[] cols = new int[n];
        for (int i = 0; i < n; i++) {
            vals[i] = res.slices.get(i).sum;
            cols[i] = res.slices.get(i).color;
        }
        Charts.Pie pie = new Charts.Pie(act);
        pie.setData(vals, cols);
        pieCard.addView(pie, new LinearLayout.LayoutParams(Theme.dp(112), Theme.dp(112)));

        LinearLayout legend = Ui.vbox(act);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.leftMargin = Theme.dp(16);
        pieCard.addView(legend, llp);
        for (int i = 0; i < n; i++) {
            Stats.Slice s = res.slices.get(i);
            long pct10 = Math.round(s.sum * 1000f / res.expense);
            legend.addView(legendRow(s.color, s.name, "¥" + Money.fmt(s.sum),
                    (pct10 / 10) + "." + (pct10 % 10) + "%"));
        }
        if (res.slices.size() > n) {
            long rest = 0;
            for (int i = n; i < res.slices.size(); i++) {
                rest += res.slices.get(i).sum;
            }
            long pct10 = Math.round(rest * 1000f / res.expense);
            legend.addView(legendRow(Theme.text3, "其余 " + (res.slices.size() - n) + " 类",
                    "¥" + Money.fmt(rest), (pct10 / 10) + "." + (pct10 % 10) + "%"));
        }
    }

    private void addTrend(Stats.Result res) {
        addSectionTitle("每日支出", "");
        LinearLayout chartCard = Ui.vbox(act);
        chartCard.setBackground(Theme.round(Theme.card, 18f));
        chartCard.setElevation(Theme.dpf(1.5f));
        chartCard.setPadding(Theme.dp(14), Theme.dp(14), Theme.dp(14), Theme.dp(10));
        body.addView(chartCard, cardLp(0));

        Charts.Line line = new Charts.Line(act);
        int days = daysInMonth(year, month);
        Calendar now = Calendar.getInstance();
        if (year == now.get(Calendar.YEAR) && month == now.get(Calendar.MONTH) + 1) {
            days = Math.max(2, Math.min(days, now.get(Calendar.DAY_OF_MONTH)));
        }
        long[] daily = Stats.dailyExpense(year, month, cardOn());
        line.setData(daily, days);
        chartCard.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(132)));

        long peak = 0;
        for (int i = 1; i <= days; i++) {
            peak = Math.max(peak, daily[i]);
        }
        LinearLayout foot = Ui.hbox(act);
        foot.setPadding(Theme.dp(2), Theme.dp(4), Theme.dp(2), 0);
        chartCard.addView(foot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        foot.addView(Ui.tv(act, "单日最高 " + Money.yuan(peak), 11f, Theme.text3),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        foot.addView(Ui.tv(act, "日均 " + Money.yuan(res.expense / activeDays(
                TimeUtil.monthStart(year, month), TimeUtil.monthEnd(year, month))),
                11f, Theme.text3));
    }

    private void addCategoryList(Stats.Result res, int limit) {
        LinearLayout list = Ui.vbox(act);
        list.setBackground(Theme.round(Theme.card, 18f));
        list.setElevation(Theme.dpf(1.5f));
        list.setPadding(0, Theme.dp(4), 0, Theme.dp(4));
        body.addView(list, cardLp(0));

        if (res.slices.isEmpty()) {
            TextView empty = Ui.tv(act, "该周期还没有支出记录", 13f, Theme.text3);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(24), 0, Theme.dp(24));
            list.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        boolean foldable = res.slices.size() > limit;
        int shown = foldable && !catExpanded ? limit : res.slices.size();
        for (int i = 0; i < shown; i++) {
            final Stats.Slice s = res.slices.get(i);
            list.addView(catRow(s, res));
            if (i < shown - 1) {
                list.addView(Ui.hairline(act, 60));
            }
        }
        if (foldable) {
            list.addView(Ui.hairline(act, 60));
            TextView toggle = Ui.textButton(act,
                    catExpanded ? "收起" : "展开全部 " + res.slices.size() + " 类");
            toggle.setTextColor(Theme.accent);
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    catExpanded = !catExpanded;
                    rebuild();
                }
            });
            list.addView(toggle, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(44)));
        }
    }

    private View catRow(final Stats.Slice s, final Stats.Result res) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(16), Theme.dp(12), Theme.dp(16), Theme.dp(12));
        row.setClickable(true);

        row.addView(Ui.badge(act, Icons.res(s.icon), s.color, 34, 11f),
                new LinearLayout.LayoutParams(Theme.dp(34), Theme.dp(34)));

        LinearLayout texts = Ui.vbox(act);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(12);
        row.addView(texts, tlp);
        texts.addView(Ui.tv(act, s.name, 14.5f, Theme.text));
        long pct10 = Math.round(s.sum * 1000f / Math.max(1, res.expense));
        TextView sub = Ui.tv(act, s.count + " 笔 · " + (pct10 / 10) + "." + (pct10 % 10) + "%",
                11.5f, Theme.text3);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(3);
        texts.addView(sub, slp);

        row.addView(Ui.tvM(act, Money.fmt(s.sum), 15f, Theme.text));

        android.widget.ImageView chev = new android.widget.ImageView(act);
        chev.setImageResource(R.drawable.ic_right);
        chev.setColorFilter(Theme.alpha(Theme.text3, 0.8f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Theme.dp(14), Theme.dp(14));
        clp.leftMargin = Theme.dp(8);
        row.addView(chev, clp);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrill(s, res);
            }
        });
        Ui.press(row);
        return row;
    }

    private void openDrill(Stats.Slice s, Stats.Result res) {
        long start;
        long end;
        String label;
        if (advanced) {
            start = rangeStart;
            end = rangeEnd;
            label = DAY.format(rangeStart) + " - " + DAY.format(rangeEnd - DAY_MS);
        } else {
            start = TimeUtil.monthStart(year, month);
            end = TimeUtil.monthEnd(year, month);
            label = periodText();
        }
        if (s.card) {
            List<Txn> txns = new ArrayList<>(Db.get().txnsBetween(start, end, true));
            act.push(new RecordsScreen(act, "福利卡消费 · " + label, txns, true));
        } else {
            List<Rec> recs = Db.get().recsOfCat(s.catId, start, end);
            act.push(new RecordsScreen(act, s.name + " · " + label, recs));
        }
    }

    private String periodText() {
        return year + "年" + month + "月";
    }

    private View legendRow(int color, String name, String amount, String pct) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dp(2), 0, Theme.dp(2));
        row.addView(dot(color), new LinearLayout.LayoutParams(Theme.dp(7), Theme.dp(7)));
        TextView n = Ui.tv(act, name, 11.5f, Theme.text2);
        n.setSingleLine(true);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = Theme.dp(7);
        row.addView(n, nlp);
        row.addView(Ui.tv(act, amount, 11f, Theme.text3));
        TextView p = Ui.tv(act, pct, 10.5f, Theme.alpha(Theme.text3, 0.85f));
        p.setGravity(Gravity.END);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                Theme.dp(42), ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Theme.dp(4);
        row.addView(p, plp);
        return row;
    }

    private View dot(int color) {
        View v = new View(act);
        v.setBackground(Theme.circle(color));
        return v;
    }

    private void addSectionTitle(String title, String right) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(22), Theme.dp(22), Theme.dp(22), Theme.dp(8));
        row.addView(Ui.tv(act, title, 12.5f, Theme.text2),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (right != null && right.length() > 0) {
            row.addView(Ui.tv(act, right, 12f, Theme.text3));
        }
        body.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private View totalCol(String label, String value, int color) {
        LinearLayout col = Ui.vbox(act);
        col.setGravity(Gravity.CENTER);
        TextView l = Ui.tv(act, label, 11.5f, Theme.text2);
        l.setGravity(Gravity.CENTER);
        col.addView(l, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView v = Ui.tvM(act, value, 16f, color);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        v.setAutoSizeTextTypeUniformWithConfiguration(11, 16, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = Theme.dp(6);
        col.addView(v, vlp);
        return col;
    }

    private int daysInMonth(int y, int m) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /** 区间内"已经过去的天数"，用于日均；未来区间按 1 天算。 */
    private int activeDays(long start, long end) {
        long stop = Math.min(end, TimeUtil.dayStart() + DAY_MS);
        if (stop <= start) {
            return 1;
        }
        return (int) Math.max(1, (stop - start) / DAY_MS);
    }

    private int countOf(Stats.Result res) {
        int count = 0;
        for (int i = 0; i < res.slices.size(); i++) {
            count += res.slices.get(i).count;
        }
        return count;
    }

    @Override
    public void refresh() {
        syncNow();
        syncMode();
        rebuild();
    }

    @Override
    public void onShow() {
        // 普通统计只认「本月」，别的页面改完数据回来时顺便校正一下年月（跨零点 / 跨月）
        syncNow();
        syncMode();
        rebuild();
    }

    /** 普通 / 高级的选择会被记住，从别处回来时先对齐再重建。 */
    private void syncMode() {
        boolean adv = Prefs.statsMode() == Prefs.STATS_ADVANCED;
        if (adv != advanced) {
            advanced = adv;
            updateModeSeg();
        }
    }

    /** 预算余量比例：蓝色部分表示"还能花多少"，花完为 0、超支也按 0 画。 */
    static float remainRatio(long amount, long spent) {
        if (amount <= 0) {
            return 0f;
        }
        float r = (amount - spent) / (float) amount;
        return Math.max(0f, Math.min(1f, r));
    }

    /** 横向比例条：预算余量与支出排行共用。 */
    private static class Bar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float ratio;
        private int color = Theme.accent;
        private int trackColor;

        Bar(Context c) {
            super(c);
        }

        void set(float r, int col) {
            ratio = Math.max(0f, Math.min(1f, r));
            color = col;
            invalidate();
        }

        /** 未设置时用 Theme.card2，超支时换成淡红提示。 */
        void setTrack(int col) {
            trackColor = col;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            float r = h / 2f;
            paint.setColor(trackColor == 0 ? Theme.card2 : trackColor);
            canvas.drawRoundRect(0, 0, w, h, r, r, paint);
            float fw = ratio * w;
            if (fw > 0) {
                paint.setColor(color);
                canvas.drawRoundRect(0, 0, Math.max(fw, h), h, r, r, paint);
            }
        }
    }
}
