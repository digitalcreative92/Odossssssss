package com.odos.discipulado;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Generación de PDF, guardado en Descargas y compartir. */
final class Files {
    static String safe(String s) { return s.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", ""); }
    static String dateStr() { return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date()); }
    static String timeStr() { return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()); }
    static String stampName() { return new SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(new Date()); }

    static String footer(Context c) {
        String n = Store.userName(c), r = Store.userRole(c);
        return "Nombre: " + n + "  ·  Responsabilidad: " + r + "  ·  Fecha: " + dateStr() + "  ·  Hora: " + timeStr();
    }

    static byte[] formPdf(Context c, FormModel m) throws Exception {
        InputStream in = c.getAssets().open(m.file);
        Bitmap bg = BitmapFactory.decodeStream(in);
        in.close();
        int W = Math.round(m.w), H = Math.round(m.h) + 34;
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(W, H, 1).create());
        Canvas cv = page.getCanvas();
        cv.drawColor(0xFFFFFFFF);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cv.drawBitmap(bg, null, new RectF(0, 0, m.w, m.h), p);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xFF0B2A6F);
        for (int i = 0; i < m.fields.size(); i++) {
            FormModel.Field f = m.fields.get(i);
            if (f.t.equals("check")) {
                if (m.check[i]) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f);
                    p.setColor(0xFF0B2A6F);
                    cv.drawLine(f.x + 3, f.y + 3, f.x + f.w - 3, f.y + f.h - 3, p);
                    cv.drawLine(f.x + f.w - 3, f.y + 3, f.x + 3, f.y + f.h - 3, p);
                }
            } else if (!m.text[i].isEmpty()) {
                float size = 10.5f;
                tp.setTextSize(size);
                float avail = f.w - 4;
                while (tp.measureText(m.text[i]) > avail && size > 5f) { size -= 0.5f; tp.setTextSize(size); }
                cv.drawText(m.text[i], f.x + 2, f.y - 3, tp);
            }
        }
        for (int i = 0; i < m.circles.length; i++) {
            if (m.quarter == i + 1) {
                float[] c0 = m.circles[i];
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x661E6FD9);
                cv.drawCircle(c0[0], c0[1], c0[2], p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setColor(0xFF1E6FD9);
                cv.drawCircle(c0[0], c0[1], c0[2] - 1, p);
            }
        }
        if (m.year > 0) {
            Paint yp = new Paint(Paint.ANTI_ALIAS_FLAG);
            yp.setColor(0xFF000000);
            yp.setFakeBoldText(true);
            float[] y = m.yearRect;
            yp.setTextSize((y[3] - y[1]) * 0.85f);
            yp.setTextAlign(Paint.Align.CENTER);
            cv.drawText(String.valueOf(m.year), (y[0] + y[2]) / 2f, y[3] - (y[3] - y[1]) * 0.15f, yp);
        }
        Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
        fp.setColor(0xFF444444);
        fp.setTextSize(8.5f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(0.6f);
        p.setColor(0xFFBBBBBB);
        cv.drawLine(20, m.h + 8, W - 20, m.h + 8, p);
        String ft = footer(c);
        while (fp.measureText(ft) > W - 40 && fp.getTextSize() > 5) fp.setTextSize(fp.getTextSize() - 0.5f);
        cv.drawText(ft, 20, m.h + 22, fp);
        doc.finishPage(page);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        doc.writeTo(bo);
        doc.close();
        return bo.toByteArray();
    }

    /** Guarda en la carpeta Descargas del teléfono. */
    static Uri saveToDownloads(Context c, String name, String mime, byte[] data) throws Exception {
        ContentValues cvv = new ContentValues();
        cvv.put(MediaStore.Downloads.DISPLAY_NAME, name);
        cvv.put(MediaStore.Downloads.MIME_TYPE, mime);
        cvv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri u = c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cvv);
        if (u == null) throw new Exception("No se pudo crear el archivo");
        OutputStream os = c.getContentResolver().openOutputStream(u);
        os.write(data);
        os.close();
        return u;
    }

    static void share(Activity a, String name, String mime, byte[] data, String title) throws Exception {
        File dir = new File(a.getCacheDir(), "share");
        dir.mkdirs();
        File f = new File(dir, name);
        FileOutputStream fo = new FileOutputStream(f);
        fo.write(data);
        fo.close();
        Uri u = FileProvider.getUriForFile(a, "com.odos.discipulado.files", f);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.putExtra(Intent.EXTRA_SUBJECT, title);
        i.putExtra(Intent.EXTRA_TEXT, footer(a));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        a.startActivity(Intent.createChooser(i, "Compartir"));
    }
}
