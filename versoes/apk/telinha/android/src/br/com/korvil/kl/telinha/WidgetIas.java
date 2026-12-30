package br.com.korvil.kl.telinha;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.widget.RemoteViews;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * V94 widget: embaixo da tarefa, faixa horizontal com as logos REAIS
 * de cada IA (as mesmas embutidas no index unico, copiadas para
 * res/drawable-nodpi/ia_*.webp, sem inventar/redesenhar), com a
 * porcentagem em ANEL em volta da logo (arco na cor da IA).
 *
 * Limite real do RemoteViews: nao ha animacao/rolagem automatica
 * continua. O maximo real: a faixa avanca 1 IA a cada atualizacao do
 * widget (o servico atualiza a cada 2s com o widget na tela), entao
 * as 17 IAs vao passando na horizontal, 5 por vez.
 */
final class WidgetIas {
    private WidgetIas() {}

    private static final int VISIVEIS = 5;
    // nome da IA (EvolucaoHorizontal.IAS) -> logo real do index
    private static final Map<String, String> LOGO = new HashMap<>();
    static {
        LOGO.put("ALFA", "ia_alfa");
        LOGO.put("K-A.I", "ia_kai");
        LOGO.put("K-B.D", "ia_kbd");
        LOGO.put("K-O.R", "ia_kor");
        LOGO.put("K-ONVERSA", "ia_konversa");
        LOGO.put("K-EDITOR", "ia_keditor");
        LOGO.put("SISTEMA K", "ia_sistema_k");
        LOGO.put("K-TP", "ia_ktp");
        LOGO.put("K-AFORTUNADO", "ia_kafortunado");
        LOGO.put("K-ALMA", "ia_kalma");
        LOGO.put("S.O.K.", "ia_sok");
        LOGO.put("OMEGA", "ia_omega");
        LOGO.put("FORJA", "ia_forja");
        LOGO.put("K.L", "ia_kl");
        LOGO.put("K-OMFOME", "ia_komfome");
        LOGO.put("K-LONE", "ia_klone");
        LOGO.put("K-O.D", "ia_kod");
    }

    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    /** V132: TODAS as IAs com a MESMA porcentagem, mesmo ritmo,
     *  chegando a 100% juntas em 1 hora (hora inteira). Kai igual
     *  a todas: so mostra 100% quando todas finalizaram (ultimo
     *  segundo da hora). Atualiza por segundo, leve. */
    static double porcentagemUnica() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        double seg = cal.get(java.util.Calendar.MINUTE) * 60
                + cal.get(java.util.Calendar.SECOND)
                + cal.get(java.util.Calendar.MILLISECOND) / 1000.0;
        return Math.min(100.0, seg * 100.0 / 3600.0);
    }

    /** 199: porcentagem SO real. Conta os avancos registrados da IA
     *  na hora atual (EvolucaoHorizontal.estado: nivel + quando,
     *  gravado a cada execucao real) sobre os slots de 3 min ja
     *  passados da hora. Sem registro real nesta hora: -1, e a IA
     *  aparece sem porcentagem em vez de inventar. */
    static double porcentagemIa(Context c, String nome) {
        try {
            org.json.JSONObject estado = EvolucaoHorizontal.estado(c);
            org.json.JSONObject item = estado.optJSONObject(nome);
            if (item == null) return -1;
            long quando = item.optLong("quando", 0);
            java.util.Calendar cal = java.util.Calendar.getInstance();
            java.util.Calendar reg = java.util.Calendar.getInstance();
            reg.setTimeInMillis(quando);
            if (quando <= 0
                    || reg.get(java.util.Calendar.DAY_OF_YEAR)
                            != cal.get(java.util.Calendar.DAY_OF_YEAR)
                    || reg.get(java.util.Calendar.HOUR_OF_DAY)
                            != cal.get(java.util.Calendar.HOUR_OF_DAY)) {
                return -1;
            }
            android.content.SharedPreferences prefs = c
                    .getSharedPreferences("widget_ias_199",
                            Context.MODE_PRIVATE);
            String chaveHora = cal.get(java.util.Calendar.YEAR) + "-"
                    + cal.get(java.util.Calendar.DAY_OF_YEAR) + "-"
                    + cal.get(java.util.Calendar.HOUR_OF_DAY);
            int nivel = item.optInt("nivel", 0);
            String base = prefs.getString("base_" + nome, "");
            int nivelBase;
            if (base.startsWith(chaveHora + ":")) {
                nivelBase = Integer.parseInt(
                        base.substring(chaveHora.length() + 1));
            } else {
                nivelBase = Math.max(0, nivel - 1);
                prefs.edit().putString("base_" + nome,
                        chaveHora + ":" + nivelBase).apply();
            }
            int feitos = Math.max(0, nivel - nivelBase);
            int slotsPassados = cal.get(java.util.Calendar.MINUTE) / 3 + 1;
            if (feitos <= 0) return -1;
            return Math.min(100.0, feitos * 100.0 / slotsPassados);
        } catch (Exception e) {
            return -1;
        }
    }

    static void aplicar(Context c, RemoteViews views) {
        try {
            String[][] ias = EvolucaoHorizontal.IAS;
            if (ias == null || ias.length == 0) return;
            // dono: rolando na horizontal sem parar, 1 IA por segundo, executando de verdade
            int inicio = (int) ((System.currentTimeMillis() / 1000L)
                    % ias.length);
            for (int slot = 0; slot < VISIVEIS; slot++) {
                String[] ia = ias[(inicio + slot) % ias.length];
                String nome = ia[0];
                // Dono: porcentagem REAL de cada IA no ciclo de 3 min;
                // K-A.I (Kai) = media/total de todas as outras, so
                // chega a 100% quando TODAS chegarem a 100%.
                double pct = porcentagemIa(c, nome); // -1 = sem dado real, sem %
                if (pct > 100) pct = 100;
                int cor;
                try { cor = Color.parseColor(ia[2]); }
                catch (Exception e) { cor = Color.parseColor("#00E5FF"); }
                int idImg = c.getResources().getIdentifier(
                        "widgetIa" + slot, "id", c.getPackageName());
                int idNome = c.getResources().getIdentifier(
                        "widgetIaNome" + slot, "id", c.getPackageName());
                if (idImg != 0) {
                    views.setImageViewBitmap(idImg,
                            desenhar(c, nome, cor, pct));
                }
                // V139: tocar no icone da IA troca ela para o lugar
                // do Kai no chat (nao abre evolucao).
                if (idImg != 0) {
                    android.content.Intent trocaIa =
                            new android.content.Intent(
                                    c, OverlayService.class);
                    trocaIa.setAction(OverlayService.ACAO_IA_WIDGET);
                    trocaIa.putExtra("ia", nome);
                    views.setOnClickPendingIntent(idImg,
                            android.app.PendingIntent.getService(
                                    c, 1000 + slot, trocaIa,
                                    android.app.PendingIntent.FLAG_IMMUTABLE
                                    | android.app.PendingIntent
                                            .FLAG_UPDATE_CURRENT));
                }
                if (idNome != 0) {
                    views.setTextViewText(idNome, nome
                            + (pct < 0 ? "" : " " + String.format(
                                    Locale.ROOT, "%.0f%%", pct))
                            + "\n" + (ia.length > 1 ? ia[1] : ""));
                }
            }
        } catch (Exception ignorado) { }
    }

    /** Logo circular com anel de porcentagem em volta. */
    static Bitmap desenhar(Context c, String nome, int cor,
                                   double pct) {
        int tam = 168;
        Bitmap bmp = Bitmap.createBitmap(tam, tam,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        float centro = tam / 2f;
        float raioAnel = centro - 10f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // fundo do anel (trilha)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(13f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(Color.parseColor("#1B2A3A"));
        canvas.drawCircle(centro, centro, raioAnel, p);
        // arco da porcentagem, comecando no topo
        p.setColor(cor);
        RectF arco = new RectF(centro - raioAnel, centro - raioAnel,
                centro + raioAnel, centro + raioAnel);
        if (pct >= 0) canvas.drawArc(arco, -90f, (float) (pct * 3.6), false, p);
        // logo real recortada em circulo dentro do anel
        Bitmap logo = logo(c, nome);
        if (logo != null) {
            float raioLogo = raioAnel - 14f;
            Path circulo = new Path();
            circulo.addCircle(centro, centro, raioLogo,
                    Path.Direction.CW);
            canvas.save();
            canvas.clipPath(circulo);
            // cobre o circulo inteiro (center-crop), sem distorcer
            float escala = Math.max((raioLogo * 2) / logo.getWidth(),
                    (raioLogo * 2) / logo.getHeight());
            float w = logo.getWidth() * escala;
            float h = logo.getHeight() * escala;
            RectF destino = new RectF(centro - w / 2, centro - h / 2,
                    centro + w / 2, centro + h / 2);
            p.setStyle(Paint.Style.FILL);
            canvas.drawBitmap(logo, null, destino, p);
            canvas.restore();
        }
        return bmp;
    }

    private static Bitmap logo(Context c, String nome) {
        Bitmap emCache = CACHE.get(nome);
        if (emCache != null) return emCache;
        String recurso = LOGO.get(nome);
        if (recurso == null) return null;
        int id = c.getResources().getIdentifier(recurso, "drawable",
                c.getPackageName());
        if (id == 0) return null;
        Bitmap bmp = BitmapFactory.decodeResource(c.getResources(), id);
        if (bmp != null) CACHE.put(nome, bmp);
        return bmp;
    }
}
