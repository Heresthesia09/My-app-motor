package com.servismotor;

import android.app.Activity;
import android.graphics.ImageDecoder;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.io.File;

/** Pembuat tampilan sederhana. */
final class Ui {
    static final int BIRU = 0xFF1E40AF, UNGU = 0xFF7B1FA2, MERAH = 0xFFD32F2F;

    static void warna(Button b, int w) {
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(w));
        b.setTextColor(android.graphics.Color.WHITE);
    }

    /** Logo dengan garis gradasi biru, ungu, merah. */
    static void kepala(LinearLayout l) {
        ImageView logo = new ImageView(l.getContext());
        logo.setImageResource(R.drawable.logo);
        l.addView(logo, new LinearLayout.LayoutParams(-1, dp(l, 140)));
        View garis = new View(l.getContext());
        garis.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BIRU, UNGU, MERAH}));
        l.addView(garis, new LinearLayout.LayoutParams(-1, dp(l, 6)));
    }

    static int dp(View v, int n) {
        return Math.round(n * v.getResources().getDisplayMetrics().density);
    }

    static LinearLayout layar(Activity a) {
        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(l, 16);
        l.setPadding(p, p, p, p);
        s.addView(l);
        a.setContentView(s);
        return l;
    }

    static TextView teks(LinearLayout l, String s, int sp) {
        TextView t = new TextView(l.getContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setPadding(0, dp(l, 6), 0, dp(l, 6));
        l.addView(t);
        return t;
    }

    static Button tombol(LinearLayout l, String s, View.OnClickListener klik) {
        Button b = new Button(l.getContext());
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(klik);
        warna(b, UNGU);
        l.addView(b);
        return b;
    }

    static EditText isian(LinearLayout l, String label, String nilai, boolean angka) {
        teks(l, label, 14);
        EditText e = new EditText(l.getContext());
        e.setText(nilai);
        e.setSingleLine(true);
        e.setInputType(angka ? InputType.TYPE_CLASS_NUMBER
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        l.addView(e);
        return e;
    }

    static int angka(EditText e) {
        try {
            return Integer.parseInt(e.getText().toString().trim());
        } catch (NumberFormatException x) {
            return 0;
        }
    }

    static void foto(LinearLayout l, String path) {
        if (path.isEmpty() || !new File(path).exists()) return;
        try {
            ImageView v = new ImageView(l.getContext());
            v.setImageBitmap(ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(new File(path)), (d, info, src) -> {
                        int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                        float skala = Math.min(1f, 1200f / Math.max(w, h));
                        d.setTargetSize(Math.max(1, (int) (w * skala)), Math.max(1, (int) (h * skala)));
                    }));
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            l.addView(v, new LinearLayout.LayoutParams(-1, dp(l, 180)));
        } catch (java.io.IOException e) {
            teks(l, "Foto tidak bisa dibuka", 14);
        }
    }
}
