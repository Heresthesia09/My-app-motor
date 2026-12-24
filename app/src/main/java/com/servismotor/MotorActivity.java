package com.servismotor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.*;

public class MotorActivity extends Activity {
    private int id;
    private String foto = "";
    private String draftNama, draftPlat, draftKm, draftHari;
    private EditText nama, plat, km, kmHari;
    private boolean muatUlang; // KM bisa berubah di halaman Update KM

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getIntExtra("motor", 0);
        if (b != null) {
            id = b.getInt("id");
            foto = b.getString("foto", "");
            draftNama = b.getString("nama");
            draftPlat = b.getString("plat");
            draftKm = b.getString("km");
            draftHari = b.getString("hari");
            muatUlang = b.getBoolean("muatUlang");
        } else if (id > 0) {
            JSONObject m = Data.find(Data.motors(this), id);
            if (m != null) foto = m.optString("foto");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        simpanDraft();
        b.putInt("id", id);
        b.putString("foto", foto);
        b.putString("nama", draftNama);
        b.putString("plat", draftPlat);
        b.putString("km", draftKm);
        b.putString("hari", draftHari);
        b.putBoolean("muatUlang", muatUlang);
    }

    private void simpanDraft() {
        if (nama == null) return;
        draftNama = nama.getText().toString();
        draftPlat = plat.getText().toString();
        draftKm = km.getText().toString();
        draftHari = kmHari.getText().toString();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (muatUlang) {
            muatUlang = false;
            draftNama = draftPlat = draftKm = draftHari = null;
            nama = null;
        }
        tampil();
    }

    @Override
    protected void onPause() {
        super.onPause();
        simpanDraft();
    }

    private void tampil() {
        JSONObject m = id > 0 ? Data.find(Data.motors(this), id) : null;
        setTitle(m == null ? "Tambah Motor" : m.optString("nama"));
        LinearLayout l = Ui.layar(this);
        Ui.foto(l, foto);
        Ui.tombol(l, "Pilih Foto Motor", v -> {
            simpanDraft();
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 2);
        });
        nama = Ui.isian(l, "Nama / tipe motor", draftNama != null ? draftNama
                : m == null ? "" : m.optString("nama"), false);
        plat = Ui.isian(l, "Plat nomor", draftPlat != null ? draftPlat
                : m == null ? "" : m.optString("plat"), false);
        km = Ui.isian(l, "KM sekarang (lihat speedometer)", draftKm != null ? draftKm
                : m == null ? "" : String.valueOf(m.optInt("km")), true);
        kmHari = Ui.isian(l, "Rata-rata pemakaian km per hari (0 = tidak dipakai)",
                draftHari != null ? draftHari
                : m == null ? "20" : String.valueOf(m.optInt("kmHari")), true);
        Ui.tombol(l, "Simpan Motor", v -> simpan());

        if (m == null) return;
        Ui.warna(Ui.tombol(l, "Update KM / Touring", v -> {
            muatUlang = true;
            startActivity(new Intent(this, KmActivity.class).putExtra("motor", id));
        }), Ui.BIRU);
        Ui.warna(Ui.tombol(l, "Takaran Oli",
                v -> startActivity(new Intent(this, OliActivity.class).putExtra("motor", id))), Ui.BIRU);
        Ui.teks(l, "Perawatan", 20);
        for (int i = 0; i < Data.KEY.length; i++) {
            final int part = i;
            JSONObject s = Data.part(m, i);
            String info = "Belum diatur";
            if (s != null) {
                long t = Data.jatuhTempo(m, s);
                info = (Data.lewat(m, s) ? "HARUS DIGANTI" : "Jadwal: "
                        + (t == Long.MAX_VALUE ? "-" : Data.tanggal(t)))
                        + (s.optInt("intervalKm") > 0 ? "\natau di " + Data.kmTarget(s) + " km" : "");
            }
            Ui.tombol(l, Data.NAMA[i] + "\n" + info, v -> startActivity(
                    new Intent(this, PartActivity.class).putExtra("motor", id).putExtra("part", part)));
        }
        Ui.warna(Ui.tombol(l, "Hapus Motor", v -> new AlertDialog.Builder(this)
                .setMessage("Hapus motor ini beserta semua alarmnya?")
                .setPositiveButton("Hapus", (d, w) -> hapus())
                .setNegativeButton("Batal", null).show()), Ui.MERAH);
    }

    private void simpan() {
        if (nama.getText().toString().trim().isEmpty() || plat.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Nama dan plat nomor wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONArray a = Data.motors(this);
        JSONObject m = id > 0 ? Data.find(a, id) : null;
        try {
            if (m == null) {
                id = Data.nextId(this);
                m = new JSONObject().put("id", id);
                a.put(m);
            }
            // Tanggal pencatatan KM hanya berubah kalau angkanya berubah
            if (!m.has("kmDate") || m.optInt("km") != Ui.angka(km))
                m.put("kmDate", System.currentTimeMillis());
            m.put("nama", nama.getText().toString().trim());
            m.put("plat", plat.getText().toString().trim().toUpperCase());
            m.put("km", Ui.angka(km));
            m.put("kmHari", Ui.angka(kmHari));
            m.put("foto", foto);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        Data.save(this, a);
        for (int p = 0; p < Data.KEY.length; p++) Alarms.schedule(this, m, p, true);
        Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show();
        draftNama = draftPlat = draftKm = draftHari = null;
        nama = null;
        tampil();
    }

    private void hapus() {
        JSONArray a = Data.motors(this);
        for (int i = a.length() - 1; i >= 0; i--)
            if (a.optJSONObject(i).optInt("id") == id) a.remove(i);
        Data.save(this, a);
        for (int p = 0; p < Data.KEY.length; p++) Alarms.cancel(this, id, p);
        finish();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req != 2 || res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        File tujuan = new File(getFilesDir(), "foto_" + System.currentTimeMillis());
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(tujuan)) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            foto = tujuan.getAbsolutePath();
            Toast.makeText(this, "Tekan Simpan Motor untuk menyimpan foto", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(this, "Gagal mengambil foto", Toast.LENGTH_SHORT).show();
        }
    }
}
