package com.servismotor;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Calendar;

/** Catat jarak harian / touring, KM motor dijumlahkan otomatis. */
public class KmActivity extends Activity {
    private int id;
    private long tanggal;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Update KM");
        id = getIntent().getIntExtra("motor", 0);
        tanggal = b != null ? b.getLong("tanggal") : System.currentTimeMillis();
        tampil();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putLong("tanggal", tanggal);
    }

    private void tampil() {
        JSONObject m = Data.find(Data.motors(this), id);
        if (m == null) { finish(); return; }
        LinearLayout l = Ui.layar(this);
        Ui.teks(l, m.optString("nama") + " • " + m.optString("plat"), 18);
        Ui.teks(l, "KM sekarang: " + m.optInt("km"), 24).setTextColor(Ui.BIRU);

        Ui.teks(l, "Tambah perjalanan", 18).setTextColor(Ui.UNGU);
        EditText jarak = Ui.isian(l, "Jarak (km)", "", true);
        EditText ket = Ui.isian(l, "Keterangan (mis. Touring Bandung)", "", false);
        Button tgl = Ui.tombol(l, Data.tanggal(tanggal), null);
        tgl.setOnClickListener(v -> {
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(tanggal);
            DatePickerDialog d = new DatePickerDialog(this, (p, y, mo, day) -> {
                k.set(y, mo, day);
                tanggal = k.getTimeInMillis();
                tgl.setText(Data.tanggal(tanggal));
            }, k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH));
            d.getDatePicker().setMaxDate(System.currentTimeMillis());
            d.show();
        });
        Ui.warna(Ui.tombol(l, "Cek dulu (rencana touring)", v -> cek(Ui.angka(jarak))), Ui.BIRU);
        Ui.tombol(l, "Tambahkan ke KM motor",
                v -> tambah(Ui.angka(jarak), ket.getText().toString().trim()));

        Ui.teks(l, "Koreksi sesuai speedometer", 18).setTextColor(Ui.UNGU);
        EditText odo = Ui.isian(l, "KM di speedometer", String.valueOf(m.optInt("km")), true);
        Ui.tombol(l, "Simpan KM speedometer", v -> setKm(Ui.angka(odo)));

        JSONArray r = m.optJSONArray("perjalanan");
        if (r == null || r.length() == 0) return;
        Calendar senin = Calendar.getInstance();
        while (senin.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) senin.add(Calendar.DATE, -1);
        long awal = Data.jamPada(senin.getTimeInMillis(), 0, 0);
        int minggu = 0;
        for (int i = 0; i < r.length(); i++) {
            JSONObject p = r.optJSONObject(i);
            if (p.optLong("tgl") >= awal) minggu += p.optInt("km");
        }
        Ui.teks(l, "Total minggu ini: " + minggu + " km", 18).setTextColor(Ui.MERAH);
        for (int i = r.length() - 1; i >= 0; i--) {
            JSONObject p = r.optJSONObject(i);
            Ui.teks(l, Data.tanggal(p.optLong("tgl")) + "\n+" + p.optInt("km") + " km  "
                    + p.optString("ket"), 14);
        }
        Ui.warna(Ui.tombol(l, "Batalkan catatan terakhir", v -> new AlertDialog.Builder(this)
                .setMessage("Hapus catatan terakhir dan kurangi KM-nya?")
                .setPositiveButton("Hapus", (d, w) -> batal())
                .setNegativeButton("Tidak", null).show()), Ui.MERAH);
    }

    /** Apa saja yang jatuh tempo kalau KM bertambah sekian. */
    private void cek(int jarak) {
        if (jarak <= 0) { pesan("Isi jarak dulu"); return; }
        JSONObject m = Data.find(Data.motors(this), id);
        int nanti = m.optInt("km") + jarak;
        StringBuilder s = new StringBuilder("KM setelah touring: " + nanti + "\n");
        boolean ada = false;
        for (int i = 0; i < Data.KEY.length; i++) {
            JSONObject p = Data.part(m, i);
            if (p == null || p.optInt("intervalKm") == 0) continue;
            ada = true;
            int sisa = Data.kmTarget(p) - nanti;
            s.append("\n").append(Data.NAMA[i]).append(": ")
                    .append(sisa <= 0 ? "GANTI sebelum berangkat" : "aman, sisa " + sisa + " km");
        }
        if (!ada) s.append("\nBelum ada sparepart yang diatur dengan patokan KM.");
        new AlertDialog.Builder(this).setMessage(s).setPositiveButton("OK", null).show();
    }

    private void tambah(int jarak, String ket) {
        if (jarak <= 0) { pesan("Isi jarak dulu"); return; }
        JSONArray a = Data.motors(this);
        JSONObject m = Data.find(a, id);
        try {
            JSONArray r = m.optJSONArray("perjalanan");
            if (r == null) r = new JSONArray();
            r.put(new JSONObject().put("tgl", tanggal).put("km", jarak).put("ket", ket));
            m.put("perjalanan", r).put("km", m.optInt("km") + jarak);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        selesai(a, m, "KM ditambah " + jarak);
    }

    private void batal() {
        JSONArray a = Data.motors(this);
        JSONObject m = Data.find(a, id);
        JSONArray r = m.optJSONArray("perjalanan");
        JSONObject p = (JSONObject) r.remove(r.length() - 1);
        try {
            m.put("km", Math.max(0, m.optInt("km") - p.optInt("km")));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        selesai(a, m, "Catatan dihapus");
    }

    private void setKm(int km) {
        JSONArray a = Data.motors(this);
        JSONObject m = Data.find(a, id);
        if (km <= 0) { pesan("Isi KM speedometer"); return; }
        try {
            m.put("km", km);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        selesai(a, m, "KM diperbarui");
    }

    private void selesai(JSONArray a, JSONObject m, String teks) {
        try {
            m.put("kmDate", System.currentTimeMillis());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        Data.save(this, a);
        for (int i = 0; i < Data.KEY.length; i++) Alarms.schedule(this, m, i, true);
        pesan(teks);
        tampil();
    }

    private void pesan(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
