package com.mini.ledger;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** 滑动删除容器：内容跟手位移，越过阈值触发二次确认。默认左滑，也可左右都能滑。 */
public class SwipeRow extends FrameLayout {

    public interface OnSwipeDelete {
        void onDelete();
    }

    private final View content;
    private final TextView actionEnd;
    private final TextView actionStart;
    private final int reveal;
    private float downX;
    private float downY;
    private float baseTrans;
    private boolean dragging;
    private OnSwipeDelete callback;

    public SwipeRow(Context c, View inner) {
        this(c, inner, false);
    }

    /** bothWays 为 true 时，左滑和右滑都能露出删除按钮（照顾不同习惯）。 */
    public SwipeRow(Context c, View inner, boolean bothWays) {
        super(c);
        setClipChildren(true);
        reveal = Theme.dp(84);

        actionEnd = action(c, Gravity.END);
        addView(actionEnd, actionLp(Gravity.END));
        if (bothWays) {
            actionStart = action(c, Gravity.START);
            addView(actionStart, actionLp(Gravity.START));
            actionStart.setVisibility(INVISIBLE);
        } else {
            actionStart = null;
        }
        actionEnd.setVisibility(INVISIBLE);

        content = inner;
        if (content.getBackground() == null) {
            content.setBackgroundColor(Theme.card);
        }
        addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        // 让删除按钮的高度跟随整行（wrap_content 父容器下 MATCH_PARENT 不会自动撑满）
        addOnLayoutChangeListener(new OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b,
                                       int ol, int ot, int or, int ob) {
                int h = (b - t) - Theme.dp(3) - Theme.dp(3);
                if (h <= 0) {
                    return;
                }
                syncHeight(actionEnd, h);
                syncHeight(actionStart, h);
            }
        });
    }

    private void syncHeight(View v, int h) {
        if (v == null) {
            return;
        }
        LayoutParams lp = (LayoutParams) v.getLayoutParams();
        if (lp.height != h) {
            lp.height = h;
            v.setLayoutParams(lp);
        }
    }

    private TextView action(Context c, final int gravity) {
        TextView t = Ui.tvM(c, "删除", 13f, 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Theme.round(Theme.danger, 12f));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fire();
            }
        });
        return t;
    }

    private LayoutParams actionLp(int gravity) {
        LayoutParams lp = new LayoutParams(reveal, LayoutParams.MATCH_PARENT, gravity);
        if (gravity == Gravity.END) {
            lp.rightMargin = Theme.dp(14);
        } else {
            lp.leftMargin = Theme.dp(14);
        }
        lp.topMargin = Theme.dp(3);
        lp.bottomMargin = Theme.dp(3);
        return lp;
    }

    public void setOnSwipeDelete(OnSwipeDelete cb) {
        callback = cb;
    }

    private void fire() {
        if (callback != null) {
            callback.onDelete();
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX();
                downY = e.getRawY();
                baseTrans = content.getTranslationX();
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getRawX() - downX;
                float dy = e.getRawY() - downY;
                if (!dragging && Math.abs(dx) > Theme.dpf(8) && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    dragging = true;
                    requestDisallowInterceptTouchEvent(true);
                }
                break;
            }
            default:
                break;
        }
        return dragging;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getRawX() - downX;
                float t = baseTrans + dx;
                float cap = reveal * 1.25f;
                if (t > cap) {
                    t = cap;
                }
                if (t < -cap) {
                    t = -cap;
                }
                if (t > 0 && actionStart == null) {
                    t = 0;
                }
                content.setTranslationX(t);
                applyAction(t);
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                float t = content.getTranslationX();
                hideActions();
                if (Math.abs(t) > reveal * 0.55f) {
                    content.animate().translationX(0).setDuration(180).start();
                    fire();
                } else {
                    content.animate().translationX(0).setDuration(180).start();
                }
                dragging = false;
                break;
            }
            default:
                break;
        }
        return true;
    }

    private void applyAction(float t) {
        actionEnd.setVisibility(t < 0 ? VISIBLE : INVISIBLE);
        if (actionStart != null) {
            actionStart.setVisibility(t > 0 ? VISIBLE : INVISIBLE);
        }
    }

    private void hideActions() {
        actionEnd.setVisibility(INVISIBLE);
        if (actionStart != null) {
            actionStart.setVisibility(INVISIBLE);
        }
    }
}
