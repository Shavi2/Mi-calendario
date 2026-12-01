package es.micalendario.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Programa los avisos de las próximas citas con el reloj del sistema. */
final class Reminders {

    static final String CHANNEL = "citas";
    private static final String PREFS = "recordatorios";
    private static final String KEY_LIST = "lista";
    private static final String KEY_COUNT = "n";
    private static final String ACTION = "es.micalendario.app.RECORDATORIO";
    private static final int MAX = 64;

    private Reminders() {
    }

    static synchronized void schedule(Context c, String json) {
        SharedPreferences prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // Quitar los avisos anteriores
        int old = prefs.getInt(KEY_COUNT, 0);
        for (int i = 0; i < old; i++) {
            PendingIntent pi = PendingIntent.getBroadcast(c, i, base(c),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }

        int n = 0;
        long now = System.currentTimeMillis();
        try {
            JSONArray list = new JSONArray(json == null ? "[]" : json);
            for (int i = 0; i < list.length() && n < MAX; i++) {
                JSONObject o = list.getJSONObject(i);
                long when = o.getLong("t");
                if (when <= now) continue;
                Intent it = base(c);
                it.putExtra("title", o.optString("title", "Cita"));
                it.putExtra("body", o.optString("body", ""));
                it.putExtra("nid", (o.optString("id") + when).hashCode());
                PendingIntent pi = PendingIntent.getBroadcast(c, n, it,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
                }
                n++;
            }
        } catch (JSONException ignored) {
        }
        prefs.edit().putString(KEY_LIST, json).putInt(KEY_COUNT, n).apply();
    }

    /** Tras reiniciar el móvil o actualizar la app, Android borra las alarmas: se vuelven a poner. */
    static void reschedule(Context c) {
        String json = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LIST, "[]");
        schedule(c, json);
    }

    static void createChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Avisos de citas", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Te avisa antes de cada cita");
        nm.createNotificationChannel(ch);
    }

    private static Intent base(Context c) {
        Intent it = new Intent(c, ReminderReceiver.class);
        it.setAction(ACTION);
        return it;
    }
}
