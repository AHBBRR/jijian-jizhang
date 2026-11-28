package com.mini.ledger;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** 纯 Canvas 绘制的轻量图表，无第三方依赖，动效 360ms。 */
public final class Charts {

    private Charts() {
    }

    // ---------------- 环形占比图 ----------------

    public static class Pie extends View {

        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private long[] vals = new long[0];
        private int[] cols = new int[0];
        private long total;
        private float progress = 1f;
        private ValueAnimator anim;

        public Pie(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeCap(Paint.Cap.BUTT);
        }

        public void setData(long[] v, int[] c) {
            vals = v == null ? new long[0] : v;
            cols = c == null ? new int[0] : c;
            total = 0;
            for (long x : vals) {
                total += x;
            }
            if (anim != null) {
                anim.cancel();
            }
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(380);
            anim.setInterpolator(new DecelerateInterpolator(1.6f));
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    progress = (float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            float size = Math.min(w, h);
            if (size <= 0) {
                return;
            }
            float cx = w / 2f;
            float cy = h / 2f;
            float stroke = Math.min(Theme.dpf(18), size * 0.15f);
            float r = size / 2f - stroke / 2f - Theme.dpf(1);
            oval.set(cx - r, cy - r, cx + r, cy + r);
            ring.setStrokeWidth(stroke);
            ring.setColor(Theme.alpha(Theme.text3, 0.22f));
            canvas.drawCircle(cx, cy, r, ring);
            if (total <= 0) {
                return;
            }
            float start = -90f;
            float gap = 2.2f;
            for (int i = 0; i < vals.length; i++) {
                float full = 360f * vals[i] / (float) total;
                float sweep = full * progress;
                if (sweep > gap + 0.6f) {
                    ring.setColor(cols.length > i ? cols[i] : Theme.accent);
                    canvas.drawArc(oval, start + gap / 2f, sweep - gap, false, ring);
                }
                start += full;
            }
        }
    }

    // ---------------- 任意区间折线（带自定义刻度文字） ----------------

    public static class Series extends View {

        private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Path area = new Path();
        private long[] vals = new long[0];
        private String[] labels = new String[0];
        private long max = 1;
        private float progress = 1f;
        private ValueAnimator anim;

        public Series(Context c) {
            super(c);
            lineP.setStyle(Paint.Style.STROKE);
            lineP.setStrokeWidth(Theme.dpf(2.2f));
            lineP.setStrokeCap(Paint.Cap.ROUND);
            lineP.setStrokeJoin(Paint.Join.ROUND);
            lineP.setColor(Theme.accent);
            fillP.setStyle(Paint.Style.FILL);
            dotP.setStyle(Paint.Style.FILL);
            dotP.setColor(Theme.accent);
            gridP.setStyle(Paint.Style.STROKE);
            gridP.setStrokeWidth(1f);
            gridP.setColor(Theme.alpha(Theme.sep, 0.9f));
            textP.setColor(Theme.text3);
            textP.setTextSize(Theme.sp2px(9));
            textP.setTextAlign(Paint.Align.CENTER);
        }

        public void setData(long[] values, String[] labelList) {
            vals = values == null ? new long[0] : values;
            labels = labelList == null ? new String[0] : labelList;
            max = 1;
            for (long v : vals) {
                if (v > max) {
                    max = v;
                }
            }
            max = (long) (max * 1.18);
            if (anim != null) {
                anim.cancel();
            }
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(380);
            anim.setInterpolator(new DecelerateInterpolator(1.5f));
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    progress = (float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            int n = vals.length;
            if (w <= 0 || h <= 0 || n == 0) {
                return;
            }
            float padL = Theme.dpf(4);
            float padR = Theme.dpf(4);
            float padT = Theme.dpf(12);
            float padB = Theme.dpf(22);
            float plotW = w - padL - padR;
            float plotB = h - padB;
            float plotH = plotB - padT;
            if (plotW <= 0 || plotH <= 0) {
                return;
            }

            for (int i = 0; i <= 2; i++) {
                float y = plotB - plotH * i / 2f;
                canvas.drawLine(padL, y, w - padR, y, gridP);
            }

            path.reset();
            for (int i = 0; i < n; i++) {
                float x = n == 1 ? padL + plotW / 2f : padL + plotW * i / (float) (n - 1);
                float y = plotB - plotH * (vals[i] * progress / (float) max);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            area.set(path);
            float lastX = n == 1 ? padL + plotW / 2f : padL + plotW;
            area.lineTo(lastX, plotB);
            area.lineTo(padL, plotB);
            area.close();
            fillP.setShader(new LinearGradient(0, padT, 0, plotB,
                    Theme.alpha(Theme.accent, 0.26f), Theme.alpha(Theme.accent, 0.0f),
                    Shader.TileMode.CLAMP));
            canvas.drawPath(area, fillP);
            canvas.drawPath(path, lineP);

            // 峰点标记
            int peak = 0;
            for (int i = 1; i < n; i++) {
                if (vals[i] > vals[peak]) {
                    peak = i;
                }
            }
            if (vals[peak] > 0) {
                float px = n == 1 ? padL + plotW / 2f : padL + plotW * peak / (float) (n - 1);
                float py = plotB - plotH * (vals[peak] * progress / (float) max);
                canvas.drawCircle(px, py, Theme.dpf(3.2f), dotP);
            }

            int step = Math.max(1, (int) Math.ceil(n / 5f));
            for (int i = 0; i < n; i += step) {
                if (i >= labels.length) {
                    break;
                }
                float x = n == 1 ? padL + plotW / 2f : padL + plotW * i / (float) (n - 1);
                x = Math.max(Theme.dpf(12), Math.min(w - Theme.dpf(12), x));
                canvas.drawText(labels[i], x, h - Theme.dpf(6), textP);
            }
        }
    }

    // ---------------- 每日折线 ----------------

    public static class Line extends View {

        private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Path area = new Path();
        private long[] data = new long[0];
        private int days = 30;
        private long max = 1;
        private float progress = 1f;
        private ValueAnimator anim;

        public Line(Context c) {
            super(c);
            lineP.setStyle(Paint.Style.STROKE);
            lineP.setStrokeWidth(Theme.dpf(2.2f));
            lineP.setStrokeCap(Paint.Cap.ROUND);
            lineP.setColor(Theme.accent);
            fillP.setStyle(Paint.Style.FILL);
            gridP.setStyle(Paint.Style.STROKE);
            gridP.setStrokeWidth(1f);
            gridP.setColor(Theme.alpha(Theme.sep, 0.9f));
            textP.setColor(Theme.text3);
            textP.setTextSize(Theme.sp2px(9));
            textP.setTextAlign(Paint.Align.CENTER);
        }

        public void setData(long[] values, int dayCount) {
            data = values == null ? new long[0] : values;
            days = Math.max(2, dayCount);
            max = 1;
            for (int i = 1; i < data.length; i++) {
                if (data[i] > max) {
                    max = data[i];
                }
            }
            max = (long) (max * 1.18);
            if (anim != null) {
                anim.cancel();
            }
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(380);
            anim.setInterpolator(new DecelerateInterpolator(1.5f));
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    progress = (float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            float padL = Theme.dpf(2);
            float padR = Theme.dpf(2);
            float padT = Theme.dpf(10);
            float padB = Theme.dpf(22);
            float plotW = w - padL - padR;
            float plotB = h - padB;
            float plotH = plotB - padT;
            if (plotH <= 0) {
                return;
            }

            for (int i = 0; i <= 2; i++) {
                float y = plotB - plotH * i / 2f;
                canvas.drawLine(padL, y, w - padR, y, gridP);
            }

            path.reset();
            float prevX = 0;
            float prevY = 0;
            for (int d = 1; d <= days; d++) {
                long v = d < data.length ? data[d] : 0;
                float x = padL + plotW * (d - 1) / (float) (days - 1);
                float y = plotB - plotH * (v * progress / (float) max);
                if (d == 1) {
                    path.moveTo(x, y);
                } else {
                    float cx1 = prevX + (x - prevX) * 0.45f;
                    float cx2 = x - (x - prevX) * 0.45f;
                    path.cubicTo(cx1, prevY, cx2, y, x, y);
                }
                prevX = x;
                prevY = y;
            }

            area.set(path);
            area.lineTo(prevX, plotB);
            area.lineTo(padL, plotB);
            area.close();
            fillP.setShader(new LinearGradient(0, padT, 0, plotB,
                    Theme.alpha(Theme.accent, 0.26f), Theme.alpha(Theme.accent, 0.0f),
                    Shader.TileMode.CLAMP));
            canvas.drawPath(area, fillP);
            canvas.drawPath(path, lineP);

            for (int d = 1; d <= days; d += 5) {
                float x = padL + plotW * (d - 1) / (float) (days - 1);
                canvas.drawText(String.valueOf(d), x, h - Theme.dpf(6), textP);
            }
        }
    }
}
