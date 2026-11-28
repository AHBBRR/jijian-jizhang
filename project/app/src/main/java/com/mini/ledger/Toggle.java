package com.mini.ledger;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** iOS 风格开关。 */
public class Toggle extends View {

    public interface OnChange {
        void onChange(boolean value);
    }

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private boolean on;
    private float pos;
    private OnChange listener;
    private ValueAnimator anim;

    public Toggle(Context c) {
        super(c);
        knob.setColor(0xFFFFFFFF);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                setOn(!on, true);
                if (listener != null) {
                    listener.onChange(on);
                }
            }
        });
    }

    public void setOnChange(OnChange l) {
        listener = l;
    }

    public boolean isOn() {
        return on;
    }

    public void setOn(boolean value, boolean animate) {
        on = value;
        if (anim != null) {
            anim.cancel();
        }
        if (!animate) {
            pos = value ? 1f : 0f;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(pos, value ? 1f : 0f);
        anim.setDuration(190);
        anim.setInterpolator(new DecelerateInterpolator(1.8f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                pos = (float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(Theme.dp(48), Theme.dp(29));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float r = h / 2f;
        track.setColor(Theme.mix(Theme.sep, Theme.accent, pos));
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, r, r, track);
        float kx = r + (w - h) * pos;
        canvas.drawCircle(kx, r, r - Theme.dpf(2.5f), knob);
    }
}
