package com.mini.ledger;

import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 分类管理：自定义收支分类与福利卡类型，长按或「排序」拖动调整先后。 */
public class CategoryScreen extends Screen {

    private static final int SORT_ROW_DP = 56;

    private int kind = 0;
    private TextView t0;
    private TextView t1;
    private TextView t2;
    private TextView hintTv;
    private TextView sortAction;
    private LinearLayout listWrap;

    /** 排序模式：行不再点开编辑，改为拖动右侧把手换位置。 */
    private boolean sorting;
    /** 落库后要等这一帧的触摸分发结束再重建列表，避免在分发过程中移除视图。 */
    private boolean committing;
    private final List<View> cells = new ArrayList<>();
    private final List<Long> catIds = new ArrayList<>();
    private final List<String> typeNames = new ArrayList<>();

    public CategoryScreen(MainActivity a) {
        super(a, "分类管理", true);
        installScroll();
        sortAction = header.addTextAction("排序", new Runnable() {
            @Override
            public void run() {
                toggleSort();
            }
        });
        header.addAction(R.drawable.ic_plus, new Runnable() {
            @Override
            public void run() {
                if (kind == 2) {
                    editType(null);
                } else {
                    editCat(null);
                }
            }
        });
        build();
    }

    private void build() {
        LinearLayout segWrap = Ui.hbox(act);
        segWrap.setGravity(Gravity.CENTER);
        LinearLayout seg = Ui.hbox(act);
        seg.setBackground(Theme.round(Theme.card2, 16f));
        seg.setPadding(Theme.dp(3), Theme.dp(3), Theme.dp(3), Theme.dp(3));
        t0 = segItem("支出", 0);
        t1 = segItem("收入", 1);
        t2 = segItem("卡类型", 2);
        seg.addView(t0, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        seg.addView(t1, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        seg.addView(t2, new LinearLayout.LayoutParams(0, Theme.dp(28), 1f));
        segWrap.addView(seg, new LinearLayout.LayoutParams(Theme.dp(240), Theme.dp(34)));
        column.addView(segWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout hint = Ui.vbox(act);
        hint.setPadding(Theme.dp(22), Theme.dp(12), Theme.dp(22), Theme.dp(2));
        hintTv = Ui.tv(act, "", 11.5f, Theme.text3);
        hintTv.setLineSpacing(Theme.dpf(3), 1f);
        hint.addView(hintTv);
        column.addView(hint);

        listWrap = Ui.vbox(act);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(18);
        lp.rightMargin = Theme.dp(18);
        lp.topMargin = Theme.dp(10);
        column.addView(listWrap, lp);
        updateSortUi();
        updateSeg();
        fill();
    }

    private TextView segItem(final String text, final int index) {
        final TextView t = Ui.tvM(act, text, 13.5f, Theme.text2);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (kind == index) {
                    return;
                }
                if (sorting) {
                    sorting = false;
                    updateSortUi();
                }
                kind = index;
                updateSeg();
                fill();
            }
        });
        return t;
    }

    private void updateSeg() {
        TextView[] all = {t0, t1, t2};
        for (int i = 0; i < 3; i++) {
            boolean on = i == kind;
            all[i].setTextColor(on ? Theme.text : Theme.text2);
            all[i].setTypeface(on ? Theme.fontMedium() : Theme.fontRegular());
            all[i].setBackground(on ? Theme.round(Theme.card, 13f) : null);
            all[i].setAlpha(sorting && !on ? 0.55f : 1f);
        }
    }

    private void updateSortUi() {
        if (sortAction != null) {
            sortAction.setText(sorting ? "完成" : "排序");
        }
        if (hintTv != null) {
            hintTv.setText(sorting
                    ? "拖动右侧把手调整先后，松手即保存"
                    : "点分类可改名、换图标与配色；长按可拖动排序");
        }
        if (t0 != null) {
            updateSeg();
        }
    }

    private void toggleSort() {
        if (!sorting) {
            int n = kind == 2 ? Db.get().cardTypes().size() : Db.get().cats(kind).size();
            if (n < 2) {
                act.toast("至少要有两个才能调整顺序");
                return;
            }
        }
        sorting = !sorting;
        updateSortUi();
        fill();
    }

    private void fill() {
        committing = false;
        listWrap.removeAllViews();
        cells.clear();
        catIds.clear();
        typeNames.clear();

        LinearLayout card = Ui.vbox(act);
        card.setBackground(Theme.round(Theme.card, 16f));
        card.setClipToOutline(true);
        card.setElevation(Theme.dpf(1.5f));
        listWrap.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (kind == 2) {
            fillTypes(card);
        } else {
            fillCats(card);
        }
    }

    private void fillCats(LinearLayout card) {
        List<Cat> cats = Db.get().cats(kind);
        if (cats.isEmpty()) {
            card.addView(emptyHint("还没有分类"));
            return;
        }
        for (int i = 0; i < cats.size(); i++) {
            final Cat c = cats.get(i);
            if (sorting) {
                catIds.add(c.id);
                View cell = sortCell(Icons.res(c.icon), c.color, c.name, i, cats.size());
                cells.add(cell);
                card.addView(cell, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(SORT_ROW_DP)));
                continue;
            }
            LinearLayout row = baseRow(Icons.res(c.icon), c.color, c.name,
                    kind == 1 && c.link ? "联动预算" : null);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editCat(c);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                    if (Db.get().cats(kind).size() < 2) {
                        return true;
                    }
                    sorting = true;
                    updateSortUi();
                    fill();
                    return true;
                }
            });
            Ui.press(row);
            card.addView(row);
            if (i < cats.size() - 1) {
                card.addView(Ui.hairline(act, 56));
            }
        }
    }

    private void fillTypes(LinearLayout card) {
        List<String> types = Db.get().cardTypes();
        if (types.isEmpty()) {
            card.addView(emptyHint("还没有卡类型"));
            return;
        }
        for (int i = 0; i < types.size(); i++) {
            final String name = types.get(i);
            if (sorting) {
                typeNames.add(name);
                View cell = sortCell(Icons.res("card"), 0xFF9AA0AE, name, i, types.size());
                cells.add(cell);
                card.addView(cell, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(SORT_ROW_DP)));
                continue;
            }
            LinearLayout row = baseRow(Icons.res("card"), 0xFF9AA0AE, name);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editType(name);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                    if (Db.get().cardTypes().size() < 2) {
                        return true;
                    }
                    sorting = true;
                    updateSortUi();
                    fill();
                    return true;
                }
            });
            Ui.press(row);
            card.addView(row);
            if (i < types.size() - 1) {
                card.addView(Ui.hairline(act, 56));
            }
        }
    }

    private LinearLayout baseRow(int iconRes, int color, String name) {
        return baseRow(iconRes, color, name, null);
    }

    private LinearLayout baseRow(int iconRes, int color, String name, String tag) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(16), Theme.dp(12), Theme.dp(16), Theme.dp(12));
        row.setClickable(true);
        row.addView(Ui.badge(act, iconRes, color, 34, 11f),
                new LinearLayout.LayoutParams(Theme.dp(34), Theme.dp(34)));
        TextView t = Ui.tv(act, name, 15f, Theme.text);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(12);
        row.addView(t, tlp);
        if (tag != null) {
            TextView chip = Ui.tv(act, tag, 10f, Theme.accent);
            chip.setBackground(Theme.round(Theme.accentSoft, 8f));
            chip.setPadding(Theme.dp(7), Theme.dp(3), Theme.dp(7), Theme.dp(3));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = Theme.dp(8);
            row.addView(chip, clp);
        }
        ImageView chev = new ImageView(act);
        chev.setImageResource(R.drawable.ic_right);
        chev.setColorFilter(Theme.alpha(Theme.text3, 0.75f));
        row.addView(chev, new LinearLayout.LayoutParams(Theme.dp(14), Theme.dp(14)));
        return row;
    }

    /** 排序模式的一行：固定高度，右侧是拖动把手，底部一根细线。 */
    private View sortCell(int iconRes, int color, String name, int index, int total) {
        FrameLayout cell = new FrameLayout(act);

        final LinearLayout content = Ui.hbox(act);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(Theme.dp(16), 0, Theme.dp(12), 0);
        content.addView(Ui.badge(act, iconRes, color, 34, 11f),
                new LinearLayout.LayoutParams(Theme.dp(34), Theme.dp(34)));
        TextView t = Ui.tv(act, name, 15f, Theme.text);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(12);
        content.addView(t, tlp);

        ImageView handle = new ImageView(act);
        handle.setImageResource(R.drawable.ic_drag);
        handle.setColorFilter(Theme.alpha(Theme.text3, 0.9f));
        handle.setScaleType(ImageView.ScaleType.FIT_CENTER);
        handle.setPadding(Theme.dp(9), Theme.dp(9), Theme.dp(9), Theme.dp(9));
        handle.setTag("drag-handle");
        content.addView(handle, new LinearLayout.LayoutParams(Theme.dp(40), Theme.dp(40)));
        cell.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (index < total - 1) {
            View line = new View(act);
            line.setBackgroundColor(Theme.sep);
            FrameLayout.LayoutParams lineLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(0.6f)), Gravity.BOTTOM);
            lineLp.leftMargin = Theme.dp(56);
            cell.addView(line, lineLp);
        }

        attachDrag(cell, content, handle);
        return cell;
    }

    // ---------------- 拖动排序 ----------------

    private void attachDrag(final View cell, final View content, final View handle) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float downRawY;
            private int from;
            private int target;
            private boolean moved;
            private boolean active;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: {
                        if (committing) {
                            return false;
                        }
                        from = cells.indexOf(cell);
                        if (from < 0 || cells.size() < 2) {
                            return false;
                        }
                        downRawY = e.getRawY();
                        target = from;
                        moved = false;
                        active = true;
                        cell.animate().cancel();
                        cell.setScaleX(1.015f);
                        cell.setScaleY(1.015f);
                        content.setBackground(Theme.round(Theme.accentSoft, 12f));
                        cell.performHapticFeedback(
                                android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                        if (scroll != null) {
                            scroll.requestDisallowInterceptTouchEvent(true);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_MOVE: {
                        if (!active) {
                            return true;
                        }
                        int n = cells.size();
                        if (n < 2) {
                            return true;
                        }
                        int slot = Theme.dp(SORT_ROW_DP);
                        if (slot <= 0) {
                            return true;
                        }
                        float dy = e.getRawY() - downRawY;
                        float minDy = -from * (float) slot;
                        float maxDy = (n - 1 - from) * (float) slot;
                        if (dy < minDy) {
                            dy = minDy;
                        }
                        if (dy > maxDy) {
                            dy = maxDy;
                        }
                        if (Math.abs(dy) > Theme.dpf(3)) {
                            moved = true;
                        }
                        cell.setTranslationY(dy);

                        // 拖动到的格子就是目标位置：从上面拖下来，中间的依次往上让；
                        // 从下面拖上去，中间的依次往下让。
                        int to = Math.round((from * slot + dy) / slot);
                        target = Math.max(0, Math.min(n - 1, to));

                        for (int i = 0; i < n; i++) {
                            View c = cells.get(i);
                            if (c == cell) {
                                continue;
                            }
                            float shift = 0f;
                            if (from < target && i > from && i <= target) {
                                shift = -slot;
                            } else if (from > target && i >= target && i < from) {
                                shift = slot;
                            }
                            c.setTranslationY(shift);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: {
                        if (!active) {
                            return true;
                        }
                        active = false;
                        if (scroll != null) {
                            scroll.requestDisallowInterceptTouchEvent(false);
                        }
                        content.setBackground(null);
                        cell.setScaleX(1f);
                        cell.setScaleY(1f);
                        if (moved && target != from) {
                            commitMove(from, target);
                        } else {
                            // 没挪到别的格子：所有行回原位
                            cell.animate().translationY(0f).setDuration(160).start();
                            for (int i = 0; i < cells.size(); i++) {
                                View c = cells.get(i);
                                if (c != cell) {
                                    c.animate().translationY(0f).setDuration(160).start();
                                }
                            }
                        }
                        return true;
                    }
                    default:
                        return true;
                }
            }
        });
    }

    /** 把第 from 项插到第 to 位并立即落库；列表重建放到触摸分发结束之后。 */
    void commitMove(int from, int to) {
        if (from == to) {
            return;
        }
        try {
            if (kind == 2) {
                if (from < 0 || to < 0 || from >= typeNames.size() || to >= typeNames.size()) {
                    return;
                }
                String name = typeNames.remove(from);
                typeNames.add(to, name);
                Db.get().setCardTypeOrder(new ArrayList<>(typeNames));
            } else {
                if (from < 0 || to < 0 || from >= catIds.size() || to >= catIds.size()) {
                    return;
                }
                Long id = catIds.remove(from);
                catIds.add(to, id);
                Db.get().setCatOrder(kind, new ArrayList<>(catIds));
            }
        } catch (RuntimeException ex) {
            // 数据层出问题时宁可重建列表，也不要把界面拖进崩溃
            android.util.Log.e("CategoryScreen", "drag sort failed", ex);
            committing = false;
            fill();
            act.toast("顺序没保存成功，请再拖一次");
            return;
        }
        committing = true;
        if (listWrap == null) {
            committing = false;
            return;
        }
        listWrap.post(new Runnable() {
            @Override
            public void run() {
                committing = false;
                fill();
                act.refreshTabScreens();
            }
        });
    }

    boolean isSorting() {
        return sorting;
    }

    private View emptyHint(String text) {
        TextView t = Ui.tv(act, text, 13f, Theme.text3);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Theme.dp(30), 0, Theme.dp(30));
        return t;
    }

    // ---------------- 编辑分类 ----------------

    private void editCat(final Cat c) {
        final boolean isNew = c == null;
        final String[] icon = {isNew ? "tag" : c.icon};
        final int[] color = {isNew ? Icons.PALETTE[0] : c.color};

        LinearLayout box = formBox(isNew ? "新建分类" : "编辑分类");

        EditText name = formField("分类名称", isNew ? "" : c.name);
        box.addView(name, formLp(Theme.dp(14)));

        TextView iconLabel = formLabel("图标");
        box.addView(iconLabel);

        final LinearLayout iconGrid = Ui.vbox(act);
        box.addView(iconGrid, formLp(0));
        renderIcons(iconGrid, icon);

        box.addView(formLabel("颜色"));
        final LinearLayout colorRow = Ui.hbox(act);
        box.addView(colorRow, formLp(0));
        renderColors(colorRow, color);

        // 收入分类：可以把这类收入（退款等）回补到预算
        final boolean[] link = {!isNew && c.link};
        if (kind == 1) {
            LinearLayout switchRow = Ui.hbox(act);
            switchRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout texts = Ui.vbox(act);
            texts.setPadding(0, Theme.dp(16), 0, 0);
            texts.addView(Ui.tvM(act, "联动预算", 14f, Theme.text));
            TextView hint = Ui.tv(act,
                    "这类收入（退款 / 报销）会回补到预算：已用可能变成负数，剩余可以超过 100%",
                    10.5f, Theme.text3);
            hint.setLineSpacing(Theme.dpf(3), 1f);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.topMargin = Theme.dp(4);
            texts.addView(hint, hlp);
            switchRow.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Toggle toggle = new Toggle(act);
            toggle.setOn(link[0], false);
            toggle.setOnChange(new Toggle.OnChange() {
                @Override
                public void onChange(boolean value) {
                    link[0] = value;
                }
            });
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    Theme.dp(48), Theme.dp(29));
            tlp.leftMargin = Theme.dp(14);
            switchRow.addView(toggle, tlp);
            box.addView(switchRow);
        }

        TextView save = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(50));
        slp.topMargin = Theme.dp(24);
        box.addView(save, slp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String n = name.getText().toString().trim();
                if (n.length() == 0) {
                    act.toast("请输入分类名称");
                    return;
                }
                if (isNew) {
                    Db.get().addCat(kind, n, icon[0], color[0], link[0]);
                } else {
                    Db.get().updateCat(c.id, n, icon[0], color[0], link[0]);
                }
                act.closeOverlay();
                fill();
                act.refreshTabScreens();
            }
        });

        if (!isNew) {
            TextView del = Ui.textButton(act, "删除分类");
            del.setTextColor(Theme.danger);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(44));
            dlp.topMargin = Theme.dp(6);
            box.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (Db.get().catHasRecords(c.id)) {
                        act.toast("该分类下已有记录，无法删除");
                        return;
                    }
                    act.confirm("删除「" + c.name + "」？", "删除后无法恢复。", "删除", new Runnable() {
                        @Override
                        public void run() {
                            Db.get().deleteCat(c.id);
                            act.closeOverlay();
                            fill();
                            act.refreshTabScreens();
                        }
                    });
                }
            });
        }
        showForm(box);
    }

    private void renderIcons(final LinearLayout grid, final String[] icon) {
        grid.removeAllViews();
        for (int i = 0; i < Icons.ALL.length; i += 6) {
            LinearLayout row = Ui.hbox(act);
            for (int j = 0; j < 6; j++) {
                int idx = i + j;
                if (idx >= Icons.ALL.length) {
                    row.addView(new View(act), new LinearLayout.LayoutParams(0, Theme.dp(44), 1f));
                    continue;
                }
                final String key = Icons.ALL[idx];
                boolean on = key.equals(icon[0]);
                FrameLayout cell = new FrameLayout(act);
                cell.setBackground(on ? Theme.round(Theme.accentSoft, 12f) : null);
                ImageView iv = new ImageView(act);
                iv.setImageResource(Icons.res(key));
                iv.setColorFilter(on ? Theme.accent : Theme.text2);
                cell.addView(iv, new FrameLayout.LayoutParams(
                        Theme.dp(21), Theme.dp(21), Gravity.CENTER));
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        icon[0] = key;
                        renderIcons(grid, icon);
                    }
                });
                Ui.press(cell);
                row.addView(cell, new LinearLayout.LayoutParams(0, Theme.dp(44), 1f));
            }
            grid.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private void renderColors(final LinearLayout row, final int[] color) {
        row.removeAllViews();
        for (int i = 0; i < Icons.PALETTE.length; i++) {
            final int c = Icons.PALETTE[i];
            FrameLayout cell = new FrameLayout(act);
            cell.setBackground(Theme.circle(c));
            if (c == color[0]) {
                ImageView check = new ImageView(act);
                check.setImageResource(R.drawable.ic_check);
                check.setColorFilter(0xFFFFFFFF);
                cell.addView(check, new FrameLayout.LayoutParams(
                        Theme.dp(12), Theme.dp(12), Gravity.CENTER));
            }
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    color[0] = c;
                    renderColors(row, color);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Theme.dp(26), Theme.dp(26));
            lp.rightMargin = Theme.dp(9);
            lp.topMargin = Theme.dp(4);
            row.addView(cell, lp);
        }
    }

    // ---------------- 编辑卡类型 ----------------

    private void editType(final String existing) {
        final boolean isNew = existing == null;
        LinearLayout box = formBox(isNew ? "新建卡类型" : "编辑卡类型");
        final EditText name = formField("卡类型名称", isNew ? "" : existing);
        box.addView(name, formLp(Theme.dp(14)));

        TextView save = Ui.primaryButton(act, "保存");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(50));
        slp.topMargin = Theme.dp(24);
        box.addView(save, slp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String n = name.getText().toString().trim();
                if (n.length() == 0) {
                    act.toast("请输入卡类型名称");
                    return;
                }
                if (isNew) {
                    Db.get().addCardType(n);
                } else if (!n.equals(existing)) {
                    Db.get().renameCardType(existing, n);
                }
                act.closeOverlay();
                fill();
            }
        });

        if (!isNew) {
            TextView del = Ui.textButton(act, "删除卡类型");
            del.setTextColor(Theme.danger);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(44));
            dlp.topMargin = Theme.dp(6);
            box.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (Db.get().cardTypeUsed(existing)) {
                        act.toast("已有福利卡在使用该类型");
                        return;
                    }
                    act.confirm("删除「" + existing + "」？", "删除后无法恢复。", "删除", new Runnable() {
                        @Override
                        public void run() {
                            Db.get().deleteCardType(existing);
                            act.closeOverlay();
                            fill();
                        }
                    });
                }
            });
        }
        showForm(box);
    }

    // ---------------- 表单构件 ----------------

    private LinearLayout formBox(String title) {
        LinearLayout box = Ui.vbox(act);
        box.setBackground(Ui.roundCorners(Theme.card, 24f, 0f));
        Ui.pad(box, 22, 18, 22, 24);
        box.addView(Ui.tvM(act, title, 16.5f, Theme.text));
        return box;
    }

    private TextView formLabel(String text) {
        TextView t = Ui.tv(act, text, 12f, Theme.text2);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(18);
        lp.bottomMargin = Theme.dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout.LayoutParams formLp(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        return lp;
    }

    private EditText formField(String hint, String value) {
        EditText et = new EditText(act);
        et.setHint(hint);
        et.setText(value);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        et.setTextColor(Theme.text);
        et.setHintTextColor(Theme.text3);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setBackground(Theme.round(Theme.card2, 12f));
        et.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
        et.setSingleLine(true);
        return et;
    }

    private void showForm(View content) {
        int maxH = (int) (getResources().getDisplayMetrics().heightPixels * 0.68f);
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout wrap = new FrameLayout(act);
        wrap.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, maxH));
        act.showSheet(wrap);
    }

    @Override
    public boolean onBack() {
        if (sorting) {
            sorting = false;
            updateSortUi();
            fill();
            return true;
        }
        return false;
    }

    @Override
    public void onShow() {
        fill();
    }
}
