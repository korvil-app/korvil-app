package br.com.korvil.kl.telinha;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Motor de automações do K-A.I (v18): gatilho -> ação, ligável e
 * editável nas configurações, auto-save no aparelho. Gatilhos reais:
 * horário, carregador, Wi-Fi, Bluetooth, bateria, tela ligada/
 * desligada, app aberto (acessibilidade) e notificação recebida.
 * Ações reais: falar, abrir app, flash, não perturbe, brilho,
 * volume, chamar bolinha/chat e rodar comando de texto.
 * Nada destrutivo/pagamento/envio sem ele mandar.
 */
final class Automacoes {
    static final String[] GATILHOS = {
            "horario", "carregador conectado", "carregador desconectado",
            "wifi conectado", "wifi desconectado",
            "bluetooth conectado", "bluetooth desconectado",
            "bateria baixa", "tela ligada", "tela desligada",
            "app aberto", "notificacao recebida"};
    static final String[] ACOES = {
            "falar", "abrir app",
            "nao perturbe ligar", "nao perturbe desligar",
            "brilho", "volume", "chamar kai", "comando"};

    private Automacoes() {}

    /** V86: Kai NAO mexe em nenhum lugar do celular sozinho.
     *  Tempo real so observando; clicar/rolar/abrir/falar/agir so
     *  quando ele pedir diretamente (voz/chat/toque dele). Padrao
     *  ligado nesta versao, mesmo se automacao antiga estava ligada. */
    static boolean soQuandoMandar(Context c) {
        return prefs(c).getBoolean("kai_so_quando_mandar_v86", true);
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("korvil", Context.MODE_PRIVATE);
    }

    static JSONArray listar(Context c) {
        try {
            String salvo = prefs(c).getString("automacoes", null);
            if (salvo != null) return new JSONArray(salvo);
        } catch (Exception ignorado) { }
        JSONArray padrao = new JSONArray();
        try {
            padrao.put(nova("horario", "07:00", "falar",
                    "Bom dia, Criador. Hora de acordar.", false));
            padrao.put(nova("carregador conectado", "", "falar",
                    "Carregador conectado, Criador.", false));
            padrao.put(nova("bateria baixa", "15", "falar",
                    "Bateria baixa, Criador. Coloca para carregar.", true));
            padrao.put(nova("tela ligada", "", "chamar kai", "", false));
        } catch (Exception ignorado) { }
        salvar(c, padrao);
        return padrao;
    }

    static JSONObject nova(String gatilho, String valorGatilho,
                           String acao, String valorAcao, boolean ligada)
            throws Exception {
        JSONObject o = new JSONObject();
        o.put("gatilho", gatilho);
        o.put("valorGatilho", valorGatilho);
        o.put("acao", acao);
        o.put("valorAcao", valorAcao);
        o.put("ligada", ligada);
        return o;
    }

    static void salvar(Context c, JSONArray lista) {
        prefs(c).edit().putString("automacoes", lista.toString()).apply();
    }

    /** Dispara as automações ligadas daquele gatilho. detalhe: texto
     *  para casar com valorGatilho (app, notificação, hora, bateria). */
    static void disparar(Context c, String gatilho, String detalhe) {
        if (!tileTopoLigado(c)) return; // V150: corvo desligado, nada roda
        if (soQuandoMandar(c)) return; // V86: gatilho sozinho nao age
        JSONArray lista = listar(c);
        for (int i = 0; i < lista.length(); i++) {
            JSONObject o = lista.optJSONObject(i);
            if (o == null || !o.optBoolean("ligada", false)) continue;
            if (!gatilho.equals(o.optString("gatilho"))) continue;
            String valor = o.optString("valorGatilho", "").trim();
            if (!valor.isEmpty() && detalhe != null
                    && !ComandosKai.normalizar(detalhe)
                            .contains(ComandosKai.normalizar(valor))
                    && !valor.equals(detalhe.trim())) {
                continue;
            }
            executar(c, o.optString("acao"), o.optString("valorAcao", ""));
        }
    }

    static void executar(Context c, String acao, String valor) {
        try {
            switch (acao) {
                case "falar":
                    falar(c, valor.isEmpty() ? "Automação do K-A.I, Criador." : valor);
                    break;
                case "abrir app": {
                    String aberto = ComandosKai.abrirApp(c,
                            "abre " + ComandosKai.normalizar(valor));
                    falar(c, aberto != null ? "Abrindo " + aberto + ", Criador."
                            : "Não achei o aplicativo " + valor + ", Criador.");
                    break;
                }
                case "flash ligar":
                    // V152: lanterna excluida do app. Automacao
                    // antiga guardada nao liga nada; so apaga.
                    ComandosKai.flash(c, false);
                    break;
                case "flash desligar":
                    ComandosKai.flash(c, false);
                    break;
                case "nao perturbe ligar":
                case "nao perturbe desligar": {
                    NotificationManager nm = (NotificationManager)
                            c.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                        nm.setInterruptionFilter(acao.endsWith("ligar")
                                ? NotificationManager.INTERRUPTION_FILTER_NONE
                                : NotificationManager.INTERRUPTION_FILTER_ALL);
                    } else {
                        falar(c, "Falta liberar o não perturbe nas "
                                + "permissões do K-A.I, Criador.");
                    }
                    break;
                }
                case "brilho": {
                    int pct = numero(valor, 70);
                    if (Settings.System.canWrite(c)) {
                        Settings.System.putInt(c.getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS_MODE,
                                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                        Settings.System.putInt(c.getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS,
                                Math.max(5, Math.min(255, pct * 255 / 100)));
                    } else {
                        falar(c, "Falta liberar alterar configurações do "
                                + "sistema nas permissões do K-A.I, Criador.");
                    }
                    break;
                }
                case "volume": {
                    AudioManager audio = (AudioManager)
                            c.getSystemService(Context.AUDIO_SERVICE);
                    if (audio != null) {
                        int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                        audio.setStreamVolume(AudioManager.STREAM_MUSIC,
                                Math.max(0, Math.min(max,
                                        numero(valor, 50) * max / 100)), 0);
                    }
                    break;
                }
                case "chamar kai": {
                    Intent i = new Intent(c, OverlayService.class);
                    i.setAction(OverlayService.ACAO_ASSISTENTE);
                    c.startForegroundService(i);
                    break;
                }
                case "comando": {
                    OverlayService servico = OverlayService.instancia;
                    if (servico != null) {
                        servico.executarComandoPublico(valor);
                    } else {
                        Intent i = new Intent(c, OverlayService.class);
                        i.setAction(OverlayService.ACAO_VOZ);
                        i.putExtra("falar", valor);
                        c.startForegroundService(i);
                    }
                    break;
                }
                default:
                    break;
            }
        } catch (Exception ignorado) { }
    }

    static void falar(Context c, String texto) {
        if (!tileTopoLigado(c)) return; // V150: corvo desligado, sem voz
        Intent i = new Intent(c, OverlayService.class);
        i.setAction(OverlayService.ACAO_VOZ);
        i.putExtra("falar", texto);
        try {
            c.startForegroundService(i);
        } catch (Exception e) {
            try { c.startService(i); } catch (Exception ignorado) { }
        }
    }

    private static int numero(String texto, int padrao) {
        try {
            return Integer.parseInt(texto.replaceAll("[^0-9-]", ""));
        } catch (Exception e) {
            return padrao;
        }
    }

    static boolean ajuste(Context c, String chave, boolean padrao) {
        return prefs(c).getBoolean(chave, padrao);
    }

    /** v41: botao KORVIL do topo/menu do celular = chave geral da voz.
     *  Desligado: Kai nao fala em voz em lugar nenhum (nem abrindo o
     *  app), so mensagem resumida sem repetir. Ligado: voz liga
     *  automaticamente. Padrao desligado ate ele ligar no botao. */
    static boolean botaoVozLigado(Context c) {
        return !prefs(c).contains("botao_korvil_voz") || ajuste(c, "botao_korvil_voz", true); // v53 padrao ligado
    }

    /** V123: estado do botao do topo do menu do celular (tile),
     *  guardado de verdade: clicar uma vez desativa, de novo ativa.
     *  Antes era so memoria volatil e o alternar se perdia. */
    static boolean tileTopoLigado(Context c) {
        // V151 TRAVA (ordem do Criador): ao atualizar, nasce
        // TRAVADO/desligado ate ele ligar o botao do corvo.
        // Nada de escuta/camera/flash/evolucao sozinho.
        if (!prefs(c).contains("trava_v152")) {
            // V152: ao atualizar nasce travada de novo, mesmo se
            // o corvo estava ligado na versao que piscava.
            prefs(c).edit().putBoolean("trava_v152", true)
                    .putBoolean("trava_v151", true)
                    .putBoolean("tile_topo_ligado", false)
                    .putBoolean("botao_korvil_voz", false)
                    .putBoolean("escuta_kai", false).apply();
            ComandosKai.flash(c, false);
            return false;
        }
        // V151: sem preferencia guardada = desligado, nunca ligado
        // por padrao (era botaoVozLigado, padrao ligado).
        return ajuste(c, "tile_topo_ligado", false);
    }

    static void definirTileTopo(Context c, boolean ligado) {
        prefs(c).edit().putBoolean("tile_topo_ligado", ligado).apply();
        try {
            android.service.quicksettings.TileService.requestListeningState(c,
                    new android.content.ComponentName(c, KorvilTileService.class));
        } catch (Exception ignorado) { }
    }

    static void definirBotaoVoz(Context c, boolean ligado) {
        prefs(c).edit().putBoolean("botao_korvil_voz", ligado)
                .putBoolean("escuta_kai", ligado).apply();
        try {
            android.service.quicksettings.TileService.requestListeningState(c,
                    new android.content.ComponentName(c, KorvilTileService.class));
        } catch (Exception ignorado) { }
    }
}
