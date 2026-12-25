package br.com.korvil.kl.telinha;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * V102 BOTAO MESTRE em cascata: um toque ativa TUDO em sequencia,
 * sem configurar item por item. Permissoes normais sao pedidas de uma
 * vez; as especiais (sobrepor outros apps, acessibilidade, acesso a
 * notificacoes, bateria sem restricao etc.) o Android nao deixa ligar
 * por codigo: o botao leva direto a tela certa, ja no ponto, e ao
 * voltar para o KORVIL a cascata continua sozinha para a proxima.
 */
final class BotaoMestre {
    private static final String PREF = "korvil_mestre";
    private static final int REQ = 102;
    private static final int REQ_ASSISTENTE = 122;
    // V122: uma tela especial por vez. onResume + resultado de
    // permissoes chamavam continuarSeAtiva juntos e as telas passavam
    // atropeladas, sem mostrar a do assistente padrao.
    private static final android.os.Handler AGENDA =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private static Runnable agendado;
    private static long ultimaTelaAberta;

    private BotaoMestre() {}

    /** V107: NAO restaura nem reseta nada. So ATIVA (liga) tudo que
     *  estava configurado certo antes e as coisas novas, mantendo
     *  tudo que ele ja ativou manualmente: nunca desliga nada. */
    static void ativarInterno(Activity a) {
        SharedPreferences k=a.getSharedPreferences("korvil",Context.MODE_PRIVATE);
        SharedPreferences.Editor e=k.edit();
        String[] ligar={"atualizacao_auto","bolinha_auto","escuta_kai","bip_kai",
          "evolucao_3min","evolucao_voz_hora","vigia_inteligente","bordas_neon",
          "trad_auto","botao_korvil_voz","bateria_alerta_cheia","antiroubo_carregando"};
        for(String chave:ligar) e.putBoolean(chave,true);
        // Padroes desligados aprovados: so se nunca foram mexidos.
        String[] padraoOff={"kai_fechado_no_x","barra_topo_v73",
          "bateria_reduzir_overlay","bateria_pausar_sync","escurecido"};
        for(String chave:padraoOff) if(!k.contains(chave)) e.putBoolean(chave,false);
        e.apply();
        // V112 widget: pedir uma vez so no total, nunca ficar pedindo.
        try { KaiWidgetProvider.pedirWidget(a); }
        catch(Exception ignorado) {}
    }
    /** V107: ao abrir a versao nova, ativa tudo sozinho uma vez (sem
     *  restaurar/resetar, mantendo o manual) e,
     *  se faltar permissao especial, ja entra na cascata guiada. */
    static void ativarAutomaticoUmaVez(Activity a) {
        SharedPreferences p=a.getSharedPreferences(PREF,Context.MODE_PRIVATE);
        int vc=0; try{vc=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionCode;}catch(Exception e){}
        if(p.getInt("ativado_vc",0)>=vc && vc>0) return;
        p.edit().putInt("ativado_vc",vc).apply();
        ativarInterno(a);
        boolean falta=!Settings.canDrawOverlays(a)||!acessibilidadeLigada(a)||!notificacoesLigadas(a)||!assistentePrimario(a);
        // V122: nunca reinicia uma cascata em andamento (isso zerava os
        // passos tentados e ela nunca chegava na tela do assistente).
        if(falta && !p.getBoolean("cascata_ativa", false)) ativarTudo(a);
        else Toast.makeText(a,"KORVIL: tudo ativado automatico, sem restaurar nem resetar nada.",Toast.LENGTH_LONG).show();
    }

    static void ativarTudo(Activity a) {
        ativarInterno(a);
        SharedPreferences p = a.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        p.edit().putBoolean("cascata_ativa", true).putInt("passo", 0).putString("tentados","").apply();
        Toast.makeText(a, "Botao mestre: ativando tudo em sequencia. "
                + "Se abrir uma tela do Android, liga a chave do KORVIL e volta: "
                + "a cascata continua sozinha.", Toast.LENGTH_LONG).show();
        if (!pedirNormais(a)) continuarSeAtiva(a);
        // Com dialogo, onRequestPermissionsResult/onResume continua.
    }

    /** Chamado no onResume: continua a cascata se estiver ativa. */
    static void continuarSeAtiva(Activity a) {
        SharedPreferences p = a.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (!p.getBoolean("cascata_ativa", false)) return;
        // Pequena espera para nao atropelar a volta da tela de ajustes.
        // V122: so um agendamento por vez (cancela o anterior).
        if (agendado != null) AGENDA.removeCallbacks(agendado);
        agendado = () -> { agendado = null; proximoEspecial(a); };
        AGENDA.postDelayed(agendado, 900);
    }

    private static boolean pedirNormais(Activity a) {
        String[] todas = {
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.SEND_SMS,
            Manifest.permission.BODY_SENSORS,
            Manifest.permission.ACTIVITY_RECOGNITION,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
        };
        List<String> faltam = new ArrayList<>();
        for (String perm : todas) {
            try {
                if (a.checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED)
                    faltam.add(perm);
            } catch (Exception ignorado) { }
        }
        if (!faltam.isEmpty()) {
            try { a.requestPermissions(faltam.toArray(new String[0]), REQ); return true; }
            catch (Exception ignorado) { }
        }
        return false;
    }

    private static boolean acessibilidadeLigada(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(c.getPackageName());
    }

    private static boolean notificacoesLigadas(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(),
                "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }

    private static boolean usoLigado(Context c) {
        try {
            AppOpsManager ops = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            int modo = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), c.getPackageName());
            return modo == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) { return true; }
    }

    /** Kai/KORVIL como assistente primario/padrao do aparelho. */
    private static boolean assistentePrimario(Context c) {
        if (Build.VERSION.SDK_INT < 29) return true;
        try {
            android.app.role.RoleManager rm = (android.app.role.RoleManager)
                    c.getSystemService(Context.ROLE_SERVICE);
            // V122: papel indisponivel NAO conta como ligado: a cascata
            // abre a tela de assistente padrao para ele escolher o
            // KORVIL/Kai no lugar do Gemini.
            return rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)
                    && rm.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT);
        } catch (Exception e) { return false; }
    }

    /** Abre a proxima tela especial que ainda falta; se nao falta, encerra. */
    private static void proximoEspecial(Activity a) {
        if (a.isFinishing()) return;
        SharedPreferences p = a.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (!p.getBoolean("cascata_ativa", false)) return;
        String pkg = a.getPackageName();
        String tentados = p.getString("tentados", "");
        Uri pacote = Uri.parse("package:" + pkg);
        Intent abrir = null;
        String rotulo = "";
        String passo = "";

        if (!tentados.contains("assistente;") && (!assistentePrimario(a))) {
            // V122 PRIMEIRO passo: assistente padrao do aparelho. Sem
            // isso a diagonal chama o Gemini. Tela oficial do Android:
            // ele escolhe/confirma o KORVIL/Kai e volta; a cascata
            // continua sozinha para os outros passos.
            abrir = intentAssistente(a);
            rotulo = "Assistente padrao: escolhe o KORVIL/Kai no lugar do Gemini";
            passo = "assistente;";
        } else if (!tentados.contains("overlay;") && (!Settings.canDrawOverlays(a))) {
            abrir = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote);
            rotulo = "Sobrepor outros apps"; passo = "overlay;";
        } else if (!tentados.contains("acessib;") && (!acessibilidadeLigada(a))) {
            abrir = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            rotulo = "Acessibilidade: liga o KORVIL/Kai na lista"; passo = "acessib;";
        } else if (!tentados.contains("notif;") && (!notificacoesLigadas(a))) {
            abrir = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            rotulo = "Acesso a notificacoes: liga o KORVIL"; passo = "notif;";
        } else if (!tentados.contains("bateria;") && (!((PowerManager) a.getSystemService(Context.POWER_SERVICE))
                .isIgnoringBatteryOptimizations(pkg))) {
            abrir = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pacote);
            rotulo = "Bateria sem restricao"; passo = "bateria;";
        } else if (!tentados.contains("escrita;") && (!Settings.System.canWrite(a))) {
            abrir = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pacote);
            rotulo = "Modificar configuracoes do sistema"; passo = "escrita;";
        } else if (!tentados.contains("instalar;") && (Build.VERSION.SDK_INT >= 26
                && !a.getPackageManager().canRequestPackageInstalls())) {
            abrir = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pacote);
            rotulo = "Instalar atualizacoes do KORVIL"; passo = "instalar;";
        } else if (!tentados.contains("uso;") && (!usoLigado(a))) {
            abrir = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            rotulo = "Acesso ao uso: liga o KORVIL"; passo = "uso;";
        } else if (!tentados.contains("alarme;") && (Build.VERSION.SDK_INT >= 31
                && !((AlarmManager) a.getSystemService(Context.ALARM_SERVICE))
                        .canScheduleExactAlarms())) {
            abrir = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pacote);
            rotulo = "Alarmes exatos"; passo = "alarme;";
        } else {
            NotificationManager nm = (NotificationManager)
                    a.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && !tentados.contains("dnd;") && !nm.isNotificationPolicyAccessGranted()) {
                abrir = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
                rotulo = "Nao perturbe: liga o KORVIL"; passo = "dnd;";
            }
        }

        if (abrir == null) {
            p.edit().putBoolean("cascata_ativa", false).apply();
            // Religa servicos internos do KORVIL.
            a.getSharedPreferences("korvil", Context.MODE_PRIVATE).edit()
                    .putBoolean("bolinha_auto", true)
                    .putBoolean("escuta_kai", true).apply();
            if (!Settings.canDrawOverlays(a)) {
                Toast.makeText(a, "Quase la: o Android bloqueou a chave de "
                        + "sobrepor outros apps (configuracao restrita de app "
                        + "instalado fora da loja). Na tela que vai abrir, toca "
                        + "nos tres pontinhos > Permitir configuracoes restritas, "
                        + "volta e toca no Botao mestre de novo: ele abre direto "
                        + "na chave de sobreposicao.", Toast.LENGTH_LONG).show();
                try { a.startActivity(new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote)); }
                catch (Exception ignorado) { }
            } else {
                Toast.makeText(a, "Botao mestre concluido: tudo que o Android "
                        + "deixa ligar foi ativado e conferido, sem acesso "
                        + "negado repetido.", Toast.LENGTH_LONG).show();
            }
            return;
        }
        // V122: nao abre duas telas especiais coladas uma na outra.
        long agora = System.currentTimeMillis();
        if (agora - ultimaTelaAberta < 1500) { continuarSeAtiva(a); return; }
        Toast.makeText(a, "Botao mestre: " + rotulo
                + ". Liga a chave e volta, que continua sozinho.",
                Toast.LENGTH_LONG).show();
        boolean abriu = false;
        try {
            if ("assistente;".equals(passo))
                a.startActivityForResult(abrir, REQ_ASSISTENTE);
            else
                a.startActivity(abrir);
            abriu = true;
        } catch (Exception e) {
            // Fallbacks da tela de assistente padrao, na ordem.
            if ("assistente;".equals(passo)) {
                String[] telas = {Settings.ACTION_VOICE_INPUT_SETTINGS,
                        Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS};
                for (String tela : telas) {
                    try { a.startActivity(new Intent(tela)); abriu = true; break; }
                    catch (Exception ignorado) { }
                }
            }
            if (!abriu) {
                try { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote)); abriu = true; }
                catch (Exception ignorado) { }
            }
        }
        // V122: so marca o passo como tentado DEPOIS que a tela abriu;
        // se nao abriu, o proximo retorno tenta de novo em vez de pular.
        if (abriu) {
            ultimaTelaAberta = agora;
            if (!passo.isEmpty())
                p.edit().putString("tentados", tentados + passo).apply();
        } else {
            continuarSeAtiva(a);
        }
    }

    /** V122: intent oficial para pedir o papel de assistente padrao. */
    private static Intent intentAssistente(Activity a) {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                android.app.role.RoleManager rm = (android.app.role.RoleManager)
                        a.getSystemService(Context.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(
                        android.app.role.RoleManager.ROLE_ASSISTANT))
                    return rm.createRequestRoleIntent(
                            android.app.role.RoleManager.ROLE_ASSISTANT);
            } catch (Exception ignorado) { }
        }
        return new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS);
    }
}
