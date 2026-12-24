package com.servismotor;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.Locale;

public class PartActivity extends Activity {
    private int id, part, jam, menit;
    private long tanggal;
    private EditText lastKm, interval, bulan, merk;
    private Spinner jenis;
    private Button tombolTanggal, tombolJam;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getIntExtra("motor", 0);
        part = getIntent().getIntExtra("part", 0);
        setTitle(Data.NAMA[part]);
        JSONObject m = Data.find(Data.motors(this), id);
        if (m == null) { finish(); return; }
        JSONObject s = Data.part(m, part);
        if (s == null) s = new JSONObject();
        tanggal = b != null ? b.getLong("tanggal") : s.optLong("lastDate", System.currentTimeMillis());
        jam = b != null ? b.getInt("jam") : s.optInt("jam", 8);
        menit = b != null ? b.getInt("menit") : s.optInt("menit", 0);

        LinearLayout l = Ui.layar(this);
        Ui.teks(l, m.optString("nama") + " • " + m.optString("plat"), 18);
        Ui.teks(l, "Tanggal terakhir ganti / servis", 14);
        tombolTanggal = Ui.tombol(l, "", v -> pilihTanggal());
        lastKm = Ui.isian(l, "KM saat terakhir ganti",
                String.valueOf(s.optInt("lastKm", m.optInt("km"))), true);
        interval = Ui.isian(l, "Ganti setiap berapa KM (0 = tidak dipakai)",
                String.valueOf(s.optInt("intervalKm", Data.KM[part])), true);
        bulan = Ui.isian(l, "Atau setiap berapa bulan (0 = tidak dipakai)",
                String.valueOf(s.optInt("bulan", Data.BULAN[part])), true);

        boolean oli = Data.KEY[part].startsWith("oli") || Data.KEY[part].equals("gardan");
        if (part == 0) {
            Ui.teks(l, "Jenis oli", 14);
            jenis = new Spinner(this);
            jenis.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, Data.JENIS_OLI));
            jenis.setSelection(s.optInt("jenis", 0));
            l.addView(jenis);
        }
        if (oli) merk = Ui.isian(l, part == 5 ? "Merk / jenis (mis. DOT 3, DOT 4)"
                : "Merk / kekentalan oli", s.optString("merk"), false);

        Ui.teks(l, "Jam alarm", 14);
        tombolJam = Ui.tombol(l, "", v -> new TimePickerDialog(this, (p, h, mnt) -> {
            jam = h;
            menit = mnt;
            label();
        }, jam, menit, true).show());

        Ui.tombol(l, "Simpan & Pasang Alarm", v -> simpan(false));
        Ui.tombol(l, "Sudah Diganti Hari Ini", v -> simpan(true));

        JSONArray r = s.optJSONArray("riwayat");
        if (r != null && r.length() > 0) {
            Ui.teks(l, "Riwayat", 18);
            for (int i = r.length() - 1; i >= 0; i--) Ui.teks(l, r.optString(i), 14);
        }
        label();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putLong("tanggal", tanggal);
        b.putInt("jam", jam);
        b.putInt("menit", menit);
    }

    private void label() {
        tombolTanggal.setText(Data.tanggal(tanggal));
        tombolJam.setText(String.format(Locale.US, "%02d:%02d", jam, menit));
    }

    private void pilihTanggal() {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(tanggal);
        DatePickerDialog d = new DatePickerDialog(this, (p, y, mo, day) -> {
            k.set(y, mo, day);
            tanggal = k.getTimeInMillis();
            label();
        }, k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        d.show();
    }

    private void simpan(boolean baruDiganti) {
        if (Ui.angka(interval) == 0 && Ui.angka(bulan) == 0) {
            Toast.makeText(this, "Isi patokan KM atau bulan", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONArray a = Data.motors(this);
        JSONObject m = Data.find(a, id);
        try {
            JSONObject s = Data.part(m, part);
            if (s == null) s = new JSONObject();
            if (baruDiganti) {
                tanggal = System.currentTimeMillis();
                lastKm.setText(String.valueOf(m.optInt("km")));
                JSONArray r = s.optJSONArray("riwayat");
                if (r == null) r = new JSONArray();
                r.put(Data.tanggal(tanggal) + " • " + m.optInt("km") + " km"
                        + (jenis != null ? " • " + jenis.getSelectedItem() : "")
                        + (merk != null ? " " + merk.getText() : ""));
                s.put("riwayat", r);
                getSystemService(android.app.NotificationManager.class)
                        .cancel(Alarms.code(id, part));
            }
            s.put("lastDate", tanggal).put("lastKm", Ui.angka(lastKm))
                    .put("intervalKm", Ui.angka(interval)).put("bulan", Ui.angka(bulan))
                    .put("jam", jam).put("menit", menit);
            if (jenis != null) s.put("jenis", jenis.getSelectedItemPosition());
            if (merk != null) s.put("merk", merk.getText().toString().trim());
            m.put(Data.KEY[part], s);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        Data.save(this, a);
        Alarms.schedule(this, m, part, true);
        Toast.makeText(this, "Alarm dipasang", Toast.LENGTH_SHORT).show();
        finish();
    }
}
