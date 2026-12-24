package com.servismotor;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        LinearLayout l = Ui.layar(this);
        Ui.kepala(l);
        Ui.warna(Ui.tombol(l, "+ Tambah Motor",
                v -> startActivity(new Intent(this, MotorActivity.class))), Ui.BIRU);
        Ui.warna(Ui.tombol(l, "Torsi Baut & Mur",
                v -> startActivity(new Intent(this, TorsiActivity.class))), Ui.MERAH);
        JSONArray a = Data.motors(this);
        if (a.length() == 0) Ui.teks(l, "Belum ada motor.", 16);
        for (int i = 0; i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i);
            Ui.foto(l, m.optString("foto"));
            int lewat = 0;
            for (int p = 0; p < Data.KEY.length; p++) {
                JSONObject s = Data.part(m, p);
                if (s != null && Data.lewat(m, s)) lewat++;
            }
            String label = m.optString("nama") + "  •  " + m.optString("plat") + "\n"
                    + m.optInt("km") + " km" + (lewat > 0 ? "  •  " + lewat + " harus diganti!" : "");
            Ui.tombol(l, label, v -> startActivity(
                    new Intent(this, MotorActivity.class).putExtra("motor", m.optInt("id"))));
        }
        Ui.tombol(l, "Tes alarm (10 detik)", v -> {
            Alarms.set(this, System.currentTimeMillis() + 10000, 0, 0);
            android.widget.Toast.makeText(this, "Alarm berbunyi 10 detik lagi",
                    android.widget.Toast.LENGTH_SHORT).show();
        });
    }
}
