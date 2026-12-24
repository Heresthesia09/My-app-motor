package com.servismotor;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Takaran oli saat ganti: sisa yang keluar, yang diisi, dan penjelasan kalau menyusut. */
public class OliActivity extends Activity {
    private int id;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Takaran Oli");
        id = getIntent().getIntExtra("motor", 0);
        tampil();
    }

    private void tampil() {
        JSONObject m = Data.find(Data.motors(this), id);
        if (m == null) { finish(); return; }
        JSONArray r = m.optJSONArray("cekOli");
        JSONObject lalu = r == null || r.length() == 0 ? null : r.optJSONObject(r.length() - 1);
        int model = m.optInt("model");

        LinearLayout l = Ui.layar(this);
        Ui.teks(l, m.optString("nama") + " • " + m.optString("plat"), 18);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        EditText[] e = new EditText[3];
        Spek.pilih(this, l, model, pos -> {
            simpanModel(pos);
            // Hanya ganti angka bawaan, jangan timpa hasil riwayat
            if (e[0] != null && lalu == null) e[0].setText(String.valueOf(Spek.OLI_ML[pos]));
            if (e[2] != null) e[2].setText(String.valueOf(Spek.OLI_ML[pos]));
        });
        l.addView(form);

        e[0] = Ui.isian(form, "Diisi saat ganti oli sebelumnya (ml)",
                String.valueOf(lalu == null ? Spek.OLI_ML[model] : lalu.optInt("isi")), true);
        e[1] = Ui.isian(form, "Sisa oli lama yang keluar (ml), ukur dengan gelas takar", "", true);
        e[2] = Ui.isian(form, "Akan diisi (ml)", String.valueOf(Spek.OLI_ML[model]), true);
        CheckBox ganti = new CheckBox(this);
        ganti.setText("Oli sudah diganti hari ini (atur ulang alarm)");
        ganti.setChecked(true);
        form.addView(ganti);
        Ui.warna(Ui.tombol(form, "Analisa & Simpan", v -> {
            int sebelum = Ui.angka(e[0]), isi = Ui.angka(e[2]);
            String sisaTeks = e[1].getText().toString().trim();
            int sisa = Ui.angka(e[1]);
            if (sisaTeks.isEmpty() || sebelum <= 0 || isi <= 0) { pesan("Lengkapi semua takaran"); return; }
            if (sisa > 2000 || sebelum > 2000 || isi > 2000) { pesan("Takaran dalam ml, cek lagi"); return; }
            simpan(sebelum, sisa, isi, ganti.isChecked());
        }), Ui.BIRU);

        if (r == null) return;
        Ui.teks(l, "Riwayat takaran", 18).setTextColor(Ui.UNGU);
        for (int i = r.length() - 1; i >= 0; i--) {
            JSONObject c = r.optJSONObject(i);
            Ui.teks(l, Data.tanggal(c.optLong("tgl")) + " • " + c.optInt("km") + " km\nSebelumnya "
                    + c.optInt("sebelum") + " ml, sisa " + c.optInt("sisa") + " ml, diisi "
                    + c.optInt("isi") + " ml", 14);
        }
    }

    private void simpanModel(int pos) {
        JSONArray a = Data.motors(this);
        try {
            Data.find(a, id).put("model", pos);
        } catch (JSONException x) {
            throw new IllegalStateException(x);
        }
        Data.save(this, a);
    }

    private void simpan(int sebelum, int sisa, int isi, boolean sudahGanti) {
        JSONArray a = Data.motors(this);
        JSONObject m = Data.find(a, id);
        JSONObject s = Data.part(m, 0);
        int jarak = s == null ? -1 : m.optInt("km") - s.optInt("lastKm");
        String hasil = analisa(sebelum, sisa, isi, Spek.OLI_ML[m.optInt("model")], jarak,
                s == null ? 0 : s.optInt("intervalKm"));
        try {
            JSONArray r = m.optJSONArray("cekOli");
            if (r == null) r = new JSONArray();
            r.put(new JSONObject().put("tgl", System.currentTimeMillis()).put("km", m.optInt("km"))
                    .put("sebelum", sebelum).put("sisa", sisa).put("isi", isi));
            m.put("cekOli", r);
            if (sudahGanti) {
                if (s == null) s = new JSONObject().put("intervalKm", Data.KM[0])
                        .put("bulan", Data.BULAN[0]).put("jam", 8).put("menit", 0);
                s.put("lastDate", System.currentTimeMillis()).put("lastKm", m.optInt("km"));
                JSONArray riwayat = s.optJSONArray("riwayat");
                if (riwayat == null) riwayat = new JSONArray();
                riwayat.put(Data.tanggal(System.currentTimeMillis()) + " • " + m.optInt("km")
                        + " km • diisi " + isi + " ml");
                s.put("riwayat", riwayat);
                m.put(Data.KEY[0], s);
            }
        } catch (JSONException x) {
            throw new IllegalStateException(x);
        }
        Data.save(this, a);
        if (sudahGanti) {
            getSystemService(android.app.NotificationManager.class).cancel(Alarms.code(id, 0));
            Alarms.schedule(this, m, 0, true);
        }
        new AlertDialog.Builder(this).setTitle("Hasil analisa").setMessage(hasil)
                .setCancelable(false).setPositiveButton("OK", (d, w) -> tampil()).show();
    }

    /** Aturan tetap di dalam aplikasi (bukan AI). Batas persen adalah panduan aplikasi, bukan standar pabrik. */
    static String analisa(int sebelum, int sisa, int isi, int standar, int jarak, int interval) {
        int susut = Math.max(0, sebelum - sisa);
        int persen = Math.round(susut * 100f / sebelum);
        StringBuilder h = new StringBuilder("Berkurang " + susut + " ml (" + persen + "%)");
        if (jarak > 0) h.append(" selama ").append(jarak).append(" km");
        h.append(".\n\n");
        if (persen <= 15) {
            h.append("WAJAR. Sedikit berkurang itu normal, sebagian oli juga tertinggal di mesin.");
        } else if (persen <= 30) {
            h.append("PERLU DIPANTAU. Cek oli tiap 500 km, pastikan tidak ada rembesan di bawah mesin, "
                    + "dan jangan telat ganti.");
        } else {
            h.append("TERLALU MENYUSUT, sebaiknya periksa ke bengkel.\n\nKemungkinan penyebab:\n"
                    + "• Ring piston / dinding silinder aus: oli ikut terbakar, knalpot bisa berasap putih\n"
                    + "• Seal klep bocor: sering pada motor berumur lebih dari 5 tahun\n"
                    + "• Seal atau paking bocor: ada rembesan / tetesan oli\n"
                    + "• Mesin terlalu panas\n\nCek: asap knalpot, bercak oli di lantai, kondisi busi, "
                    + "lalu minta tes kompresi.");
        }
        if (interval > 0 && jarak > interval)
            h.append("\n\nGanti oli terlambat ").append(jarak - interval).append(" km dari jadwal.");
        if (isi > standar)
            h.append("\n\nPERHATIAN: isian ").append(isi).append(" ml melebihi takaran ").append(standar)
                    .append(" ml. Oli berlebih bisa merusak seal atau naik ke saringan udara.");
        else if (isi < standar)
            h.append("\n\nPERHATIAN: isian kurang dari takaran ").append(standar).append(" ml.");
        h.append("\n\nIni panduan awal, bukan diagnosis pasti.");
        return h.toString();
    }

    private void pesan(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
