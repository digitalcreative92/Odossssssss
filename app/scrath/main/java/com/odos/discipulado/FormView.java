package com.odos.discipulado;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Formato original con campos rellenables superpuestos. Guarda automáticamente. */
class FormView extends ViewGroup {
    interface Listener { void onChanged(); void onQuarter(int q); void onYearTap(); }

    /** Casilla o círculo táctil. */
    static class Mark extends View {
        boolean on;
        final boolean circle;
        final int number;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Mark(Context c, boolean circle, int number) { super(c); this.circle = circle; this.number = number; }
        @Override protected void onDraw(Canvas cv) {
            if (!on) return;
            float w = getWidth(), h = getHeight();
            if (circle) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x661E6FD9);
                cv.drawCircle(w / 2, h / 2, Math.min(w, h) / 2f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w * 0.09f);
                p.setColor(0xFF1E6FD9);
                cv.drawCircle(w / 2, h / 2, Math.min(w, h) / 2f - w * 0.05f, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w * 0.13f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(0xFF0B2A6F);
                cv.drawLine(w * 0.2f, h * 0.2f, w * 0.8f, h * 0.8f, p);
                cv.drawLine(w * 0.8f, h * 0.2f, w * 0.2f, h * 0.8f, p);
            }
        }
    }

    private final FormModel model;
    private final Listener listener;
    private final List<float[]> rects = new ArrayList<>();
    private final List<View> kids = new ArrayList<>();
    private final Mark[] circleViews;
    private TextView yearView;
    private float scale = 1f;
    private boolean loading = true;

    FormView(Context c, FormModel m, Listener l) {
        super(c);
        model = m;
        listener = l;
        ImageView bg = new ImageView(c);
        bg.setScaleType(ImageView.ScaleType.FIT_XY);
        try {
            InputStream in = c.getAssets().open(m.file);
            Bitmap b = BitmapFactory.decodeStream(in);
            in.close();
            bg.setImageBitmap(b);
        } catch (Exception ignored) { }
        add(bg, new float[]{0, 0, m.w, m.h});

        for (int i = 0; i < m.fields.size(); i++) {
            final int idx = i;
            FormModel.Field f = m.fields.get(i);
            if (f.t.equals("check")) {
                final Mark mk = new Mark(c, false, 0);
                mk.on = m.check[i];
                mk.setOnClickListener(new OnClickListener() {
                    @Override public void onClick(View v) {
                        mk.on = !mk.on;
                        model.check[idx] = mk.on;
                        mk.invalidate();
                        changed();
                    }
                });
                add(mk, new float[]{f.x, f.y, f.w, f.h});
            } else {
                EditText et = new EditText(c);
                et.setSingleLine(true);
                et.setIncludeFontPadding(false);
                et.setPadding(2, 0, 2, 0);
                et.setMinHeight(0);
                et.setMinimumHeight(0);
                et.setGravity(Gravity.BOTTOM | Gravity.LEFT);
                et.setTextColor(0xFF0B2A6F);
                et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                GradientDrawable gd = new GradientDrawable();
                gd.setColor(0x121E6FD9);
                gd.setCornerRadius(4);
                et.setBackground(gd);
                et.setText(m.text[i]);
                et.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int a, int b, int c2) { }
                    @Override public void onTextChanged(CharSequence s, int a, int b, int c2) { }
                    @Override public void afterTextChanged(Editable s) {
                        if (loading) return;
                        model.text[idx] = s.toString();
                        changed();
                    }
                });
                add(et, new float[]{f.x, f.y - 17f, f.w, 17f});
            }
        }
        circleViews = new Mark[m.circles.length];
        for (int i = 0; i < m.circles.length; i++) {
            final int q = i + 1;
            Mark mk = new Mark(c, true, q);
            mk.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { listener.onQuarter(model.quarter == q ? 0 : q); }
            });
            circleViews[i] = mk;
            float[] cr = m.circles[i];
            add(mk, new float[]{cr[0] - cr[2], cr[1] - cr[2], cr[2] * 2, cr[2] * 2});
        }
        yearView = new TextView(c);
        yearView.setGravity(Gravity.CENTER);
        yearView.setTextColor(0xFF000000);
        yearView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        yearView.setIncludeFontPadding(false);
        yearView.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { listener.onYearTap(); }
        });
        float[] yr = m.yearRect;
        add(yearView, new float[]{yr[0] - 4, yr[1] - 3, (yr[2] - yr[0]) + 8, (yr[3] - yr[1]) + 6});
        loading = false;
        refreshSelection();
    }

    private void add(View v, float[] r) {
        addView(v);
        kids.add(v);
        rects.add(r);
    }

    private void changed() {
        model.save(getContext());
        listener.onChanged();
    }

    void refreshSelection() {
        for (int i = 0; i < circleViews.length; i++) {
            circleViews[i].on = model.quarter == i + 1;
            circleViews[i].invalidate();
        }
        yearView.setText(model.year > 0 ? String.valueOf(model.year) : "");
        float[] yr = model.yearRect;
        yearView.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(8f, (yr[3] - yr[1]) * 0.8f * (scale == 0 ? 1 : scale)));
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        scale = w / model.w;
        int h = Math.round(model.h * scale);
        for (int i = 0; i < kids.size(); i++) {
            float[] r = rects.get(i);
            View v = kids.get(i);
            v.measure(MeasureSpec.makeMeasureSpec(Math.round(r[2] * scale), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(r[3] * scale), MeasureSpec.EXACTLY));
            if (v instanceof EditText) ((EditText) v).setTextSize(TypedValue.COMPLEX_UNIT_PX, 10.5f * scale);
        }
        float[] yr = model.yearRect;
        yearView.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(8f, (yr[3] - yr[1]) * 0.8f * scale));
        setMeasuredDimension(w, h);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < kids.size(); i++) {
            float[] rc = rects.get(i);
            View v = kids.get(i);
            int x = Math.round(rc[0] * scale), y = Math.round(rc[1] * scale);
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        }
    }
}
