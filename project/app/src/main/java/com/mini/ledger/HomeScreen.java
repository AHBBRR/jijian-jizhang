package com.mini.ledger;

import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.Spanned;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 首页：输入金额 → 点分类 即完成记账。 */
public class HomeScreen extends Screen {

    private TextView todayLabel;
    private EditText amount;
    private LinearLayout grid;
    private LinearLayout col;
    private boolean keyboardShown;
    private TextView segExp;
    private TextView segInc;

    private FrameLayout panel;
    private View panelScrim;
    private LinearLayout panelList;
    private TextView panelTotal;
    private boolean panelOpen;
    private int panelH;

    private float downRawY;
    private float downRawX;
    private boolean pulling;
    private int kind = 0;

    public HomeScreen(MainActivity a) {
        super(a, "", false);
        header.hideTitle();
        header.setCustomLeft(buildTodayLabel());
        header.addAction(R.drawable.ic_calendar_plus, new Runnable() {
            @Override
            public void run() {
                openQuickAdd();
            }
        });
        header.addAction(R.drawable.ic_dots, new Runnable() {
            @Override
            public void run() {
                act.push(new SettingsScreen(act));
            }
        });
        buildBody();
        buildPanel();
        refreshToday();
    }

    private void openQuickAdd() {
        if (panelOpen) {
            closePanel();
        }
        act.push(new QuickAddScreen(act));
    }

    private TextView buildTodayLabel() {
        todayLabel = Ui.tv(act, "今日支出 ¥0.00", 12.5f, Theme.text2);
        return todayLabel;
    }

    // ---------------- 主体 ----------------

    private void buildBody() {
        final FrameLayout body = new FrameLayout(act);
        addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bringChildToFront(header);
        header.bindSource(body);

        LinearLayout col = Ui.vbox(act);
        col.setPadding(Theme.dp(18), Theme.dp(Header.HEIGHT_DP + 12), Theme.dp(18),
                act.tabHeight() + Theme.dp(8));
        body.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 支出 / 收入 轻量切换
        LinearLayout segWrap = Ui.hbox(act);
        segWrap.setGravity(Gravity.CENTER);
        LinearLayout seg = Ui.hbox(act);
        seg.setBackground(Theme.round(Theme.card2, 16f));
        seg.setPadding(Theme.dp(3), Theme.dp(3), Theme.dp(3), Theme.dp(3));
        segExp = segItem("支出");
        segInc = segItem("收入");
        seg.addView(segExp, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        seg.addView(segInc, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(Theme.dp(150), Theme.dp(34));
        segWrap.addView(seg, segLp);
        col.addView(segWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 金额
        LinearLayout amtRow = Ui.hbox(act);
        amtRow.setGravity(Gravity.CENTER);
        amount = new EditText(act);
        amount.setBackground(null);
        amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setFilters(new InputFilter[]{new AmountFilter()});
        amount.setGravity(Gravity.CENTER);
        amount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 46f);
        amount.setTextColor(Theme.text);
        amount.setHintTextColor(Theme.alpha(Theme.text3, 0.75f));
        amount.setHint("0.00");
        amount.setTypeface(Theme.fontLight());
        amount.setPadding(0, 0, 0, 0);
        amount.setSingleLine(true);
        amount.setIncludeFontPadding(false);
        amount.setImeOptions(EditorInfo.IME_ACTION_NONE);
        amount.setShowSoftInputOnFocus(true);
        amount.setAutoSizeTextTypeUniformWithConfiguration(30, 46, 2,
                TypedValue.COMPLEX_UNIT_SP);
        amtRow.addView(amount, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView unit = Ui.tv(act, "元", 14f, Theme.text3);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = Theme.dp(6);
        ulp.bottomMargin = Theme.dp(10);
        amtRow.addView(unit, ulp);

        View flexTop = new View(act);
        col.addView(flexTop, new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout.LayoutParams arlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        col.addView(amtRow, arlp);

        View flex = new View(act);
        col.addView(flex, new LinearLayout.LayoutParams(1, 0, 1f));

        grid = Ui.vbox(act);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.bottomMargin = Theme.dp(6);
        col.addView(grid, glp);

        updateSeg();
        buildGrid();

        getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                int screenH = getResources().getDisplayMetrics().heightPixels;
                int visible = getRootView().getHeight();
                boolean kb = visible > 0 && visible < screenH * 0.82f;
                if (kb != keyboardShown) {
                    keyboardShown = kb;
                    col.setPadding(Theme.dp(18), Theme.dp(Header.HEIGHT_DP + 12), Theme.dp(18),
                            kb ? Theme.dp(6) : act.tabHeight() + Theme.dp(8));
                }
            }
        });
    }

    private TextView segItem(final String text) {
        final TextView t = Ui.tvM(act, text, 14.5f, Theme.text2);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = "收入".equals(text) ? 1 : 0;
                if (next != kind) {
                    kind = next;
                    updateSeg();
                    buildGrid();
                }
            }
        });
        return t;
    }

    private void updateSeg() {
        segExp.setTextColor(kind == 0 ? Theme.text : Theme.text2);
        segInc.setTextColor(kind == 1 ? Theme.text : Theme.text2);
        segExp.setTypeface(kind == 0 ? Theme.fontMedium() : Theme.fontRegular());
        segInc.setTypeface(kind == 1 ? Theme.fontMedium() : Theme.fontRegular());
        segExp.setBackground(kind == 0 ? Theme.round(Theme.card, 13f) : null);
        segInc.setBackground(kind == 1 ? Theme.round(Theme.card, 13f) : null);
        segExp.setElevation(kind == 0 ? Theme.dpf(1.5f) : 0);
        segInc.setElevation(kind == 1 ? Theme.dpf(1.5f) : 0);
    }

    private void buildGrid() {
        grid.removeAllViews();
        List<Cat> cats = Db.get().cats(kind);
        for (int i = 0; i < cats.size(); i += 4) {
            LinearLayout row = Ui.hbox(act);
            row.setWeightSum(4f);
            for (int j = 0; j < 4; j++) {
                int idx = i + j;
                if (idx < cats.size()) {
                    row.addView(cell(cats.get(idx)),
                            new LinearLayout.LayoutParams(0, Theme.dp(76), 1f));
                } else {
                    row.addView(new View(act),
                            new LinearLayout.LayoutParams(0, Theme.dp(76), 1f));
                }
            }
            grid.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private View cell(final Cat cat) {
        LinearLayout cell = Ui.vbox(act);
        cell.setGravity(Gravity.CENTER);
        cell.setClickable(true);

        FrameLayout badge = new FrameLayout(act);
        badge.setBackground(Theme.round(Theme.alpha(cat.color, Theme.dark ? 0.2f : 0.13f), 17f));
        ImageView iv = new ImageView(act);
        iv.setImageResource(Icons.res(cat.icon));
        iv.setColorFilter(cat.color);
        badge.addView(iv, new FrameLayout.LayoutParams(Theme.dp(24), Theme.dp(24), Gravity.CENTER));
        cell.addView(badge, new LinearLayout.LayoutParams(Theme.dp(46), Theme.dp(46)));

        TextView label = Ui.tv(act, cat.name, 11.5f, Theme.text2);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(7);
        cell.addView(label, lp);

        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                save(cat, null);
            }
        });
        cell.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                showNoteSheet(cat);
                return true;
            }
        });
        Ui.press(cell);
        return cell;
    }

    // ---------------- 记账 ----------------

    private void save(Cat cat, String note) {
        long cents = Money.parse(amount.getText().toString());
        if (cents <= 0) {
            act.toast("请输入金额");
            act.showKeyboard(amount);
            return;
        }
        final long id = Db.get().addRec(cents, kind, cat.id, note, System.currentTimeMillis());
        amount.setText("");
        refreshToday();
        if (panelOpen) {
            fillPanel();
        }
        act.toastUndo("已记录", new Runnable() {
            @Override
            public void run() {
                Db.get().deleteRec(id);
                refreshToday();
                if (panelOpen) {
                    fillPanel();
                }
            }
        });
    }

    private void showNoteSheet(final Cat cat) {
        final long cents = Money.parse(amount.getText().toString());
        if (cents <= 0) {
            act.toast("请先输入金额");
            act.showKeyboard(amount);
            return;
        }
        LinearLayout box = Ui.vbox(act);
        box.setBackground(Ui.roundCorners(Theme.card, 24f, 0f));
        Ui.pad(box, 22, 12, 22, 24);

        View handle = new View(act);
        handle.setBackground(Theme.round(Theme.alpha(Theme.text3, 0.5f), 2f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Theme.dp(36), Theme.dp(4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = Theme.dp(4);
        box.addView(handle, hlp);

        LinearLayout titleRow = Ui.hbox(act);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = Theme.dp(18);
        box.addView(titleRow, trlp);
        titleRow.addView(Ui.tvM(act, "添加备注", 17f, Theme.text), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleRow.addView(Ui.tv(act, cat.name + " · " + Money.yuan(cents), 13f, Theme.text2));

        final EditText note = new EditText(act);
        note.setHint("例如：和同事午餐（可留空）");
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        note.setTextColor(Theme.text);
        note.setHintTextColor(Theme.text3);
        note.setBackground(Theme.round(Theme.card2, 12f));
        note.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
        note.setSingleLine(true);
        note.setImeOptions(EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Theme.dp(16);
        box.addView(note, nlp);

        TextView ok = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(50));
        olp.topMargin = Theme.dp(18);
        box.addView(ok, olp);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = note.getText().toString().trim();
                act.closeOverlay();
                save(cat, text.length() == 0 ? null : text);
            }
        });

        act.showSheet(box);
        act.showKeyboard(note);
    }

    // ---------------- 今日明细面板 ----------------

    private void buildPanel() {
        panelScrim = new View(act);
        panelScrim.setBackgroundColor(0x55000000);
        panelScrim.setAlpha(0f);
        panelScrim.setVisibility(View.GONE);
        panelScrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePanel();
            }
        });
        addView(panelScrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        panelH = (int) (getResources().getDisplayMetrics().heightPixels * 0.62f);
        panel = new FrameLayout(act);
        panel.setBackground(Ui.roundCorners(Theme.card, 0f, 24f));
        panel.setElevation(Theme.dpf(12));
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, panelH, Gravity.TOP);
        addView(panel, plp);
        panel.setTranslationY(-panelH);
        panel.setVisibility(View.GONE);

        LinearLayout pc = Ui.vbox(act);
        panel.addView(pc, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View handle = new View(act);
        handle.setBackground(Theme.round(Theme.alpha(Theme.text3, 0.55f), 2f));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Theme.dp(36), Theme.dp(4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = Theme.dp(9);
        pc.addView(handle, hlp);

        LinearLayout titleRow = Ui.hbox(act);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(Theme.dp(20), Theme.dp(14), Theme.dp(16), Theme.dp(8));
        pc.addView(titleRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        titleRow.addView(Ui.tvM(act, "今日明细", 17f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        panelTotal = Ui.tv(act, "合计 ¥0.00", 12.5f, Theme.text2);
        titleRow.addView(panelTotal, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView close = Ui.tv(act, "收起", 13f, Theme.accent);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Theme.dp(14);
        titleRow.addView(close, clp);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePanel();
            }
        });

        titleRow.setOnTouchListener(new View.OnTouchListener() {
            private float y0;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        y0 = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dy = e.getRawY() - y0;
                        if (dy < -4) {
                            panel.setTranslationY(Math.max(-panelH, dy));
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP: {
                        if (panel.getTranslationY() < -panelH * 0.22f) {
                            closePanel();
                        } else {
                            openPanel();
                        }
                        return true;
                    }
                    default:
                        return true;
                }
            }
        });

        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        panelList = Ui.vbox(act);
        panelList.setPadding(0, Theme.dp(4), 0, act.tabHeight() + Theme.dp(16));
        sv.addView(panelList, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pc.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        fillPanel();
    }

    private void fillPanel() {
        if (panelList == null) {
            return;
        }
        panelList.removeAllViews();
        List<Rec> recs = Db.get().recsToday();
        long expense = 0;
        for (Rec r : recs) {
            if (r.kind == 0) {
                expense += r.amount;
            }
        }
        panelTotal.setText("合计 " + Money.yuan(expense));
        if (recs.isEmpty()) {
            LinearLayout empty = Ui.vbox(act);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(60), 0, Theme.dp(60));
            empty.addView(Ui.tv(act, "今天还没有记账", 14f, Theme.text3));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Theme.dp(6);
            TextView hint = Ui.tv(act, "下滑面板可随时查看今日明细", 12f, Theme.alpha(Theme.text3, 0.85f));
            hint.setGravity(Gravity.CENTER);
            empty.addView(hint, elp);
            panelList.addView(empty);
            addQuickAddFooter();
            return;
        }
        for (final Rec rec : recs) {
            panelList.addView(recordRow(rec));
            panelList.addView(Ui.hairline(act, 66));
        }
        addQuickAddFooter();
    }

    /** 明细底部的补记入口：翻今天记录时发现漏了，顺手补一笔。 */
    private void addQuickAddFooter() {
        LinearLayout box = Ui.hbox(act);
        box.setGravity(Gravity.CENTER);
        box.setPadding(Theme.dp(20), Theme.dp(6), Theme.dp(20), Theme.dp(10));
        TextView b = Ui.tvM(act, "补记一笔 · 可改时间", 13f, Theme.accent);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Theme.round(Theme.accentSoft, 12f));
        b.setPadding(0, Theme.dp(11), 0, Theme.dp(11));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openQuickAdd();
            }
        });
        Ui.press(b);
        box.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(6);
        panelList.addView(box, lp);
    }

    private View recordRow(final Rec rec) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(20), Theme.dp(11), Theme.dp(20), Theme.dp(11));

        row.addView(Ui.badge(act, Icons.res(rec.icon), rec.color, 36, 12f),
                new LinearLayout.LayoutParams(Theme.dp(36), Theme.dp(36)));

        LinearLayout texts = Ui.vbox(act);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(12);
        row.addView(texts, tlp);
        texts.addView(Ui.tv(act, rec.catName, 14.5f, Theme.text));
        TextView subTv = Ui.tv(act, NoteSheet.line(TimeUtil.hhmm(rec.ts), rec.note), 11.5f, Theme.text3);
        subTv.setSingleLine(true);
        subTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(3);
        texts.addView(subTv, slp);

        String money = (rec.kind == 0 ? "-" : "+") + "¥" + Money.fmt(rec.amount);
        TextView amt = Ui.tvM(act, money, 15f, rec.kind == 0 ? Theme.text : Theme.income);
        row.addView(amt);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NoteSheet.show(act, "备注",
                        rec.catName + " · " + Money.yuan(rec.amount) + " · " + TimeUtil.dateTime(rec.ts),
                        rec.note, new NoteSheet.OnSave() {
                            @Override
                            public void onSave(String note) {
                                Db.get().updateRecNote(rec.id, note);
                                rec.note = note;
                                subTv.setText(NoteSheet.line(TimeUtil.hhmm(rec.ts), note));
                                act.toast(note == null ? "备注已清除" : "备注已保存");
                            }
                        });
            }
        });

        SwipeRow sw = new SwipeRow(act, row, true);
        sw.setOnSwipeDelete(new SwipeRow.OnSwipeDelete() {
            @Override
            public void onDelete() {
                act.confirm("删除这条记录？", rec.catName + "  " + Money.yuan(rec.amount)
                        + "\n" + TimeUtil.dateTime(rec.ts), "删除", new Runnable() {
                    @Override
                    public void run() {
                        Db.get().deleteRec(rec.id);
                        fillPanel();
                        refreshToday();
                    }
                });
            }
        });
        return sw;
    }

    private void openPanel() {
        panelOpen = true;
        panelScrim.setVisibility(View.VISIBLE);
        panel.animate().translationY(0f).setDuration(260)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        panelScrim.animate().alpha(1f).setDuration(220).start();
        fillPanel();
        act.hideKeyboard();
        act.setPanelOpen(true);
    }

    private void closePanel() {
        panelOpen = false;
        panel.animate().translationY(-panelH).setDuration(230)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        panel.setVisibility(View.GONE);
                    }
                }).start();
        panelScrim.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
            @Override
            public void run() {
                panelScrim.setVisibility(View.GONE);
            }
        }).start();
        act.setPanelOpen(false);
    }

    // ---------------- 手势：下滑拉出明细 ----------------

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (panelOpen) {
            return false;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawY = e.getRawY();
                downRawX = e.getRawX();
                pulling = false;
                return false;
            case MotionEvent.ACTION_MOVE: {
                float dy = e.getRawY() - downRawY;
                float dx = e.getRawX() - downRawX;
                if (!pulling && dy > Theme.dpf(16) && dy > Math.abs(dx) * 1.5f && !isOnAmount()) {
                    beginPull();
                    return true;
                }
                return pulling;
            }
            default:
                return false;
        }
    }

    private boolean isOnAmount() {
        if (amount.getWidth() <= 0) {
            return false;
        }
        android.graphics.Rect r = new android.graphics.Rect();
        amount.getGlobalVisibleRect(r);
        return r.contains((int) downRawX, (int) downRawY);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawY = e.getRawY();
                downRawX = e.getRawX();
                pulling = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!pulling) {
                    float dy0 = e.getRawY() - downRawY;
                    float dx0 = e.getRawX() - downRawX;
                    if (dy0 > Theme.dpf(16) && dy0 > Math.abs(dx0) * 1.5f) {
                        beginPull();
                    } else {
                        return true;
                    }
                }
                float dy = e.getRawY() - downRawY;
                float t = Math.min(0f, -panelH + Math.max(0f, dy));
                panel.setTranslationY(t);
                float p = 1f + t / panelH;
                panelScrim.setAlpha(Math.max(0f, Math.min(1f, p)));
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (!pulling) {
                    return true;
                }
                float dy = e.getRawY() - downRawY;
                pulling = false;
                if (dy > panelH * 0.28f) {
                    openPanel();
                } else {
                    panel.setVisibility(View.GONE);
                    panelScrim.setVisibility(View.GONE);
                    panelScrim.setAlpha(0f);
                }
                return true;
            }
            default:
                return true;
        }
    }

    private void beginPull() {
        pulling = true;
        requestDisallowInterceptTouchEvent(true);
        panel.setVisibility(View.VISIBLE);
        panelScrim.setVisibility(View.VISIBLE);
        panelScrim.setAlpha(0f);
        panel.setTranslationY(-panelH);
    }

    // ---------------- 状态 ----------------

    private void refreshToday() {
        if (todayLabel == null) {
            return;
        }
        long start = TimeUtil.dayStart();
        long sum = Db.get().sum(0, start, start + 24L * 3600 * 1000);
        todayLabel.setText("今日支出 " + Money.yuan(sum));
    }

    @Override
    public void refresh() {
        refreshToday();
        buildGrid();
        if (panelOpen) {
            fillPanel();
        }
    }

    @Override
    public void onShow() {
        if (!panelOpen && amount != null) {
            act.showKeyboard(amount);
        }
    }

    @Override
    public boolean onBack() {
        if (panelOpen) {
            closePanel();
            return true;
        }
        return false;
    }

    /** 只允许最多 7 位整数 + 2 位小数。 */
    private static class AmountFilter implements InputFilter {
        @Override
        public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
            String next = dest.subSequence(0, dstart).toString()
                    + source.subSequence(start, end).toString()
                    + dest.subSequence(dend, dest.length()).toString();
            if (next.length() == 0) {
                return null;
            }
            if (!next.matches("\\d{0,7}(\\.\\d{0,2})?")) {
                return "";
            }
            return null;
        }
    }
}
