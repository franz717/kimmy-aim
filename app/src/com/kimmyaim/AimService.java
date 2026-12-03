package com.kimmyaim;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;

public class AimService extends AccessibilityService {
    private static final float SKILL2_X_PCT = 0.82f;
    private static final float SKILL2_Y_PCT = 0.85f;
    private static final int SCAN_INTERVAL_MS = 400;
    private static final int HOLD_MS = 120;
    private static final int MIN_HPBAR_WIDTH_PX = 120;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!running) return;
            try { tick(); } catch (Throwable ignored) {}
            handler.postDelayed(this, SCAN_INTERVAL_MS);
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        running = true;
        handler.post(loop);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void tick() {
        Bitmap bm = CaptureService.grab();
        if (bm == null) return;

        int W = bm.getWidth(), H = bm.getHeight();
        int sx = (int)(SKILL2_X_PCT * W);
        int sy = (int)(SKILL2_Y_PCT * H);

        int[] px = new int[W * H];
        bm.getPixels(px, 0, W, 0, 0, W, H);

        int y0 = (int)(H * 0.10);
        int y1 = (int)(H * 0.80);
        int x0 = (int)(W * 0.08);
        int x1 = (int)(W * 0.92);

        int[] rowHit = new int[H];
        int[] rowSumX = new int[H];
        int[] rowMinX = new int[H];
        int[] rowMaxX = new int[H];
        for (int i = 0; i < H; i++) { rowMinX[i] = Integer.MAX_VALUE; rowMaxX[i] = -1; }

        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int c = px[y * W + x];
                int r = (c >> 16) & 0xff;
                int g = (c >> 8) & 0xff;
                int b = c & 0xff;
                if (r > 150 && g < 90 && b < 90) {
                    rowHit[y]++;
                    rowSumX[y] += x;
                    if (x < rowMinX[y]) rowMinX[y] = x;
                    if (x > rowMaxX[y]) rowMaxX[y] = x;
                }
            }
        }

        int bestY = -1, bestSpan = 0;
        for (int y = y0; y < y1; y++) {
            if (rowHit[y] < 20) continue;
            int span = rowMaxX[y] - rowMinX[y];
            if (span >= MIN_HPBAR_WIDTH_PX && span > bestSpan) {
                bestSpan = span;
                bestY = y;
            }
        }

        if (bestY < 0) { bm.recycle(); return; }

        int cx = rowSumX[bestY] / Math.max(1, rowHit[bestY]);
        int cy = bestY + 80;
        bm.recycle();

        fire(sx, sy, cx, cy);
    }

    private void fire(int sx, int sy, int tx, int ty) {
        int dx = tx - sx, dy = ty - sy;
        double dist = Math.hypot(dx, dy);
        if (dist < 40) return;
        int drag = 350;
        if (dist > drag) {
            tx = (int)(sx + dx / dist * drag);
            ty = (int)(sy + dy / dist * drag);
        }
        Path p = new Path();
        p.moveTo(sx, sy);
        p.lineTo(tx, ty);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, HOLD_MS);
        GestureDescription gd = new GestureDescription.Builder().addStroke(stroke).build();
        dispatchGesture(gd, null, null);
    }
}
