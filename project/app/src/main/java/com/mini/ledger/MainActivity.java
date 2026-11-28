package com.mini.ledger;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class MainActivity extends Activity {

    private static final int REQ_IMPORT = 1001;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ArrayList<Screen> stack = new ArrayList<>();

    private FrameLayout root;
    private FrameLayout content;
    private FrameLayout overlay;
    private TabBar tabBar;

    private HomeScreen home;
    private CardsScreen cards;
    private StatsScreen stats;
    private Screen currentTab;

    private View scrim;
    private View panel;
    private boolean panelBottom = true;
    private View bar;
    private Runnable hideBarTask;

    /** Tab 栏显隐由这三个状态共同决定，任何一处变化都重新算一次，避免残留「消失」。 */
    private boolean keyboardUp;
    private boolean panelOpen;
    private boolean tabsShown = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.init(this);
        Theme.apply(this);

        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Theme.bg));
        w.setStatusBarColor(Theme.bg);
        w.setNavigationBarColor(Theme.bg);
        int vis = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        if (!Theme.dark) {
            vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        w.getDecorView().setSystemUiVisibility(vis);

        Db.get(this).seedIfEmpty();

        root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg);

        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        tabBar = new TabBar(this, tabHeight(), Theme.dp(56));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, tabHeight());
        tlp.gravity = Gravity.BOTTOM;
        root.addView(tabBar, tlp);
        tabBar.setSource(content);
        tabBar.setListener(new TabBar.Listener() {
            @Override
            public void onTab(int index) {
                showTab(index, true);
            }
        });

        overlay = new FrameLayout(this);
        root.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        showTab(0, false);

        // 键盘状态统一在 Activity 层监听：无论当前在哪一页，键盘收起后 Tab 栏都能回来
        root.getViewTreeObserver().addOnGlobalLayoutListener(
                new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        int screenH = getResources().getDisplayMetrics().heightPixels;
                        int visible = root.getHeight();
                        boolean kb = visible > 0 && visible < screenH * 0.82f;
                        if (kb != keyboardUp) {
                            keyboardUp = kb;
                            syncTabs();
                        }
                    }
                });
    }

    // ---------------- 布局尺寸 ----------------

    public int navHeight() {
        int id = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        int h = id > 0 ? getResources().getDimensionPixelSize(id) : Theme.dp(24);
        return Math.max(Theme.dp(16), h);
    }

    public int tabHeight() {
        return Theme.dp(56) + navHeight();
    }

    /**
     * 唯一的 Tab 栏显隐入口：二级页面 / 键盘 / 首页下拉明细任一在场时收起。
     * 状态来自字段而不是视图当前值，因此不会因为动画交错而卡在「已收起」。
     */
    private void syncTabs() {
        boolean show = stack.isEmpty() && !keyboardUp && !panelOpen;
        if (show == tabsShown) {
            return;
        }
        tabsShown = show;
        tabBar.animate().cancel();
        tabBar.animate().translationY(show ? 0f : tabHeight()).alpha(show ? 1f : 0f)
                .setDuration(180).start();
    }

    /** 首页下拉明细展开 / 收起时通知，其它页面不需要关心 Tab 栏。 */
    public void setPanelOpen(boolean open) {
        if (panelOpen == open) {
            return;
        }
        panelOpen = open;
        syncTabs();
    }

    public static int dp(float v) {
        return Theme.dp(v);
    }

    // ---------------- 页面导航 ----------------

    private Screen screenFor(int index) {
        if (index == 1) {
            if (cards == null) {
                cards = new CardsScreen(this);
            }
            return cards;
        }
        if (index == 2) {
            if (stats == null) {
                stats = new StatsScreen(this);
            }
            return stats;
        }
        if (home == null) {
            home = new HomeScreen(this);
        }
        return home;
    }

    public void showTab(int index, boolean animate) {
        Screen next = screenFor(index);
        tabBar.setSelected(index);
        // 离开记账页时把键盘收掉，避免键盘挂在已移除的输入框上、导致底部栏一直让位
        if (index != 0) {
            hideKeyboard();
        }
        if (next == currentTab) {
            syncTabs();
            return;
        }
        final Screen old = currentTab;
        currentTab = next;
        if (next.getParent() == null) {
            content.addView(next, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        next.setAlpha(animate ? 0f : 1f);
        next.setTranslationX(animate ? Theme.dpf(12) : 0f);
        next.animate().alpha(1f).translationX(0f).setDuration(animate ? 210 : 0)
                .setInterpolator(new DecelerateInterpolator(1.4f)).start();
        if (old != null && old != next) {
            old.animate().alpha(0f).translationX(-Theme.dpf(10)).setDuration(animate ? 170 : 0)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (old != currentTab) {
                                content.removeView(old);
                            }
                        }
                    }).start();
        }
        next.onShow();
        syncTabs();
    }

    public void push(final Screen s) {
        Screen top = stack.isEmpty() ? currentTab : stack.get(stack.size() - 1);
        stack.add(s);
        if (s.getParent() == null) {
            content.addView(s, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        s.setTranslationX(getResources().getDisplayMetrics().widthPixels);
        s.animate().translationX(0f).setDuration(290)
                .setInterpolator(new DecelerateInterpolator(1.5f)).start();
        if (top != null) {
            top.animate().translationX(-Theme.dpf(34)).alpha(0.86f).setDuration(290)
                    .setInterpolator(new DecelerateInterpolator(1.5f)).start();
        }
        syncTabs();
        s.onShow();
    }

    public void pop() {
        if (stack.isEmpty()) {
            return;
        }
        hideKeyboard();
        Screen top = stack.remove(stack.size() - 1);
        final Screen below = stack.isEmpty() ? currentTab : stack.get(stack.size() - 1);
        top.animate().translationX(getResources().getDisplayMetrics().widthPixels)
                .alpha(0.9f).setDuration(240)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        content.removeView(top);
                    }
                }).start();
        if (below != null) {
            below.animate().translationX(0f).alpha(1f).setDuration(240)
                    .setInterpolator(new DecelerateInterpolator(1.4f)).start();
            below.refresh();
        }
        syncTabs();
    }

    public Screen topScreen() {
        return stack.isEmpty() ? currentTab : stack.get(stack.size() - 1);
    }

    public boolean hasOverlay() {
        return panel != null;
    }

    public void refreshTabScreens() {
        if (home != null) {
            home.refresh();
        }
        if (cards != null) {
            cards.refresh();
        }
        if (stats != null) {
            stats.refresh();
        }
    }

    @Override
    public void onBackPressed() {
        if (panel != null) {
            closeOverlay();
            return;
        }
        Screen top = topScreen();
        if (top != null && top.onBack()) {
            return;
        }
        if (!stack.isEmpty()) {
            pop();
            return;
        }
        if (tabBar.selected() != 0) {
            showTab(0, true);
            return;
        }
        super.onBackPressed();
    }

    // ---------------- 键盘 ----------------

    public void showKeyboard(final View v) {
        v.requestFocus();
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        }, 240);
    }

    public void hideKeyboard() {
        View v = getCurrentFocus();
        if (v == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
    }

    // ---------------- 轻提示 ----------------

    public void toast(String msg) {
        showBar(msg, null, null);
    }

    public void toastUndo(String msg, final Runnable undo) {
        showBar(msg, "撤销", undo);
    }

    private void showBar(String msg, String actionText, final Runnable action) {
        if (hideBarTask != null) {
            ui.removeCallbacks(hideBarTask);
            hideBarTask = null;
        }
        if (bar != null) {
            overlay.removeView(bar);
            bar = null;
        }
        final LinearLayout pill = Ui.hbox(this);
        pill.setBackground(Theme.round(Theme.dark ? 0xFF2C2C31 : 0xF01C1C1E, 22f));
        pill.setElevation(Theme.dpf(8));
        pill.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(pill, 16, 10, 16, 10);
        pill.setClickable(true);

        TextView t = Ui.tv(this, msg, 13.5f, 0xFFFFFFFF);
        pill.addView(t);
        if (actionText != null) {
            TextView a = Ui.tvM(this, actionText, 13.5f, 0xFF8FB4FF);
            LinearLayout.LayoutParams lp = Ui.llp(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Theme.dp(18);
            pill.addView(a, lp);
            a.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (action != null) {
                        action.run();
                    }
                    hideBarNow();
                }
            });
            Ui.press(a);
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = (stack.isEmpty() ? tabHeight() : navHeight()) + Theme.dp(16);
        overlay.addView(pill, lp);
        pill.setAlpha(0f);
        pill.setTranslationY(Theme.dpf(14));
        pill.animate().alpha(1f).translationY(0f).setDuration(200)
                .setInterpolator(new DecelerateInterpolator(1.4f)).start();

        bar = pill;
        hideBarTask = new Runnable() {
            @Override
            public void run() {
                hideBarNow();
            }
        };
        ui.postDelayed(hideBarTask, actionText != null ? 2200 : 1500);
    }

    private void hideBarNow() {
        if (bar == null) {
            return;
        }
        final View b = bar;
        bar = null;
        b.animate().alpha(0f).translationY(Theme.dpf(10)).setDuration(170)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        overlay.removeView(b);
                    }
                }).start();
    }

    // ---------------- 浮层：底部面板 / 弹窗 ----------------

    public void showSheet(View panelView) {
        openOverlay(panelView, true);
    }

    public void showDialog(View card) {
        openOverlay(card, false);
    }

    private void openOverlay(View contentView, boolean bottom) {
        closeOverlayNow();
        panelBottom = bottom;
        scrim = new View(this);
        scrim.setBackgroundColor(0x55000000);
        scrim.setClickable(true);
        scrim.setAlpha(0f);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeOverlay();
            }
        });
        overlay.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scrim.animate().alpha(1f).setDuration(210).start();

        panel = contentView;
        panel.setClickable(true);
        FrameLayout.LayoutParams lp = bottom
                ? new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
                : new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        overlay.addView(panel, lp);

        if (bottom) {
            panel.setTranslationY(Theme.dpf(420));
            panel.animate().translationY(0f).setDuration(290)
                    .setInterpolator(new DecelerateInterpolator(1.5f)).start();
        } else {
            panel.setScaleX(0.93f);
            panel.setScaleY(0.93f);
            panel.setAlpha(0f);
            panel.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(215)
                    .setInterpolator(new DecelerateInterpolator(1.5f)).start();
        }
    }

    public void closeOverlay() {
        final View p = panel;
        final View s = scrim;
        panel = null;
        scrim = null;
        if (p != null) {
            if (panelBottom) {
                p.animate().translationY(Theme.dpf(420)).setDuration(230)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                overlay.removeView(p);
                            }
                        }).start();
            } else {
                p.animate().alpha(0f).scaleX(0.96f).scaleY(0.96f).setDuration(170)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                overlay.removeView(p);
                            }
                        }).start();
            }
        }
        if (s != null) {
            s.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                @Override
                public void run() {
                    overlay.removeView(s);
                }
            }).start();
        }
    }

    private void closeOverlayNow() {
        if (panel != null) {
            overlay.removeView(panel);
            panel = null;
        }
        if (scrim != null) {
            overlay.removeView(scrim);
            scrim = null;
        }
    }

    public void confirm(String title, String msg, String okText, final Runnable onOk) {
        LinearLayout box = Ui.vbox(this);
        box.setBackground(Theme.round(Theme.card, 20f));
        Ui.pad(box, 22, 20, 22, 12);

        TextView t = Ui.tvM(this, title, 16.5f, Theme.text);
        box.addView(t);
        if (msg != null && msg.length() > 0) {
            TextView m = Ui.tv(this, msg, 14f, Theme.text2);
            m.setLineSpacing(Theme.dpf(4), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Theme.dp(8);
            box.addView(m, lp);
        }
        LinearLayout row = Ui.hbox(this);
        row.setGravity(Gravity.END);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Theme.dp(14);
        box.addView(row, rlp);

        TextView cancel = Ui.textButton(this, "取消");
        cancel.setTextColor(Theme.text2);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeOverlay();
            }
        });
        row.addView(cancel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(44)));

        TextView ok = Ui.textButton(this, okText == null ? "确定" : okText);
        ok.setTextColor(Theme.danger);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeOverlay();
                if (onOk != null) {
                    onOk.run();
                }
            }
        });
        row.addView(ok, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(44)));

        int width = Math.min(Theme.dp(320), (int) (getResources().getDisplayMetrics().widthPixels * 0.84f));
        box.setMinimumWidth(width);
        showDialog(box);
    }

    public void alert(String title, String msg) {
        LinearLayout box = Ui.vbox(this);
        box.setBackground(Theme.round(Theme.card, 20f));
        Ui.pad(box, 22, 20, 22, 12);
        box.addView(Ui.tvM(this, title, 16.5f, Theme.text));
        TextView m = Ui.tv(this, msg, 14f, Theme.text2);
        m.setLineSpacing(Theme.dpf(4), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(8);
        box.addView(m, lp);
        TextView ok = Ui.textButton(this, "好");
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeOverlay();
            }
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(44));
        olp.topMargin = Theme.dp(8);
        box.addView(ok, olp);
        box.setMinimumWidth(Math.min(Theme.dp(320),
                (int) (getResources().getDisplayMetrics().widthPixels * 0.84f)));
        showDialog(box);
    }

    // ---------------- 数据导出 / 导入 ----------------

    public void exportCsv() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    String text = CsvUtil.exportText();
                    String name = "极简记账_" + TimeUtil.stamp() + ".csv";
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                    v.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                    v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    if (uri == null) {
                        err = "无法创建文件";
                    } else {
                        OutputStream os = getContentResolver().openOutputStream(uri);
                        if (os != null) {
                            os.write(text.getBytes(StandardCharsets.UTF_8));
                            os.close();
                        }
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String error = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (error == null) {
                            toast("已导出到「下载」");
                        } else {
                            alert("导出失败", String.valueOf(error));
                        }
                    }
                });
            }
        }).start();
    }

    public void startImport() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel"});
        try {
            startActivityForResult(i, REQ_IMPORT);
        } catch (Exception e) {
            alert("无法打开文件选择器", String.valueOf(e.getMessage()));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMPORT || resultCode != RESULT_OK || data == null) {
            return;
        }
        final Uri uri = data.getData();
        if (uri == null) {
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                int[] counts = new int[0];
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                    br.close();
                    counts = CsvUtil.importText(sb.toString());
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String error = err;
                final int[] c = counts;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (error != null) {
                            alert("导入失败", String.valueOf(error));
                            return;
                        }
                        toast("已导入 " + c[0] + " 条记账、" + c[1] + " 条卡流水");
                        refreshTabScreens();
                    }
                });
            }
        }).start();
    }
}
