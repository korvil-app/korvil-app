package br.com.korvil.kl.telinha;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Mensagens do WhatsApp programadas. Limite honesto do Android:
 * nenhum aplicativo envia WhatsApp sozinho; na hora marcada o
 * KORVIL avisa e tocar abre o WhatsApp com a mensagem pronta para
 * ele confirmar o envio.
 */
final class WhatsAgendado {
    private WhatsAgendado() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("whats_agendado",
                Context.MODE_PRIVATE);
    }

    static JSONArray todas(Context c) {
        try {
            return new JSONArray(prefs(c).getString("lista", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    static String listar(Context c) {
        JSONArray lista = todas(c);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lista.length(); i++) {
            JSONObject o = lista.optJSONObject(i);
            if (o == null) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(o.optString("telefone")).append(": ")
                    .append(o.optString("texto")).append(" @")
                    .append(o.optLong("quando"));
        }
        return sb.toString();
    }

    static boolean agendar(Context c, String telefone, String texto,
            long quando) {
        try {
            JSONArray lista = todas(c);
            JSONObject o = new JSONObject()
                    .put("id", System.currentTimeMillis())
                    .put("telefone", telefone)
                    .put("texto", texto)
                    .put("quando", quando);
            lista.put(o);
            prefs(c).edit().putString("lista", lista.toString()).apply();
            armar(c, o);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void armar(Context c, JSONObject o) {
        try {
            Intent i = new Intent(c, Receiver.class);
            i.putExtra("telefone", o.optString("telefone"));
            i.putExtra("texto", o.optString("texto"));
            PendingIntent pi = PendingIntent.getBroadcast(c,
                    (int) (o.optLong("id") & 0x7fffffff), i,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager)
                    c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long quando = o.optLong("quando");
            if (Build.VERSION.SDK_INT >= 31
                    && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                        quando, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                        quando, pi);
            }
        } catch (Exception ignorado) { }
    }

    static void rearmarTodas(Context c) {
        JSONArray lista = todas(c);
        long agora = System.currentTimeMillis();
        for (int i = 0; i < lista.length(); i++) {
            JSONObject o = lista.optJSONObject(i);
            if (o != null && o.optLong("quando") > agora) armar(c, o);
        }
    }

    public static class Receiver extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent intent) {
            String telefone = intent.getStringExtra("telefone");
            String texto = intent.getStringExtra("texto");
            String numero = telefone == null ? ""
                    : telefone.replaceAll("[^0-9]", "");
            Intent abrir = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/" + numero + "?text="
                            + Uri.encode(texto == null ? "" : texto)));
            abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, 77, abrir,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            NotificationManager nm = (NotificationManager)
                    c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(
                        "whats_agendado", "WhatsApp programado",
                        NotificationManager.IMPORTANCE_HIGH));
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, "whats_agendado")
                    : new Notification.Builder(c);
            nm.notify(7701, b.setSmallIcon(R.drawable.kai)
                    .setContentTitle("Mensagem programada do WhatsApp")
                    .setContentText(texto)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build());
        }
    }
}
