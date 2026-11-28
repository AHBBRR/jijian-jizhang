package com.mini.ledger;

import android.graphics.Bitmap;

/** 轻量模糊：三次滑动窗口盒式模糊逼近高斯，用于毛玻璃底衬。 */
public final class Blur {

    private Blur() {
    }

    public static void blur(Bitmap bmp, int radius) {
        if (radius < 1) {
            return;
        }
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        if (w < 2 || h < 2) {
            return;
        }
        int[] a = new int[w * h];
        int[] b = new int[w * h];
        bmp.getPixels(a, 0, w, 0, 0, w, h);
        boxH(a, b, w, h, radius);
        boxV(b, a, w, h, radius);
        boxH(a, b, w, h, radius);
        boxV(b, a, w, h, radius);
        bmp.setPixels(a, 0, w, 0, 0, w, h);
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static void boxH(int[] in, int[] out, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int sa = 0, sr = 0, sg = 0, sb = 0;
            for (int i = -r; i <= r; i++) {
                int p = in[row + clamp(i, 0, w - 1)];
                sa += p >>> 24;
                sr += (p >> 16) & 0xFF;
                sg += (p >> 8) & 0xFF;
                sb += p & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                out[row + x] = ((sa / div) << 24) | ((sr / div) << 16) | ((sg / div) << 8) | (sb / div);
                int pa = in[row + clamp(x - r, 0, w - 1)];
                int pb = in[row + clamp(x + r + 1, 0, w - 1)];
                sa += (pb >>> 24) - (pa >>> 24);
                sr += ((pb >> 16) & 0xFF) - ((pa >> 16) & 0xFF);
                sg += ((pb >> 8) & 0xFF) - ((pa >> 8) & 0xFF);
                sb += (pb & 0xFF) - (pa & 0xFF);
            }
        }
    }

    private static void boxV(int[] in, int[] out, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int x = 0; x < w; x++) {
            int sa = 0, sr = 0, sg = 0, sb = 0;
            for (int i = -r; i <= r; i++) {
                int p = in[clamp(i, 0, h - 1) * w + x];
                sa += p >>> 24;
                sr += (p >> 16) & 0xFF;
                sg += (p >> 8) & 0xFF;
                sb += p & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = ((sa / div) << 24) | ((sr / div) << 16) | ((sg / div) << 8) | (sb / div);
                int pa = in[clamp(y - r, 0, h - 1) * w + x];
                int pb = in[clamp(y + r + 1, 0, h - 1) * w + x];
                sa += (pb >>> 24) - (pa >>> 24);
                sr += ((pb >> 16) & 0xFF) - ((pa >> 16) & 0xFF);
                sg += ((pb >> 8) & 0xFF) - ((pa >> 8) & 0xFF);
                sb += (pb & 0xFF) - (pa & 0xFF);
            }
        }
    }
}
