package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Comandos nativos do Kai no celular: flash/lanterna, abrir app, bip. */
final class ComandosKai {
    private ComandosKai() {}

    static String normalizar(String texto) {
        if (texto == null) return "";
        String s = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return s.toLowerCase(new Locale("pt", "BR")).trim();
    }

    static void bip() {
        try {
            ToneGenerator tom = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            tom.startTone(ToneGenerator.TONE_PROP_BEEP, 180);
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed(tom::release, 400);
        } catch (Exception ignorado) { }
    }

    /** V150: flash NUNCA liga sozinho. Ligar so com o botao do
     *  corvo LIGADO e pedido direto dele (voz explicita ou toque
     *  no botao Lanterna). Desligar e sempre permitido: e o
     *  caminho de parar. Corvo desligado = nada liga o flash. */
    static boolean flash(Context contexto, boolean ligar) {
        if (ligar && !Automacoes.tileTopoLigado(contexto)) return false;
        try {
            CameraManager cm = (CameraManager)
                    contexto.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return false;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics c = cm.getCameraCharacteristics(id);
                Boolean temFlash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (temFlash != null && temFlash) {
                    cm.setTorchMode(id, ligar);
                    return true;
                }
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    static boolean ehComandoFlash(String fraseNormalizada) {
        return fraseNormalizada.contains("flash")
                || fraseNormalizada.contains("lanterna");
    }

    /** V150: so comando DIRETO e explicito mexe no flash.
     *  Relato/conversa ("esta ligando e desligando o flash",
     *  "bug no flash", "para de mexer no flash") NAO e comando:
     *  era isso que fazia o flash piscar sozinho ouvindo a
     *  conversa. true = ligar, false = desligar, null = nao mexe. */
    static Boolean acaoFlash(String f) {
        if (!ehComandoFlash(f)) return null;
        // relato, reclamacao ou os dois lados na mesma frase: nao mexe
        if (f.contains("ligando") || f.contains("desligando")
                || f.contains("bug") || f.contains("para de")
                || f.contains("parar de") || f.contains("sozinho")
                || f.contains("esta ") || f.contains("ta ")
                || f.contains("porque") || f.contains("quando")
                || f.contains("arruma") || f.contains("conserta")) {
            return null;
        }
        boolean pedeLigar = f.matches(".*\\b(liga|ligar|acende|acender|ativa|ativar)\\b.*");
        boolean pedeDesligar = f.matches(".*\\b(desliga|desligar|apaga|apagar|desativa|desativar)\\b.*");
        if (pedeLigar == pedeDesligar) return null; // nenhum ou os dois
        // imperativo direto: verbo colado no flash/lanterna
        boolean direto = f.matches(".*\\b(liga|ligar|acende|acender|ativa|ativar|desliga|desligar|apaga|apagar|desativa|desativar)\\s+(o\\s+|a\\s+)?(flash|lanterna)\\b.*")
                || f.matches(".*\\b(flash|lanterna)\\s+(liga|desliga|acende|apaga)\\b.*");
        if (!direto) return null;
        return pedeDesligar ? Boolean.FALSE : Boolean.TRUE;
    }

    /** "abre o WhatsApp", "abrir aplicativo Câmera" -> abre pelo nome visível. */
    static String abrirApp(Context contexto, String fraseNormalizada) {
        String alvo = null;
        String[] prefixos = {"abre o aplicativo ", "abrir o aplicativo ",
                "abre aplicativo ", "abrir aplicativo ", "abre o app ",
                "abrir o app ", "abre app ", "abrir app ", "abre o ",
                "abrir o ", "abre a ", "abrir a ", "abre ", "abrir "};
        for (String p : prefixos) {
            if (fraseNormalizada.startsWith(p)) {
                alvo = fraseNormalizada.substring(p.length()).trim();
                break;
            }
        }
        if (alvo == null || alvo.length() < 2) return null;
        if (alvo.equals("flash") || alvo.equals("lanterna")
                || alvo.equals("chat") || alvo.equals("korvil")) return null;

        PackageManager pm = contexto.getPackageManager();
        Intent busca = new Intent(Intent.ACTION_MAIN);
        busca.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(busca, 0);
        ResolveInfo melhor = null;
        int melhorPontos = 0;
        for (ResolveInfo info : apps) {
            String rotulo = normalizar(
                    String.valueOf(info.loadLabel(pm)));
            int pontos = 0;
            if (rotulo.equals(alvo)) pontos = 3;
            else if (rotulo.startsWith(alvo)) pontos = 2;
            else if (rotulo.contains(alvo)) pontos = 1;
            if (pontos > melhorPontos) {
                melhorPontos = pontos;
                melhor = info;
            }
        }
        if (melhor == null) return null;
        Intent abrir = pm.getLaunchIntentForPackage(
                melhor.activityInfo.packageName);
        if (abrir == null) return null;
        abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        contexto.startActivity(abrir);
        return String.valueOf(melhor.loadLabel(pm));
    }

    // ---------- comandos do painel de cima (via acessibilidade) ----------
    private static final Object[][] PAINEL = {
        {"wi-fi", "Wi-Fi", new String[]{"wi-fi", "wifi", "wi fi"}},
        {"bluetooth", "Bluetooth", new String[]{"bluetooth"}},
        {"dados moveis", "dados móveis",
            new String[]{"dados moveis", "rede movel", "dados"}},
        {"modo aviao", "modo avião",
            new String[]{"modo aviao", "airplane"}},
        {"localizacao", "localização",
            new String[]{"localizacao", "location"}},
        {"nfc", "NFC", new String[]{"nfc"}},
        {"ponto de acesso", "ponto de acesso",
            new String[]{"ponto de acesso", "hotspot", "roteador"}},
        {"economia de bateria", "economia de bateria",
            new String[]{"economia de bateria", "battery saver"}},
    };

    private static Boolean ligarOuDesligar(String frase) {
        if (frase.contains("desliga") || frase.contains("desativ")
                || frase.contains("apaga") || frase.contains("tira")) {
            return Boolean.FALSE;
        }
        if (frase.contains("liga") || frase.contains("ativ")
                || frase.contains("acende") || frase.contains("coloca")) {
            return Boolean.TRUE;
        }
        return null;
    }

    /**
     * Executa comando nativo/painel. Retorna true se era um desses
     * comandos (mesmo faltando permissão, com aviso falado).
     */
    static boolean executar(Context contexto, String frase, String original,
                            Consumer<String> falar) {
        String dosCreditos = CreditosContas.responder(contexto, frase, original);
        if (dosCreditos != null) { falar.accept(dosCreditos); return true; }
        String daPonte = PonteKai.responder(contexto, frase, original);
        if (daPonte != null) { falar.accept(daPonte); return true; }
        String doMesh = MeshKai.responder(contexto, frase, original);
        if (doMesh != null) { falar.accept(doMesh); return true; }
        String daAtivacao = AtivacaoVoz.responder(contexto, frase);
        if (daAtivacao != null) { falar.accept(daAtivacao); return true; }
        String doGesto = GestosKai.responder(contexto, frase);
        if (doGesto != null) { falar.accept(doGesto); return true; }
        String daAgenda = AgendaRotinas.responder(contexto, frase, original);
        if (daAgenda != null) { falar.accept(daAgenda); return true; }
        String doKonector = KonectorKai.responderSeForDoKonector(contexto, frase);
        if (doKonector != null) { falar.accept(doKonector); return true; }
        if (executarMaximo(contexto, frase, original, falar)) return true;
        Boolean ligar = ligarOuDesligar(frase);

        // Painel rápido via acessibilidade.
        if (ligar != null) {
            for (Object[] item : PAINEL) {
                if (frase.contains((String) item[0])) {
                    KaiAcessibilidadeService servico =
                            KaiAcessibilidadeService.instancia;
                    if (servico == null) {
                        falar.accept("Pra mexer no " + item[1]
                                + " sem você tocar na tela, libera a "
                                + "acessibilidade do Kai uma vez nas "
                                + "configurações, Criador. Fala: abre as "
                                + "permissões.");
                        return true;
                    }
                    servico.alternarPainel((String) item[1],
                            (String[]) item[2], ligar, falar);
                    return true;
                }
            }
        }

        // Não perturbe (direto, com acesso DND).
        if (frase.contains("nao perturbe") && ligar != null) {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) contexto
                            .getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null || !nm.isNotificationPolicyAccessGranted()) {
                falar.accept("Pra mexer no não perturbe, libera o acesso "
                        + "ao não perturbe do Kai uma vez, Criador. "
                        + "Fala: abre as permissões.");
                return true;
            }
            nm.setInterruptionFilter(ligar
                    ? android.app.NotificationManager.INTERRUPTION_FILTER_NONE
                    : android.app.NotificationManager.INTERRUPTION_FILTER_ALL);
            falar.accept("Não perturbe " + (ligar ? "ligado" : "desligado")
                    + ", Criador.");
            return true;
        }

        // Brilho, girar tela, tempo de tela (WRITE_SETTINGS).
        boolean mexeConfig = frase.contains("brilho")
                || frase.contains("girar a tela")
                || frase.contains("rotacao")
                || frase.contains("tempo de tela");
        if (mexeConfig) {
            if (!android.provider.Settings.System.canWrite(contexto)) {
                falar.accept("Pra mexer nisso, libera o alterar "
                        + "configurações do Kai uma vez, Criador. "
                        + "Fala: abre as permissões.");
                return true;
            }
            android.content.ContentResolver cr = contexto.getContentResolver();
            if (frase.contains("brilho")) {
                int atual = 128;
                try {
                    atual = android.provider.Settings.System.getInt(cr,
                            android.provider.Settings.System.SCREEN_BRIGHTNESS);
                } catch (Exception ignorado) { }
                int novo;
                if (frase.contains("maximo") || frase.contains("tudo")) novo = 255;
                else if (frase.contains("minimo")) novo = 10;
                else if (frase.contains("metade")) novo = 128;
                else if (frase.contains("aumenta") || frase.contains("sobe")) {
                    novo = Math.min(255, atual + 64);
                } else if (frase.contains("diminui") || frase.contains("abaixa")) {
                    novo = Math.max(10, atual - 64);
                } else novo = atual;
                android.provider.Settings.System.putInt(cr,
                        android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE,
                        android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                android.provider.Settings.System.putInt(cr,
                        android.provider.Settings.System.SCREEN_BRIGHTNESS, novo);
                falar.accept("Brilho ajustado, Criador.");
                return true;
            }
            if (frase.contains("girar a tela") || frase.contains("rotacao")) {
                boolean girar = ligar == null || ligar;
                android.provider.Settings.System.putInt(cr,
                        android.provider.Settings.System.ACCELEROMETER_ROTATION,
                        girar ? 1 : 0);
                falar.accept("Girar a tela " + (girar ? "ligado" : "desligado")
                        + ", Criador.");
                return true;
            }
            // tempo de tela
            int minutos = 1;
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(\\d+)").matcher(frase);
            if (m.find()) minutos = Integer.parseInt(m.group(1));
            if (frase.contains("segundo")) {
                android.provider.Settings.System.putInt(cr,
                        android.provider.Settings.System.SCREEN_OFF_TIMEOUT,
                        Math.max(15, minutos) * 1000);
                falar.accept("Tempo de tela ajustado, Criador.");
            } else {
                android.provider.Settings.System.putInt(cr,
                        android.provider.Settings.System.SCREEN_OFF_TIMEOUT,
                        Math.max(1, Math.min(30, minutos)) * 60 * 1000);
                falar.accept("Tempo de tela de " + minutos
                        + (minutos == 1 ? " minuto" : " minutos")
                        + ", Criador.");
            }
            return true;
        }

        // Volume, vibração, silencioso (direto).
        AudioManager audio = (AudioManager)
                contexto.getSystemService(Context.AUDIO_SERVICE);
        if (frase.contains("volume") && audio != null) {
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int atual = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            int novo;
            if (frase.contains("maximo") || frase.contains("tudo")) novo = max;
            else if (frase.contains("zero") || frase.contains("mudo")) novo = 0;
            else if (frase.contains("metade")) novo = max / 2;
            else if (frase.contains("aumenta") || frase.contains("sobe")) {
                novo = Math.min(max, atual + Math.max(1, max / 5));
            } else if (frase.contains("diminui") || frase.contains("abaixa")) {
                novo = Math.max(0, atual - Math.max(1, max / 5));
            } else novo = atual;
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, novo, 0);
            falar.accept("Volume ajustado, Criador.");
            return true;
        }
        if (audio != null && (frase.contains("vibra")
                || frase.contains("silencioso")
                || frase.contains("modo normal")
                || frase.contains("tira do silencioso"))) {
            try {
                if (frase.contains("vibra")) {
                    audio.setRingerMode(AudioManager.RINGER_MODE_VIBRATE);
                    falar.accept("Celular no vibrar, Criador.");
                } else if (frase.contains("silencioso")
                        && !frase.contains("tira")) {
                    audio.setRingerMode(AudioManager.RINGER_MODE_SILENT);
                    falar.accept("Celular no silencioso, Criador.");
                } else {
                    audio.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                    falar.accept("Celular no modo normal, Criador.");
                }
            } catch (SecurityException e) {
                falar.accept("Pra mexer no silencioso, libera o acesso ao "
                        + "não perturbe do Kai uma vez, Criador.");
            }
            return true;
        }
        return false;
    }

    // ---------- máximo de comandos no celular ----------
    private static String depoisDe(String frase, String... prefixos) {
        for (String p : prefixos) {
            int i = frase.indexOf(p);
            if (i >= 0) return frase.substring(i + p.length()).trim();
        }
        return null;
    }

    private static void abrirIntent(Context contexto, Intent i,
                                    Consumer<String> falar, String ok) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            contexto.startActivity(i);
            falar.accept(ok);
        } catch (Exception e) {
            falar.accept("Não consegui abrir isso agora, Criador.");
        }
    }

    private static boolean executarMaximo(Context contexto, String frase,
                                          String original,
                                          Consumer<String> falar) {
        KaiAcessibilidadeService acess = KaiAcessibilidadeService.instancia;

        // Navegação
        if (frase.equals("voltar") || frase.equals("volta")) {
            if (acess != null) acess.performGlobalAction(
                    android.accessibilityservice.AccessibilityService
                            .GLOBAL_ACTION_BACK);
            falar.accept("Voltando, Criador.");
            return true;
        }
        if (frase.contains("tela inicial") || frase.equals("inicio")
                || frase.contains("vai pra casa") || frase.contains("vai para casa")) {
            if (acess != null) acess.performGlobalAction(
                    android.accessibilityservice.AccessibilityService
                            .GLOBAL_ACTION_HOME);
            else abrirIntent(contexto, new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME), falar, "");
            falar.accept("Tela inicial, Criador.");
            return true;
        }
        if (frase.contains("recentes") || frase.contains("aplicativos abertos")) {
            if (acess != null) acess.performGlobalAction(
                    android.accessibilityservice.AccessibilityService
                            .GLOBAL_ACTION_RECENTS);
            falar.accept("Aplicativos recentes, Criador.");
            return true;
        }
        if (frase.startsWith("fecha o aplicativo")
                || frase.startsWith("fechar o aplicativo")
                || frase.equals("fecha esse aplicativo")) {
            if (acess != null) acess.performGlobalAction(
                    android.accessibilityservice.AccessibilityService
                            .GLOBAL_ACTION_HOME);
            falar.accept("Fechei e voltei pra tela inicial, Criador.");
            return true;
        }
        if (frase.contains("rola pra baixo") || frase.contains("rolar pra baixo")
                || frase.contains("desce a tela")) {
            if (acess == null) { semAcessibilidade(falar); return true; }
            acess.rolar(true, falar);
            return true;
        }
        if (frase.contains("rola pra cima") || frase.contains("rolar pra cima")
                || frase.contains("sobe a tela")) {
            if (acess == null) { semAcessibilidade(falar); return true; }
            acess.rolar(false, falar);
            return true;
        }
        String clicar = depoisDe(frase, "clica em ", "clicar em ",
                "toca em ", "tocar em ", "aperta em ", "apertar em ");
        if (clicar != null && !clicar.isEmpty()) {
            if (acess == null) { semAcessibilidade(falar); return true; }
            acess.clicarTexto(clicar, falar);
            return true;
        }
        String arrastar = depoisDe(frase, "arrasta ", "arrastar ",
                "move o aplicativo ", "mover o aplicativo ", "move ", "mover ");
        if (arrastar != null && (frase.contains("arrast")
                || frase.contains("move") || frase.contains("mover"))) {
            String alvo = arrastar.replaceAll(
                    "\\s+(para|pra)\\s+(a\\s+)?(direita|esquerda|cima|baixo).*$", "")
                    .trim();
            if (acess == null) { semAcessibilidade(falar); return true; }
            acess.arrastarTexto(alvo, frase, falar);
            return true;
        }
        String digitar = depoisDe(original, "digita ", "Digita ",
                "escreve ", "Escreve ");
        if (digitar != null && !digitar.isEmpty()) {
            if (acess == null) { semAcessibilidade(falar); return true; }
            acess.digitar(digitar, falar);
            return true;
        }

        // Pesquisar no Google
        String busca = depoisDe(frase, "pesquisa no google ",
                "pesquisar no google ", "procura no google ",
                "procurar no google ", "pesquisa ", "pesquisar ");
        if (busca != null && !busca.isEmpty()
                && (frase.contains("google") || frase.startsWith("pesquisa"))) {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "https://www.google.com/search?q="
                            + Uri.encode(busca)));
            abrirIntent(contexto, i, falar,
                    "Pesquisando " + busca + " no Google, Criador.");
            return true;
        }

        // Baixar aplicativo na Play Store (+ clicar em Instalar se der)
        String baixar = depoisDe(frase, "baixa o aplicativo ",
                "baixar o aplicativo ", "baixa o app ", "baixar o app ",
                "instala o aplicativo ", "instalar o aplicativo ",
                "instala o app ", "instalar o app ", "baixa ", "baixar ");
        if (baixar != null && !baixar.isEmpty()
                && (frase.contains("aplicativo") || frase.contains("app")
                        || frase.startsWith("baixa"))) {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "market://search?q=" + Uri.encode(baixar) + "&c=apps"));
            i.setPackage("com.android.vending");
            abrirIntent(contexto, i, falar,
                    "Abrindo a Play Store no " + baixar + ", Criador.");
            if (acess != null) {
                new android.os.Handler(android.os.Looper.getMainLooper())
                        .postDelayed(() -> acess.clicarTexto("instalar",
                                s -> { }), 3500);
            }
            return true;
        }

        // Ligar / mensagem / WhatsApp
        String numero = frase.replaceAll("[^0-9+]", "");
        if ((frase.startsWith("liga para") || frase.startsWith("ligar para")
                || frase.startsWith("telefone para"))
                && numero.replace("+", "").length() >= 8) {
            abrirIntent(contexto, new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + numero)), falar,
                    "Abrindo a ligação, Criador. Confere e aperta ligar.");
            return true;
        }
        if (frase.contains("whatsapp")) {
            String texto = depoisDe(original, "manda ", "Manda ",
                    "envia ", "Envia ");
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "https://wa.me/?text=" + Uri.encode(
                            texto != null ? texto : "")));
            i.setPackage("com.whatsapp");
            abrirIntent(contexto, i, falar, "Abrindo o WhatsApp, Criador.");
            return true;
        }
        if (frase.startsWith("manda mensagem") || frase.startsWith("envia mensagem")
                || frase.startsWith("mensagem para")) {
            Intent i = new Intent(Intent.ACTION_SENDTO,
                    Uri.parse("smsto:" + numero));
            String texto = depoisDe(original, "dizendo ", "falando ");
            if (texto != null) i.putExtra("sms_body", texto);
            abrirIntent(contexto, i, falar, "Abrindo as mensagens, Criador.");
            return true;
        }

        // Alarme / timer / lembrete
        if (frase.contains("alarme") || frase.contains("despertador")) {
            int[] hm = horaMinuto(frase);
            Intent i = new Intent(android.provider.AlarmClock.ACTION_SET_ALARM);
            i.putExtra(android.provider.AlarmClock.EXTRA_HOUR, hm[0]);
            i.putExtra(android.provider.AlarmClock.EXTRA_MINUTES, hm[1]);
            i.putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Kai");
            i.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false);
            abrirIntent(contexto, i, falar, "Alarme para " + hm[0]
                    + ":" + String.format("%02d", hm[1]) + ", Criador.");
            return true;
        }
        if (frase.contains("timer") || frase.contains("cronometro")
                || frase.contains("temporizador")) {
            int minutos = primeiroNumero(frase, 5);
            Intent i = new Intent(android.provider.AlarmClock.ACTION_SET_TIMER);
            i.putExtra(android.provider.AlarmClock.EXTRA_LENGTH,
                    frase.contains("segundo") ? minutos : minutos * 60);
            i.putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Kai");
            i.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false);
            abrirIntent(contexto, i, falar, "Timer ligado, Criador.");
            return true;
        }
        if (frase.contains("lembrete") || frase.contains("me lembra")) {
            Intent i = new Intent(Intent.ACTION_INSERT)
                    .setData(android.provider.CalendarContract.Events.CONTENT_URI)
                    .putExtra(android.provider.CalendarContract.Events.TITLE,
                            original);
            abrirIntent(contexto, i, falar,
                    "Abrindo o lembrete no calendário, Criador.");
            return true;
        }

        // Foto / vídeo / música / print / gravar tela
        if (frase.contains("tira uma foto") || frase.contains("tirar foto")
                || frase.equals("foto") || frase.contains("abre a camera")) {
            abrirIntent(contexto, new Intent(
                    android.provider.MediaStore.ACTION_IMAGE_CAPTURE), falar,
                    "Câmera aberta pra foto, Criador.");
            return true;
        }
        if (frase.contains("grava um video") || frase.contains("gravar video")
                || frase.contains("filma")) {
            abrirIntent(contexto, new Intent(
                    android.provider.MediaStore.ACTION_VIDEO_CAPTURE), falar,
                    "Câmera aberta pra vídeo, Criador.");
            return true;
        }
        if (frase.contains("print") || frase.contains("captura de tela")
                || frase.contains("foto da tela")) {
            if (acess != null && android.os.Build.VERSION.SDK_INT >= 28) {
                acess.performGlobalAction(android.accessibilityservice
                        .AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
                falar.accept("Print tirado, Criador.");
            } else {
                falar.accept("Pra tirar print por voz, libera a "
                        + "acessibilidade do Kai uma vez, Criador.");
            }
            return true;
        }
        if (frase.contains("grava a tela") || frase.contains("gravar a tela")
                || frase.contains("grava minha tela")) {
            Intent i = new Intent(contexto, MainActivity.class);
            i.setAction(MainActivity.ACAO_VER_TELA);
            abrirIntent(contexto, i, falar,
                    "Pedindo a permissão de gravar/ver a tela, Criador. "
                            + "O Android pede essa confirmação toda vez.");
            return true;
        }
        if (frase.contains("musica") || frase.contains("toca ")
                || frase.contains("pausa") || frase.contains("proxima faixa")) {
            AudioManager audio = (AudioManager)
                    contexto.getSystemService(Context.AUDIO_SERVICE);
            if (frase.contains("pausa") || frase.contains("para a musica")) {
                if (audio != null) audio.dispatchMediaKeyEvent(
                        new android.view.KeyEvent(
                                android.view.KeyEvent.ACTION_DOWN,
                                android.view.KeyEvent.KEYCODE_MEDIA_PAUSE));
                falar.accept("Música pausada, Criador.");
            } else if (frase.contains("proxima")) {
                if (audio != null) audio.dispatchMediaKeyEvent(
                        new android.view.KeyEvent(
                                android.view.KeyEvent.ACTION_DOWN,
                                android.view.KeyEvent.KEYCODE_MEDIA_NEXT));
                falar.accept("Próxima música, Criador.");
            } else {
                String nome = depoisDe(frase, "toca a musica ",
                        "toca musica ", "toca ", "coloca a musica ",
                        "coloca musica ");
                Intent i = new Intent(
                        android.provider.MediaStore
                                .INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH);
                i.putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS,
                        "vnd.android.cursor.item/*");
                i.putExtra(android.app.SearchManager.QUERY,
                        nome != null ? nome : "");
                abrirIntent(contexto, i, falar, "Tocando música, Criador.");
            }
            return true;
        }

        // Widget / atalho / papel de parede / arquivos / compartilhar
        if (frase.contains("widget")) {
            boolean ok = KaiWidgetProvider.pedirWidget(contexto);
            falar.accept(ok ? "Confirma o widget do Kai na tela inicial, Criador."
                    : "O lançador não deixou pedir o widget agora, Criador. "
                            + "Segura na tela inicial > Widgets > Kai.");
            return true;
        }
        if (frase.contains("atalho")) {
            boolean ok = pedirAtalho(contexto);
            falar.accept(ok ? "Confirma o atalho do Kai na tela inicial, Criador."
                    : "Não consegui pedir o atalho agora, Criador.");
            return true;
        }
        if (frase.contains("papel de parede")) {
            abrirIntent(contexto, Intent.createChooser(
                    new Intent(Intent.ACTION_SET_WALLPAPER),
                    "Papel de parede"), falar,
                    "Abrindo o papel de parede, Criador.");
            return true;
        }
        if (frase.contains("arquivos") || frase.contains("downloads")
                || frase.contains("meus arquivos")) {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            abrirIntent(contexto, i, falar, "Abrindo os arquivos, Criador.");
            return true;
        }
        if (frase.startsWith("compartilha") || frase.startsWith("compartilhar")) {
            String texto = depoisDe(original, "compartilha ", "Compartilha ",
                    "compartilhar ", "Compartilhar ");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, texto != null ? texto : original);
            abrirIntent(contexto, Intent.createChooser(i, "Compartilhar"),
                    falar, "Abrindo o compartilhar, Criador.");
            return true;
        }
        return false;
    }

    private static void semAcessibilidade(Consumer<String> falar) {
        falar.accept("Pra fazer isso sem você tocar na tela, libera a "
                + "acessibilidade do Kai uma vez, Criador. "
                + "Fala: abre as permissões.");
    }

    private static int primeiroNumero(String frase, int padrao) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d+)").matcher(frase);
        return m.find() ? Integer.parseInt(m.group(1)) : padrao;
    }

    private static int[] horaMinuto(String frase) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d{1,2})\\s*(?:[:h]\\s*(\\d{2})|horas?(?:\\s+e\\s+(\\d{1,2}|meia))?)?")
                .matcher(frase);
        int hora = 7, minuto = 0;
        if (m.find()) {
            hora = Integer.parseInt(m.group(1)) % 24;
            if (m.group(2) != null) minuto = Integer.parseInt(m.group(2));
            else if (m.group(3) != null) {
                minuto = m.group(3).equals("meia") ? 30
                        : Integer.parseInt(m.group(3));
            }
        }
        return new int[]{hora, minuto};
    }

    static boolean pedirAtalho(Context contexto) {
        if (android.os.Build.VERSION.SDK_INT < 26) return false;
        android.content.pm.ShortcutManager sm =
                (android.content.pm.ShortcutManager) contexto
                        .getSystemService(Context.SHORTCUT_SERVICE);
        if (sm == null || !sm.isRequestPinShortcutSupported()) return false;
        Intent abrir = new Intent(contexto, MainActivity.class);
        abrir.setAction(Intent.ACTION_MAIN);
        android.content.pm.ShortcutInfo atalho =
                new android.content.pm.ShortcutInfo.Builder(contexto, "kai")
                        .setShortLabel("Kai")
                        .setLongLabel("Falar com o Kai")
                        .setIcon(android.graphics.drawable.Icon
                                .createWithResource(contexto, R.drawable.kai))
                        .setIntent(abrir)
                        .build();
        return sm.requestPinShortcut(atalho, null);
    }
}
