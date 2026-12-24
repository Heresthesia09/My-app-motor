package com.servismotor;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Penyimpanan data (JSON di SharedPreferences) dan hitungan jatuh tempo. */
final class Data {
    static final String[] KEY = {"oli", "cvt", "udara", "gardan", "kampas", "olirem"};
    static final String[] NAMA = {"Ganti Oli Mesin", "Service CVT", "Ganti Saringan Udara",
            "Ganti Oli Gardan", "Ganti Kampas Rem", "Ganti Oli Rem"};
    // Nilai awal saja, bisa diubah pengguna
    static final int[] KM = {2000, 8000, 16000, 8000, 10000, 20000};
    static final int[] BULAN = {2, 6, 12, 6, 12, 24};
    static final String[] JENIS_OLI = {"Mineral", "Semi Sintetik", "Full Sintetik"};

    static JSONArray motors(Context c) {
        try {
            return new JSONArray(c.getSharedPreferences("data", 0).getString("motors", "[]"));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static void save(Context c, JSONArray a) {
        c.getSharedPreferences("data", 0).edit().putString("motors", a.toString()).apply();
    }

    static JSONObject find(JSONArray a, int id) {
        for (int i = 0; i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i);
            if (m.optInt("id") == id) return m;
        }
        return null;
    }

    static int nextId(Context c) {
        int id = c.getSharedPreferences("data", 0).getInt("lastId", 0) + 1;
        c.getSharedPreferences("data", 0).edit().putInt("lastId", id).apply();
        return id;
    }

    /** Data satu sparepart, null kalau belum pernah diisi. */
    static JSONObject part(JSONObject m, int i) {
        return m.optJSONObject(KEY[i]);
    }

    static String tanggal(long ms) {
        return new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID")).format(ms);
    }

    static long jamPada(long ms, int jam, int menit) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(ms);
        k.set(Calendar.HOUR_OF_DAY, jam);
        k.set(Calendar.MINUTE, menit);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        return k.getTimeInMillis();
    }

    static int kmTarget(JSONObject p) {
        return p.optInt("lastKm") + p.optInt("intervalKm");
    }

    /** Waktu alarm: mana yang lebih dulu, patokan bulan atau perkiraan tercapainya KM. */
    static long jatuhTempo(JSONObject m, JSONObject p) {
        Calendar k = Calendar.getInstance();
        long hasil = Long.MAX_VALUE;
        if (p.optInt("bulan") > 0) {
            k.setTimeInMillis(p.optLong("lastDate"));
            k.add(Calendar.MONTH, p.optInt("bulan"));
            hasil = k.getTimeInMillis();
        }
        int perHari = m.optInt("kmHari");
        if (perHari > 0 && p.optInt("intervalKm") > 0) {
            int sisa = Math.max(0, kmTarget(p) - m.optInt("km"));
            k.setTimeInMillis(m.optLong("kmDate", System.currentTimeMillis()));
            k.add(Calendar.DATE, (int) Math.ceil(sisa / (double) perHari));
            hasil = Math.min(hasil, k.getTimeInMillis());
        }
        if (p.optInt("intervalKm") > 0 && m.optInt("km") >= kmTarget(p)) {
            hasil = Math.min(hasil, System.currentTimeMillis());
        }
        if (hasil == Long.MAX_VALUE) return hasil;
        return jamPada(hasil, p.optInt("jam", 8), p.optInt("menit"));
    }

    static boolean lewat(JSONObject m, JSONObject p) {
        boolean km = p.optInt("intervalKm") > 0 && m.optInt("km") >= kmTarget(p);
        return km || jatuhTempo(m, p) <= System.currentTimeMillis();
    }
}
