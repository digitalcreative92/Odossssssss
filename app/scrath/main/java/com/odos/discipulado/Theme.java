package com.odos.discipulado;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;

/** Preferencias de apariencia (guardadas localmente). */
final class Theme {
    static final String[] FONT_NAMES = {"Clásica", "Serif", "Monoespaciada", "Condensada", "Casual"};
    static final String[] FONT_FAMILY = {"sans-serif", "serif", "monospace", "sans-serif-condensed", "casual"};
    static final String[] SIZE_NAMES = {"Muy pequeña", "Pequeña", "Mediana", "Grande", "Muy grande"};
    static final float[] SIZE_SCALE = {0.85f, 1.0f, 1.15f, 1.3f, 1.5f};
    static final String[] COLOR_NAMES = {"Azul real", "Azul cielo", "Verde", "Naranja", "Morado"};
    static final int[] COLORS = {0xFF2540C8, 0xFF1E88E5, 0xFF2E9E4F, 0xFFE07A1F, 0xFF7B3FC4};
    static final String[] BG_NAMES = {"Azul claro", "Blanco", "Crema", "Menta", "Oscuro"};
    static final int[] BGS = {0xFFF2F6FD, 0xFFFFFFFF, 0xFFFBF6EA, 0xFFEAF7F0, 0xFF101A33};

    static int font = 0, size = 1, color = 0, bg = 0;

    static void load(Context c) {
        font = Store.ui(c).getInt("font", 0);
        size = Store.ui(c).getInt("size", 1);
        color = Store.ui(c).getInt("color", 0);
        bg = Store.ui(c).getInt("bg", 0);
    }

    static void save(Context c) {
        Store.ui(c).edit().putInt("font", font).putInt("size", size).putInt("color", color).putInt("bg", bg).commit();
    }

    static boolean dark() { return bg == 4; }
    static int accent() { return COLORS[color]; }
    static int background() { return BGS[bg]; }
    static int fg() { return dark() ? 0xFFF1F4FB : 0xFF14217A; }
    static int muted() { return dark() ? 0xFFB5BEDB : 0xFF55627F; }
    static int card() { return dark() ? 0xFF1B2850 : 0xFFFFFFFF; }
    static int line() { return dark() ? 0xFF33437A : 0xFFD9E2F2; }
    static float scale() { return SIZE_SCALE[size]; }
    static Typeface typeface(boolean bold) {
        return Typeface.create(FONT_FAMILY[font], bold ? Typeface.BOLD : Typeface.NORMAL);
    }
    static boolean lightColor(int c) {
        double l = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
        return l > 0.66;
    }
    static int onColor(int c) { return lightColor(c) ? 0xFF14217A : 0xFFFFFFFF; }
    static int tint(int c, float a) { return Color.argb(Math.round(255 * a), Color.red(c), Color.green(c), Color.blue(c)); }
}
