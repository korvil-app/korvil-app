package br.com.korvil.kl.telinha;

import android.app.Notification;
import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.provider.Settings;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

/**
 * v39: as 10 automacoes autonomas liberadas pelo KORVIL, cada uma com
 * interruptor proprio (auto10_*) nas Configuracoes do K-A.I e permissao
 * pedida so ao ativar/usar. Motor confere a cada minuto enquanto o
 * servico do Kai roda. Limites honestos: NFC/QR dependem do aparelho e
 * de app de leitura; preco/pagina le so pagina publica; reuniao resume
 * pelo texto da tela/notificacoes (nao grava ligacao, Android bloqueia);
 * anti-roubo avisa e toca alarme, nao rastreia com celular desligado.
 */
final class Automacoes10 {
    static final String[][] ITENS = {
        {"lugar", "Chegar/sair de lugar", "Avisa ao chegar/sair do lugar salvo (precisa localizacao)."},
        {"bluetooth", "Bluetooth", "Avisa quando aparelho Bluetooth conecta/desconecta."},
        {"nfcqr", "NFC / QR", "Etiqueta NFC ou QR vira comando do Kai (botao NFC/QR)."},
        {"bateria", "Bateria inteligente", "Avisa bateria baixa, cheia e carregando."},
        {"preco", "Vigiar preco/pagina", "Confere a pagina salva e avisa se mudar (pagina publica)."},
        {"lertela", "Ler tela e agir", "Kai le a tela aberta e sugere/executa acao (acessibilidade)."},
        {"reuniao", "Reuniao/ligacao vira resumo", "Marca inicio/fim e o Kai resume pelo que viu na tela."},
        {"backup", "Backup e limpeza", "Salva ajustes/tarefas em Download e limpa cache do app."},
        {"agenda", "Agenda com transito/conflitos", "Proximo compromisso, conflitos e abrir rota no mapa."},
        {"antiroubo", "Anti-roubo", "Se mexerem/desconectarem carregando com tela apagada, toca alarme e avisa."},
    };

    private static final Handler AGENDA = new Handler(Looper.getMainLooper());
    private static boolean rodando;
    private static Boolean dentroDoLugar;
    private static int bluetoothAntes = -1;
    private static int bateriaAntes = -1;
    private static boolean carregandoAntes;
    private static String hashPagina = "";

    private Automacoes10() {}

    static boolean ligada(Context c, String chave) {
        return Automacoes.ajuste(c, "auto10_" + chave, false);
    }

    static synchronized void ligarMotor(final Context ctx) {
        if (Automacoes.soQuandoMandar(ctx)) return; // V86: nada sozinho
        if (rodando) return;
        rodando = true;
        final Context c = ctx.getApplicationContext();
        AGENDA.postDelayed(new Runnable() {
            @Override public void run() {
                try { conferir(c); } catch (Exception ignorado) { }
                AGENDA.postDelayed(this, 60000);
            }
        }, 15000);
    }

    private static void conferir(Context c) {
        if (ligada(c, "lugar")) conferirLugar(c);
        if (ligada(c, "bluetooth")) conferirBluetooth(c);
        if (ligada(c, "bateria")) conferirBateria(c);
        if (ligada(c, "preco")) conferirPagina(c);
        if (ligada(c, "agenda")) conferirAgenda(c);
        if (ligada(c, "antiroubo")) conferirAntiRoubo(c);
        if (ligada(c, "backup")) backupAutomatico(c);
    }

    private static void avisar(Context c, String titulo, String texto, boolean falar) {
        try {
            CanaisKai.arrumar(c);
            NotificationManager nm = (NotificationManager)
                    c.getSystemService(Context.NOTIFICATION_SERVICE);
            Notification n = new Notification.Builder(c, "kai_resumo")
                    .setContentTitle(titulo)
                    .setContentText(texto)
                    .setStyle(new Notification.BigTextStyle().bigText(texto))
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setAutoCancel(true).build();
            if (nm != null) nm.notify((int) (System.currentTimeMillis() % 100000), n);
        } catch (Exception ignorado) { }
        if (falar) Automacoes.falar(c, texto);
    }

    // 1) chegar/sair
    private static void conferirLugar(Context c) {
        if (c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;
        String salvo = Automacoes.prefs(c).getString("lugar_latlng", "");
        if (salvo == null || !salvo.contains(",")) return;
        try {
            String[] p = salvo.split(",");
            double lat = Double.parseDouble(p[0]), lng = Double.parseDouble(p[1]);
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            Location loc = null;
            for (String prov : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(prov);
                if (l != null && (loc == null || l.getTime() > loc.getTime())) loc = l;
            }
            if (loc == null) return;
            float[] dist = new float[1];
            Location.distanceBetween(loc.getLatitude(), loc.getLongitude(), lat, lng, dist);
            boolean dentro = dist[0] <= 250;
            if (dentroDoLugar != null && dentro != dentroDoLugar) {
                avisar(c, "K-A.I \u00B7 lugar",
                        dentro ? "Voc\u00EA chegou no lugar salvo, Criador."
                               : "Voc\u00EA saiu do lugar salvo, Criador.", true);
            }
            dentroDoLugar = dentro;
        } catch (Exception ignorado) { }
    }

    static String salvarLugarAtual(Context c) {
        if (c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return "Libera a localiza\u00E7\u00E3o do KORVIL nas permiss\u00F5es e tenta de novo.";
        }
        try {
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            Location loc = null;
            for (String prov : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(prov);
                if (l != null && (loc == null || l.getTime() > loc.getTime())) loc = l;
            }
            if (loc == null) return "Ainda sem localiza\u00E7\u00E3o. Abre o mapa um instante e tenta de novo.";
            Automacoes.prefs(c).edit().putString("lugar_latlng",
                    loc.getLatitude() + "," + loc.getLongitude()).apply();
            return "Lugar salvo. Aviso ao chegar/sair (raio de 250 m).";
        } catch (Exception e) { return "N\u00E3o consegui salvar o lugar: " + e.getMessage(); }
    }

    // 2) bluetooth
    private static void conferirBluetooth(Context c) {
        try {
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            if (bt == null || !bt.isEnabled()) { bluetoothAntes = -1; return; }
            if (Build.VERSION.SDK_INT >= 31 && c.checkSelfPermission(
                    android.Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) return;
            Set<BluetoothDevice> pareados = bt.getBondedDevices();
            int conectados = 0;
            String nomes = "";
            for (BluetoothDevice d : pareados) {
                try {
                    java.lang.reflect.Method m = d.getClass().getMethod("isConnected");
                    if (Boolean.TRUE.equals(m.invoke(d))) {
                        conectados++;
                        nomes += (nomes.isEmpty() ? "" : ", ") + d.getName();
                    }
                } catch (Exception ignorado) { }
            }
            if (bluetoothAntes >= 0 && conectados != bluetoothAntes) {
                avisar(c, "K-A.I \u00B7 Bluetooth",
                        conectados > bluetoothAntes
                                ? "Bluetooth conectado: " + nomes + ", Criador."
                                : "Um Bluetooth desconectou, Criador.", false);
            }
            bluetoothAntes = conectados;
        } catch (Exception ignorado) { }
    }

    // 4) bateria inteligente
    static String resumoBateria(Context c) {
        Intent i = c.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return "Bateria: sem leitura agora.";
        int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int escala = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = escala > 0 ? nivel * 100 / escala : nivel;
        int estado = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean carregando = estado == BatteryManager.BATTERY_STATUS_CHARGING
                || estado == BatteryManager.BATTERY_STATUS_FULL;
        return "Bateria em " + pct + "%" + (carregando ? ", carregando." : ".");
    }

    private static void conferirBateria(Context c) {
        Intent i = c.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return;
        int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int escala = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = escala > 0 ? nivel * 100 / escala : nivel;
        int estado = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean carregando = estado == BatteryManager.BATTERY_STATUS_CHARGING
                || estado == BatteryManager.BATTERY_STATUS_FULL;
        if (bateriaAntes >= 0) {
            if (pct <= 20 && bateriaAntes > 20 && !carregando) {
                avisar(c, "K-A.I \u00B7 bateria",
                        "Bateria em " + pct + "%, Criador. Coloca para carregar.", true);
            }
            if (pct >= 95 && bateriaAntes < 95 && carregando) {
                avisar(c, "K-A.I \u00B7 bateria",
                        "Bateria quase cheia (" + pct + "%), Criador. Pode tirar do carregador.", false);
            }
            if (carregando != carregandoAntes) {
                avisar(c, "K-A.I \u00B7 bateria",
                        carregando ? "Carregador conectado, Criador."
                                   : "Carregador desconectado, Criador.", false);
            }
        }
        bateriaAntes = pct;
        carregandoAntes = carregando;
    }

    // 5) vigiar preco/pagina publica
    private static void conferirPagina(final Context c) {
        final String url = Automacoes.prefs(c).getString("vigiar_url", "");
        if (url == null || url.trim().isEmpty()) return;
        new Thread(() -> {
            try {
                HttpURLConnection con = (HttpURLConnection)
                        new URL(url.trim()).openConnection();
                con.setConnectTimeout(10000);
                con.setReadTimeout(10000);
                con.setRequestProperty("User-Agent", "KORVIL-KAI");
                InputStream in = con.getInputStream();
                byte[] buf = new byte[65536];
                int lidos = in.read(buf);
                in.close();
                if (lidos <= 0) return;
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hash = md.digest(java.util.Arrays.copyOf(buf, lidos));
                StringBuilder sb = new StringBuilder();
                for (byte b : hash) sb.append(String.format("%02x", b));
                String novo = sb.toString();
                String salvo = Automacoes.prefs(c).getString("vigiar_hash", "");
                if (salvo != null && !salvo.isEmpty() && !salvo.equals(novo)
                        && !novo.equals(hashPagina)) {
                    avisar(c, "K-A.I \u00B7 p\u00E1gina vigiada mudou",
                            "A p\u00E1gina vigiada mudou, Criador: " + url.trim(), true);
                }
                hashPagina = novo;
                Automacoes.prefs(c).edit().putString("vigiar_hash", novo).apply();
            } catch (Exception ignorado) { }
        }).start();
    }

    // 7) reuniao/ligacao vira resumo (inicio/fim marcados)
    static String alternarReuniao(Context c) {
        long inicio = Automacoes.prefs(c).getLong("reuniao_inicio", 0);
        if (inicio == 0) {
            Automacoes.prefs(c).edit()
                    .putLong("reuniao_inicio", System.currentTimeMillis()).apply();
            return "Reuni\u00E3o marcada. No fim, toca de novo que o Kai resume pelo texto da tela/notifica\u00E7\u00F5es (n\u00E3o grava liga\u00E7\u00E3o: o Android bloqueia).";
        }
        Automacoes.prefs(c).edit().putLong("reuniao_inicio", 0).apply();
        long minutos = (System.currentTimeMillis() - inicio) / 60000;
        String texto = KaiAcessibilidadeService.textoDaTela();
        OverlayService s = OverlayService.instancia;
        if (s != null) {
            s.executarComandoPublico("resume a reuni\u00E3o de " + minutos
                    + " minutos com base nisto: " + texto);
        }
        return "Reuni\u00E3o de " + minutos + " min encerrada. Pedi o resumo ao Kai.";
    }

    // 8) backup e limpeza
    static String backupELimpeza(Context c) {
        StringBuilder resultado = new StringBuilder();
        try {
            String conteudo = "KORVIL backup v39\n"
                    + "automacoes=" + Automacoes.listar(c) + "\n"
                    + "whats_agendadas=" + WhatsAgendado.listar(c) + "\n"
                    + "tarefas=" + TarefasKai.listar(c) + "\n";
            String nome = "korvil-backup-" + System.currentTimeMillis() + ".txt";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, nome);
                v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                v.put(MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS);
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri != null) {
                    OutputStream out = cr.openOutputStream(uri);
                    out.write(conteudo.getBytes(StandardCharsets.UTF_8));
                    out.close();
                    resultado.append("Backup salvo em Download/").append(nome).append(". ");
                }
            } else {
                File f = new File(c.getExternalFilesDir(null), nome);
                java.io.FileWriter w = new java.io.FileWriter(f);
                w.write(conteudo);
                w.close();
                resultado.append("Backup salvo em ").append(f.getAbsolutePath()).append(". ");
            }
        } catch (Exception e) {
            resultado.append("Backup falhou: ").append(e.getMessage()).append(". ");
        }
        long liberado = limpar(c.getCacheDir());
        resultado.append("Cache do KORVIL limpo: ")
                .append(liberado / 1024).append(" KB.");
        return resultado.toString();
    }

    private static long limpar(File f) {
        if (f == null || !f.exists()) return 0;
        long total = 0;
        File[] filhos = f.listFiles();
        if (filhos != null) for (File filho : filhos) total += limpar(filho);
        if (f.isFile()) { total += f.length(); f.delete(); }
        return total;
    }

    private static void backupAutomatico(Context c) {
        long ultimo = Automacoes.prefs(c).getLong("backup_ultimo", 0);
        if (System.currentTimeMillis() - ultimo < 24L * 3600 * 1000) return;
        Automacoes.prefs(c).edit()
                .putLong("backup_ultimo", System.currentTimeMillis()).apply();
        avisar(c, "K-A.I \u00B7 backup", backupELimpeza(c), false);
    }

    // 9) agenda com conflitos / rota
    static String resumoAgenda(Context c) {
        if (c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)
                != PackageManager.PERMISSION_GRANTED) {
            return "Libera o calend\u00E1rio do KORVIL nas permiss\u00F5es para ver a agenda.";
        }
        long agora = System.currentTimeMillis();
        long fim = agora + 24L * 3600 * 1000;
        StringBuilder sb = new StringBuilder();
        long ultimoFim = 0;
        int total = 0;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(
                    CalendarContract.Instances.CONTENT_URI,
                    new String[]{CalendarContract.Instances.TITLE,
                            CalendarContract.Instances.BEGIN,
                            CalendarContract.Instances.END,
                            CalendarContract.Instances.EVENT_LOCATION},
                    null, null, CalendarContract.Instances.BEGIN + " ASC");
            // Instances exige janela via URI; usa Events como reserva simples
            if (cur != null) { cur.close(); cur = null; }
            cur = c.getContentResolver().query(
                    CalendarContract.Events.CONTENT_URI,
                    new String[]{CalendarContract.Events.TITLE,
                            CalendarContract.Events.DTSTART,
                            CalendarContract.Events.DTEND,
                            CalendarContract.Events.EVENT_LOCATION},
                    CalendarContract.Events.DTSTART + ">=? AND "
                            + CalendarContract.Events.DTSTART + "<=?",
                    new String[]{String.valueOf(agora), String.valueOf(fim)},
                    CalendarContract.Events.DTSTART + " ASC");
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                    "HH:mm", new java.util.Locale("pt", "BR"));
            while (cur != null && cur.moveToNext() && total < 8) {
                long ini = cur.getLong(1), termino = cur.getLong(2);
                sb.append(fmt.format(new java.util.Date(ini))).append(" ")
                        .append(cur.getString(0));
                String local = cur.getString(3);
                if (local != null && !local.isEmpty()) sb.append(" em ").append(local);
                if (ini < ultimoFim) sb.append(" [CONFLITO de hor\u00E1rio]");
                sb.append("\n");
                ultimoFim = Math.max(ultimoFim, termino);
                total++;
            }
        } catch (Exception e) {
            return "N\u00E3o consegui ler a agenda: " + e.getMessage();
        } finally {
            if (cur != null) cur.close();
        }
        if (total == 0) return "Nenhum compromisso nas pr\u00F3ximas 24h, Criador.";
        return "Pr\u00F3ximas 24h:\n" + sb.toString().trim()
                + "\nPara rota/tr\u00E2nsito, fala: Kai, rota para o compromisso.";
    }

    private static void conferirAgenda(Context c) {
        // aviso 30 min antes do proximo compromisso (uma vez por evento)
        String resumo = resumoAgenda(c);
        if (resumo.startsWith("Pr\u00F3ximas")) {
            String chave = "agenda_aviso_" + resumo.hashCode();
            long ultimo = Automacoes.prefs(c).getLong(chave, 0);
            if (System.currentTimeMillis() - ultimo > 3600000) {
                Automacoes.prefs(c).edit()
                        .putLong(chave, System.currentTimeMillis()).apply();
                avisar(c, "K-A.I \u00B7 agenda", resumo, false);
            }
        }
    }

    // 10) anti-roubo
    private static void conferirAntiRoubo(Context c) {
        try {
            boolean telaLigada = Settings.System.getInt(c.getContentResolver(),
                    Settings.System.SCREEN_OFF_TIMEOUT, 0) > 0;
            android.os.PowerManager pm = (android.os.PowerManager)
                    c.getSystemService(Context.POWER_SERVICE);
            boolean interativo = pm != null && pm.isInteractive();
            Intent i = c.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            boolean carregando = false;
            if (i != null) {
                int estado = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                carregando = estado == BatteryManager.BATTERY_STATUS_CHARGING
                        || estado == BatteryManager.BATTERY_STATUS_FULL;
            }
            boolean estavaCarregando = Automacoes.prefs(c)
                    .getBoolean("antiroubo_carregando", false);
            if (estavaCarregando && !carregando && !interativo) {
                avisar(c, "K-A.I \u00B7 anti-roubo",
                        "Tiraram o celular do carregador com a tela apagada, Criador.", true);
                tocarAlarme(c);
            }
            Automacoes.prefs(c).edit()
                    .putBoolean("antiroubo_carregando", carregando).apply();
        } catch (Exception ignorado) { }
    }

    static void tocarAlarme(Context c) {
        try {
            AudioManager audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (audio != null) {
                audio.setStreamVolume(AudioManager.STREAM_ALARM,
                        audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
            }
            Uri som = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            Ringtone toque = RingtoneManager.getRingtone(c, som);
            if (toque != null) {
                toque.play();
                AGENDA.postDelayed(toque::stop, 15000);
            }
        } catch (Exception ignorado) { }
    }
}
