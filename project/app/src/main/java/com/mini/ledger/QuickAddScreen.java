package com.mini.ledger;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Spanned;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 补记：金额 + 支出/收入 + 分类 + 发生时间（精确到分钟）+ 备注。
 * 用于当时忘了记、事后补录的场景；保存后可留在本页继续补下一笔。
 */
public class QuickAddScreen extends Screen {

    private static final SimpleDateFormat MD = new SimpleDateFormat("M月d日 EEE", Locale.CHINA);
    private static final SimpleDateFormat HM = new SimpleDateFormat("HH:mm", Locale.CHINA);

    /** 发生时间：默认当前，允许被测试或外部直接指定。 */
    long ts = System.currentTimeMillis();

    private int kind = 0;
    private long catId = -1;

    private TextView segExp;
    private TextView segInc;
    private EditText amount;
    private EditText note;
    private LinearLayout grid;
    private TextView dateValue;
    private TextView timeValue;

    public QuickAddScreen(MainActivity a) {
        super(a, "补记一笔", true);
        build();
    }

    private void build() {
        FrameLayout body = new FrameLayout(act);
        addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bringChildToFront(header);
        header.bindSource(body);

        int barH = Theme.dp(50) + Theme.dp(10) + act.navHeight() + Theme.dp(12);

        final ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.setPadding(0, 0, 0, barH);

        LinearLayout col = Ui.vbox(act);
        col.setPadding(Theme.dp(18), Theme.dp(Header.HEIGHT_DP + 12), Theme.dp(18), Theme.dp(8));
        sv.addView(col, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 支出 / 收入
        LinearLayout segWrap = Ui.hbox(act);
        segWrap.setGravity(Gravity.CENTER);
        LinearLayout seg = Ui.hbox(act);
        seg.setBackground(Theme.round(Theme.card2, 16f));
        seg.setPadding(Theme.dp(3), Theme.dp(3), Theme.dp(3), Theme.dp(3));
        segExp = Ui.tvM(act, "支出", 14f, Theme.text2);
        segExp.setGravity(Gravity.CENTER);
        segInc = Ui.tvM(act, "收入", 14f, Theme.text2);
        segInc.setGravity(Gravity.CENTER);
        seg.addView(segExp, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        seg.addView(segInc, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        segWrap.addView(seg, new LinearLayout.LayoutParams(Theme.dp(150), Theme.dp(34)));
        col.addView(segWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        segExp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (kind != 0) {
                    kind = 0;
                    catId = -1;
                    updateSeg();
                    buildGrid();
                }
            }
        });
        segInc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (kind != 1) {
                    kind = 1;
                    catId = -1;
                    updateSeg();
                    buildGrid();
                }
            }
        });
        updateSeg();

        // 金额
        LinearLayout amtRow = Ui.hbox(act);
        amtRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams arlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        arlp.topMargin = Theme.dp(14);
        col.addView(amtRow, arlp);

        amount = new EditText(act);
        amount.setBackground(null);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setFilters(new InputFilter[]{new AmountFilter()});
        amount.setGravity(Gravity.CENTER);
        amount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 38f);
        amount.setTextColor(Theme.text);
        amount.setHintTextColor(Theme.alpha(Theme.text3, 0.75f));
        amount.setHint("0.00");
        amount.setTypeface(Theme.fontLight());
        amount.setPadding(0, 0, 0, 0);
        amount.setSingleLine(true);
        amount.setShowSoftInputOnFocus(true);
        amount.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NONE);
        amtRow.addView(amount, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView unit = Ui.tv(act, "元", 14f, Theme.text3);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = Theme.dp(6);
        ulp.bottomMargin = Theme.dp(8);
        amtRow.addView(unit, ulp);

        // 分类
        grid = Ui.vbox(act);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Theme.dp(10);
        col.addView(grid, glp);
        buildGrid();

        // 时间 + 备注
        LinearLayout card = Ui.vbox(act);
        card.setBackground(Theme.round(Theme.card, 16f));
        card.setElevation(Theme.dpf(1.5f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Theme.dp(14);
        col.addView(card, clp);

        card.addView(valueRow("日期", MD.format(new Date(ts)), new Runnable() {
            @Override
            public void run() {
                pickDate();
            }
        }));
        card.addView(Ui.hairline(act, 16));
        card.addView(valueRow("时间", HM.format(new Date(ts)), new Runnable() {
            @Override
            public void run() {
                pickTime();
            }
        }));
        card.addView(Ui.hairline(act, 16));

        LinearLayout noteRow = Ui.hbox(act);
        noteRow.setGravity(Gravity.CENTER_VERTICAL);
        noteRow.setPadding(Theme.dp(16), Theme.dp(12), Theme.dp(16), Theme.dp(12));
        noteRow.addView(Ui.tv(act, "备注", 13.5f, Theme.text2),
                new LinearLayout.LayoutParams(Theme.dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));
        note = new EditText(act);
        note.setHint("可选");
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        note.setTextColor(Theme.text);
        note.setHintTextColor(Theme.text3);
        note.setGravity(Gravity.END);
        note.setBackground(null);
        note.setSingleLine(true);
        note.setPadding(0, 0, 0, 0);
        noteRow.addView(note, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(noteRow);

        TextView tip = Ui.tv(act, "金额和时间都可以自己改，适合补记之前忘了记的账。",
                11f, Theme.text3);
        tip.setLineSpacing(Theme.dpf(4), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Theme.dp(12);
        col.addView(tip, tlp);

        // 底部按钮
        LinearLayout bar = Ui.vbox(act);
        bar.setBackgroundColor(Theme.bg);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        body.addView(bar, blp);
        bar.addView(Ui.hairline(act, 0));

        LinearLayout btns = Ui.hbox(act);
        btns.setPadding(Theme.dp(18), Theme.dp(10), Theme.dp(18),
                act.navHeight() + Theme.dp(10));
        bar.addView(btns, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView again = Ui.tvM(act, "再记一笔", 15.5f, Theme.text);
        again.setGravity(Gravity.CENTER);
        again.setBackground(Theme.round(Theme.card2, 16f));
        Ui.press(again);
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                commit(true);
            }
        });
        btns.addView(again, new LinearLayout.LayoutParams(0, Theme.dp(50), 1f));

        TextView save = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, Theme.dp(50), 1.25f);
        slp.leftMargin = Theme.dp(10);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                commit(false);
            }
        });
        btns.addView(save, slp);
    }

    private void updateSeg() {
        segExp.setTextColor(kind == 0 ? Theme.text : Theme.text2);
        segInc.setTextColor(kind == 1 ? Theme.text : Theme.text2);
        segExp.setTypeface(kind == 0 ? Theme.fontMedium() : Theme.fontRegular());
        segInc.setTypeface(kind == 1 ? Theme.fontMedium() : Theme.fontRegular());
        segExp.setBackground(kind == 0 ? Theme.round(Theme.card, 13f) : null);
        segInc.setBackground(kind == 1 ? Theme.round(Theme.card, 13f) : null);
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
                            new LinearLayout.LayoutParams(0, Theme.dp(72), 1f));
                } else {
                    row.addView(new View(act),
                            new LinearLayout.LayoutParams(0, Theme.dp(72), 1f));
                }
            }
            grid.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private View cell(final Cat cat) {
        final boolean on = cat.id == catId;
        LinearLayout cell = Ui.vbox(act);
        cell.setGravity(Gravity.CENTER);
        cell.setClickable(true);

        FrameLayout badge = new FrameLayout(act);
        badge.setBackground(on
                ? Theme.roundStroke(Theme.alpha(cat.color, 0.2f), 17f, Theme.accent, 1.6f)
                : Theme.round(Theme.alpha(cat.color, Theme.dark ? 0.2f : 0.13f), 17f));
        ImageView iv = new ImageView(act);
        iv.setImageResource(Icons.res(cat.icon));
        iv.setColorFilter(cat.color);
        badge.addView(iv, new FrameLayout.LayoutParams(Theme.dp(23), Theme.dp(23), Gravity.CENTER));
        cell.addView(badge, new LinearLayout.LayoutParams(Theme.dp(44), Theme.dp(44)));

        TextView label = Ui.tv(act, cat.name, 11.5f, on ? Theme.text : Theme.text2);
        if (on) {
            label.setTypeface(Theme.fontMedium());
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(6);
        cell.addView(label, lp);

        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                catId = cat.id;
                buildGrid();
            }
        });
        Ui.press(cell);
        return cell;
    }

    private View valueRow(String label, String value, final Runnable click) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(16), Theme.dp(13), Theme.dp(16), Theme.dp(13));
        row.setClickable(true);
        row.addView(Ui.tv(act, label, 13.5f, Theme.text2),
                new LinearLayout.LayoutParams(Theme.dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView v = Ui.tvM(act, value, 13.5f, Theme.text);
        v.setSingleLine(true);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        v.setLayoutParams(vlp);
        row.addView(v);

        ImageView chev = new ImageView(act);
        chev.setImageResource(R.drawable.ic_right);
        chev.setColorFilter(Theme.alpha(Theme.text3, 0.8f));
        row.addView(chev, new LinearLayout.LayoutParams(Theme.dp(13), Theme.dp(13)));

        if ("日期".equals(label)) {
            dateValue = v;
        } else {
            timeValue = v;
        }
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v2) {
                click.run();
            }
        });
        Ui.press(row);
        return row;
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        DatePickerDialog d = new DatePickerDialog(act, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int y, int m, int day) {
                Calendar sel = Calendar.getInstance();
                sel.setTimeInMillis(ts);
                sel.set(Calendar.YEAR, y);
                sel.set(Calendar.MONTH, m);
                sel.set(Calendar.DAY_OF_MONTH, day);
                long next = sel.getTimeInMillis();
                if (next > System.currentTimeMillis()) {
                    next = System.currentTimeMillis();
                }
                ts = next;
                if (dateValue != null) {
                    dateValue.setText(MD.format(new Date(ts)));
                }
                if (timeValue != null) {
                    timeValue.setText(HM.format(new Date(ts)));
                }
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        // 不能记未来的账
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        d.show();
    }

    private void pickTime() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        new TimePickerDialog(act, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hour, int minute) {
                Calendar sel = Calendar.getInstance();
                sel.setTimeInMillis(ts);
                sel.set(Calendar.HOUR_OF_DAY, hour);
                sel.set(Calendar.MINUTE, minute);
                sel.set(Calendar.SECOND, 0);
                sel.set(Calendar.MILLISECOND, 0);
                long next = sel.getTimeInMillis();
                if (next > System.currentTimeMillis()) {
                    next = System.currentTimeMillis();
                }
                ts = next;
                if (timeValue != null) {
                    timeValue.setText(HM.format(new Date(ts)));
                }
                if (dateValue != null) {
                    dateValue.setText(MD.format(new Date(ts)));
                }
            }
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    /** stay=true 时保存后留在本页继续补下一笔。 */
    private void commit(final boolean stay) {
        long cents = Money.parse(amount.getText().toString());
        if (cents <= 0) {
            act.toast("请输入金额");
            act.showKeyboard(amount);
            return;
        }
        if (catId <= 0) {
            act.toast("请先选一个分类");
            return;
        }
        if (ts > System.currentTimeMillis()) {
            ts = System.currentTimeMillis();
        }
        String text = note.getText().toString().trim();
        final long id = Db.get().addRec(cents, kind, catId, text.length() == 0 ? null : text, ts);

        amount.setText("");
        note.setText("");
        act.refreshTabScreens();

        final String when = TimeUtil.dateCn(ts) + " " + HM.format(new Date(ts));
        act.toastUndo("已补记 · " + when, new Runnable() {
            @Override
            public void run() {
                Db.get().deleteRec(id);
                act.refreshTabScreens();
            }
        });
        if (stay) {
            act.showKeyboard(amount);
        } else {
            act.hideKeyboard();
            act.pop();
        }
    }

    @Override
    public boolean onBack() {
        return false;
    }

    /** 最多 7 位整数 + 2 位小数。 */
    private static class AmountFilter implements InputFilter {
        @Override
        public CharSequence filter(CharSequence source, int start, int end,
                                   Spanned dest, int dstart, int dend) {
            String next = dest.subSequence(0, dstart).toString()
                    + source.subSequence(start, end).toString()
                    + dest.subSequence(dend, dest.length()).toString();
            if (next.length() == 0) {
                return null;
            }
            return next.matches("\\d{0,7}(\\.\\d{0,2})?") ? null : "";
        }
    }
}
