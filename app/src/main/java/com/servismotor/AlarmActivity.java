package com.servismotor;

import android.app.Activity;
import android.app.NotificationManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;

public class AlarmActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = Ui.layar(this);
        l.setGravity(Gravity.CENTER);
        Ui.teks(l, getIntent().getStringExtra("judul"), 28).setGravity(Gravity.CENTER);
        Ui.teks(l, getIntent().getStringExtra("isi"), 20).setGravity(Gravity.CENTER);
        Ui.tombol(l, "MATIKAN ALARM", v -> {
            getSystemService(NotificationManager.class)
                    .cancel(getIntent().getIntExtra("code", 0));
            finish();
        });
    }
}
