package com.odos.discipulado;

import android.content.Context;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Definición de un formato (campos sobre el diseño original) y los datos que el usuario ha rellenado. */
final class FormModel {
    static final class Field { String t; float x, y, w, h; }

    String id, title, file;
    float w, h;
    final List<Field> fields = new ArrayList<>();
    float[][] circles;
    float[] yearRect;
    String[] text;
    boolean[] check;
    int quarter = 0;
    int year = 0;

    static String readAsset(Context c, String path) throws Exception {
        InputStream in = c.getAssets().open(path);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }

    static JSONObject all(Context c) throws Exception { return new JSONObject(readAsset(c, "forms.json")); }

    static FormModel load(Context c, String id) throws Exception {
        JSONObject o = all(c).getJSONObject(id);
        FormModel m = new FormModel();
        m.id = id;
        m.title = o.getString("title");
        m.file = o.getString("file");
        m.w = (float) o.getDouble("w");
        m.h = (float) o.getDouble("h");
        JSONArray fa = o.getJSONArray("fields");
        for (int i = 0; i < fa.length(); i++) {
            JSONObject f = fa.getJSONObject(i);
            Field fl = new Field();
            fl.t = f.getString("t");
            fl.x = (float) f.getDouble("x");
            fl.y = (float) f.getDouble("y");
            fl.w = (float) f.getDouble("w");
            fl.h = f.has("h") ? (float) f.getDouble("h") : 0f;
            m.fields.add(fl);
        }
        JSONArray ca = o.getJSONArray("circles");
        m.circles = new float[ca.length()][3];
        for (int i = 0; i < ca.length(); i++) {
            JSONArray r = ca.getJSONArray(i);
            for (int j = 0; j < 3; j++) m.circles[i][j] = (float) r.getDouble(j);
        }
        JSONArray ya = o.getJSONArray("year");
        m.yearRect = new float[4];
        for (int j = 0; j < 4; j++) m.yearRect[j] = (float) ya.getDouble(j);
        m.text = new String[m.fields.size()];
        m.check = new boolean[m.fields.size()];
        for (int i = 0; i < m.text.length; i++) m.text[i] = "";
        String s = Store.data(c).getString("form_" + id, null);
        if (s != null) {
            try {
                JSONObject st = new JSONObject(s);
                m.quarter = st.optInt("q", 0);
                m.year = st.optInt("y", 0);
                JSONObject tx = st.optJSONObject("f");
                if (tx != null) for (int i = 0; i < m.text.length; i++) m.text[i] = tx.optString("" + i, "");
                JSONObject ck = st.optJSONObject("c");
                if (ck != null) for (int i = 0; i < m.check.length; i++) m.check[i] = ck.optBoolean("" + i, false);
            } catch (Exception ignored) { }
        }
        return m;
    }

    void save(Context c) {
        try {
            JSONObject st = new JSONObject();
            st.put("q", quarter);
            st.put("y", year);
            JSONObject tx = new JSONObject();
            JSONObject ck = new JSONObject();
            for (int i = 0; i < text.length; i++) {
                if (!text[i].isEmpty()) tx.put("" + i, text[i]);
                if (check[i]) ck.put("" + i, true);
            }
            st.put("f", tx);
            st.put("c", ck);
            Store.data(c).edit().putString("form_" + id, st.toString()).commit();
        } catch (Exception ignored) { }
    }

    void clear(Context c) {
        for (int i = 0; i < text.length; i++) { text[i] = ""; check[i] = false; }
        quarter = 0;
        year = 0;
        save(c);
    }
}
