package com.servismotor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        int motorId = in.getIntExtra("motor", 0);
        int part = in.getIntExtra("part", 0);
        String judul = "Tes Alarm", isi = "Alarm Servis Motor berfungsi";

        if (motorId > 0) {
            JSONObject m = Data.find(Data.motors(c), motorId);
            if (m == null || Data.part(m, part) == null) return;
            judul = "Waktunya " + Data.NAMA[part];
            isi = m.optString("nama") + " (" + m.optString("plat") + ")";
            // Ingatkan lagi besok sampai ditandai sudah diganti
            Alarms.set(c, System.currentTimeMillis() + 86400000L, motorId, part);
        }

        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("alarm", "Alarm servis",
                NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 800, 500, 800});
        nm.createNotificationChannel(ch);

        int code = Alarms.code(motorId, part);
        Intent layar = new Intent(c, AlarmActivity.class)
                .putExtra("judul", judul).putExtra("isi", isi).putExtra("code", code)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, code, layar,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(c, "alarm")
                .setSmallIcon(R.drawable.ic_app)
                .setContentTitle(judul)
                .setContentText(isi)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .setAutoCancel(true)
                .build();
        n.flags |= Notification.FLAG_INSISTENT; // bunyi terus sampai dimatikan
        nm.notify(code, n);
    }
}
