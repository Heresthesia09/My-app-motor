package com.servismotor;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

public class TorsiActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Torsi Baut & Mur");
        LinearLayout l = Ui.layar(this);
        LinearLayout isi = new LinearLayout(this);
        isi.setOrientation(LinearLayout.VERTICAL);
        Spek.pilih(this, l, 0, model -> {
            isi.removeAllViews();
            for (String[] t : Spek.TORSI) {
                Ui.teks(isi, t[0], 14);
                Ui.teks(isi, t[model + 1], 20).setTextColor(
                        t[model + 1].equals(Spek.TIDAK_ADA) ? Ui.MERAH : Ui.BIRU);
            }
            Ui.teks(isi, "Oli mesin: " + Spek.OLI_ML[model] + " ml\nOli gardan: "
                    + Spek.GARDAN_ML[model] + " ml", 18).setTextColor(Ui.UNGU);
            Ui.teks(isi, "* Angka acuan umum / motor sejenis. Pastikan dengan buku pedoman reparasi "
                    + "atau bengkel AHASS sebelum dipakai. Gunakan kunci torsi.", 14);
        });
        l.addView(isi);
    }
}
