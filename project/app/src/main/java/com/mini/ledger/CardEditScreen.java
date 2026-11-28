package com.mini.ledger;

import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 新建 / 编辑福利卡：名称、余额、类型、有效期（到期日或长期）。 */
public class CardEditScreen extends Screen {

    private static final java.text.SimpleDateFormat EXP = new java.text.SimpleDateFormat(
            "yyyy年M月d日", java.util.Locale.CHINA);

    private final long cardId;
    private EditText nameField;
    private EditText balanceField;
    private LinearLayout typeRow;
    private String type = "其他";

    private TextView segLong;
    private TextView segDate;
    private TextView dateChip;
    private boolean longTerm = true;
    private long expire;

    public CardEditScreen(MainActivity a, long cardId) {
        super(a, cardId < 0 ? "新建福利卡" : "编辑福利卡", true);
        this.cardId = cardId;
        installScroll();
        header.addTextAction("保存", new Runnable() {
            @Override
            public void run() {
                save();
            }
        });
        build();
    }

    private void build() {
        Card existing = cardId < 0 ? null : Db.get().card(cardId);
        if (existing != null && existing.type != null) {
            type = existing.type;
        }
        longTerm = existing == null || existing.expire <= 0;
        expire = existing != null && existing.expire > 0 ? existing.expire : defaultExpire();

        column.addView(label("卡名称"));
        nameField = field("例如：公司餐卡", InputType.TYPE_CLASS_TEXT);
        if (existing != null) {
            nameField.setText(existing.name);
        }
        column.addView(nameField, fieldLp());

        column.addView(label("当前余额"));
        balanceField = field("0.00", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        balanceField.setFilters(new InputFilter[]{new DecimalFilter()});
        if (existing != null) {
            balanceField.setText(Money.plain(existing.balance));
        }
        column.addView(balanceField, fieldLp());

        column.addView(label("卡类型"));
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        typeRow = Ui.hbox(act);
        hs.addView(typeRow, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Theme.dp(2);
        column.addView(hs, hlp);
        buildChips();

        // ---- 有效期：长期 / 指定日期 ----
        column.addView(label("有效期"));
        LinearLayout seg = Ui.hbox(act);
        seg.setBackground(Theme.round(Theme.card2, 14f));
        seg.setPadding(Theme.dp(3), Theme.dp(3), Theme.dp(3), Theme.dp(3));
        segLong = Ui.tvM(act, "长期", 13.5f, Theme.text2);
        segLong.setGravity(Gravity.CENTER);
        segDate = Ui.tvM(act, "指定日期", 13.5f, Theme.text2);
        segDate.setGravity(Gravity.CENTER);
        seg.addView(segLong, new LinearLayout.LayoutParams(0, Theme.dp(32), 1f));
        seg.addView(segDate, new LinearLayout.LayoutParams(0, Theme.dp(32), 1f));
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(38));
        segLp.leftMargin = Theme.dp(22);
        segLp.rightMargin = Theme.dp(22);
        column.addView(seg, segLp);

        dateChip = Ui.tvM(act, EXP.format(new java.util.Date(expire)), 15f, Theme.text);
        dateChip.setGravity(Gravity.CENTER);
        dateChip.setBackground(Theme.round(Theme.card, 12f));
        dateChip.setPadding(Theme.dp(16), Theme.dp(13), Theme.dp(16), Theme.dp(13));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Theme.dp(22);
        clp.rightMargin = Theme.dp(22);
        clp.topMargin = Theme.dp(10);
        column.addView(dateChip, clp);
        Ui.press(dateChip);
        dateChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                DatePickSheet.show(act, "选择到期日", expire, TimeUtil.dayStart(), 0,
                        new DatePickSheet.OnPick() {
                            @Override
                            public void onPick(long dayStart) {
                                expire = dayStart;
                                dateChip.setText(EXP.format(new java.util.Date(expire)));
                            }
                        });
            }
        });

        TextView validHint = Ui.tv(act,
                "到期前 1 个月，卡片上会标红提醒；选「长期」表示不设到期时间。", 10.5f, Theme.text3);
        validHint.setLineSpacing(Theme.dpf(3), 1f);
        LinearLayout.LayoutParams vhlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vhlp.leftMargin = Theme.dp(22);
        vhlp.rightMargin = Theme.dp(22);
        vhlp.topMargin = Theme.dp(8);
        column.addView(validHint, vhlp);

        segLong.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                longTerm = true;
                updateExpireUi();
            }
        });
        segDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                longTerm = false;
                updateExpireUi();
            }
        });
        updateExpireUi();

        TextView save = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(52));
        slp.topMargin = Theme.dp(30);
        column.addView(save, slp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });

        if (existing != null) {
            TextView del = Ui.textButton(act, "删除这张卡");
            del.setTextColor(Theme.danger);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(46));
            dlp.topMargin = Theme.dp(10);
            column.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    act.confirm("删除这张福利卡？", "该卡的全部交易流水会一并删除，且无法恢复。", "删除",
                            new Runnable() {
                                @Override
                                public void run() {
                                    Db.get().deleteCard(cardId);
                                    act.pop();
                                }
                            });
                }
            });
        }
    }

    private void updateExpireUi() {
        boolean lt = longTerm;
        segLong.setTextColor(lt ? Theme.text : Theme.text2);
        segDate.setTextColor(lt ? Theme.text2 : Theme.text);
        segLong.setTypeface(lt ? Theme.fontMedium() : Theme.fontRegular());
        segDate.setTypeface(lt ? Theme.fontMedium() : Theme.fontRegular());
        segLong.setBackground(lt ? Theme.round(Theme.card, 13f) : null);
        segDate.setBackground(lt ? null : Theme.round(Theme.card, 13f));
        dateChip.setVisibility(lt ? View.GONE : View.VISIBLE);
    }

    /** 默认到期日：一年后的今天（切到「指定日期」时不至于选个过期日）。 */
    private static long defaultExpire() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(TimeUtil.dayStart());
        c.add(java.util.Calendar.YEAR, 1);
        return c.getTimeInMillis();
    }

    private void buildChips() {
        typeRow.removeAllViews();
        List<String> types = Db.get().cardTypes();
        if (!types.contains(type)) {
            types.add(type);
        }
        for (int i = 0; i < types.size(); i++) {
            final String name = types.get(i);
            boolean on = name.equals(type);
            TextView chip = Ui.tvM(act, name, 13f, on ? Theme.accent : Theme.text2);
            chip.setBackground(on ? Theme.round(Theme.accentSoft, 12f) : Theme.round(Theme.card2, 12f));
            chip.setPadding(Theme.dp(14), Theme.dp(8), Theme.dp(14), Theme.dp(8));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    type = name;
                    buildChips();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Theme.dp(8);
            typeRow.addView(chip, lp);
        }
    }

    private TextView label(String text) {
        TextView t = Ui.tv(act, text, 12.5f, Theme.text2);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(22);
        lp.rightMargin = Theme.dp(22);
        lp.topMargin = Theme.dp(20);
        lp.bottomMargin = Theme.dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private EditText field(String hint, int inputType) {
        EditText et = new EditText(act);
        et.setHint(hint);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        et.setTextColor(Theme.text);
        et.setHintTextColor(Theme.text3);
        et.setInputType(inputType);
        et.setBackground(Theme.round(Theme.card, 12f));
        et.setPadding(Theme.dp(16), Theme.dp(14), Theme.dp(16), Theme.dp(14));
        et.setSingleLine(true);
        et.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        return et;
    }

    private LinearLayout.LayoutParams fieldLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(22);
        lp.rightMargin = Theme.dp(22);
        return lp;
    }

    private void save() {
        String name = nameField.getText().toString().trim();
        if (name.length() == 0) {
            act.toast("请输入卡名称");
            return;
        }
        long balance = Money.parse(balanceField.getText().toString());
        if (balanceField.getText().toString().trim().length() == 0) {
            balance = 0;
        }
        if (balance < 0) {
            act.toast("请输入正确的余额");
            return;
        }
        long exp = longTerm ? 0L : TimeUtil.dayStart(expire);
        if (cardId < 0) {
            Db.get().addCard(name, balance, type, "", exp);
        } else {
            // 备注功能已下线，但老数据里可能还有，编辑时原样保留，别把历史备注弄丢
            Card old = Db.get().card(cardId);
            String keepNote = old == null ? "" : old.note;
            Db.get().updateCard(cardId, name, type, keepNote, exp);
            Db.get().setBalance(cardId, balance, "余额调整");
        }
        act.hideKeyboard();
        act.pop();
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
