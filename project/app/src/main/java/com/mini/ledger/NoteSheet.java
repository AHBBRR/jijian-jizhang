package com.mini.ledger;

import android.text.Editable;
import android.text.InputFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 记录备注的小面板：下钻列表、今日明细、卡流水都用它来补写或修改备注。 */
public final class NoteSheet {

    public interface OnSave {
        void onSave(String note);
    }

    private static final int MAX = 60;

    private NoteSheet() {
    }

    /**
     * 打开备注面板。
     *
     * @param title    面板标题，例如「备注」
     * @param subtitle 这笔账的上下文：分类 · 金额 · 时间
     * @param note     当前备注，可为空
     * @param cb       保存回调，清空时回调 null
     */
    public static void show(final MainActivity act, String title, String subtitle,
                            String note, final OnSave cb) {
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
        titleRow.addView(Ui.tvM(act, title, 17f, Theme.text),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView sub = Ui.tv(act, subtitle == null ? "" : subtitle, 12.5f, Theme.text2);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(6);
        box.addView(sub, slp);

        final EditText input = new EditText(act);
        input.setHint("例如：和同事午餐");
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        input.setTextColor(Theme.text);
        input.setHintTextColor(Theme.text3);
        input.setBackground(Theme.round(Theme.card2, 12f));
        input.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
        input.setSingleLine(false);
        input.setMaxLines(3);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX)});
        if (note != null) {
            input.setText(note);
            input.setSelection(input.getText().length());
        }
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Theme.dp(14);
        box.addView(input, nlp);

        final TextView counter = Ui.tv(act,
                note == null || note.length() == 0 ? "" : String.valueOf(note.length()) + " / " + MAX,
                10.5f, Theme.text3);
        counter.setGravity(Gravity.END);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Theme.dp(6);
        box.addView(counter, clp);

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                int n = s.length();
                counter.setText(n == 0 ? "" : n + " / " + MAX);
            }
        });

        TextView ok = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(50));
        olp.topMargin = Theme.dp(16);
        box.addView(ok, olp);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = input.getText().toString().trim();
                act.hideKeyboard();
                act.closeOverlay();
                cb.onSave(text.length() == 0 ? null : text);
            }
        });

        if (note != null && note.length() > 0) {
            TextView clear = Ui.textButton(act, "清除备注");
            clear.setTextColor(Theme.danger);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(40));
            box.addView(clear, dlp);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    act.hideKeyboard();
                    act.closeOverlay();
                    cb.onSave(null);
                }
            });
        }

        act.showSheet(box);
        act.showKeyboard(input);
    }

    /**
     * 列表副标题：时间 / 分类 + 备注；没有备注时给出「加备注」提示。
     */
    public static CharSequence line(String base, String note) {
        String tail = note == null ? "" : note.trim();
        if (tail.length() == 0) {
            SpannableString s = new SpannableString(base + " · 加备注");
            s.setSpan(new ForegroundColorSpan(Theme.alpha(Theme.accent, 0.85f)),
                    base.length(), s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return s;
        }
        SpannableString s = new SpannableString(base + " · " + tail);
        s.setSpan(new ForegroundColorSpan(Theme.alpha(Theme.text2, 0.95f)),
                base.length() + 2, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }
}
