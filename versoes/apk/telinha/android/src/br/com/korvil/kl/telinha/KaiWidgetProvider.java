package br.com.korvil.kl.telinha;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Widget do Kai na tela inicial: tocar abre o KORVIL/Kai. */
public class KaiWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context contexto, AppWidgetManager manager,
                         int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(
                    contexto.getPackageName(), R.layout.widget_kai);
            PendingIntent abrir = PendingIntent.getActivity(contexto, 0,
                    new Intent(contexto, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE
                            | PendingIntent.FLAG_UPDATE_CURRENT);
            views.setOnClickPendingIntent(R.id.widgetKaiRaiz, abrir);
            manager.updateAppWidget(id, views);
        }
    }

    static boolean pedirWidget(Context contexto) {
        if (android.os.Build.VERSION.SDK_INT < 26) return false;
        AppWidgetManager manager = AppWidgetManager.getInstance(contexto);
        if (manager == null || !manager.isRequestPinAppWidgetSupported()) {
            return false;
        }
        ComponentName componente =
                new ComponentName(contexto, KaiWidgetProvider.class);
        return manager.requestPinAppWidget(componente, null, null);
    }
}
