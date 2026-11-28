package com.mini.ledger;

import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 福利卡详情：扣款 / 充值 + 全部流水。 */
public class CardDetailScreen extends Screen {

    private final long cardId;
    private Card card;
    private FrameLayout cardWrap;
    private TextView expireTv;
    private TextView segDeduct;
    private TextView segAdd;
    private EditText amount;
    private EditText noteField;
    private LinearLayout txnList;
    private LinearLayout txnCard;
    private ScrollView txnScroll;
    private boolean deduct = true;

    public CardDetailScreen(MainActivity a, long cardId) {
        super(a, "福利卡", true);
        this.cardId = cardId;
        build();
        bindCard();
        rebuildTxns();
    }

    private void build() {
        FrameLayout body = new FrameLayout(act);
        addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bringChildToFront(header);
        header.bindSource(body);
        header.addAction(R.drawable.ic_pencil, new Runnable() {
            @Override
            public void run() {
                act.push(new CardEditScreen(act, cardId));
            }
        });

        LinearLayout col = Ui.vbox(act);
        col.setPadding(Theme.dp(20), Theme.dp(Header.HEIGHT_DP + 10), Theme.dp(20),
                act.navHeight() + Theme.dp(8));
        body.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        cardWrap = new FrameLayout(act);
        col.addView(cardWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(126)));

        expireTv = Ui.tv(act, "", 11.5f, Theme.text3);
        expireTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams etlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etlp.topMargin = Theme.dp(7);
        col.addView(expireTv, etlp);

        LinearLayout segRow = Ui.hbox(act);
        segRow.setPadding(0, Theme.dp(16), 0, 0);
        LinearLayout seg = Ui.hbox(act);
        seg.setBackground(Theme.round(Theme.card2, 16f));
        seg.setPadding(Theme.dp(3), Theme.dp(3), Theme.dp(3), Theme.dp(3));
        segDeduct = Ui.tvM(act, "消费扣款", 14f, Theme.text2);
        segDeduct.setGravity(Gravity.CENTER);
        segAdd = Ui.tvM(act, "充值入账", 14f, Theme.text2);
        segAdd.setGravity(Gravity.CENTER);
        seg.addView(segDeduct, new LinearLayout.LayoutParams(0, Theme.dp(32), 1f));
        seg.addView(segAdd, new LinearLayout.LayoutParams(0, Theme.dp(32), 1f));
        segRow.addView(seg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(38)));
        col.addView(segRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        segDeduct.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deduct = true;
                updateSeg();
            }
        });
        segAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deduct = false;
                updateSeg();
            }
        });

        LinearLayout amtRow = Ui.hbox(act);
        amtRow.setGravity(Gravity.CENTER);
        amtRow.setPadding(0, Theme.dp(14), 0, 0);
        amount = new EditText(act);
        amount.setBackground(null);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setFilters(new InputFilter[]{new DecimalFilter()});
        amount.setGravity(Gravity.CENTER);
        amount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f);
        amount.setTextColor(Theme.text);
        amount.setHintTextColor(Theme.alpha(Theme.text3, 0.75f));
        amount.setHint("0.00");
        amount.setTypeface(Theme.fontLight());
        amount.setPadding(0, 0, 0, 0);
        amount.setSingleLine(true);
        amount.setShowSoftInputOnFocus(true);
        amtRow.addView(amount, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView unit = Ui.tv(act, "元", 14f, Theme.text3);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = Theme.dp(6);
        ulp.bottomMargin = Theme.dp(8);
        amtRow.addView(unit, ulp);
        col.addView(amtRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        noteField = new EditText(act);
        noteField.setHint("备注（可选）");
        noteField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        noteField.setTextColor(Theme.text2);
        noteField.setHintTextColor(Theme.text3);
        noteField.setGravity(Gravity.CENTER);
        noteField.setBackground(null);
        noteField.setSingleLine(true);
        col.addView(noteField, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(34)));

        TextView confirm = Ui.primaryButton(act, "确认");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(50));
        clp.topMargin = Theme.dp(8);
        col.addView(confirm, clp);
        confirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                commit();
            }
        });

        LinearLayout sec = Ui.hbox(act);
        sec.setGravity(Gravity.CENTER_VERTICAL);
        sec.setPadding(0, Theme.dp(20), 0, Theme.dp(6));
        col.addView(sec, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sec.addView(Ui.tvM(act, "交易明细", 14f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sec.addView(Ui.tv(act, "左右滑动可删除", 10.5f, Theme.text3));

        txnScroll = new ScrollView(act);
        txnScroll.setVerticalScrollBarEnabled(false);
        txnScroll.setClipToPadding(false);

        txnCard = Ui.vbox(act);
        txnCard.setBackground(Theme.round(Theme.card, 16f));
        txnCard.setElevation(Theme.dpf(1.5f));
        txnCard.setClipToOutline(true);
        txnList = Ui.vbox(act);
        txnCard.addView(txnList, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        txnScroll.addView(txnCard, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = Theme.dp(2);
        col.addView(txnScroll, slp);

        getViewTreeObserver().addOnScrollChangedListener(
                new android.view.ViewTreeObserver.OnScrollChangedListener() {
                    @Override
                    public void onScrollChanged() {
                        header.refresh();
                    }
                });
        updateSeg();
    }

    private void updateSeg() {
        segDeduct.setTextColor(deduct ? Theme.text : Theme.text2);
        segAdd.setTextColor(deduct ? Theme.text2 : Theme.text);
        segDeduct.setTypeface(deduct ? Theme.fontMedium() : Theme.fontRegular());
        segAdd.setTypeface(deduct ? Theme.fontRegular() : Theme.fontMedium());
        segDeduct.setBackground(deduct ? Theme.round(Theme.card, 13f) : null);
        segAdd.setBackground(deduct ? null : Theme.round(Theme.card, 13f));
    }

    private void bindCard() {
        card = Db.get().card(cardId);
        cardWrap.removeAllViews();
        if (card == null) {
            return;
        }
        cardWrap.addView(CardArt.build(act, card, 126), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        header.setTitle(card.name);

        if (expireTv != null) {
            int days = CardArt.daysToExpire(card.expire);
            String text;
            if (card.expire <= 0) {
                text = "有效期：长期";
            } else if (days < 0) {
                text = "有效期至 " + CardArt.expiryText(card.expire).replace(" · 已过期", "")
                        + " · 已过期 " + (-days) + " 天";
            } else {
                text = "有效期至 " + CardArt.expiryText(card.expire).replace(" · 即将过期", "")
                        + " · 还有 " + days + " 天";
            }
            expireTv.setText(text);
            expireTv.setTextColor(CardArt.soon(card.expire) ? Theme.danger : Theme.text3);
        }
    }

    private void commit() {
        long cents = Money.parse(amount.getText().toString());
        if (cents <= 0) {
            act.toast("请输入金额");
            act.showKeyboard(amount);
            return;
        }
        if (card == null) {
            return;
        }
        if (deduct && cents > card.balance) {
            act.toast("余额不足");
            return;
        }
        String note = noteField.getText().toString().trim();
        Db.get().addTxn(cardId, deduct ? -cents : cents, note, System.currentTimeMillis());
        amount.setText("");
        noteField.setText("");
        bindCard();
        rebuildTxns();
        txnScroll.scrollTo(0, 0);
        act.toast(deduct ? "已扣款" : "已入账");
        act.showKeyboard(amount);
        act.refreshTabScreens();
    }

    private void rebuildTxns() {
        txnList.removeAllViews();
        List<Txn> list = Db.get().txns(cardId);
        if (list.isEmpty()) {
            LinearLayout empty = Ui.vbox(act);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(30), 0, Theme.dp(30));
            empty.addView(Ui.tv(act, "暂无交易记录", 13f, Theme.text3));
            txnList.addView(empty);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            final Txn t = list.get(i);
            LinearLayout row = Ui.hbox(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Theme.dp(16), Theme.dp(12), Theme.dp(16), Theme.dp(12));
            // 首尾行跟随卡片圆角，避免盖住卡片的圆角
            boolean first = i == 0;
            boolean last = i == list.size() - 1;
            float top = first ? 16f : 0f;
            float bottom = last ? 16f : 0f;
            row.setBackground(Ui.roundCorners(Theme.card, top, bottom));

            LinearLayout texts = Ui.vbox(act);
            row.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            String title = TimeUtil.dateTime(t.ts);
            texts.addView(Ui.tv(act, title, 13f, Theme.text));
            boolean hasNote = t.note != null && t.note.length() > 0;
            TextView n = Ui.tv(act, hasNote ? t.note : "加备注", 11.5f,
                    hasNote ? Theme.text3 : Theme.alpha(Theme.accent, 0.85f));
            n.setSingleLine(true);
            n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = Theme.dp(3);
            texts.addView(n, nlp);

            LinearLayout right = Ui.vbox(act);
            right.setGravity(Gravity.END);
            TextView delta = Ui.tvM(act, Money.signed(t.delta), 15f,
                    t.delta < 0 ? Theme.expense : Theme.income);
            right.addView(delta);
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
                            (t.delta < 0 ? "消费 " : "充值 ") + Money.yuan(Math.abs(t.delta))
                                    + " · " + TimeUtil.dateTime(t.ts),
                            t.note, new NoteSheet.OnSave() {
                                @Override
                                public void onSave(String note) {
                                    Db.get().updateTxnNote(t.id, note);
                                    rebuildTxns();
                                    act.toast(note == null ? "备注已清除" : "备注已保存");
                                }
                            });
                }
            });

            SwipeRow sw = new SwipeRow(act, row, true);
            sw.setOnSwipeDelete(new SwipeRow.OnSwipeDelete() {
                @Override
                public void onDelete() {
                    askDelete(t);
                }
            });
            txnList.addView(sw, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (i < list.size() - 1) {
                txnList.addView(Ui.hairline(act, 16));
            }
        }
    }

    private void askDelete(final Txn t) {
        boolean spend = t.delta < 0;
        act.confirm("删除这条流水？",
                (spend ? "消费 " : "充值 ") + Money.yuan(Math.abs(t.delta))
                        + " · " + TimeUtil.dateTime(t.ts)
                        + "\n删除后卡内余额会自动" + (spend ? "加回" : "扣掉") + "这笔金额，账目保持连贯。",
                "删除", new Runnable() {
                    @Override
                    public void run() {
                        Db.get().deleteTxn(t.id);
                        bindCard();
                        rebuildTxns();
                        act.refreshTabScreens();
                        act.toast("已删除，余额已同步");
                    }
                });
    }

    @Override
    public void refresh() {
        bindCard();
        rebuildTxns();
    }

    @Override
    public void onShow() {
        act.showKeyboard(amount);
    }

    private static class DecimalFilter implements InputFilter {
        @Override
        public CharSequence filter(CharSequence source, int start, int end,
                                   android.text.Spanned dest, int dstart, int dend) {
            String next = dest.subSequence(0, dstart).toString()
                    + source.subSequence(start, end).toString()
                    + dest.subSequence(dend, dest.length()).toString();
            if (next.length() == 0) {
                return null;
            }
            return next.matches("\\d{0,8}(\\.\\d{0,2})?") ? null : "";
        }
    }
}
