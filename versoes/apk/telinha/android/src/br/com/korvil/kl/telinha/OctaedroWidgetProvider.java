package br.com.korvil.kl.telinha;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

/** Widget octaedro na tela inicial: tocar abre o KORVIL. */
public class OctaedroWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager ger,
            int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(c.getPackageName(),
                    R.layout.widget_octaedro);
            Intent abrir = new Intent(c, MainActivity.class);
            abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, id, abrir,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(
                    R.id.widgetOctaedroRaiz, pi);
            ger.updateAppWidget(id, views);
        }
    }

    static boolean pedirWidget(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 26) return false;
            AppWidgetManager ger = AppWidgetManager.getInstance(c);
            if (ger == null || !ger.isRequestPinAppWidgetSupported()) {
                return false;
            }
            return ger.requestPinAppWidget(
                    new ComponentName(c, OctaedroWidgetProvider.class),
                    null, null);
        } catch (Exception e) {
            return false;
        }
    }
}
