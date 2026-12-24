package com.servismotor;

import android.app.Activity;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.view.View;
import java.util.function.IntConsumer;

/** Data teknis per tipe motor. Sumber ditulis di SUMBER-DATA.md. */
final class Spek {
    static final String[] MODEL = {"Honda BeAT Deluxe 2024 CBS", "Honda Scoopy 2013", "Honda Vario 110 Karbu 2011"};
    static final int[] OLI_ML = {650, 700, 700};          // penggantian berkala
    static final int[] GARDAN_ML = {120, 120, 100};       // penggantian berkala

    static final String TIDAK_ADA = "Belum ada data terverifikasi";

    // {bagian, BeAT 2024, Scoopy 2013, Vario 110 karbu}
    // * = acuan umum / motor sejenis, bukan dari manual tipe ini
    static final String[][] TORSI = {
            {"Mur puli depan CVT", "59 Nm *", "59 Nm *", "59 Nm *"},
            {"Mur puli belakang / mangkok kopling", "49 Nm *", "49 Nm *", "49 Nm *"},
            {"Baut pembuangan oli mesin", TIDAK_ADA, "24 Nm *", "24 Nm"},
            {"Tutup saringan oli mesin", TIDAK_ADA, "20 Nm *", "20 Nm"},
            {"Busi", TIDAK_ADA, "16 Nm *", TIDAK_ADA},
            {"Baut oli gardan (cek / buang)", TIDAK_ADA, "13 Nm *", "13 Nm"},
            {"Mur as roda depan", "59 Nm *", "59 Nm *", "59 Nm *"},
            {"Mur as roda belakang", TIDAK_ADA, "118 Nm *", "118 Nm *"},
    };

    /** Daftar pilihan tipe motor. */
    static void pilih(Activity a, LinearLayout l, int awal, IntConsumer ganti) {
        Spinner s = new Spinner(a);
        s.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, MODEL));
        s.setSelection(awal);
        l.addView(s);
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { ganti.accept(pos); }

            @Override
            public void onNothingSelected(AdapterView<?> p) { }
        });
    }
}
