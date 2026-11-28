package com.mini.ledger;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

/** 毛玻璃条：对身后的内容做降采样模糊快照，叠加半透明底色。 */
public class GlassView extends View {

    private View source;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();
    private final Rect dst = new Rect();
    private Bitmap bmp;
    private boolean pending;
    private int scale = 6;
    private int radius = 2;

    private final Runnable task = new Runnable() {
        @Override
        public void run() {
            pending = false;
            capture();
        }
    };

    public GlassView(Context c) {
        super(c);
    }

    public void setSource(View v) {
        source = v;
        bmp = null;
        refresh();
    }

    public void refresh() {
        if (pending) {
            return;
        }
        pending = true;
        removeCallbacks(task);
        postDelayed(task, 30);
    }

    /** 立即重算（切换深色模式等场景）。 */
    public void refreshNowBlocking() {
        removeCallbacks(task);
        pending = false;
        capture();
    }

    private void capture() {
        if (source == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        int sw = source.getWidth();
        int sh = source.getHeight();
        if (sw <= 1 || sh <= 1) {
            return;
        }
        try {
            int bw = Math.max(1, sw / scale);
            int bh = Math.max(1, sh / scale);
            Bitmap raw = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(raw);
            c.scale(1f / scale, 1f / scale);
            source.draw(c);

            int[] gLoc = new int[2];
            int[] sLoc = new int[2];
            getLocationInWindow(gLoc);
            source.getLocationInWindow(sLoc);
            int left = (gLoc[0] - sLoc[0]) / scale;
            int top = (gLoc[1] - sLoc[1]) / scale;
            int right = left + Math.max(1, getWidth() / scale);
            int bottom = top + Math.max(1, getHeight() / scale);
            left = Math.max(0, Math.min(bw - 1, left));
            top = Math.max(0, Math.min(bh - 1, top));
            right = Math.max(left + 1, Math.min(bw, right));
            bottom = Math.max(top + 1, Math.min(bh, bottom));

            Blur.blur(raw, radius);
            if (bmp != null) {
                bmp.recycle();
            }
            bmp = raw;
            src.set(left, top, right, bottom);
            dst.set(0, 0, getWidth(), getHeight());
            invalidate();
        } catch (Throwable t) {
            if (bmp != null) {
                bmp.recycle();
            }
            bmp = null;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (bmp != null && !bmp.isRecycled()) {
            canvas.drawBitmap(bmp, src, dst, paint);
        } else {
            canvas.drawColor(Theme.glassTint);
        }
        canvas.drawColor(Theme.glassTint);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            refresh();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        refresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(task);
        if (bmp != null) {
            bmp.recycle();
            bmp = null;
        }
    }
}
