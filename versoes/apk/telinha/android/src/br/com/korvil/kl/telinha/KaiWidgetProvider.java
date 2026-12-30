package br.com.korvil.kl.telinha;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * V109: widget de Evolucoes SO na tela inicial nativa do celular,
 * fora do index (nunca dentro do index). Mesma forma aprovada:
 * titulo K-A.I — Evolucoes, estado, tarefas da hora atual em tempo
 * real (3 em 3 min, so hora atual) e, embaixo, faixa horizontal
 * das IAs com logo real + porcentagem em anel, avancando a cada
 * atualizacao (servico atualiza a cada 2s). Tocar abre o KORVIL.
 */
public class KaiWidgetProvider extends AppWidgetProvider {
    @Override
    public void onEnabled(Context contexto) {
        // V124: acabou de fixar na tela inicial -> mostra ja
        // executando, sem esperar o periodo do sistema.
        atualizarAgora(contexto,
                "Executando agora \u00b7 evolu\u00e7\u00e3o da hora atual");
    }
    @Override
    public void onAppWidgetOptionsChanged(Context contexto,
            AppWidgetManager manager, int id, android.os.Bundle opcoes) {
        manager.updateAppWidget(id, montar(contexto, null));
    }
    @Override
    public void onUpdate(Context contexto, AppWidgetManager manager,
                         int[] ids) {
        for (int id : ids) {
            manager.updateAppWidget(id, montar(contexto, null));
        }
    }

    private static RemoteViews montar(Context c, String estado) {
        RemoteViews views = new RemoteViews(
                c.getPackageName(), R.layout.widget_kai);
        PendingIntent abrir = PendingIntent.getActivity(c, 0,
                new Intent(c, EvolucoesActivity.class) /* dono: clicar nas Evolucoes abre direto o painelzinho de evolucao, nao o index */,
                PendingIntent.FLAG_IMMUTABLE
                        | PendingIntent.FLAG_UPDATE_CURRENT);
        views.setOnClickPendingIntent(R.id.widgetKaiRaiz, abrir);
        // V139: evolucao SO no botao/topo de evolucao do widget.
        PendingIntent evolucao = PendingIntent.getActivity(c, 900,
                new Intent(c, EvolucoesActivity.class),
                PendingIntent.FLAG_IMMUTABLE
                        | PendingIntent.FLAG_UPDATE_CURRENT);
        views.setOnClickPendingIntent(R.id.widgetKaiTopo, evolucao);
        // 200: em cima, junto do Kai, a porcentagem total = media
        // das porcentagens individuais reais; 100% so quando TODAS
        // estiverem em 100% (fechamento da hora). Sem medicao real,
        // sem numero inventado.
        String totalKai = "";
        try {
            double soma = 0; int medidas = 0; boolean todas100 = true;
            for (String[] ia : EvolucaoHorizontal.IAS) {
                double p = WidgetIas.porcentagemIa(c, ia[0]);
                if (p < 0) { todas100 = false; continue; }
                soma += p; medidas++;
                if (p < 100) todas100 = false;
            }
            if (medidas > 0) {
                long media = Math.round(soma / medidas);
                totalKai = " \u00b7 Kai " + (todas100 ? 100
                        : Math.min(99, media)) + "%";
            }
        } catch (Exception ignorado) { }
        views.setTextViewText(R.id.widgetKaiEstado,
                ((estado != null && !estado.isEmpty()) ? estado
                : "Executando agora \u00b7 evolu\u00e7\u00e3o da hora atual")
                + totalKai);
        try {
            String tarefas = TarefasKai.resumoUltimaHora(c);
            if (tarefas == null || tarefas.trim().isEmpty()) {
                tarefas = "Nenhuma tarefa nesta hora ainda.";
            }
            views.setTextViewText(R.id.widgetKaiLista, tarefas);
        } catch (Exception ignorado) { }
        try {
            views.setTextViewText(R.id.widgetKaiHora,
                    "Atualizado " + new SimpleDateFormat("HH:mm:ss",
                            new Locale("pt", "BR")).format(new Date()));
        } catch (Exception ignorado) { }
        WidgetIas.aplicar(c, views);
        return views;
    }

    static boolean temWidget(Context c) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            if (manager == null) return false;
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(c, KaiWidgetProvider.class));
            return ids != null && ids.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    static void atualizarAgora(Context c, String estado) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            if (manager == null) return;
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(c, KaiWidgetProvider.class));
            if (ids == null) return;
            RemoteViews views = montar(c, estado);
            for (int id : ids) manager.updateAppWidget(id, views);
        } catch (Exception ignorado) { }
    }

    static boolean pedirWidget(Context contexto) {
        return pedirWidget(contexto, false);
    }
    static boolean pedirWidget(Context contexto, boolean forcado) {
        // V124: se o widget NAO esta na tela inicial, pede de novo
        // UMA vez por versao (antes era uma vez na vida: se saia da
        // tela inicial, nunca mais voltava a pedir e sumia). Se ja
        // esta fixado, nunca pede; na mesma versao nao repete o
        // pedido, para nao ficar aparecendo toda hora.
        android.content.SharedPreferences p = contexto
                .getSharedPreferences("korvil", Context.MODE_PRIVATE);
        int vc = 0;
        try { vc = contexto.getPackageManager().getPackageInfo(
                contexto.getPackageName(), 0).versionCode; }
        catch (Exception ignorado) { }
        if (!forcado && (temWidget(contexto)
                || (vc > 0 && p.getInt("widget_pedido_vc", 0) >= vc))) {
            return false;
        }
        if (android.os.Build.VERSION.SDK_INT < 26) return false;
        AppWidgetManager manager = AppWidgetManager.getInstance(contexto);
        if (manager == null || !manager.isRequestPinAppWidgetSupported()) {
            return false;
        }
        ComponentName componente =
                new ComponentName(contexto, KaiWidgetProvider.class);
        p.edit().putBoolean("widget_pedido_uma_vez", true)
                .putInt("widget_pedido_vc", vc).apply();
        return manager.requestPinAppWidget(componente, null, null);
    }
}
