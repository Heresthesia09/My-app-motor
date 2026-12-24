package com.servismotor;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONObject;

final class Alarms {
    static int code(int motorId, int part) { return motorId * 10 + part; }

    private static PendingIntent intent(Context c, int motorId, int part) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .putExtra("motor", motorId).putExtra("part", part);
        return PendingIntent.getBroadcast(c, code(motorId, part), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void set(Context c, long waktu, int motorId, int part) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent buka = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        if (android.os.Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, intent(c, motorId, part));
        } else {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(waktu, buka), intent(c, motorId, part));
        }
    }

    static void cancel(Context c, int motorId, int part) {
        c.getSystemService(AlarmManager.class).cancel(intent(c, motorId, part));
    }

    /** segera = true: yang sudah jatuh tempo langsung berbunyi. */
    static void schedule(Context c, JSONObject m, int part, boolean segera) {
        int id = m.optInt("id");
        cancel(c, id, part);
        JSONObject p = Data.part(m, part);
        if (p == null) return;
        long t = Data.jatuhTempo(m, p);
        if (t == Long.MAX_VALUE) return;
        long now = System.currentTimeMillis();
        if (t <= now) {
            if (segera && Data.lewat(m, p)) {
                t = now + 5000;
            } else {
                t = Data.jamPada(now, p.optInt("jam", 8), p.optInt("menit"));
                if (t <= now) t += 86400000L;
            }
        }
        set(c, t, id, part);
    }

    static void rescheduleAll(Context c) {
        JSONArray a = Data.motors(c);
        for (int i = 0; i < a.length(); i++)
            for (int p = 0; p < Data.KEY.length; p++)
                schedule(c, a.optJSONObject(i), p, false);
    }
}
