package com.mini.ledger;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 分类 / 福利卡消费下钻列表。 */
public class RecordsScreen extends Screen {

    private final boolean cardMode;
    private final List<Rec> recs;
    private final List<Txn> txns;

    public RecordsScreen(MainActivity a, String title, List<Rec> recs) {
        super(a, title, true);
        this.cardMode = false;
        this.recs = recs == null ? new ArrayList<Rec>() : recs;
        this.txns = new ArrayList<>();
        installScroll();
        build();
    }

    public RecordsScreen(MainActivity a, String title, List<Txn> txns, boolean card) {
        super(a, title, true);
        this.cardMode = true;
        this.txns = txns == null ? new ArrayList<Txn>() : txns;
        this.recs = new ArrayList<>();
        installScroll();
        build();
    }

    private void build() {
        long total = 0;
        int count;
        if (cardMode) {
            count = txns.size();
            for (Txn t : txns) {
                total += -t.delta;
            }
        } else {
            count = recs.size();
            for (Rec r : recs) {
                total += r.amount;
            }
        }

        LinearLayout head = Ui.vbox(act);
        head.setBackground(Theme.round(Theme.card, 16f));
        head.setPadding(Theme.dp(18), Theme.dp(16), Theme.dp(18), Theme.dp(16));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.leftMargin = Theme.dp(18);
        hlp.rightMargin = Theme.dp(18);
        head.addView(Ui.tv(act, cardMode ? "消费合计" : "支出合计", 12f, Theme.text2));
        TextView sum = Ui.tvM(act, Money.yuan(total), 24f, Theme.text);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(6);
        head.addView(sum, slp);
        LinearLayout.LayoutParams cntLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cntLp.topMargin = Theme.dp(4);
        head.addView(Ui.tv(act, "共 " + count + " 笔", 11.5f, Theme.text3), cntLp);
        column.addView(head, hlp);

        if (count == 0) {
            LinearLayout empty = Ui.vbox(act);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(70), 0, Theme.dp(40));
            empty.addView(Ui.tv(act, "没有找到记录", 13f, Theme.text3));
            column.addView(empty);
            return;
        }

        LinearLayout list = Ui.vbox(act);
        list.setBackground(Theme.round(Theme.card, 16f));
        list.setPadding(0, Theme.dp(2), 0, Theme.dp(2));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = Theme.dp(18);
        llp.rightMargin = Theme.dp(18);
        llp.topMargin = Theme.dp(16);
        column.addView(list, llp);

        if (cardMode) {
            for (int i = 0; i < txns.size(); i++) {
                list.addView(txnRow(txns.get(i)));
                if (i < txns.size() - 1) {
                    list.addView(Ui.hairline(act, 60));
                }
            }
        } else {
            for (int i = 0; i < recs.size(); i++) {
                list.addView(recRow(recs.get(i)));
                if (i < recs.size() - 1) {
                    list.addView(Ui.hairline(act, 60));
                }
            }
        }
    }

    private View recRow(final Rec rec) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(16), Theme.dp(11), Theme.dp(16), Theme.dp(11));
        row.addView(Ui.badge(act, Icons.res(rec.icon), rec.color, 34, 11f),
                new LinearLayout.LayoutParams(Theme.dp(34), Theme.dp(34)));

        LinearLayout texts = Ui.vbox(act);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(12);
        row.addView(texts, tlp);
        texts.addView(Ui.tv(act, rec.catName, 14f, Theme.text));
        TextView s = Ui.tv(act, NoteSheet.line(TimeUtil.dateTime(rec.ts), rec.note), 11.5f, Theme.text3);
        s.setSingleLine(true);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(3);
        texts.addView(s, slp);

        row.addView(Ui.tvM(act, (rec.kind == 0 ? "-" : "+") + Money.fmt(rec.amount), 15f,
                rec.kind == 0 ? Theme.text : Theme.income));

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editNote(rec, s);
            }
        });

        SwipeRow sw = new SwipeRow(act, row, true);
        sw.setOnSwipeDelete(new SwipeRow.OnSwipeDelete() {
            @Override
            public void onDelete() {
                act.confirm("删除这条记录？", rec.catName + "  " + Money.yuan(rec.amount), "删除",
                        new Runnable() {
                            @Override
                            public void run() {
                                Db.get().deleteRec(rec.id);
                                act.pop();
                                act.refreshTabScreens();
                            }
                        });
            }
        });
        return sw;
    }

    /** 点一行就能补写或修改这笔的备注。 */
    private void editNote(final Rec rec, final TextView sub) {
        NoteSheet.show(act, "备注",
                rec.catName + " · " + Money.yuan(rec.amount) + " · " + TimeUtil.dateTime(rec.ts),
                rec.note, new NoteSheet.OnSave() {
                    @Override
                    public void onSave(String note) {
                        Db.get().updateRecNote(rec.id, note);
                        rec.note = note;
                        sub.setText(NoteSheet.line(TimeUtil.dateTime(rec.ts), note));
                        act.toast(note == null ? "备注已清除" : "备注已保存");
                    }
                });
    }

    private View txnRow(final Txn t) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(16), Theme.dp(12), Theme.dp(16), Theme.dp(12));

        LinearLayout texts = Ui.vbox(act);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(Ui.tv(act, t.cardName, 14f, Theme.text));
        TextView s = Ui.tv(act, NoteSheet.line(TimeUtil.dateTime(t.ts), t.note), 11.5f, Theme.text3);
        s.setSingleLine(true);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(3);
        texts.addView(s, slp);

        LinearLayout right = Ui.vbox(act);
        right.setGravity(Gravity.END);
        right.addView(Ui.tvM(act, Money.signed(t.delta), 15f,
                t.delta < 0 ? Theme.expense : Theme.income));
        TextView after = Ui.tv(act, "余额 " + Money.fmt(t.after), 11f, Theme.text3);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Theme.dp(3);
        right.addView(after, alp);
        row.addView(right);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NoteSheet.show(act, "备注",
                        t.cardName + " · " + Money.yuan(Math.abs(t.delta)) + " · "
                                + TimeUtil.dateTime(t.ts),
                        t.note, new NoteSheet.OnSave() {
                            @Override
                            public void onSave(String note) {
                                Db.get().updateTxnNote(t.id, note);
                                t.note = note;
                                s.setText(NoteSheet.line(TimeUtil.dateTime(t.ts), note));
                                act.toast(note == null ? "备注已清除" : "备注已保存");
                            }
                        });
            }
        });
        return row;
    }
}
