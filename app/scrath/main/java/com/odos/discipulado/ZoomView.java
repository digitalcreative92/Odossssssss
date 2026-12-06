package com.odos.discipulado;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/** Muestra una página con zoom por pellizco, desplazamiento y deslizar para cambiar de página. */
class ZoomView extends View {
    interface Listener { void onSwipe(int dir); }

    private Bitmap bmp;
    private final Matrix m = new Matrix();
    private final float[] v = new float[9];
    private float base = 1f;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final ScaleGestureDetector sg;
    private final GestureDetector gd;
    private Listener listener;

    ZoomView(Context c) {
        super(c);
        sg = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                float cur = cur();
                float f = d.getScaleFactor();
                float target = Math.max(base, Math.min(base * 6f, cur * f));
                f = target / cur;
                m.postScale(f, f, d.getFocusX(), d.getFocusY());
                clamp();
                invalidate();
                return true;
            }
        });
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (zoomed() && !sg.isInProgress()) { m.postTranslate(-dx, -dy); clamp(); invalidate(); }
                return true;
            }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (!zoomed() && Math.abs(vx) > 900 && Math.abs(vx) > Math.abs(vy) && listener != null) {
                    listener.onSwipe(vx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (zoomed()) { fit(); }
                else { float f = 2.5f; m.postScale(f, f, e.getX(), e.getY()); clamp(); }
                invalidate();
                return true;
            }
        });
    }

    void setListener(Listener l) { listener = l; }

    void setBitmap(Bitmap b) {
        bmp = b;
        fit();
        invalidate();
    }

    private float cur() { m.getValues(v); return v[Matrix.MSCALE_X]; }
    private boolean zoomed() { return cur() > base * 1.05f; }

    private void fit() {
        if (bmp == null || getWidth() == 0 || getHeight() == 0) return;
        base = Math.min(getWidth() / (float) bmp.getWidth(), getHeight() / (float) bmp.getHeight());
        m.reset();
        m.postScale(base, base);
        m.postTranslate((getWidth() - bmp.getWidth() * base) / 2f, (getHeight() - bmp.getHeight() * base) / 2f);
    }

    private void clamp() {
        if (bmp == null) return;
        RectF r = new RectF(0, 0, bmp.getWidth(), bmp.getHeight());
        m.mapRect(r);
        float dx = 0, dy = 0;
        if (r.width() <= getWidth()) dx = (getWidth() - r.width()) / 2f - r.left;
        else if (r.left > 0) dx = -r.left;
        else if (r.right < getWidth()) dx = getWidth() - r.right;
        if (r.height() <= getHeight()) dy = (getHeight() - r.height()) / 2f - r.top;
        else if (r.top > 0) dy = -r.top;
        else if (r.bottom < getHeight()) dy = getHeight() - r.bottom;
        m.postTranslate(dx, dy);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        fit();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (bmp != null) canvas.drawBitmap(bmp, m, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        sg.onTouchEvent(e);
        gd.onTouchEvent(e);
        return true;
    }
}
