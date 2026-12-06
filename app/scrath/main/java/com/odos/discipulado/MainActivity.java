package com.odos.discipulado;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {

    static final String CREATOR = "Oscar Roberto Osorio Garcia";
    static final String EMAIL = "digitalcreative92@gmail.com";
    static final String PHONE = "937-169-4092";
    static final String PHONE_INTL = "529371694092";
    static final String[] ROLES = {"Miembro", "Hijo espiritual", "Padre espiritual", "Asistente", "Líder", "Supervisor", "Ministro", "Pastor"};
    static final String[] ROLE_ICONS = {"person", "sprout", "people2", "clipboard", "flag", "shield", "book", "crown"};
    static final int[] ROLE_COLORS = {0xFFF5B800, 0xFF2E9E4F, 0xFF1E78D6, 0xFF7E57C2, 0xFFD9453D, 0xFF1AA3C8, 0xFF1FA463, 0xFFEF7D1A};
    static final int REQ_RESTORE = 77;
    static final int ROYAL = 0xFF2540C8;

    abstract class Screen {
        abstract View build();
        void onLeave() { }
        boolean tab() { return false; }
    }

    private final ArrayList<Screen> stack = new ArrayList<>();
    private FrameLayout root;
    private JSONObject content;
    private final HashMap<String, Bitmap> iconCache = new HashMap<>();

    // ------------------------------------------------------------------ ciclo de vida

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.load(this);
        root = new FrameLayout(this);
        setContentView(root);
        try { content = new JSONObject(FormModel.readAsset(this, "content.json")); } catch (Exception e) { content = new JSONObject(); }
        push(new Splash());
    }

    @Override public void onBackPressed() {
        Screen top = stack.get(stack.size() - 1);
        if (stack.size() > 1) pop();
        else if (top.tab() && !(top instanceof Menu)) replaceAll(new Menu());
        else finish();
    }

    @Override protected void onPause() {
        super.onPause();
        if (!stack.isEmpty()) stack.get(stack.size() - 1).onLeave();
    }

    void push(Screen s) { stack.add(s); show(); }
    void pop() { if (stack.size() > 1) { stack.remove(stack.size() - 1).onLeave(); show(); } }
    void replaceAll(Screen s) { stack.clear(); stack.add(s); show(); }

    void show() {
        setStatus(Theme.background());
        root.removeAllViews();
        root.setBackgroundColor(Theme.background());
        root.addView(stack.get(stack.size() - 1).build(), new FrameLayout.LayoutParams(-1, -1));
    }

    void setStatus(int color) {
        getWindow().setStatusBarColor(color);
        int f = getWindow().getDecorView().getSystemUiVisibility();
        if (Theme.lightColor(color)) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        getWindow().getDecorView().setSystemUiVisibility(f);
    }

    // ------------------------------------------------------------------ utilidades de interfaz

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    TextView tv(String s, float sp, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * Theme.scale());
        t.setTypeface(Theme.typeface(bold));
        t.setTextColor(color);
        return t;
    }

    GradientDrawable rr(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    GradientDrawable outline(int fill, int stroke, int radiusDp) {
        GradientDrawable g = rr(fill, radiusDp);
        g.setStroke(dp(2), stroke);
        return g;
    }

    GradientDrawable grad(int c1, int c2, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    ImageView icon(String name, int sizeDp, int tint) {
        Bitmap b = iconCache.get(name);
        if (b == null) { b = asset("icons/" + name + ".png"); iconCache.put(name, b); }
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(b);
        iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    /** Círculo o cuadro redondeado de color con un icono dentro. */
    View iconBox(String name, int boxDp, int bg, int tint, boolean circle) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(circle ? oval(bg) : rr(bg, 14));
        ImageView iv = icon(name, boxDp * 55 / 100, tint);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(boxDp * 55 / 100), dp(boxDp * 55 / 100));
        p.gravity = Gravity.CENTER;
        f.addView(iv, p);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(boxDp), dp(boxDp)));
        return f;
    }

    Button btn(String s, int color, View.OnClickListener l) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(s);
        b.setTextColor(Theme.onColor(color));
        b.setBackground(grad(color, color, 14));
        b.setTypeface(Theme.typeface(true));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * Theme.scale());
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        b.setOnClickListener(l);
        return b;
    }

    /** Botón con icono. filled: relleno de color; si no, contorno. */
    LinearLayout iconBtn(String ic, String text, int color, boolean filled, View.OnClickListener l) {
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(13), dp(14), dp(13));
        int fg = filled ? Theme.onColor(color) : color;
        b.setBackground(filled ? rr(color, 14) : outline(Theme.card(), color, 14));
        b.addView(icon(ic, 22, fg));
        TextView t = tv(text, 15, true, fg);
        t.setPadding(dp(8), 0, 0, 0);
        b.addView(t);
        b.setOnClickListener(l);
        return b;
    }

    TextView chip(String s, boolean sel, View.OnClickListener l) {
        TextView t = tv(s, 14, sel, sel ? Theme.onColor(Theme.accent()) : Theme.fg());
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        t.setBackground(sel ? rr(Theme.accent(), 20) : outline(Theme.card(), Theme.line(), 20));
        t.setOnClickListener(l);
        return t;
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout.LayoutParams wlp(float weight, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout vbox() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout hbox() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }

    LinearLayout card() {
        LinearLayout c = vbox();
        c.setBackground(outline(Theme.card(), Theme.line(), 16));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        return c;
    }

    /** Barra de progreso redondeada. */
    View bar(float frac, int color) {
        LinearLayout track = hbox();
        track.setBackground(rr(Theme.tint(color, 0.18f), 8));
        View fill = new View(this);
        fill.setBackground(grad(color, Theme.tint(color, 0.75f), 8));
        float f = Math.max(0f, Math.min(1f, frac));
        track.addView(fill, new LinearLayout.LayoutParams(0, -1, f));
        View rest = new View(this);
        track.addView(rest, new LinearLayout.LayoutParams(0, -1, 1f - f));
        track.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(12)));
        return track;
    }

    /** Pantalla secundaria con barra superior de color y contenido desplazable. */
    View page(String title, int color, View body) {
        setStatus(color);
        LinearLayout col = vbox();
        col.setBackgroundColor(Theme.background());
        LinearLayout bar = hbox();
        bar.setBackgroundColor(color);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int on = Theme.onColor(color);
        if (stack.size() > 1) {
            FrameLayout back = new FrameLayout(this);
            ImageView bi = icon("back", 24, on);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(bi, bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
        } else {
            bar.setPadding(dp(16), 0, 0, 0);
        }
        TextView t = tv(title, 19, true, on);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(56)));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        if (body.getParent() == null) sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        return col;
    }

    LinearLayout padded() {
        LinearLayout l = vbox();
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        return l;
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    Bitmap asset(String path) {
        if (path.startsWith("icons/")) return Pak.get(this, "icons", path.substring(6));
        if (path.startsWith("docs/")) { String[] q = path.split("/"); return Pak.get(this, q[1], q[2]); }
        try (InputStream in = getAssets().open(path)) { return BitmapFactory.decodeStream(in); } catch (Exception | OutOfMemoryError e) { return null; }
    }

    ImageView logo(int heightDp) {
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(asset("img/logo.png"));
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(heightDp)));
        return iv;
    }

    TextView link(String s, View.OnClickListener l) {
        TextView t = tv(s, 15, true, Theme.accent());
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        t.setPadding(0, dp(4), 0, dp(4));
        t.setOnClickListener(l);
        return t;
    }

    /** Pantalla principal con barra de navegación inferior. sel: 0 inicio, 1 avances, 2 donación, 3 ajustes. */
    View tabPage(int sel, View body) {
        setStatus(Theme.background());
        LinearLayout col = vbox();
        col.setBackgroundColor(Theme.background());
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout nav = hbox();
        nav.setBackgroundColor(Theme.card());
        nav.setElevation(dp(10));
        nav.setPadding(dp(6), dp(6), dp(6), dp(6));
        String[] ic = {"home", "chart", "heart", "gear"};
        String[] lb = {"Inicio", "Mis avances", "Donación", "Ajustes"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            boolean s = i == sel;
            LinearLayout it = vbox();
            it.setGravity(Gravity.CENTER);
            it.setPadding(dp(4), dp(8), dp(4), dp(8));
            if (s) it.setBackground(rr(Theme.tint(Theme.accent(), 0.14f), 18));
            int c = s ? Theme.accent() : Theme.muted();
            ImageView iv = icon(ic[i], 24, c);
            it.addView(iv);
            TextView t = tv(lb[i], 11, s, c);
            t.setGravity(Gravity.CENTER);
            it.addView(t);
            it.setOnClickListener(v -> {
                if (idx == sel) return;
                if (idx == 0) replaceAll(new Menu());
                else if (idx == 1) replaceAll(new Progress());
                else if (idx == 2) replaceAll(new Donation());
                else replaceAll(new SettingsHome());
            });
            nav.addView(it, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        col.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        return col;
    }

    View tabHeader(String ic, String title) {
        LinearLayout h = hbox();
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(iconBox(ic, 46, Theme.accent(), Theme.onColor(Theme.accent()), false));
        TextView t = tv(title, 22, true, Theme.fg());
        t.setPadding(dp(12), 0, 0, 0);
        h.addView(t);
        h.setLayoutParams(lp(-1, -2, 0, 0, 0, 14));
        return h;
    }

    /** Encabezado de sección: cuadro de color con icono, título y subtítulo. */
    View banner(String title, String sub, String ic, int c1) {
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(14), dp(14), dp(14), dp(14));
        b.setBackground(rr(Theme.tint(c1, 0.16f), 18));
        b.addView(iconBox(ic, 62, c1, Theme.onColor(c1), false));
        LinearLayout tx = vbox();
        TextView t = tv(title, 19, true, Theme.fg());
        tx.addView(t);
        TextView s = tv(sub, 13, false, Theme.muted());
        tx.addView(s);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(14), 0, 0, 0);
        b.addView(tx, p);
        b.setLayoutParams(lp(-1, -2, 0, 0, 0, 12));
        return b;
    }

    /** Fila de documento con icono, título, subtítulo y flecha. */
    View row(String ic, int color, String title, String sub, boolean done, View.OnClickListener l) {
        LinearLayout r = hbox();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(12), dp(12), dp(12), dp(12));
        r.setBackground(outline(Theme.card(), Theme.line(), 14));
        r.addView(iconBox(ic, 44, Theme.tint(color, 0.18f), color == 0xFFF5B800 ? 0xFFB88700 : color, false));
        LinearLayout tx = vbox();
        tx.addView(tv(title, 15, true, Theme.fg()));
        if (sub != null) tx.addView(tv(sub, 12, false, Theme.muted()));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(12), 0, dp(8), 0);
        r.addView(tx, p);
        if (done) { ImageView ck = icon("check", 20, 0xFF2E9E4F); r.addView(ck); }
        ImageView ch = icon("chevron", 18, Theme.muted());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(18), dp(18));
        cp.setMargins(dp(8), 0, 0, 0);
        r.addView(ch, cp);
        r.setOnClickListener(l);
        r.setLayoutParams(lp(-1, -2, 0, 0, 0, 8));
        return r;
    }

    // ------------------------------------------------------------------ contacto

    void email(String subject, String body) {
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        i.putExtra(Intent.EXTRA_EMAIL, new String[]{EMAIL});
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.putExtra(Intent.EXTRA_TEXT, body);
        try { startActivity(i); } catch (Exception e) { toast("No se encontró una aplicación de correo."); }
    }

    void whatsapp(String msg) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + PHONE_INTL + "?text=" + Uri.encode(msg)));
        try { startActivity(i); } catch (Exception e) { toast("No se pudo abrir WhatsApp."); }
    }

    String who() { return "Mi nombre: " + Store.userName(this) + " · Responsabilidad: " + Store.userRole(this); }

    /** Tarjeta con los datos del creador (correo y WhatsApp táctiles). */
    View contactBlock() {
        LinearLayout c = card();
        LinearLayout r1 = hbox();
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.addView(iconBox("person", 40, Theme.tint(Theme.accent(), 0.15f), Theme.accent(), true));
        LinearLayout t1 = vbox();
        t1.addView(tv("Creador de la app", 12, false, Theme.muted()));
        t1.addView(tv(CREATOR, 16, true, Theme.fg()));
        r1.addView(t1, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t1.getLayoutParams()).weight = 1f;
        c.addView(r1, lp(-1, -2, 0, 0, 0, 12));
        LinearLayout r2 = hbox();
        r2.setGravity(Gravity.CENTER_VERTICAL);
        r2.addView(iconBox("mail", 40, 0xFF1E78D6, 0xFFFFFFFF, true));
        LinearLayout t2 = vbox();
        t2.addView(tv("Correo electrónico", 12, false, Theme.muted()));
        t2.addView(link(EMAIL, v -> email("ODOS Discipulado", "")));
        r2.addView(t2, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t2.getLayoutParams()).weight = 1f;
        c.addView(r2, lp(-1, -2, 0, 0, 0, 12));
        LinearLayout r3 = hbox();
        r3.setGravity(Gravity.CENTER_VERTICAL);
        r3.addView(iconBox("phone", 40, 0xFF1FA855, 0xFFFFFFFF, true));
        LinearLayout t3 = vbox();
        t3.addView(tv("Teléfono y WhatsApp", 12, false, Theme.muted()));
        t3.addView(link(PHONE + "  ·  Escribir por WhatsApp", v -> whatsapp("Hola, quiero comunicarme sobre ODOS Discipulado.")));
        r3.addView(t3, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t3.getLayoutParams()).weight = 1f;
        c.addView(r3);
        return c;
    }

    // ------------------------------------------------------------------ 1. Inicio

    class Splash extends Screen {
        View build() {
            setStatus(0xFFFFFFFF);
            LinearLayout outer = vbox();
            outer.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFFFFFFF, 0xFFE3EEFB}));
            ScrollView sv = new ScrollView(MainActivity.this);
            LinearLayout col = vbox();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(22), dp(24), dp(22), dp(10));
            col.addView(logo(190));
            TextView t = tv("Proceso de Discipulado", 22, true, 0xFF14217A);
            t.setGravity(Gravity.CENTER);
            col.addView(t, lp(-2, -2, 0, 6, 0, 0));
            TextView sub = tv("Ganar  •  Consolidar  •  Discipular", 14, false, 0xFF55627F);
            sub.setTypeface(Typeface.create("sans-serif", Typeface.ITALIC));
            sub.setGravity(Gravity.CENTER);
            col.addView(sub, lp(-2, -2, 0, 2, 0, 16));

            LinearLayout a = vbox();
            a.setBackground(outline(0xFFFFFFFF, 0xFFD9E2F2, 18));
            a.setPadding(dp(16), dp(16), dp(16), dp(16));
            if (!Store.isActivated(MainActivity.this)) {
                LinearLayout h = hbox();
                h.setGravity(Gravity.CENTER);
                h.addView(icon("key", 26, ROYAL));
                TextView ht = tv("Activar aplicación", 18, true, 0xFF14217A);
                ht.setPadding(dp(8), 0, 0, 0);
                h.addView(ht);
                a.addView(h);
                LinearLayout f = hbox();
                f.setGravity(Gravity.CENTER_VERTICAL);
                f.setBackground(outline(0xFFF4F7FC, 0xFFC9D4EA, 10));
                f.setPadding(dp(10), 0, dp(10), 0);
                f.addView(icon("lock", 20, 0xFF55627F));
                final EditText code = new EditText(MainActivity.this);
                code.setHint("Código de activación");
                code.setSingleLine(true);
                code.setBackground(null);
                code.setTextColor(0xFF14217A);
                code.setHintTextColor(0xFF8A94AD);
                code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
                f.addView(code, lp(0, -2, 8, 0, 0, 0));
                ((LinearLayout.LayoutParams) code.getLayoutParams()).weight = 1f;
                a.addView(f, lp(-1, -2, 0, 12, 0, 10));
                a.addView(btn("Activar y continuar", ROYAL, v -> {
                    if (Store.tryActivate(MainActivity.this, code.getText().toString())) { toast("¡Aplicación activada!"); show(); }
                    else toast("Código no válido. Verifícalo o solicítalo al creador.");
                }), lp(-1, -2, 0, 0, 0, 0));
            } else {
                LinearLayout h = hbox();
                h.setGravity(Gravity.CENTER);
                h.addView(icon("check", 24, 0xFF2E9E4F));
                TextView ok = tv("Aplicación activada", 17, true, 0xFF2E9E4F);
                ok.setPadding(dp(8), 0, 0, 0);
                h.addView(ok);
                a.addView(h, lp(-1, -2, 0, 0, 0, 12));
                a.addView(btn("Entrar", ROYAL, v -> {
                    if (Store.registered(MainActivity.this)) replaceAll(new Menu()); else replaceAll(new Register(true));
                }), lp(-1, dp(52), 0, 0, 0, 0));
            }
            col.addView(a, lp(-1, -2, 0, 0, 0, 14));

            TextView ct = tv("Contactos", 16, true, 0xFF14217A);
            ct.setGravity(Gravity.CENTER);
            col.addView(ct, lp(-1, -2, 0, 0, 0, 8));
            LinearLayout m = hbox();
            m.setGravity(Gravity.CENTER_VERTICAL);
            m.addView(icon("mail", 24, 0xFF1E78D6));
            TextView mt = tv(EMAIL, 15, false, 0xFF14217A);
            mt.setPadding(dp(10), dp(8), 0, dp(8));
            m.addView(mt);
            m.setOnClickListener(v -> email("ODOS Discipulado", ""));
            col.addView(m, lp(-2, -2, 0, 0, 0, 0));
            LinearLayout w = hbox();
            w.setGravity(Gravity.CENTER_VERTICAL);
            w.addView(iconBox("phone", 26, 0xFF1FA855, 0xFFFFFFFF, true));
            TextView wt = tv(PHONE, 15, false, 0xFF14217A);
            wt.setPadding(dp(10), dp(8), 0, dp(8));
            w.addView(wt);
            w.setOnClickListener(v -> whatsapp("Hola, quiero comunicarme sobre ODOS Discipulado."));
            col.addView(w, lp(-2, -2, 0, 0, 0, 0));
            sv.addView(col);
            outer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
            TextView by = tv("App por: " + CREATOR, 14, true, 0xFF14217A);
            by.setTypeface(Typeface.create("sans-serif", Typeface.BOLD_ITALIC));
            by.setGravity(Gravity.CENTER);
            by.setPadding(0, dp(8), 0, dp(14));
            outer.addView(by, new LinearLayout.LayoutParams(-1, -2));
            return outer;
        }
    }

    // ------------------------------------------------------------------ 2. Registro

    class Register extends Screen {
        final boolean first;
        String role = Store.userRole(MainActivity.this);
        String name = Store.userName(MainActivity.this);
        Register(boolean first) { this.first = first; }
        View build() {
            LinearLayout col = padded();
            LinearLayout intro = hbox();
            intro.setGravity(Gravity.CENTER_VERTICAL);
            intro.setBackground(rr(Theme.tint(Theme.accent(), 0.12f), 18));
            intro.setPadding(dp(14), dp(14), dp(14), dp(14));
            intro.addView(iconBox("person", 60, Theme.accent(), Theme.onColor(Theme.accent()), true));
            LinearLayout tx = vbox();
            tx.addView(tv("¿Quién usará la aplicación?", 17, true, Theme.fg()));
            tx.addView(tv("Estos datos se incluirán al descargar o compartir archivos.", 13, false, Theme.muted()));
            intro.addView(tx, lp(0, -2, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) tx.getLayoutParams()).weight = 1f;
            col.addView(intro, lp(-1, -2, 0, 0, 0, 16));

            col.addView(tv("Nombre", 16, true, Theme.fg()));
            LinearLayout f = hbox();
            f.setGravity(Gravity.CENTER_VERTICAL);
            f.setBackground(outline(Theme.card(), Theme.line(), 12));
            f.setPadding(dp(12), dp(2), dp(12), dp(2));
            f.addView(icon("person", 22, Theme.muted()));
            final EditText et = new EditText(MainActivity.this);
            et.setHint("Escribe tu nombre");
            et.setText(name);
            et.setSingleLine(true);
            et.setBackground(null);
            et.setTextColor(Theme.fg());
            et.setHintTextColor(Theme.muted());
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            f.addView(et, lp(0, -2, 10, 0, 0, 0));
            ((LinearLayout.LayoutParams) et.getLayoutParams()).weight = 1f;
            col.addView(f, lp(-1, -2, 0, 6, 0, 16));

            col.addView(tv("Responsabilidad", 16, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 6));
            LinearLayout row = null;
            for (int i = 0; i < ROLES.length; i++) {
                if (i % 2 == 0) { row = hbox(); col.addView(row, lp(-1, -2, 0, 0, 0, 8)); }
                final String r = ROLES[i];
                boolean sel = r.equals(role);
                int c = ROLE_COLORS[i];
                LinearLayout tile = hbox();
                tile.setGravity(Gravity.CENTER_VERTICAL);
                tile.setPadding(dp(10), dp(12), dp(10), dp(12));
                GradientDrawable g = rr(Theme.tint(c, 0.16f), 14);
                if (sel) g.setStroke(dp(3), Theme.accent());
                tile.setBackground(g);
                tile.addView(icon(ROLE_ICONS[i], 26, c == 0xFFF5B800 ? 0xFFB88700 : c));
                TextView lt = tv(r, 14, true, Theme.fg());
                lt.setPadding(dp(10), 0, 0, 0);
                tile.addView(lt);
                tile.setOnClickListener(v -> { name = et.getText().toString(); role = r; show(); });
                row.addView(tile, wlp(1f, i % 2 == 0 ? 0 : 5, 0, i % 2 == 0 ? 5 : 0, 0));
            }
            col.addView(btn(first ? "Guardar y entrar" : "Guardar", Theme.accent(), v -> {
                String n = et.getText().toString().trim();
                if (n.isEmpty()) { toast("Escribe tu nombre."); return; }
                if (role.isEmpty()) { toast("Selecciona tu responsabilidad."); return; }
                Store.data(MainActivity.this).edit().putString("user_name", n).putString("user_role", role).commit();
                if (first) replaceAll(new Menu()); else { toast("Datos guardados."); pop(); }
            }), lp(-1, dp(54), 0, 14, 0, 0));
            return page(first ? "Datos del usuario" : "Mi perfil", Theme.accent(), col);
        }
    }

    // ------------------------------------------------------------------ 3. Menú principal

    int weeksTotal() { return content.optJSONObject("manual") != null ? content.optJSONObject("manual").optInt("weeks", 16) : 16; }

    int weeksDone() {
        int n = 0;
        for (int i = 1; i <= weeksTotal(); i++) if (Store.data(this).getBoolean("wk_" + i, false)) n++;
        return n;
    }

    int[] style(String key) {
        switch (key) {
            case "manual": return new int[]{0xFFF5B800, 0xFFFFE066};
            case "mep": return new int[]{0xFF1FA463, 0xFF45CFA0};
            case "anuario": return new int[]{0xFF7E57C2, 0xFFAD8CE6};
            case "padres": return new int[]{0xFF1E78D6, 0xFF4FB0F5};
            case "adn": return new int[]{0xFFEF7D1A, 0xFFF8B04B};
            case "pap": return new int[]{0xFF5C7C9E, 0xFF8FB0CC};
            default: return new int[]{0xFFD6336C, 0xFFF2789F};
        }
    }

    String sIcon(String key) {
        switch (key) {
            case "manual": return "book";
            case "mep": return "calendar";
            case "anuario": return "notebook";
            case "padres": return "people";
            case "adn": return "mountain";
            case "pap": return "docedit";
            default: return "heart";
        }
    }

    View progressCard() {
        int done = weeksDone(), tot = weeksTotal();
        int pct = Math.round(done * 100f / tot);
        LinearLayout c = card();
        LinearLayout r = hbox();
        r.addView(tv("Mi Proceso de Discipulado", 16, true, Theme.fg()), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(tv(pct + "%", 17, true, Theme.accent()));
        c.addView(r);
        c.addView(tv(done + " de " + tot + " semanas completadas", 12, false, Theme.muted()), lp(-2, -2, 0, 2, 0, 8));
        c.addView(bar(done / (float) tot, Theme.accent()));
        c.setOnClickListener(v -> replaceAll(new Progress()));
        return c;
    }

    class Menu extends Screen {
        boolean tab() { return true; }
        View build() {
            LinearLayout col = padded();
            LinearLayout top = hbox();
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(new View(MainActivity.this), new LinearLayout.LayoutParams(dp(40), dp(40)));
            LinearLayout mid = vbox();
            mid.setGravity(Gravity.CENTER_HORIZONTAL);
            mid.addView(logo(92));
            TextView pd = tv("Proceso de Discipulado", 15, true, Theme.fg());
            pd.setTypeface(Typeface.create("sans-serif", Typeface.BOLD_ITALIC));
            mid.addView(pd);
            top.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            FrameLayout gear = new FrameLayout(MainActivity.this);
            ImageView gi = icon("gear", 26, Theme.fg());
            FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(dp(26), dp(26));
            gp.gravity = Gravity.CENTER;
            gear.addView(gi, gp);
            gear.setOnClickListener(v -> replaceAll(new SettingsHome()));
            top.addView(gear, new LinearLayout.LayoutParams(dp(40), dp(40)));
            col.addView(top, lp(-1, -2, 0, 0, 0, 10));

            LinearLayout wc = hbox();
            wc.setGravity(Gravity.CENTER_VERTICAL);
            wc.setBackground(outline(Theme.card(), Theme.line(), 18));
            wc.setPadding(dp(14), dp(12), dp(14), dp(12));
            wc.addView(iconBox("person", 58, Theme.tint(Theme.accent(), 0.15f), Theme.accent(), true));
            LinearLayout tx = vbox();
            tx.addView(tv("¡Bienvenido!", 20, true, Theme.fg()));
            tx.addView(tv(Store.userName(MainActivity.this), 15, false, Theme.fg()));
            LinearLayout chipRow = hbox();
            chipRow.setGravity(Gravity.CENTER_VERTICAL);
            chipRow.setBackground(rr(Theme.tint(Theme.accent(), 0.14f), 14));
            chipRow.setPadding(dp(10), dp(4), dp(12), dp(4));
            chipRow.addView(icon("people2", 16, Theme.accent()));
            TextView rt = tv(Store.userRole(MainActivity.this), 13, true, Theme.accent());
            rt.setPadding(dp(6), 0, 0, 0);
            chipRow.addView(rt);
            tx.addView(chipRow, lp(-2, -2, 0, 4, 0, 0));
            wc.addView(tx, lp(0, -2, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) tx.getLayoutParams()).weight = 1f;
            ImageView ed = icon("pencil", 22, Theme.muted());
            wc.addView(ed);
            wc.setOnClickListener(v -> push(new Register(false)));
            col.addView(wc, lp(-1, -2, 0, 0, 0, 10));
            col.addView(progressCard(), lp(-1, -2, 0, 0, 0, 12));

            String[] keys = {"manual", "mep", "anuario", "padres", "adn", "pap"};
            String[] names = {"Manual de Discipulado", "MEP y Planeación", "Anuario", "Manual del Padre Espiritual", "Taller El ADN de la Visión", "Papelería y hojas para rellenar"};
            for (int i = 0; i < 6; i += 2) {
                LinearLayout row = hbox();
                for (int j = 0; j < 2; j++) {
                    final String k = keys[i + j];
                    row.addView(tile(names[i + j], sIcon(k), style(k), () -> {
                        if (k.equals("pap")) push(new FormsList()); else push(new Section(k));
                    }), wlp(1f, j == 0 ? 0 : 5, 0, j == 0 ? 5 : 0, 0));
                }
                col.addView(row, lp(-1, -2, 0, 0, 0, 10));
            }

            LinearLayout q = hbox();
            q.addView(quick("Contacto", "phone", 0xFF1FA855, () -> push(new Contact())), wlp(1f, 0, 0, 4, 0));
            q.addView(quick("Ayuda y sugerencias", "chat", 0xFF7E57C2, () -> push(new Help())), wlp(1f, 4, 0, 4, 0));
            q.addView(quick("Respaldo manual", "database", 0xFF1E78D6, () -> push(new Backup())), wlp(1f, 4, 0, 0, 0));
            col.addView(q, lp(-1, -2, 0, 2, 0, 10));
            col.addView(tv("Recuerda hacer respaldos periódicos: la app no guarda tu información en internet.", 12, false, Theme.muted()));
            return tabPage(0, col);
        }

        View tile(String title, String ic, int[] st, Runnable r) {
            int fg = Theme.onColor(st[0]);
            LinearLayout t = hbox();
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setBackground(grad(st[0], st[1], 18));
            t.setPadding(dp(12), dp(14), dp(10), dp(14));
            t.setMinimumHeight(dp(92));
            t.addView(icon(ic, 34, fg));
            TextView tt = tv(title, 14, true, fg);
            tt.setPadding(dp(10), 0, dp(4), 0);
            t.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
            FrameLayout ch = new FrameLayout(MainActivity.this);
            ch.setBackground(oval(Theme.tint(0xFFFFFFFF, 0.85f)));
            ImageView ci = icon("chevron", 14, st[0] == 0xFFF5B800 ? 0xFF9A7200 : st[0]);
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(14), dp(14));
            cp.gravity = Gravity.CENTER;
            ch.addView(ci, cp);
            t.addView(ch, new LinearLayout.LayoutParams(dp(26), dp(26)));
            t.setOnClickListener(v -> r.run());
            return t;
        }

        View quick(String label, String ic, int color, Runnable r) {
            LinearLayout q = vbox();
            q.setGravity(Gravity.CENTER_HORIZONTAL);
            q.setBackground(outline(Theme.card(), Theme.line(), 16));
            q.setPadding(dp(6), dp(12), dp(6), dp(12));
            q.addView(iconBox(ic, 42, color, 0xFFFFFFFF, true));
            TextView t = tv(label, 12, true, Theme.fg());
            t.setGravity(Gravity.CENTER);
            q.addView(t, lp(-2, -2, 0, 6, 0, 0));
            q.setOnClickListener(v -> r.run());
            return q;
        }
    }

    // ------------------------------------------------------------------ 4. Secciones

    JSONObject doc(String key) { return content.optJSONObject(key); }
    int Color_parse(String s) { try { return android.graphics.Color.parseColor(s); } catch (Exception e) { return Theme.accent(); } }

    String subtitle(String key) {
        switch (key) {
            case "manual": return "Guía de estudio y formación para el proceso de discipulado.";
            case "mep": return "Reuniones, planeación y 59 temas para líderes.";
            case "anuario": return "Temas de énfasis pastoral, administrativo y misionológico.";
            case "padres": return "Entrenamiento para padres espirituales en 5 capítulos.";
            default: return "Plenarias del taller para líderes celulares.";
        }
    }

    class Section extends Screen {
        final String key;
        int gi = 0;
        Section(String key) { this.key = key; }
        View build() {
            JSONObject d = doc(key);
            JSONArray groups = d.optJSONArray("groups");
            int[] st = style(key);
            LinearLayout col = padded();
            col.addView(banner(d.optString("title"), subtitle(key), sIcon(key), st[0]));
            if (key.equals("manual")) {
                int done = weeksDone(), tot = weeksTotal();
                LinearLayout pc = card();
                LinearLayout pr = hbox();
                pr.addView(tv("Progreso del manual", 14, true, Theme.fg()), new LinearLayout.LayoutParams(0, -2, 1f));
                pr.addView(tv(Math.round(done * 100f / tot) + "%", 14, true, Theme.fg()));
                pc.addView(pr);
                pc.addView(bar(done / (float) tot, 0xFFF5B800), lp(-1, dp(12), 0, 6, 0, 0));
                col.addView(pc, lp(-1, -2, 0, 0, 0, 12));
                String[] ic = {"person_plus", "sprout", "people"};
                LinearLayout tabs = hbox();
                for (int i = 0; i < groups.length() && i < 3; i++) {
                    final int idx = i;
                    JSONObject g = groups.optJSONObject(i);
                    int c = Color_parse(g.optString("color"));
                    int fg = Theme.onColor(c);
                    LinearLayout b = vbox();
                    b.setGravity(Gravity.CENTER);
                    b.setPadding(dp(4), dp(14), dp(4), dp(12));
                    GradientDrawable gd = grad(c, Theme.tint(c, 0.8f), 16);
                    if (i == gi) gd.setStroke(dp(3), Theme.fg());
                    b.setBackground(gd);
                    b.addView(icon(ic[i], 30, fg));
                    TextView t = tv(g.optString("title"), 14, true, fg);
                    t.setGravity(Gravity.CENTER);
                    b.addView(t, lp(-2, -2, 0, 4, 0, 0));
                    b.setOnClickListener(v -> { gi = idx; show(); });
                    tabs.addView(b, wlp(1f, i == 0 ? 0 : 4, 0, i == 2 ? 0 : 4, 0));
                }
                col.addView(tabs, lp(-1, -2, 0, 0, 0, 12));
            } else if (groups.length() > 1) {
                HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
                hs.setHorizontalScrollBarEnabled(false);
                LinearLayout chips = hbox();
                for (int i = 0; i < groups.length(); i++) {
                    final int idx = i;
                    JSONObject g = groups.optJSONObject(i);
                    int c = Color_parse(g.optString("color"));
                    boolean sel = i == gi;
                    TextView t = tv(g.optString("title"), 14, true, sel ? Theme.onColor(c) : Theme.fg());
                    t.setPadding(dp(14), dp(10), dp(14), dp(10));
                    t.setBackground(sel ? rr(c, 20) : outline(Theme.card(), Theme.line(), 20));
                    t.setOnClickListener(v -> { gi = idx; show(); });
                    chips.addView(t, lp(-2, -2, 0, 0, 8, 0));
                }
                hs.addView(chips);
                col.addView(hs, lp(-1, -2, 0, 0, 0, 12));
            }
            JSONObject g = groups.optJSONObject(Math.min(gi, groups.length() - 1));
            int gc = Color_parse(g.optString("color"));
            if (key.equals("manual")) {
                String[] desc = {"Alcanzar y llevar a las personas a conocer a Cristo.", "Afirmar a los nuevos creyentes en la fe.", "Formar discípulos y líderes que se reproduzcan."};
                LinearLayout gb = vbox();
                gb.setBackground(rr(Theme.tint(gc, 0.18f), 14));
                gb.setPadding(dp(14), dp(10), dp(14), dp(10));
                gb.addView(tv(g.optString("title"), 19, true, Theme.fg()));
                gb.addView(tv(desc[Math.min(gi, 2)], 13, false, Theme.muted()));
                col.addView(gb, lp(-1, -2, 0, 0, 0, 12));
            }
            col.addView(tv("Documentos y materiales", 16, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 8));
            JSONArray items = g.optJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                final JSONObject it = items.optJSONObject(i);
                int s = it.optInt("start"), e = it.optInt("end");
                String sub = s == e ? "Página " + s : "Páginas " + s + " a " + e;
                boolean done = it.optInt("week", 0) > 0 && Store.data(MainActivity.this).getBoolean("wk_" + it.optInt("week"), false);
                col.addView(row("book", gc, it.optString("title"), sub, done,
                        v -> push(new Viewer(it.optString("doc", key), it, gc))));
            }
            return page(d.optString("title"), st[0], col);
        }
    }

    // ------------------------------------------------------------------ 5. Visor de documentos

    class Viewer extends Screen {
        final String doc;
        final JSONObject item;
        final int color, start, end, week;
        int page;
        ZoomView zv;
        TextView counter;
        Viewer(String doc, JSONObject item, int color) {
            this.doc = doc;
            this.item = item;
            this.color = color;
            start = item.optInt("start");
            end = item.optInt("end");
            week = item.optInt("week", 0);
            int last = Store.data(MainActivity.this).getInt("last_" + doc + "_" + start, start);
            page = (last >= start && last <= end) ? last : start;
        }
        View build() {
            setStatus(color);
            LinearLayout col = vbox();
            col.setBackgroundColor(Theme.dark() ? 0xFF0B1020 : 0xFFDDE2EC);
            LinearLayout bar = hbox();
            bar.setBackgroundColor(color);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            int on = Theme.onColor(color);
            FrameLayout back = new FrameLayout(MainActivity.this);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(icon("back", 24, on), bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
            TextView t = tv(item.optString("title"), 17, true, on);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            counter = tv("", 15, true, on);
            counter.setPadding(dp(8), 0, dp(16), 0);
            bar.addView(counter);
            col.addView(bar, new LinearLayout.LayoutParams(-1, dp(56)));

            zv = new ZoomView(MainActivity.this);
            zv.setListener(dir -> go(page + dir));
            col.addView(zv, new LinearLayout.LayoutParams(-1, 0, 1f));

            if (week > 0) {
                CheckBox cb = new CheckBox(MainActivity.this);
                cb.setText("Marcar semana " + week + " como completada");
                cb.setTextColor(Theme.fg());
                cb.setChecked(Store.data(MainActivity.this).getBoolean("wk_" + week, false));
                cb.setPadding(dp(8), dp(4), dp(8), dp(4));
                cb.setOnCheckedChangeListener((b, ch) -> Store.data(MainActivity.this).edit().putBoolean("wk_" + week, ch).commit());
                LinearLayout cbw = vbox();
                cbw.setBackgroundColor(Theme.card());
                cbw.setPadding(dp(12), 0, dp(12), 0);
                cbw.addView(cb);
                col.addView(cbw, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout nav = hbox();
            nav.setBackgroundColor(Theme.card());
            nav.setPadding(dp(8), dp(6), dp(8), dp(8));
            int bc = color == 0xFFF5B800 ? 0xFFB88700 : color;
            nav.addView(btn("◀  Anterior", bc, v -> go(page - 1)), lp(0, -2, 0, 0, 4, 0));
            nav.addView(btn("Ir a…", bc, v -> gotoDialog()), lp(0, -2, 4, 0, 4, 0));
            nav.addView(btn("Siguiente  ▶", bc, v -> go(page + 1)), lp(0, -2, 4, 0, 0, 0));
            for (int i = 0; i < 3; i++) ((LinearLayout.LayoutParams) nav.getChildAt(i).getLayoutParams()).weight = 1f;
            col.addView(nav, new LinearLayout.LayoutParams(-1, -2));
            load();
            return col;
        }
        void go(int p) {
            if (p < start || p > end) return;
            page = p;
            load();
        }
        void load() {
            Bitmap b = asset(String.format(Locale.US, "docs/%s/%03d.webp", doc, page));
            if (b != null) zv.setBitmap(b);
            counter.setText((page - start + 1) + " / " + (end - start + 1));
            Store.data(MainActivity.this).edit().putInt("last_" + doc + "_" + start, page).commit();
        }
        void gotoDialog() {
            final EditText e = new EditText(MainActivity.this);
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            e.setHint("1 a " + (end - start + 1));
            new AlertDialog.Builder(MainActivity.this).setTitle("Ir a la página").setView(e)
                    .setPositiveButton("Ir", (d, w) -> {
                        try { go(start + Integer.parseInt(e.getText().toString().trim()) - 1); } catch (Exception ex) { }
                    }).setNegativeButton("Cancelar", null).show();
        }
        @Override void onLeave() { Store.data(MainActivity.this).edit().putInt("last_" + doc + "_" + start, page).commit(); }
    }

    // ------------------------------------------------------------------ 6. Mis avances

    class Progress extends Screen {
        boolean tab() { return true; }
        View build() {
            LinearLayout col = padded();
            col.addView(tabHeader("chart", "Mis avances"));
            col.addView(progressCard(), lp(-1, -2, 0, 0, 0, 12));
            col.addView(tv("Toca una semana para marcarla o desmarcarla.", 13, false, Theme.muted()), lp(-1, -2, 0, 0, 0, 8));
            for (int i = 1; i <= weeksTotal(); i++) {
                final int w = i;
                boolean on = Store.data(MainActivity.this).getBoolean("wk_" + w, false);
                LinearLayout r = hbox();
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(14), dp(12), dp(14), dp(12));
                r.setBackground(on ? rr(Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                int fg = on ? Theme.onColor(Theme.accent()) : Theme.fg();
                r.addView(icon(on ? "check" : "calendar", 22, on ? fg : Theme.muted()));
                TextView t = tv("Semana " + w, 15, true, fg);
                t.setPadding(dp(12), 0, 0, 0);
                r.addView(t);
                r.setOnClickListener(v -> {
                    boolean cur = Store.data(MainActivity.this).getBoolean("wk_" + w, false);
                    Store.data(MainActivity.this).edit().putBoolean("wk_" + w, !cur).commit();
                    show();
                });
                col.addView(r, lp(-1, -2, 0, 0, 0, 6));
            }
            col.addView(iconBtn("trash", "Reiniciar progreso", 0xFFB3261E, false, v ->
                    new AlertDialog.Builder(MainActivity.this).setTitle("Reiniciar progreso")
                            .setMessage("¿Desmarcar todas las semanas?")
                            .setPositiveButton("Reiniciar", (d, which) -> {
                                android.content.SharedPreferences.Editor ed = Store.data(MainActivity.this).edit();
                                for (int k = 1; k <= weeksTotal(); k++) ed.remove("wk_" + k);
                                ed.commit();
                                show();
                            }).setNegativeButton("Cancelar", null).show()), lp(-1, -2, 0, 14, 0, 0));
            return tabPage(1, col);
        }
    }

    // ------------------------------------------------------------------ 7. Papelería

    class FormsList extends Screen {
        View build() {
            int[] st = style("pap");
            LinearLayout col = padded();
            col.addView(banner("Papelería y hojas para rellenar", "Formatos editables, listos para descargar, llenar y compartir.", "docedit", st[0]));
            LinearLayout head = hbox();
            head.setGravity(Gravity.CENTER_VERTICAL);
            Bitmap ig = asset("img/iglesia.png");
            if (ig != null) {
                ImageView iv = new ImageView(MainActivity.this);
                iv.setImageBitmap(ig);
                head.addView(iv, new LinearLayout.LayoutParams(dp(44), dp(60)));
            }
            TextView n = tv("Iglesia Apostólica de la Fe en Cristo Jesús A.R.", 13, true, Theme.fg());
            head.addView(n, lp(0, -2, 10, 0, 0, 0));
            ((LinearLayout.LayoutParams) n.getLayoutParams()).weight = 1f;
            col.addView(head, lp(-1, -2, 0, 0, 0, 12));

            LinearLayout sel = card();
            sel.addView(tv("Cuatrimestre", 15, true, Theme.fg()));
            LinearLayout qr = hbox();
            String[] qn = {"1er", "2do", "3er"};
            int pq = Store.data(MainActivity.this).getInt("pref_q", 0);
            for (int i = 0; i < 3; i++) {
                final int q = i + 1;
                TextView c = chip(qn[i], pq == q, v -> {
                    int cur = Store.data(MainActivity.this).getInt("pref_q", 0);
                    Store.data(MainActivity.this).edit().putInt("pref_q", cur == q ? 0 : q).commit();
                    show();
                });
                qr.addView(c, wlp(1f, i == 0 ? 0 : 4, 0, i == 2 ? 0 : 4, 0));
            }
            sel.addView(qr, lp(-1, -2, 0, 6, 0, 10));
            sel.addView(tv("Año", 15, true, Theme.fg()));
            int py = Store.data(MainActivity.this).getInt("pref_y", 0);
            sel.addView(chip(py > 0 ? String.valueOf(py) + "   ▾" : "Elegir año   ▾", py > 0, v -> {
                final String[] ys = new String[16];
                ys[0] = "Sin año (dejar en blanco)";
                for (int k = 0; k < 15; k++) ys[k + 1] = String.valueOf(2026 + k);
                new AlertDialog.Builder(MainActivity.this).setTitle("Selecciona el año").setItems(ys, (d, which) -> {
                    Store.data(MainActivity.this).edit().putInt("pref_y", which == 0 ? 0 : 2025 + which).commit();
                    show();
                }).show();
            }), lp(-1, -2, 0, 6, 0, 0));
            col.addView(sel, lp(-1, -2, 0, 0, 0, 14));

            col.addView(tv("Formatos disponibles", 16, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 8));
            try {
                JSONObject all = FormModel.all(MainActivity.this);
                Iterator<String> it = all.keys();
                ArrayList<String> ids = new ArrayList<>();
                while (it.hasNext()) ids.add(it.next());
                for (final String id : ids) {
                    JSONObject f = all.getJSONObject(id);
                    col.addView(row("docedit", st[0], f.getString("title"), "Rellenar · Descargar PDF · Compartir", false, v -> push(new FormScreen(id))));
                }
            } catch (Exception e) { col.addView(tv("No se pudieron cargar los formatos.", 15, false, Theme.fg())); }
            return page("Papelería y hojas para rellenar", st[0], col);
        }
    }

    class FormScreen extends Screen {
        final String id;
        FormModel model;
        FormView fv;
        TextView yearBtn;
        TextView[] qBtns = new TextView[3];
        FormScreen(String id) { this.id = id; }

        View build() {
            int pc = style("pap")[0];
            try {
                if (model == null) {
                    model = FormModel.load(MainActivity.this, id);
                    if (model.quarter == 0 && model.year == 0) {
                        model.quarter = Store.data(MainActivity.this).getInt("pref_q", 0);
                        model.year = Store.data(MainActivity.this).getInt("pref_y", 0);
                        if (model.quarter > 0 || model.year > 0) model.save(MainActivity.this);
                    }
                }
            } catch (Exception e) { return page("Formato", pc, tv("No se pudo abrir el formato.", 16, false, Theme.fg())); }
            setStatus(pc);
            LinearLayout col = vbox();
            col.setBackgroundColor(Theme.background());
            LinearLayout bar = hbox();
            bar.setBackgroundColor(pc);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout back = new FrameLayout(MainActivity.this);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(icon("back", 24, 0xFFFFFFFF), bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
            TextView t = tv(model.title, 17, true, 0xFFFFFFFF);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            col.addView(bar, new LinearLayout.LayoutParams(-1, dp(56)));

            LinearLayout sel = hbox();
            sel.setGravity(Gravity.CENTER_VERTICAL);
            sel.setPadding(dp(8), dp(6), dp(8), dp(6));
            sel.setBackgroundColor(Theme.card());
            String[] qn = {"1er cuatrimestre", "2do cuatrimestre", "3er cuatrimestre"};
            for (int i = 0; i < 3; i++) {
                final int q = i + 1;
                qBtns[i] = chip(qn[i], model.quarter == q, v -> setQuarter(model.quarter == q ? 0 : q));
                qBtns[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                qBtns[i].setPadding(dp(4), dp(8), dp(4), dp(8));
                sel.addView(qBtns[i], wlp(1f, 2, 0, 2, 0));
            }
            yearBtn = chip(model.year > 0 ? "Año " + model.year : "Año", model.year > 0, v -> pickYear());
            yearBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sel.addView(yearBtn, wlp(0.8f, 2, 0, 0, 0));
            col.addView(sel, new LinearLayout.LayoutParams(-1, -2));

            ScrollView sv = new ScrollView(MainActivity.this);
            sv.setBackgroundColor(Theme.dark() ? 0xFF0B1020 : 0xFFDDE2EC);
            fv = new FormView(MainActivity.this, model, new FormView.Listener() {
                @Override public void onChanged() { }
                @Override public void onQuarter(int q) { setQuarter(q); }
                @Override public void onYearTap() { pickYear(); }
            });
            LinearLayout wrap = vbox();
            wrap.setPadding(dp(8), dp(8), dp(8), dp(8));
            wrap.addView(fv, new LinearLayout.LayoutParams(-1, -2));
            sv.addView(wrap);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

            LinearLayout act = hbox();
            act.setBackgroundColor(Theme.card());
            act.setPadding(dp(8), dp(8), dp(8), dp(10));
            act.addView(iconBtn("download", "Descargar PDF", ROYAL, true, v -> download()), wlp(1.3f, 0, 0, 3, 0));
            act.addView(iconBtn("share", "Compartir", ROYAL, false, v -> shareIt()), wlp(1f, 3, 0, 3, 0));
            act.addView(iconBtn("trash", "Limpiar", 0xFFB3261E, false, v -> clearAsk()), wlp(0.9f, 3, 0, 0, 0));
            col.addView(act, new LinearLayout.LayoutParams(-1, -2));
            return col;
        }

        void setQuarter(int q) {
            model.quarter = q;
            model.save(MainActivity.this);
            for (int i = 0; i < 3; i++) {
                boolean s = q == i + 1;
                qBtns[i].setBackground(s ? rr(Theme.accent(), 20) : outline(Theme.card(), Theme.line(), 20));
                qBtns[i].setTextColor(s ? Theme.onColor(Theme.accent()) : Theme.fg());
            }
            fv.refreshSelection();
        }

        void pickYear() {
            final String[] ys = new String[16];
            ys[0] = "Sin año (dejar en blanco)";
            for (int i = 0; i < 15; i++) ys[i + 1] = String.valueOf(2026 + i);
            new AlertDialog.Builder(MainActivity.this).setTitle("Selecciona el año").setItems(ys, (d, which) -> {
                model.year = which == 0 ? 0 : 2025 + which;
                model.save(MainActivity.this);
                yearBtn.setText(model.year > 0 ? "Año " + model.year : "Año");
                boolean s = model.year > 0;
                yearBtn.setBackground(s ? rr(Theme.accent(), 20) : outline(Theme.card(), Theme.line(), 20));
                yearBtn.setTextColor(s ? Theme.onColor(Theme.accent()) : Theme.fg());
                fv.refreshSelection();
            }).show();
        }

        String fileName() { return "ODOS_" + Files.safe(model.title) + "_" + Files.stampName() + ".pdf"; }

        void download() {
            try {
                model.save(MainActivity.this);
                String n = fileName();
                Files.saveToDownloads(MainActivity.this, n, "application/pdf", Files.formPdf(MainActivity.this, model));
                toast("PDF guardado en Descargas: " + n);
            } catch (Exception e) { toast("No se pudo guardar el PDF."); }
        }

        void shareIt() {
            try {
                model.save(MainActivity.this);
                Files.share(MainActivity.this, fileName(), "application/pdf", Files.formPdf(MainActivity.this, model), model.title);
            } catch (Exception e) { toast("No se pudo compartir el PDF."); }
        }

        void clearAsk() {
            new AlertDialog.Builder(MainActivity.this).setTitle("Limpiar formato")
                    .setMessage("Se borrarán los datos de este formato. ¿Continuar?")
                    .setPositiveButton("Limpiar", (d, w) -> { model.clear(MainActivity.this); model = null; show(); })
                    .setNegativeButton("Cancelar", null).show();
        }

        @Override void onLeave() { if (model != null) model.save(MainActivity.this); }
    }

    // ------------------------------------------------------------------ 8. Ajustes y sus pantallas

    class SettingsHome extends Screen {
        boolean tab() { return true; }
        View build() {
            LinearLayout col = padded();
            col.addView(tabHeader("gear", "Ajustes"));
            col.addView(row("person_circle", Theme.accent(), "Mi perfil", "Nombre y responsabilidad", false, v -> push(new Register(false))));
            col.addView(row("palette", 0xFF7E57C2, "Personalizar la app", "Tipografía, tamaño, colores y fondos", false, v -> push(new Personalize())));
            col.addView(row("database", 0xFF1E78D6, "Respaldo manual", "Crear, compartir y restaurar", false, v -> push(new Backup())));
            col.addView(row("phone", 0xFF1FA855, "Contacto", "Datos del creador", false, v -> push(new Contact())));
            col.addView(row("chat_q", 0xFFEF7D1A, "Sugerencias y ayuda", "Escribe al creador o pide un código", false, v -> push(new Help())));
            return tabPage(3, col);
        }
    }

    View swatch(int color, boolean sel, Runnable r) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = oval(color);
        g.setStroke(dp(sel ? 4 : 2), sel ? Theme.fg() : Theme.line());
        f.setBackground(g);
        if (sel) {
            ImageView ck = icon("check", 22, Theme.onColor(color));
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(22), dp(22));
            p.gravity = Gravity.CENTER;
            f.addView(ck, p);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(46), dp(46));
        lp.setMargins(0, 0, dp(10), 0);
        f.setLayoutParams(lp);
        f.setOnClickListener(v -> r.run());
        return f;
    }

    class Personalize extends Screen {
        View build() {
            LinearLayout col = padded();
            col.addView(tv("Estilo del texto", 17, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 6));
            LinearLayout fr = hbox();
            HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            for (int i = 0; i < Theme.FONT_NAMES.length; i++) {
                final int idx = i;
                boolean sel = i == Theme.font;
                TextView c = tv("Aa  " + Theme.FONT_NAMES[i], 14, false, sel ? Theme.onColor(Theme.accent()) : Theme.fg());
                c.setTypeface(Typeface.create(Theme.FONT_FAMILY[i], Typeface.NORMAL));
                c.setPadding(dp(14), dp(10), dp(14), dp(10));
                c.setBackground(sel ? rr(Theme.accent(), 20) : outline(Theme.card(), Theme.line(), 20));
                c.setOnClickListener(v -> { Theme.font = idx; Theme.save(MainActivity.this); show(); });
                fr.addView(c, lp(-2, -2, 0, 0, 8, 0));
            }
            hs.addView(fr);
            col.addView(hs);
            col.addView(tv("Tamaño del texto", 17, true, Theme.fg()), lp(-2, -2, 0, 16, 0, 6));
            LinearLayout sr = hbox();
            for (int i = 0; i < Theme.SIZE_NAMES.length; i++) {
                final int idx = i;
                boolean sel = i == Theme.size;
                TextView c = new TextView(MainActivity.this);
                c.setText("A");
                c.setGravity(Gravity.CENTER);
                c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12 + i * 4);
                c.setTypeface(Theme.typeface(true));
                c.setTextColor(sel ? Theme.onColor(Theme.accent()) : Theme.fg());
                c.setBackground(sel ? rr(Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                c.setOnClickListener(v -> { Theme.size = idx; Theme.save(MainActivity.this); show(); });
                sr.addView(c, new LinearLayout.LayoutParams(0, dp(52), 1f));
                ((LinearLayout.LayoutParams) c.getLayoutParams()).setMargins(dp(i == 0 ? 0 : 3), 0, dp(i == 4 ? 0 : 3), 0);
            }
            col.addView(sr);
            col.addView(tv(Theme.SIZE_NAMES[Theme.size], 12, false, Theme.muted()), lp(-2, -2, 0, 4, 0, 0));
            col.addView(tv("Color principal", 17, true, Theme.fg()), lp(-2, -2, 0, 16, 0, 8));
            LinearLayout cr = hbox();
            for (int i = 0; i < Theme.COLORS.length; i++) {
                final int idx = i;
                cr.addView(swatch(Theme.COLORS[i], i == Theme.color, () -> { Theme.color = idx; Theme.save(MainActivity.this); show(); }));
            }
            col.addView(cr);
            col.addView(tv(Theme.COLOR_NAMES[Theme.color], 12, false, Theme.muted()), lp(-2, -2, 0, 4, 0, 0));
            col.addView(tv("Fondo", 17, true, Theme.fg()), lp(-2, -2, 0, 16, 0, 8));
            LinearLayout br = hbox();
            for (int i = 0; i < Theme.BGS.length; i++) {
                final int idx = i;
                br.addView(swatch(Theme.BGS[i], i == Theme.bg, () -> { Theme.bg = idx; Theme.save(MainActivity.this); show(); }));
            }
            col.addView(br);
            col.addView(tv(Theme.BG_NAMES[Theme.bg], 12, false, Theme.muted()), lp(-2, -2, 0, 4, 0, 0));
            col.addView(tv("Los cambios se guardan automáticamente.", 13, false, Theme.muted()), lp(-2, -2, 0, 16, 0, 0));
            return page("Personalizar la app", Theme.accent(), col);
        }
    }

    class Backup extends Screen {
        View build() {
            LinearLayout col = padded();
            LinearLayout info = card();
            LinearLayout ih = hbox();
            ih.setGravity(Gravity.CENTER_VERTICAL);
            ih.addView(iconBox("database", 44, Theme.accent(), Theme.onColor(Theme.accent()), true));
            TextView it = tv("Copia de seguridad manual", 17, true, Theme.fg());
            it.setPadding(dp(12), 0, 0, 0);
            ih.addView(it);
            info.addView(ih, lp(-1, -2, 0, 0, 0, 8));
            info.addView(tv("ODOS Discipulado no usa servidores ni internet: todo se guarda en tu teléfono. Haz respaldos periódicos para no perder tu información.", 14, false, Theme.muted()));
            info.addView(tv("Incluye tus datos, progreso, preferencias y formatos rellenados. La activación se conserva por separado.", 14, false, Theme.muted()), lp(-1, -2, 0, 8, 0, 0));
            col.addView(info, lp(-1, -2, 0, 0, 0, 14));
            col.addView(iconBtn("download", "Crear respaldo en el dispositivo", Theme.accent(), true, v -> {
                try {
                    String n = "ODOS_respaldo_" + Files.stampName() + ".json";
                    Files.saveToDownloads(MainActivity.this, n, "application/json", Store.exportBackup(MainActivity.this).getBytes("UTF-8"));
                    toast("Respaldo guardado en Descargas: " + n);
                } catch (Exception e) { toast("No se pudo crear el respaldo."); }
            }), lp(-1, -2, 0, 0, 0, 10));
            col.addView(iconBtn("share", "Compartir / exportar respaldo", Theme.accent(), false, v -> {
                try {
                    Files.share(MainActivity.this, "ODOS_respaldo_" + Files.stampName() + ".json", "application/json",
                            Store.exportBackup(MainActivity.this).getBytes("UTF-8"), "Respaldo ODOS Discipulado");
                } catch (Exception e) { toast("No se pudo compartir el respaldo."); }
            }), lp(-1, -2, 0, 0, 0, 10));
            col.addView(iconBtn("upload", "Restaurar desde un respaldo", Theme.accent(), false, v ->
                    new AlertDialog.Builder(MainActivity.this).setTitle("Restaurar respaldo")
                            .setMessage("Se reemplazarán tus datos actuales por los del respaldo. La activación no se modifica.")
                            .setPositiveButton("Elegir archivo", (d, w) -> {
                                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                i.addCategory(Intent.CATEGORY_OPENABLE);
                                i.setType("*/*");
                                startActivityForResult(i, REQ_RESTORE);
                            }).setNegativeButton("Cancelar", null).show()), lp(-1, -2, 0, 0, 0, 14));
            LinearLayout warn = hbox();
            warn.setGravity(Gravity.CENTER_VERTICAL);
            warn.setBackground(rr(0xFFFFF3CD, 14));
            warn.setPadding(dp(14), dp(12), dp(14), dp(12));
            warn.addView(icon("info", 24, 0xFF9A7200));
            TextView wt = tv("Guarda tus respaldos en un lugar seguro (memoria del celular, computadora o USB).", 13, false, 0xFF5C4600);
            wt.setPadding(dp(10), 0, 0, 0);
            warn.addView(wt);
            col.addView(warn);
            return page("Respaldo manual", Theme.accent(), col);
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_RESTORE && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                Store.importBackup(this, bo.toString("UTF-8"));
                Theme.load(this);
                toast("Respaldo restaurado correctamente.");
                if (Store.registered(this)) replaceAll(new Menu()); else replaceAll(new Register(true));
            } catch (Exception e) { toast("No se pudo restaurar: el archivo no es un respaldo válido."); }
        }
    }

    // ------------------------------------------------------------------ 9. Contacto, ayuda y donación

    class Contact extends Screen {
        View build() {
            LinearLayout col = padded();
            col.addView(contactBlock(), lp(-1, -2, 0, 0, 0, 12));
            col.addView(tv("Toca el correo para escribir desde tu aplicación de correo, o el teléfono para abrir WhatsApp.", 14, false, Theme.muted()));
            return page("Contacto", Theme.accent(), col);
        }
    }

    class Help extends Screen {
        int type = 0;
        String text = "";
        View build() {
            LinearLayout col = padded();
            String[] types = {"Sugerencia", "Solicitar ayuda", "Mensaje al creador", "Solicitar código de activación"};
            String[] tic = {"star", "chat_q", "mail", "key"};
            col.addView(tv("Envíanos tus sugerencias, dudas o solicita tu código de activación.", 14, false, Theme.muted()), lp(-1, -2, 0, 0, 0, 10));
            for (int i = 0; i < types.length; i++) {
                final int ti = i;
                boolean sel = i == type;
                LinearLayout r = hbox();
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(14), dp(12), dp(14), dp(12));
                r.setBackground(sel ? rr(Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                int fg = sel ? Theme.onColor(Theme.accent()) : Theme.fg();
                r.addView(icon(tic[i], 22, sel ? fg : Theme.accent()));
                TextView tt = tv(types[i], 15, true, fg);
                tt.setPadding(dp(12), 0, 0, 0);
                r.addView(tt);
                r.setOnClickListener(v -> { type = ti; text = ((EditText) root.findViewWithTag("msg")).getText().toString(); show(); });
                col.addView(r, lp(-1, -2, 0, 0, 0, 6));
            }
            col.addView(tv("Mensaje", 16, true, Theme.fg()), lp(-2, -2, 0, 12, 0, 4));
            final EditText et = new EditText(MainActivity.this);
            et.setTag("msg");
            et.setMinLines(5);
            et.setGravity(Gravity.TOP);
            et.setText(text);
            et.setHint("Escribe aquí tu mensaje…");
            et.setTextColor(Theme.fg());
            et.setHintTextColor(Theme.muted());
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            et.setBackground(outline(Theme.card(), Theme.line(), 14));
            et.setPadding(dp(12), dp(10), dp(12), dp(10));
            col.addView(et, lp(-1, -2, 0, 0, 0, 10));
            col.addView(iconBtn("mail", "Enviar por correo", Theme.accent(), true, v -> email("ODOS Discipulado: " + types[type], compose(types[type], et.getText().toString()))), lp(-1, -2, 0, 0, 0, 8));
            col.addView(iconBtn("phone", "Enviar por WhatsApp", 0xFF1FA855, true, v -> whatsapp(compose(types[type], et.getText().toString()))), lp(-1, -2, 0, 0, 0, 14));
            col.addView(contactBlock());
            return page("Sugerencias y ayuda", Theme.accent(), col);
        }
        String compose(String type, String msg) { return type + "\n\n" + msg + "\n\n" + who(); }
    }

    class Donation extends Screen {
        boolean tab() { return true; }
        View build() {
            int[] st = style("don");
            LinearLayout col = padded();
            col.addView(tabHeader("heart", "Donación"));
            LinearLayout c = vbox();
            c.setBackground(grad(st[0], st[1], 20));
            c.setPadding(dp(18), dp(18), dp(18), dp(18));
            c.addView(icon("heart", 36, 0xFFFFFFFF));
            c.addView(tv("¡Gracias por tu apoyo!", 22, true, 0xFFFFFFFF), lp(-2, -2, 0, 8, 0, 0));
            c.addView(tv("ODOS Discipulado se desarrolla con mucho cariño para bendecir el proceso de discipulado. Tu apoyo ayuda a mantener la app y a crear futuras mejoras.", 14, false, 0xFFFFFFFF), lp(-1, -2, 0, 6, 0, 0));
            col.addView(c, lp(-1, -2, 0, 0, 0, 12));
            LinearLayout v = card();
            v.addView(tv("Las donaciones son totalmente voluntarias. La aplicación funciona completa sin necesidad de donar.", 14, false, Theme.fg()));
            col.addView(v, lp(-1, -2, 0, 0, 0, 12));
            col.addView(contactBlock(), lp(-1, -2, 0, 0, 0, 12));
            String msg = "Hola, me gustaría apoyar el desarrollo de ODOS Discipulado. ¿Cómo puedo realizar una donación?\n\n" + who();
            col.addView(iconBtn("phone", "Pedir información por WhatsApp", 0xFF1FA855, true, x -> whatsapp(msg)), lp(-1, -2, 0, 0, 0, 8));
            col.addView(iconBtn("mail", "Pedir información por correo", st[0], true, x -> email("Donación ODOS Discipulado", msg)), lp(-1, -2, 0, 0, 0, 0));
            return tabPage(2, col);
        }
    }
}
