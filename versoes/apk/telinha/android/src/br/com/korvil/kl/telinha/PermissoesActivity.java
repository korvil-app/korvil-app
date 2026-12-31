package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Configurações e permissões do Kai (v18): tela permanente, fácil de
 * achar (botão no app, atalho segurando o ícone, segurar o botão do
 * menu superior, falar "Kai, permissões"). Cada item mostra o estado
 * real e abre a tela certa do sistema para ele liberar uma vez.
 * Só o KORVIL/Kai com esse acesso, sem desconfigurar o celular:
 * nada aqui vira launcher, discador ou navegador padrão.
 */
public class PermissoesActivity extends Activity {
    private LinearLayout lista;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        // V229 (ordem do Criador 31/12): segurar o botao de uma IA no
        // painel superior (Quick Settings) abre as CONFIGURACOES dela,
        // nao esta lista gigantona. Segurar SISTEMA K abre direto a
        // configuracao do teclado holografico. O Android entrega o
        // long press aqui (QS_TILE_PREFERENCES) com o componente do
        // tile em EXTRA_COMPONENT_NAME; TileService nao tem onLongClick.
        if (redirecionarTileSegurado()) { finish(); return; }
        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackgroundColor(Ui.PRETO);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 20), Ui.dp(this, 24),
                Ui.dp(this, 20), Ui.dp(this, 24));
        rolagem.addView(lista);
        setContentView(rolagem);
    }

    /** Segurar tile de IA no painel superior -> configuracoes dela.
     *  Retorna true se redirecionou (esta tela nao deve montar). */
    private boolean redirecionarTileSegurado() {
        Intent intent = getIntent();
        if (intent == null || !"android.service.quicksettings.action.QS_TILE_PREFERENCES"
                .equals(intent.getAction())) return false;
        ComponentName comp = null;
        try {
            comp = intent.getParcelableExtra(
                    "android.service.quicksettings.extra.COMPONENT_NAME");
        } catch (Exception ignorado) { }
        if (comp == null) return false;
        String classe = comp.getClassName();
        String ia = null;
        if (classe.endsWith("TileSistemaK")) ia = "SISTEMA K";
        else if (classe.endsWith("TileKalma")) ia = "K-ALMA";
        else if (classe.endsWith("TileKafortunado")) ia = "K-AFORTUNADO";
        else if (classe.endsWith("TileKtp")) ia = "K-TP";
        else if (classe.endsWith("TileGenesis")) ia = "GENESIS";
        else if (classe.endsWith("TileKod")) ia = "K-O.D";
        else if (classe.endsWith("TileKonector")) ia = "K-ONECTOR";
        else if (classe.endsWith("TileEstrutuario")) ia = "ESTRUTUARIO";
        else if (classe.endsWith("TileKuantus")) ia = "K-UANTUS";
        else if (classe.endsWith("TileSok")) ia = "S.O.K";
        else if (classe.endsWith("TileAlfa")) ia = "ALFA";
        else if (classe.endsWith("TileKlone")) ia = "K-LONE";
        else if (classe.endsWith("TileKor")) ia = "K-O.R";
        else if (classe.endsWith("TileKbd")) ia = "K-B.D";
        else if (classe.endsWith("TileKonversa")) ia = "K-ONVERSA";
        else if (classe.endsWith("TileArmagedom")) ia = "ARMAGEDOM";
        else if (classe.endsWith("TileForja")) ia = "FORJA";
        else if (classe.endsWith("TileKomfome")) ia = "K-OMFOME";
        else if (classe.endsWith("TileKai")) ia = "K-A.I";
        else if (classe.endsWith("TileKeditor")) ia = "K-EDITOR";
        else if (classe.endsWith("TileEscrituario")) ia = "ESCRITUARIO";
        else if (classe.endsWith("TileApocalipse")) ia = "APOCALIPSE";
        else if (classe.endsWith("TileOmega")) ia = "OMEGA";
        else if (classe.endsWith("TileKl")) ia = "K.L";
        else if (classe.endsWith("TileKara")) ia = "K-ARA";
        // TileKorvil (corvo) e sem componente: fica nesta tela de
        // permissoes totais, como antes.
        if (ia == null) return false;
        Intent abrir = new Intent(this, MainActivity.class);
        abrir.setAction("br.com.korvil.kl.telinha.ABRIR_IA");
        abrir.putExtra("ia", ia);
        abrir.putExtra("abrir_config", true);
        abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(abrir);
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        BotaoMestre.continuarSeAtiva(this);
        montar();
    }

    private void montar() {
        lista.removeAllViews();
        TextView titulo = new TextView(this);
        titulo.setText("Configurações especiais KORVIL/Kai");
        titulo.setTextColor(0xFFFFFFFF);
        titulo.setTextSize(24);
        lista.addView(titulo);
        TextView ajuda = new TextView(this);
        ajuda.setText("Libera cada uma uma vez, Criador. Depois o Kai "
                + "executa os comandos de voz sem você tocar na tela, "
                + "sem desconfigurar nada do celular.");
        ajuda.setTextColor(Ui.PRATA);
        ajuda.setTextSize(15);
        ajuda.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 18));
        lista.addView(ajuda);

        // Ativação guiada (migração v17 -> v18 e primeiro uso):
        // um toque abre a próxima permissão que falta, na ordem;
        // ao voltar, toca de novo até acabar. O Android exige o
        // toque dele em cada tela especial — nenhum app libera sozinho.
        Button guiado = Ui.botao(this,
                "▶ Liberar tudo em sequência (ativação automática)");
        guiado.setText("⚡ BOTÃO MESTRE — ativar tudo de uma vez");
        guiado.setOnClickListener(v -> BotaoMestre.ativarTudo(this));
        LinearLayout.LayoutParams lpGuiado = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lpGuiado.bottomMargin = Ui.dp(this, 18);
        lista.addView(guiado, lpGuiado);

        // V95: tradutor, ponte de armazenamento, K-ONVERTOR e lixeira.
        Button v95 = Ui.botao(this,
                "🌐 V95: tradutor, ponte, K-ONVERTOR, lixeira e guardião de bateria");
        v95.setOnClickListener(v -> startActivity(
                new Intent(this, V95Activity.class)));
        LinearLayout.LayoutParams lpV95 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lpV95.bottomMargin = Ui.dp(this, 18);
        lista.addView(v95, lpV95);

        // v52: configuracao VISIVEL da funcao nativa, logo no topo
        secao("Funcao nativa KORVIL (menu de cima)");
        ajuste("Modo computador (travado por enquanto)", "modo_computador_v75", false,
                "TRAVADO/DESATIVADO por padrao (V75): o modo computador "
                + "nao aparece, nao sincroniza e nao abre chat "
                + "automaticamente. So volta se voce ativar aqui "
                + "dentro do Kai (ou falar: Kai, ativar modo computador).");
        ajuste("Barrinha animada de cima", "barra_topo_animada_v137", false,
                "DESATIVADA por padrao (V73): a barrinha animada do topo "
                + "nao aparece. So aparece se voce ativar aqui dentro "
                + "do Kai (ou falar: Kai, ativar barrinha). Desativar "
                + "some na hora. O menu/painel continua nas setinhas.");
        ajuste("Espelho real: ativar Wi-Fi/Depuracao automatico", "espelho_wifi_automatico_v83", true,
                "Padrao LIGADA (V84). Assim que voce ativar a conexao do "
                + "PC com o celular (ATIVAR no pedido), o Wi-Fi e a "
                + "Depuracao Wi-Fi ligam no mesmo tempo e o PC ja mostra "
                + "a tela REAL do celular, sem voce procurar configuracao. "
                + "Se o Android barrar na primeirissima vez, abre direto "
                + "na tela oficial pra um toque; depois fica salvo pra "
                + "sempre. Da pra ativar por aqui tambem no botao abaixo.");
        botaoAcao("Ativar Wi-Fi/Depuracao agora (espelho real)", () -> {
            boolean ok = MeshKai.ativarWifiDepuracaoAutomatico(this);
            android.widget.Toast.makeText(this, ok
                ? "Wi-Fi/Depuracao ligados: PC ja pode mostrar a tela real."
                : "Abri a tela oficial: liga a Depuracao Wi-Fi uma vez.",
                android.widget.Toast.LENGTH_LONG).show();
            montar();
        });
        // V84: conexao do espelho salva pra sempre + reconecta sozinha;
        // este botao e a unica forma de apagar e pedir senha/ATIVAR de novo.
        botaoAcao("Apagar conexao salva do espelho (pedir senha de novo)", () -> {
            MeshKai.apagarConexaoSalva();
            android.widget.Toast.makeText(this,
                "Conexao salva do espelho apagada. Proxima vez pede senha e ATIVAR de novo.",
                android.widget.Toast.LENGTH_LONG).show();
            montar();
        });
        ajuste("Ativar funcao nativa KORVIL", "funcao_nativa", true,
                "Padrao LIGADA. Ligada: o menu/painel KORVIL abre no lugar "
                + "do nativo ao puxar de cima (sem a barrinha, que fica "
                + "desativada ate ativar acima) e tocar/arrastar abre "
                + "o menu/painel KORVIL no lugar do nativo, sem duplicar. "
                + "Desligada: barra e painel KORVIL somem na hora e o "
                + "menu nativo do celular volta. Precisa liberar uma vez: "
                + "1) Exibir sobre outros apps  2) Acessibilidade do "
                + "KORVIL/Kai. Ao ligar, ele te leva na tela que falta.");
        TextView estadoNativo = new TextView(this);
        estadoNativo.setText("Estado agora: funcao "
                + (NativoPermanente.ligada(this) ? "LIGADA" : "DESLIGADA")
                + " | sobre outros apps: "
                + (Settings.canDrawOverlays(this) ? "liberado" : "FALTA")
                + " | acessibilidade: "
                + (acessibilidadeLigada() ? "liberada" : "FALTA"));
        estadoNativo.setTextColor(Ui.CIANO);
        estadoNativo.setTextSize(14);
        lista.addView(estadoNativo);
        botaoAcao("1) Liberar: exibir sobre outros apps", () ->
                abrirPacote(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        botaoAcao("2) Liberar: acessibilidade do KORVIL/Kai", () ->
                abrir(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        botaoAcao("Mostrar menu KORVIL agora", () -> {
            NativoPermanente.definir(this, true);
            montar();
        });

        // 1) Assistente principal: quem está hoje e botão para trocar.
        String atual = assistenteAtual();
        item("Kai como assistente principal", assistentePrimario(),
                assistentePrimario()
                        ? "O Kai já é o assistente principal: arrastar na "
                          + "diagonal da ponta para o meio e falar \"Kai\" "
                          + "faz ele aparecer."
                        : "Hoje o assistente principal é " + atual + ". "
                          + "Toca no botão e escolhe o Kai no lugar: aí o "
                          + "gesto diagonal e falar \"Kai\" chamam ele.",
                this::pedirAssistente);

        item("Escuta do nome \"Kai\"", OverlayService.rodando,
                "Deixa o Kai esperando você falar o nome dele. Se estiver "
                + "desligado, toca para ligar agora.",
                this::ligarEscuta);

        item("Responder e controlar notificações", notificacoesLigadas(),
                "Acesso especial de apps: na tela que abrir, toca em "
                + "KORVIL/Kai e deixa ativo. Aí ele lê e responde tuas "
                + "notificações por voz.",
                () -> abrir(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));

        item("Acessibilidade do Kai", acessibilidadeLigada(),
                "Para ligar/desligar Wi-Fi, Bluetooth, dados móveis, modo "
                + "avião, localização, NFC, ponto de acesso e economia de "
                + "bateria pelo painel de cima. Na tela que abrir: "
                + "Aplicativos instalados > Kai > ativar.",
                () -> abrir(Settings.ACTION_ACCESSIBILITY_SETTINGS));

        item("Exibir sobre outros apps",
                Settings.canDrawOverlays(this),
                "Para a bolinha e o chat do Kai flutuarem em segundo plano.",
                () -> abrirPacote(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));

        item("Microfone", temPermissao(android.Manifest.permission.RECORD_AUDIO),
                "Para ele ouvir o nome dele e os comandos de voz.",
                () -> requestPermissions(new String[]{
                        android.Manifest.permission.RECORD_AUDIO}, 61));

        item("Não perturbe", naoPerturbeLiberado(),
                "Para ligar/desligar o não perturbe e o silencioso por voz.",
                () -> abrir(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));

        item("Alterar configurações do sistema",
                Settings.System.canWrite(this),
                "Para brilho, girar a tela e tempo de tela por voz.",
                () -> abrirPacote(Settings.ACTION_MANAGE_WRITE_SETTINGS));

        item("Acesso de uso", acessoDeUso(),
                "Para o Kai saber qual app está na frente e executar "
                + "dentro de qualquer app.",
                () -> abrir(Settings.ACTION_USAGE_ACCESS_SETTINGS));

        item("Instalar apps desconhecidos",
                getPackageManager().canRequestPackageInstalls(),
                "Para ele se atualizar por cima sozinho, só com a tua "
                + "confirmação, sem desinstalar nem perder nada.",
                () -> abrirPacote(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES));

        if (Build.VERSION.SDK_INT >= 31) {
            item("Alarmes e lembretes", alarmesLiberados(),
                    "Para alarme, timer e lembrete por voz na hora certa.",
                    () -> abrirPacote(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
        }

        if (Build.VERSION.SDK_INT >= 34) {
            item("Notificações em tela cheia / ativar a tela",
                    telaCheiaLiberada(),
                    "Para o Kai aparecer na tela quando você chamar, "
                    + "mesmo com o celular bloqueado.",
                    () -> abrirPacote(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT));
        }

        item("Ignorar otimização de bateria", bateriaLiberada(),
                "Para o Android não dormir a escuta do nome \"Kai\".",
                this::pedirBateria);

        item("Dados irrestritos", dadosIrrestritos(),
                "Para ele continuar ouvindo e respondendo com economia "
                + "de dados ligada.",
                () -> abrirPacote(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS));

        item("Picture-in-picture (janelinha de vídeo)", pipLiberado(),
                "Para o playerzinho do Kai ficar flutuando.",
                () -> abrirPacote("android.settings.PICTURE_IN_PICTURE_SETTINGS"));

        if (Build.VERSION.SDK_INT >= 33) {
            item("Notificações",
                    temPermissao(android.Manifest.permission.POST_NOTIFICATIONS),
                    "Para o aviso fixo do Kai ligado em segundo plano.",
                    () -> requestPermissions(new String[]{
                            android.Manifest.permission.POST_NOTIFICATIONS}, 62));
        }

        item("Câmera, localização, contatos, calendário, telefone e Bluetooth",
                permissoesDoAparelho(),
                "Para foto/vídeo, onde estou, ligar e mandar mensagem "
                + "para quem você falar, agenda e aparelhos pareados.",
                this::pedirPermissoesDoAparelho);

        montarIasNativas();
        montarAjustesEAutomacoes();

        Button especial = Ui.botao(this, "Abrir Acesso especial de apps");
        especial.setOnClickListener(v -> {
            try {
                startActivity(new Intent(
                        "android.settings.SPECIAL_APP_ACCESS_SETTINGS"));
            } catch (Exception e) {
                abrir(Settings.ACTION_SETTINGS);
            }
        });
        LinearLayout.LayoutParams lpEspecial = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lpEspecial.topMargin = Ui.dp(this, 22);
        lista.addView(especial, lpEspecial);

        Button voltar = Ui.botao(this, "Voltar para o KORVIL");
        voltar.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 12);
        lista.addView(voltar, lp);
    }

    private void item(String nome, boolean liberado, String instrucao,
                      Runnable acao) {
        TextView rotulo = new TextView(this);
        rotulo.setText((liberado ? "✅ " : "⬜ ") + nome
                + (liberado ? " — liberado" : " — falta liberar"));
        rotulo.setTextColor(0xFFFFFFFF);
        rotulo.setTextSize(17);
        rotulo.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 4));
        lista.addView(rotulo);

        TextView texto = new TextView(this);
        texto.setText(instrucao);
        texto.setTextColor(Ui.PRATA);
        texto.setTextSize(14);
        lista.addView(texto);

        Button botao = Ui.botao(this, liberado ? "Conferir" : "Liberar " + nome);
        botao.setOnClickListener(v -> acao.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        lista.addView(botao, lp);
    }

    /** V149: todas as 26 no nativo, Kai libera geral. */
    private void montarIasNativas() {
        secao("Todas as IAs no nativo do celular (V149)");
        TextView ajuda = new TextView(this);
        ajuda.setText("Um aplicativo so: o KORVIL. Cada IA tem o "
                + "botaozinho dela no menu de cima e a area nativa "
                + "dela nas configuracoes do celular. O Kai libera "
                + "tudo de uma vez; voce nao configura uma por uma. "
                + AlfaAprendizado.estado(this));
        ajuda.setTextColor(Ui.PRATA);
        ajuda.setTextSize(14);
        lista.addView(ajuda);
        botaoAcao("Kai: colocar botoes de TODAS no menu de cima",
                () -> IasNativas.pedirBotoesTopo(this));
        for (IasNativas.Ia ia : IasNativas.TODAS) {
            final String nome = ia.nome;
            botaoAcao(nome + " — " + ia.funcao + " · nativo: "
                    + ia.area,
                    () -> IasNativas.abrirAreaNativa(this, nome));
        }
        AlfaAprendizado.sincronizarRepos(this);
    }

    // ---------- ajustes por área + automações + novidades ----------
    private void secao(String nome) {
        TextView t = new TextView(this);
        t.setText(nome);
        t.setTextColor(0xFF00E5FF);
        t.setTextSize(19);
        t.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 6));
        lista.addView(t);
    }

    private void ajuste(String nome, String chave, boolean padrao,
                        String explicacao) {
        android.widget.Switch interruptor = new android.widget.Switch(this);
        interruptor.setText(nome);
        interruptor.setTextColor(0xFFFFFFFF);
        interruptor.setTextSize(16);
        interruptor.setChecked(Automacoes.ajuste(this, chave, padrao));
        interruptor.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 2));
        interruptor.setOnCheckedChangeListener((v, ligado) -> {
            if ("funcao_nativa".equals(chave)) {
                // v52: aplica na hora + guia as permissoes que faltam
                NativoPermanente.definir(this, ligado);
                if (ligado && !Settings.canDrawOverlays(this)) {
                    android.widget.Toast.makeText(this,
                            "Passo 1: libera Exibir sobre outros apps "
                            + "para o KORVIL. Volta e liga de novo se precisar.",
                            android.widget.Toast.LENGTH_LONG).show();
                    abrirPacote(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                } else if (ligado && !acessibilidadeLigada()) {
                    android.widget.Toast.makeText(this,
                            "Passo 2: Aplicativos instalados > KORVIL/Kai "
                            + "> ativar acessibilidade.",
                            android.widget.Toast.LENGTH_LONG).show();
                    abrir(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                } else {
                    android.widget.Toast.makeText(this, ligado
                            ? "Funcao nativa KORVIL LIGADA"
                            : "Funcao nativa KORVIL DESLIGADA: barra/menu "
                              + "nativos de volta",
                            android.widget.Toast.LENGTH_SHORT).show();
                }
            } else if ("modo_computador_v75".equals(chave)) {
                Automacoes.prefs(this).edit().putBoolean(chave, ligado).apply();
                if (ligado) MeshKai.ligar(this);
                android.widget.Toast.makeText(this, ligado
                        ? "Modo computador ATIVADO"
                        : "Modo computador TRAVADO/DESATIVADO",
                        android.widget.Toast.LENGTH_SHORT).show();
            } else if ("barra_topo_animada_v137".equals(chave)) {
                // V73: aplica na hora; desativada = barrinha some
                HologramaKorvil.definirBarra(this, ligado);
                android.widget.Toast.makeText(this, ligado
                        ? "Barrinha animada de cima ATIVADA"
                        : "Barrinha animada de cima DESATIVADA",
                        android.widget.Toast.LENGTH_SHORT).show();
            } else if ("botao_korvil_voz".equals(chave)) {
                Automacoes.definirBotaoVoz(this, ligado);
                Intent servico = new Intent(this, OverlayService.class);
                servico.setAction(OverlayService.ACAO_BOTAO_VOZ);
                servico.putExtra("ligado", ligado);
                try { startForegroundService(servico); }
                catch (Exception e) { startService(servico); }
            } else {
                Automacoes.prefs(this).edit()
                        .putBoolean(chave, ligado).apply();
            }
        });
        lista.addView(interruptor);
        TextView texto = new TextView(this);
        texto.setText(explicacao);
        texto.setTextColor(Ui.PRATA);
        texto.setTextSize(13);
        lista.addView(texto);
    }

    private void campoTexto(String nome, String chave, String padrao,
                            String explicacao) {
        TextView rotulo = new TextView(this);
        rotulo.setText(nome);
        rotulo.setTextColor(0xFFFFFFFF);
        rotulo.setTextSize(16);
        rotulo.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 2));
        lista.addView(rotulo);
        android.widget.EditText campo = new android.widget.EditText(this);
        campo.setText(Automacoes.prefs(this).getString(chave, padrao));
        campo.setTextColor(0xFFFFFFFF);
        campo.setHintTextColor(0xFF9A8FC7);
        campo.setSingleLine(true);
        lista.addView(campo);
        TextView texto = new TextView(this);
        texto.setText(explicacao);
        texto.setTextColor(Ui.PRATA);
        texto.setTextSize(13);
        lista.addView(texto);
        Button salvar = Ui.botao(this, "Salvar " + nome);
        salvar.setOnClickListener(v -> {
            Automacoes.prefs(this).edit()
                    .putString(chave, campo.getText().toString().trim())
                    .apply();
            android.widget.Toast.makeText(this, "Salvo, Criador.",
                    android.widget.Toast.LENGTH_SHORT).show();
        });
        lista.addView(salvar);
    }

    private void montarAjustesEAutomacoes() {
        secao("Acesso total geral — tudo interligado");
        TextView acessoTexto = new TextView(this);
        acessoTexto.setText("Acesso permitido geral e total do Kai sobre "
                + "tudo que e interligado: e-mails, todas as redes "
                + "sociais e todos os nossos aplicativos. Contas dos "
                + "quatro setores: SISTEMA K, K-TP, K-AFORTUNADO e "
                + "K-ALMA, no TikTok, Instagram e onde mais tiver. "
                + "Login uma vez neste aparelho; senha nunca no chat, "
                + "nunca no codigo. Depois ele entra direto.");
        acessoTexto.setTextColor(Ui.PRATA);
        acessoTexto.setTextSize(14);
        lista.addView(acessoTexto);
        String[][] contas = {
            {"E-mails (Gmail)", "com.google.android.gm", "https://mail.google.com"},
            {"Instagram — SISTEMA K / K-TP / K-AFORTUNADO / K-ALMA",
                    "com.instagram.android", "https://www.instagram.com"},
            {"TikTok — SISTEMA K / K-TP / K-AFORTUNADO / K-ALMA",
                    "com.zhiliaoapp.musically", "https://www.tiktok.com"},
            {"WhatsApp", "com.whatsapp", "https://web.whatsapp.com"},
            {"YouTube", "com.google.android.youtube", "https://www.youtube.com"},
            {"Facebook", "com.facebook.katana", "https://www.facebook.com"},
            {"GitHub — todos os repositorios", "com.github.android",
                    "https://github.com/korvil-app"},
        };
        for (String[] conta : contas) {
            Button b = Ui.botao(this, "Acesso direto: " + conta[0]);
            final String pacote = conta[1];
            final String url = conta[2];
            b.setOnClickListener(v -> {
                try {
                    Intent i = getPackageManager()
                            .getLaunchIntentForPackage(pacote);
                    if (i != null) startActivity(i);
                    else startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse(url)));
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse(url)));
                    } catch (Exception ignorado) { }
                }
            });
            lista.addView(b);
        }

        secao("Voz e chamada \"Kai\" (K-ONVERSA)");
        ajuste("Botão KORVIL do topo — voz do Kai", "botao_korvil_voz", false,
                "Chave geral da voz: desligado, o Kai não fala em voz "
                + "em lugar nenhum (nem abrindo o app), só manda "
                + "mensagem resumida sem repetir. Ligado aqui ou no "
                + "botão KORVIL do menu superior, a voz liga sozinha.");
        ajuste("Escuta contínua do nome Kai", "escuta_kai", true,
                "Fluxo K-ONVERSA: você fala \"Kai\" uma única vez "
                + "(kai, cai/caí, kái, kay e outras pronúncias do "
                + "dicionário), ele bipa curto; se a tela estiver "
                + "desligada, liga a tela e pergunta \"O que você quer "
                + "fazer, Criador?\"; o comando fica ativo, ele escuta "
                + "sem interromper e só executa depois de 3 segundos "
                + "sem você falar. \"Tem certeza?\" só para apagar, "
                + "enviar, postar ou ação irreversível; dicas e avisos "
                + "curtos conforme o assunto. Depende do microfone "
                + "liberado, do serviço em primeiro plano/assistente e "
                + "do aparelho: se o Android matar o app, não é 100% "
                + "até abrir de novo (ignorar otimização de bateria "
                + "ajuda).");
        ajuste("Bip ao chamar", "bip_kai", true,
                "Bipe curto, um só, ao reconhecer \"Kai\", sem falar "
                + "por cima de você.");
        TextView memoria = new TextView(this);
        memoria.setText("Memória dos repositórios (offline): o Kai "
                + "guarda no aparelho os arquivos públicos do repo "
                + "(traduções, bateria, poderes, conexões, K-ONVERSA e "
                + "memória), sincroniza quando online e responde "
                + "offline dessa memória, citando o arquivo-fonte. "
                + "Online, complementa com as APIs do chat (chave só "
                + "no cofre) e abre o navegador quando você pedir. Se "
                + "não souber ou não achar, ele pergunta/confirma: "
                + "nunca inventa. Acesso permitido é só o que você "
                + "autorizou: permissões e contas conectadas por você. "
                + "Offline não acessa internet nem API. Fala: "
                + "\"Kai, sincroniza a memória\" ou \"Kai, estado da "
                + "memória\".");
        memoria.setTextColor(Ui.PRATA);
        memoria.setTextSize(13);
        memoria.setPadding(0, Ui.dp(this, 10), 0, 0);
        lista.addView(memoria);
        ajuste("Ler mensagens e avisos em voz alta", "ler_mensagens", false,
                "2) Leitura de mensagens: com o acesso a notificações "
                + "ligado, ele lê cada mensagem nova. Para responder: "
                + "fala \"Kai, responde ...\".");

        secao("Bolinha, gesto diagonal e botão do menu (K-O.R visual)");
        ajuste("Bolinha automática ao sair do app", "bolinha_auto", true,
                "Ao sair do KORVIL, a bolinha do K-A.I fica flutuando.");
        TextView gesto = new TextView(this);
        gesto.setText("Gesto diagonal da ponta para o meio: chama quem "
                + "estiver como assistente principal (item no topo). "
                + "Botão KORVIL do menu superior: um toque liga/"
                + "desliga a voz do Kai (aceso = voz ligada); "
                + "segurar abre esta tela.");
        gesto.setTextColor(Ui.PRATA);
        gesto.setTextSize(13);
        lista.addView(gesto);

        secao("Despertador, foco, direção, SOS e vigia");
        ajuste("1) Despertador falante K-A.I", "despertador_falante", false,
                "Na hora salva abaixo ele bipa, fala bom dia, a hora e "
                + "o resumo das notificações.");
        campoTexto("Hora do despertador (HH:MM)", "despertador_hora",
                "07:00", "Exemplo: 07:00. Salva no aparelho.");
        ajuste("5) Modo foco automático", "modo_foco", false,
                "Ao abrir app da lista abaixo, liga o não perturbe "
                + "(precisa acessibilidade + não perturbe liberados).");
        campoTexto("Apps do foco (separados por vírgula)", "foco_apps", "",
                "Exemplo: youtube, instagram. Casa com o nome do pacote.");
        ajuste("4) Modo direção automático", "modo_direcao", false,
                "Ao conectar Bluetooth (carro/fone), liga não perturbe "
                + "e ele cuida das notificações por voz.");
        ajuste("6) SOS e detector de queda", "sos_queda", false,
                "Queda forte detectada: ele avisa, espera 30 segundos "
                + "e manda SMS para o número salvo, se houver. "
                + "Depende do sensor e do teste no teu aparelho.");
        campoTexto("Número de emergência do SOS", "sos_numero", "",
                "Só no aparelho. Sem número, ele só avisa na tela/voz.");
        ajuste("10) Vigia inteligente do celular", "vigia_inteligente", true,
                "Avisa bateria baixa e espaço acabando; a escuta se "
                + "recupera sozinha de travamentos do reconhecedor.");

        secao("Lugar, tela e computador");
        ajuste("3) Rotinas por lugar (chegar/sair)", "rotinas_lugar", false,
                "Usa a localização salva abaixo com alerta de "
                + "proximidade do Android. Depende de localização "
                + "sempre permitida; teste no aparelho confirma.");
        campoTexto("Lugar salvo (latitude,longitude)", "lugar_salvo", "",
                "Cola as coordenadas do lugar. Ao chegar perto, ele "
                + "fala o aviso da rotina.");
        Button lugarAtual = Ui.botao(this, "Usar meu lugar atual na rotina");
        lugarAtual.setOnClickListener(v -> salvarLugarAtual());
        lista.addView(lugarAtual);
        TextView tela = new TextView(this);
        tela.setText("7) Tradutor de tela ao vivo: fala \"Kai, traduz "
                + "a tela\". 8) Resumo falado de qualquer tela: fala "
                + "\"Kai, resume a tela\". Os dois leem a tela pela "
                + "acessibilidade (K-O.R) e respondem no chat/voz "
                + "(K-ONVERSA), usando as APIs que você configurou.");
        tela.setTextColor(Ui.PRATA);
        tela.setTextSize(13);
        tela.setPadding(0, Ui.dp(this, 10), 0, 0);
        lista.addView(tela);
        Button computador = Ui.botao(this,
                "9) Continuidade: abrir versão computador");
        computador.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "https://korvil-app.github.io/korvil-app/versoes/computador/")));
            } catch (Exception ignorado) { }
        });
        lista.addView(computador);
        TextView cont = new TextView(this);
        cont.setText("Celular e computador são a mesma coisa, só muda a "
                + "plataforma; os dois se atualizam por cima pelo "
                + "repositório, preservando configurações e chaves locais.");
        cont.setTextColor(Ui.PRATA);
        cont.setTextSize(13);
        lista.addView(cont);

        secao("Atualização interna");
        ajuste("Procurar atualização ao abrir", "atualizacao_auto", true,
                "Confere a versão nova no repositório e atualiza por "
                + "cima só com a tua confirmação, sem desinstalar.");
        Button atualizarAgora = Ui.botao(this, "Procurar atualização agora");
        atualizarAgora.setOnClickListener(v -> Atualizador.verificar(this));
        lista.addView(atualizarAgora);

        montarV39();
        montarV43();
        montarV44();
        montarAutomacoes();
        montarTarefas();
        montarCodigoKorvil();
    }

    private void montarTarefas() {
        secao("Evolução automática e fila de tarefas do K-A.I");
        ajuste("Evolução automática ligada", "evolucao_3min", true,
                "A cada intervalo abaixo, o K-A.I avança a próxima "
                + "tarefa pendente sem você pedir de novo, auto-salvando. "
                + "O Android pode pausar com o aparelho dormindo.");
        campoTexto("Intervalo da evolução (minutos)",
                "evolucao_intervalo_min", "3", "Padrão dele: 3 minutos.");
        ajuste("Avisar ao avançar tarefa", "avisar_tarefa", false,
                "Desligado por padrão: ele trabalha de 3 em 3 minutos "
                + "sem mandar mensagem. A cada hora exata chega uma "
                + "notificação com o resumo da evolução daquela hora; "
                + "tocar nela abre esta lista completa.");
        TextView evolucaoHora = new TextView(this);
        evolucaoHora.setText("Evolução da última hora:\n"
                + TarefasKai.resumoUltimaHora(this));
        evolucaoHora.setTextColor(Ui.PRATA);
        evolucaoHora.setTextSize(14);
        evolucaoHora.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        lista.addView(evolucaoHora);
        TextView resumo = new TextView(this);
        resumo.setText(TarefasKai.resumo(this));
        resumo.setTextColor(Ui.PRATA);
        resumo.setTextSize(14);
        resumo.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        lista.addView(resumo);
        org.json.JSONArray tarefas = TarefasKai.listar(this);
        for (int i = 0; i < tarefas.length(); i++) {
            final int indice = i;
            org.json.JSONObject t = tarefas.optJSONObject(i);
            if (t == null) continue;
            TextView item = new TextView(this);
            item.setText(("pendente".equals(t.optString("estado"))
                    ? "⬜ " : "✅ ") + t.optString("texto")
                    + " — " + t.optString("estado"));
            item.setTextColor(0xFFFFFFFF);
            item.setTextSize(15);
            item.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
            lista.addView(item);
            LinearLayout botoes = new LinearLayout(this);
            botoes.setOrientation(LinearLayout.HORIZONTAL);
            Button fazerAgora = Ui.botao(this, "Fazer agora");
            fazerAgora.setOnClickListener(v -> {
                Automacoes.executar(this, "comando", t.optString("texto"));
            });
            Button concluir = Ui.botao(this, "Concluir");
            concluir.setOnClickListener(v -> {
                try {
                    org.json.JSONArray atual = TarefasKai.listar(this);
                    atual.optJSONObject(indice).put("estado", "concluida");
                    TarefasKai.salvar(this, atual);
                    montar();
                } catch (Exception ignorado) { }
            });
            Button excluir = Ui.botao(this, "Excluir");
            excluir.setOnClickListener(v -> {
                org.json.JSONArray atual = TarefasKai.listar(this);
                atual.remove(indice);
                TarefasKai.salvar(this, atual);
                montar();
            });
            botoes.addView(fazerAgora);
            botoes.addView(concluir);
            botoes.addView(excluir);
            lista.addView(botoes);
        }
        android.widget.EditText nova = new android.widget.EditText(this);
        nova.setHint("Nova tarefa para o K-A.I fazer");
        nova.setTextColor(0xFFFFFFFF);
        nova.setHintTextColor(0xFF9A8FC7);
        lista.addView(nova);
        Button adicionar = Ui.botao(this, "Adicionar tarefa à fila");
        adicionar.setOnClickListener(v -> {
            TarefasKai.adicionar(this, nova.getText().toString());
            montar();
        });
        lista.addView(adicionar);
        Button avancar = Ui.botao(this, "Avançar uma tarefa agora");
        avancar.setOnClickListener(v -> {
            TarefasKai.avancar(this, OverlayService.instancia);
            montar();
        });
        lista.addView(avancar);
    }

    private android.widget.EditText campoSenha54(String dica) {
        android.widget.EditText c = new android.widget.EditText(this);
        c.setHint(dica);
        c.setTextColor(0xFFFFFFFF);
        c.setHintTextColor(0xFF9A8FC7);
        c.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        c.setTransformationMethod(
                android.text.method.PasswordTransformationMethod.getInstance());
        c.setSingleLine(true);
        return c;
    }

    /** Código próprio do KORVIL + evolução por voz + bloqueio. */
    private void montarCodigoKorvil() {
        secao("Evolução por voz e bloqueio");
        ajuste("Falar na hora exata: evolução concluída",
                "evolucao_voz_hora", true,
                "Junto da notificação, ele fala alto como despertador, "
                + "tela ligada ou desligada: \"Criador, evolução "
                + "concluída. Quer ver o que foi feito?\" e fica ouvindo "
                + "\"quero\", \"abre\" ou \"sim\".");
        ajuste("Respeitar Não Perturbe na voz da hora",
                "evolucao_respeitar_dnd", true,
                "Ligado: com Não Perturbe ativo, só a notificação em "
                + "texto chega, sem voz alta.");
        Button evolucoes = Ui.botao(this, "Abrir página das evoluções");
        evolucoes.setOnClickListener(v -> startActivity(
                new Intent(this, EvolucoesActivity.class)));
        lista.addView(evolucoes);
        TextView bloqueio = new TextView(this);
        bloqueio.setText("Fluxo falado: \"Kai, desbloquear tela\" -> ele pede a senha -> você fala a senha -> abre a evolução/app por cima do bloqueio. O app NÃO lê nem captura a senha nativa do sistema. Você mesmo pode digitar aqui a mesma senha que usa no celular: fica guardada só como hash neste aparelho, nunca em chat, código ou repositório. O Android não desbloqueia o aparelho por senha falada; o KORVIL abre por cima da tela bloqueada.");
        bloqueio.setTextColor(Ui.PRATA);
        bloqueio.setTextSize(13);
        lista.addView(bloqueio);
        Button estender = Ui.botao(this, "Estender desbloqueio do Android");
        estender.setOnClickListener(v -> {
            try {
                startActivity(new Intent(
                        "android.settings.TRUST_AGENT_SETTINGS"));
            } catch (Exception e) {
                try {
                    startActivity(new Intent(
                            Settings.ACTION_SECURITY_SETTINGS));
                } catch (Exception ignorado) { }
            }
        });
        lista.addView(estender);

        secao("🔐 Desbloquear tela — configurar senha");
        TextView estado = new TextView(this);
        estado.setText(CodigoKorvil.temCodigo(this)
                ? "Senha já configurada neste aparelho (só hash local). Trocar: digita a nova nos campos abaixo."
                : "Nenhuma senha configurada ainda. Coloca a senha nos campos abaixo.");
        estado.setTextColor(Ui.CIANO);
        estado.setTextSize(14);
        lista.addView(estado);
        TextView explica = new TextView(this);
        explica.setText("CAMPO DA SENHA (aqui embaixo): números, letras ou símbolos, digitados por você e repetidos para confirmar. Depois é só falar \"Kai, desbloquear tela\" e falar essa senha. O app NÃO lê nem captura a senha nativa do sistema. Você mesmo pode digitar aqui a mesma senha que usa no celular: fica guardada só como hash neste aparelho, nunca em chat, código ou repositório. O Android não desbloqueia o aparelho por senha falada; o KORVIL abre por cima da tela bloqueada.");
        explica.setTextColor(Ui.PRATA);
        explica.setTextSize(13);
        lista.addView(explica);
        // v54: senha com pontinhos funcionando, digitada 2x (nova +
        // confirmacao); so salva hash se as duas forem iguais.
        android.widget.EditText campo = campoSenha54("Colocar senha aqui (números, letras ou símbolos)");
        lista.addView(campo);
        android.widget.EditText campo2 = campoSenha54("Repetir a senha");
        lista.addView(campo2);
        Button salvar = Ui.botao(this, "Salvar senha (só hash neste aparelho)");
        salvar.setOnClickListener(v -> {
            String codigo = campo.getText().toString();
            String confirma = campo2.getText().toString();
            if (codigo.length() < 4) {
                android.widget.Toast.makeText(this,
                        "Senha curta demais. Pelo menos 4.",
                        android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            if (!codigo.equals(confirma)) {
                android.widget.Toast.makeText(this,
                        "As duas senhas nao sao iguais. Digita de novo.",
                        android.widget.Toast.LENGTH_LONG).show();
                campo2.setText("");
                return;
            }
            CodigoKorvil.definir(this, codigo);
            campo.setText(""); campo2.setText("");
            android.widget.Toast.makeText(this,
                    "Senha KORVIL salva (so hash).",
                    android.widget.Toast.LENGTH_LONG).show();
            montar();
        });
        lista.addView(salvar);
        // v64: sem pontinhos/padrao. So colocar + repetir + confirmar.
        // Mesma senha que ele usa no celular pode ser colocada aqui:
        // fica so hash local; nunca captura/digita a senha do sistema.
        ajuste("Ativar confirmacao por digital", "desbloqueio_digital", false,
                "Ligado: confirma por digital, sem digitar manualmente. "
                + "A digital e conferida pelo Android; nada fica guardado.");
        Button testarDigital = Ui.botao(this, "Confirmar por digital agora");
        testarDigital.setOnClickListener(v -> DigitalKai.confirmar(this,
                ok -> android.widget.Toast.makeText(this, ok
                        ? "Digital confirmada, Criador."
                        : "Digital nao confirmada (ou nao cadastrada).",
                        android.widget.Toast.LENGTH_LONG).show()));
        lista.addView(testarDigital);
    }


    private void salvarLugarAtual() {
        if (!temPermissao(android.Manifest.permission.ACCESS_FINE_LOCATION)) {
            requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 64);
            return;
        }
        try {
            android.location.LocationManager lm =
                    (android.location.LocationManager)
                            getSystemService(LOCATION_SERVICE);
            android.location.Location local = null;
            for (String provedor : lm.getProviders(true)) {
                android.location.Location candidato =
                        lm.getLastKnownLocation(provedor);
                if (candidato != null) { local = candidato; break; }
            }
            if (local == null) {
                android.widget.Toast.makeText(this,
                        "Sem localização agora, Criador. Liga o GPS e "
                        + "tenta de novo.", android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            String valor = local.getLatitude() + "," + local.getLongitude();
            Automacoes.prefs(this).edit().putString("lugar_salvo", valor)
                    .apply();
            registrarRotinaLugar(local.getLatitude(), local.getLongitude());
            android.widget.Toast.makeText(this,
                    "Lugar salvo, Criador: " + valor,
                    android.widget.Toast.LENGTH_LONG).show();
            montar();
        } catch (Exception e) {
            android.widget.Toast.makeText(this,
                    "Não consegui pegar o lugar agora, Criador.",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void registrarRotinaLugar(double lat, double lng) {
        try {
            android.location.LocationManager lm =
                    (android.location.LocationManager)
                            getSystemService(LOCATION_SERVICE);
            Intent aviso = new Intent(this, OverlayService.class);
            aviso.setAction(OverlayService.ACAO_VOZ);
            aviso.putExtra("falar", "Você chegou no lugar da rotina, Criador.");
            android.app.PendingIntent pendente =
                    android.app.PendingIntent.getService(this, 77, aviso,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT
                                    | android.app.PendingIntent.FLAG_MUTABLE);
            lm.addProximityAlert(lat, lng, 200f, -1, pendente);
        } catch (Exception ignorado) { }
    }


    // v39: bordas neon, papel de parede Torre Corvo, WhatsApp agendado
    // e as 10 automacoes autonomas (interruptor proprio cada uma).
    private void montarV39() {
        secao("Bordas neon + Torre Corvo + WhatsApp agendado (v39)");
        ajuste("Bordas neon nas 4 laterais", "bordas_neon", true,
                "Linhas azul turquesa/ciano por cima de todas as telas e apps, "
                + "com setinha no meio de cada borda abrindo o menu dela. "
                + "Nao bloqueia o app do meio. Precisa de exibir sobre outros "
                + "apps; acoes dentro dos apps usam a acessibilidade do K-A.I.");
        botaoAcao("Mostrar bordas neon agora", () -> {
            Automacoes.prefs(this).edit().putBoolean("bordas_neon", true).apply();
            Intent i = new Intent(this, OverlayService.class);
            i.setAction(OverlayService.ACAO_BOLHA);
            try { startForegroundService(i); } catch (Exception e) { startService(i); }
            BordasNeon.mostrar(this);
        });
        botaoAcao("Papel de parede vivo Torre Corvo", () ->
                TorreCorvoWallpaper.pedirAtivar(this));
        botaoAcao("Programar mensagem do WhatsApp", () ->
                startActivity(new Intent(this, AgendarActivity.class)));
        secao("10 automacoes autonomas do Kai (v39)");
        for (String[] item : Automacoes10.ITENS) {
            ajuste(item[1], "auto10_" + item[0], false, item[2]);
        }
        campoTexto("Pagina para vigiar (preco/pagina)", "vigiar_url", "",
                "Endereco publico da pagina; o Kai avisa se ela mudar.");
        botaoAcao("Salvar este lugar (chegar/sair)", () ->
                android.widget.Toast.makeText(this,
                        Automacoes10.salvarLugarAtual(this),
                        android.widget.Toast.LENGTH_LONG).show());
        botaoAcao("NFC / QR: abrir", () ->
                startActivity(new Intent(this, NfcActivity.class)));
        botaoAcao("Reuniao: marcar inicio/fim e resumir", () ->
                android.widget.Toast.makeText(this,
                        Automacoes10.alternarReuniao(this),
                        android.widget.Toast.LENGTH_LONG).show());
        botaoAcao("Backup e limpeza agora", () ->
                android.widget.Toast.makeText(this,
                        Automacoes10.backupELimpeza(this),
                        android.widget.Toast.LENGTH_LONG).show());
        botaoAcao("Agenda: proximas 24h e conflitos", () ->
                android.widget.Toast.makeText(this,
                        Automacoes10.resumoAgenda(this),
                        android.widget.Toast.LENGTH_LONG).show());
    }

    // v43: holograma KORVIL - barra superior animada, painel ao
    // puxar de cima e widget octaedro (tudo liga/desliga).
    private void montarV43() {
        secao("Holograma KORVIL (v43)");
        ajuste("Barrinha animada de cima (desativada por padrao)", "barra_topo_animada_v137", false,
                "So aparece se ativar aqui: cobre a barra de cima fora do app: hora, bateria como "
                + "painel de energia animado, icones pulsando, neon "
                + "correndo e corvo voando. Nao bloqueia toques. "
                + "Dentro do app ela some, igual as bordas.");
        botaoAcao("Ativar barrinha animada agora", () -> {
            BordasNeon.mostrar(this);
            HologramaKorvil.definirBarra(this, true);
            montar();
        });
        botaoAcao("Abrir painel holograma (puxar de cima)", () ->
                HologramaKorvil.abrirPainel(this));
        botaoAcao("Widget octaedro na tela inicial", () -> {
            if (!OctaedroWidgetProvider.pedirWidget(this)) {
                android.widget.Toast.makeText(this,
                        "Segura a tela inicial > Widgets > KORVIL Octaedro.",
                        android.widget.Toast.LENGTH_LONG).show();
            }
        });
    }

    // v44: nativo permanente + faixa de evolucao no topo.
    private void montarV44() {
        secao("Nativo permanente + evolucao no topo (v44)");
        ajuste("Faixa do Kai no topo (evolucoes em tempo real)",
                "faixa_evolucao_topo", true,
                "Logo abaixo da barra superior, fora do app: o que o "
                + "Kai esta fazendo agora, proximo avanco de 3 minutos "
                + "e conclusao da hora cheia, contando ao vivo. "
                + "Nao bloqueia toque e nao fala nada.");
        botaoAcao("Ativar visual permanente agora", () -> {
            Intent i = new Intent(this, OverlayService.class);
            i.setAction(OverlayService.ACAO_NATIVO);
            try { startForegroundService(i); } catch (Exception e) { startService(i); }
            NativoPermanente.restaurar(this);
        });
    }

    private void botaoAcao(String nome, Runnable acao) {
        Button b = Ui.botao(this, nome);
        b.setOnClickListener(v -> acao.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        lista.addView(b, lp);
    }

    private void montarAutomacoes() {
        secao("Automações do K-A.I (gatilho -> ação)");
        TextView ajuda = new TextView(this);
        ajuda.setText("Liga/desliga, edita o valor e salva. Gatilhos: "
                + "horário, carregador, Wi-Fi, Bluetooth, bateria, tela, "
                + "app aberto e notificação. Ações executadas pelo K-A.I.");
        ajuda.setTextColor(Ui.PRATA);
        ajuda.setTextSize(13);
        lista.addView(ajuda);

        org.json.JSONArray automacoes = Automacoes.listar(this);
        for (int i = 0; i < automacoes.length(); i++) {
            final int indice = i;
            org.json.JSONObject o = automacoes.optJSONObject(i);
            if (o == null) continue;
            TextView titulo = new TextView(this);
            titulo.setText(o.optString("gatilho") + " -> "
                    + o.optString("acao"));
            titulo.setTextColor(0xFFFFFFFF);
            titulo.setTextSize(16);
            titulo.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 2));
            lista.addView(titulo);

            android.widget.Switch ligada = new android.widget.Switch(this);
            ligada.setText("Ligada");
            ligada.setTextColor(0xFFFFFFFF);
            ligada.setChecked(o.optBoolean("ligada", false));
            ligada.setOnCheckedChangeListener((v, valor) -> {
                try {
                    org.json.JSONArray atual = Automacoes.listar(this);
                    atual.optJSONObject(indice).put("ligada", valor);
                    Automacoes.salvar(this, atual);
                } catch (Exception ignorado) { }
            });
            lista.addView(ligada);

            android.widget.EditText valorGatilho =
                    new android.widget.EditText(this);
            valorGatilho.setHint("Valor do gatilho (hora, app, texto...)");
            valorGatilho.setText(o.optString("valorGatilho", ""));
            valorGatilho.setTextColor(0xFFFFFFFF);
            valorGatilho.setHintTextColor(0xFF9A8FC7);
            valorGatilho.setSingleLine(true);
            lista.addView(valorGatilho);

            android.widget.EditText valorAcao =
                    new android.widget.EditText(this);
            valorAcao.setHint("Valor da ação (texto, app, número...)");
            valorAcao.setText(o.optString("valorAcao", ""));
            valorAcao.setTextColor(0xFFFFFFFF);
            valorAcao.setHintTextColor(0xFF9A8FC7);
            valorAcao.setSingleLine(true);
            lista.addView(valorAcao);

            LinearLayout botoes = new LinearLayout(this);
            botoes.setOrientation(LinearLayout.HORIZONTAL);
            Button salvar = Ui.botao(this, "Salvar");
            salvar.setOnClickListener(v -> {
                try {
                    org.json.JSONArray atual = Automacoes.listar(this);
                    org.json.JSONObject item = atual.optJSONObject(indice);
                    item.put("valorGatilho",
                            valorGatilho.getText().toString().trim());
                    item.put("valorAcao",
                            valorAcao.getText().toString().trim());
                    Automacoes.salvar(this, atual);
                    android.widget.Toast.makeText(this, "Automação salva.",
                            android.widget.Toast.LENGTH_SHORT).show();
                } catch (Exception ignorado) { }
            });
            Button testar = Ui.botao(this, "Testar ação");
            testar.setOnClickListener(v -> Automacoes.executar(this,
                    o.optString("acao"),
                    valorAcao.getText().toString().trim()));
            Button excluir = Ui.botao(this, "Excluir");
            excluir.setOnClickListener(v -> {
                org.json.JSONArray atual = Automacoes.listar(this);
                atual.remove(indice);
                Automacoes.salvar(this, atual);
                montar();
            });
            botoes.addView(salvar);
            botoes.addView(testar);
            botoes.addView(excluir);
            lista.addView(botoes);
        }

        // Nova automação: escolher gatilho e ação nos seletores.
        TextView novaTitulo = new TextView(this);
        novaTitulo.setText("Nova automação");
        novaTitulo.setTextColor(0xFFFFFFFF);
        novaTitulo.setTextSize(16);
        novaTitulo.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 2));
        lista.addView(novaTitulo);
        android.widget.Spinner seletorGatilho =
                new android.widget.Spinner(this);
        seletorGatilho.setAdapter(new android.widget.ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                Automacoes.GATILHOS));
        lista.addView(seletorGatilho);
        android.widget.Spinner seletorAcao = new android.widget.Spinner(this);
        seletorAcao.setAdapter(new android.widget.ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                Automacoes.ACOES));
        lista.addView(seletorAcao);
        Button adicionar = Ui.botao(this, "Adicionar automação");
        adicionar.setOnClickListener(v -> {
            try {
                org.json.JSONArray atual = Automacoes.listar(this);
                atual.put(Automacoes.nova(
                        String.valueOf(seletorGatilho.getSelectedItem()), "",
                        String.valueOf(seletorAcao.getSelectedItem()), "",
                        true));
                Automacoes.salvar(this, atual);
                montar();
            } catch (Exception ignorado) { }
        });
        lista.addView(adicionar);
    }

    private boolean temPermissao(String permissao) {
        return checkSelfPermission(permissao)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void ligarEscuta() {
        Intent servico = new Intent(this, OverlayService.class);
        servico.setAction(OverlayService.ACAO_VOZ);
        try { if (Build.VERSION.SDK_INT >= 26) startForegroundService(servico); else startService(servico); } catch (Exception ignorado) { }
        if (Settings.canDrawOverlays(this)) {
            Intent bolha = new Intent(this, OverlayService.class);
            bolha.setAction(OverlayService.ACAO_BOLHA);
            startService(bolha);
        }
        lista.postDelayed(this::montar, 700);
    }

    private boolean acessibilidadeLigada() {
        if (KaiAcessibilidadeService.instancia != null) return true;
        String ligados = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return ligados != null && ligados.contains(getPackageName());
    }

    private boolean notificacoesLigadas() {
        if (KaiNotificacoesService.instancia != null) return true;
        String ligados = Settings.Secure.getString(getContentResolver(),
                "enabled_notification_listeners");
        return ligados != null && ligados.contains(getPackageName());
    }

    private boolean naoPerturbeLiberado() {
        android.app.NotificationManager nm =
                (android.app.NotificationManager)
                        getSystemService(NOTIFICATION_SERVICE);
        return nm != null && nm.isNotificationPolicyAccessGranted();
    }

    private boolean assistentePrimario() {
        if (Build.VERSION.SDK_INT < 29) return false;
        android.app.role.RoleManager rm =
                (android.app.role.RoleManager) getSystemService(ROLE_SERVICE);
        return rm != null
                && rm.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT);
    }

    /** Nome de quem está como assistente principal hoje (ex.: Muse),
     *  lido do ajuste seguro "assistant" do Android. */
    private String assistenteAtual() {
        try {
            String componente = Settings.Secure.getString(
                    getContentResolver(), "assistant");
            if (componente != null && !componente.trim().isEmpty()) {
                String pacote = componente.split("/")[0];
                if (pacote.equals(getPackageName())) return "o K-A.I";
                try {
                    CharSequence rotulo = getPackageManager()
                            .getApplicationLabel(getPackageManager()
                                    .getApplicationInfo(pacote, 0));
                    return "o " + rotulo;
                } catch (Exception ignorado) {
                    return "outro assistente (" + pacote + ")";
                }
            }
        } catch (Exception ignorado) { }
        return "outro assistente";
    }

    private void pedirAssistente() {
        if (Build.VERSION.SDK_INT >= 29) {
            android.app.role.RoleManager rm =
                    (android.app.role.RoleManager) getSystemService(ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(
                    android.app.role.RoleManager.ROLE_ASSISTANT)) {
                try {
                    startActivity(rm.createRequestRoleIntent(
                            android.app.role.RoleManager.ROLE_ASSISTANT));
                    return;
                } catch (Exception ignorado) { }
            }
        }
        try {
            startActivity(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS));
            return;
        } catch (Exception ignorado) { }
        new AlertDialog.Builder(this)
                .setTitle("K-A.I assistente principal")
                .setMessage("Abre Configurações > Aplicativos > Aplicativos "
                        + "padrão > Assistente digital e escolhe o Kai.")
                .setPositiveButton("Beleza", null)
                .show();
    }

    private boolean acessoDeUso() {
        try {
            AppOpsManager ops = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
            int modo = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            return modo == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean alarmesLiberados() {
        try {
            android.app.AlarmManager am =
                    (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean telaCheiaLiberada() {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager)
                            getSystemService(NOTIFICATION_SERVICE);
            return nm != null && nm.canUseFullScreenIntent();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean bateriaLiberada() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void pedirBateria() {
        try {
            Intent i = new Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            abrir(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
        }
    }

    private boolean dadosIrrestritos() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            return cm != null && cm.getRestrictBackgroundStatus()
                    == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean pipLiberado() {
        try {
            AppOpsManager ops = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
            int modo = ops.checkOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    android.os.Process.myUid(), getPackageName());
            return modo == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return true;
        }
    }

    private String[] permissoesAparelho() {
        java.util.ArrayList<String> listaPerms = new java.util.ArrayList<>();
        listaPerms.add(android.Manifest.permission.CAMERA);
        listaPerms.add(android.Manifest.permission.RECORD_AUDIO);
        listaPerms.add(android.Manifest.permission.BODY_SENSORS);
        if (Build.VERSION.SDK_INT >= 29) listaPerms.add(android.Manifest.permission.ACTIVITY_RECOGNITION);
        listaPerms.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        listaPerms.add(android.Manifest.permission.READ_CONTACTS);
        listaPerms.add(android.Manifest.permission.READ_CALENDAR);
        listaPerms.add(android.Manifest.permission.WRITE_CALENDAR);
        listaPerms.add(android.Manifest.permission.CALL_PHONE);
        listaPerms.add(android.Manifest.permission.SEND_SMS);
        if (Build.VERSION.SDK_INT >= 31) {
            listaPerms.add(android.Manifest.permission.BLUETOOTH_CONNECT);
        }
        return listaPerms.toArray(new String[0]);
    }

    private boolean permissoesDoAparelho() {
        for (String p : permissoesAparelho()) {
            if (!temPermissao(p)) return false;
        }
        return true;
    }

    private void pedirPermissoesDoAparelho() {
        requestPermissions(permissoesAparelho(), 63);
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] permissoes,
                                           int[] resultados) {
        super.onRequestPermissionsResult(codigo, permissoes, resultados);
        montar();
    }

    /** Ativação em sequência: abre a tela da primeira permissão
     *  que ainda falta; quando nenhuma falta, avisa que acabou. */
    private void abrirProximaFaltando() {
        String passo = null;
        Runnable acao = null;
        if (!assistentePrimario()) {
            passo = "Kai como assistente principal";
            acao = this::pedirAssistente;
        } else if (!notificacoesLigadas()) {
            passo = "Responder e controlar notificações";
            acao = () -> abrir(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        } else if (!acessibilidadeLigada()) {
            passo = "Acessibilidade do Kai";
            acao = () -> abrir(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        } else if (!Settings.canDrawOverlays(this)) {
            passo = "Exibir sobre outros apps";
            acao = () -> abrirPacote(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
        } else if (!temPermissao(android.Manifest.permission.RECORD_AUDIO)) {
            passo = "Microfone";
            acao = () -> requestPermissions(new String[]{
                    android.Manifest.permission.RECORD_AUDIO}, 61);
        } else if (!naoPerturbeLiberado()) {
            passo = "Não perturbe";
            acao = () -> abrir(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
        } else if (!Settings.System.canWrite(this)) {
            passo = "Alterar configurações do sistema";
            acao = () -> abrirPacote(Settings.ACTION_MANAGE_WRITE_SETTINGS);
        } else if (!acessoDeUso()) {
            passo = "Acesso de uso";
            acao = () -> abrir(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        } else if (!getPackageManager().canRequestPackageInstalls()) {
            passo = "Instalar atualizações do KORVIL";
            acao = () -> abrirPacote(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
        } else if (Build.VERSION.SDK_INT >= 31 && !alarmesLiberados()) {
            passo = "Alarmes e lembretes";
            acao = () -> abrirPacote(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        } else if (Build.VERSION.SDK_INT >= 34 && !telaCheiaLiberada()) {
            passo = "Notificações em tela cheia";
            acao = () -> abrirPacote(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
        } else if (!bateriaLiberada()) {
            passo = "Ignorar otimização de bateria";
            acao = this::pedirBateria;
        } else if (!dadosIrrestritos()) {
            passo = "Dados irrestritos";
            acao = () -> abrirPacote(
                    Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS);
        } else if (Build.VERSION.SDK_INT >= 33
                && !temPermissao(android.Manifest.permission.POST_NOTIFICATIONS)) {
            passo = "Notificações";
            acao = () -> requestPermissions(new String[]{
                    android.Manifest.permission.POST_NOTIFICATIONS}, 62);
        } else if (!permissoesDoAparelho()) {
            passo = "Câmera, localização, contatos e demais do aparelho";
            acao = this::pedirPermissoesDoAparelho;
        }
        if (acao == null) {
            new AlertDialog.Builder(this)
                    .setTitle("Ativação completa ✅")
                    .setMessage("Tudo liberado, Criador. Configurações "
                            + "padrão já ligadas e atualização automática "
                            + "por cima ativa. Só falta, se quiser, colar "
                            + "tuas chaves de API uma vez no chat do "
                            + "K-A.I (botão de chave no topo, uma por "
                            + "linha NOME = chave) — ficam só no aparelho.")
                    .setPositiveButton("Beleza", null)
                    .show();
            return;
        }
        android.widget.Toast.makeText(this,
                "Passo da ativação: " + passo
                        + ". Libera aí e volta; toca no botão de novo "
                        + "para o próximo.",
                android.widget.Toast.LENGTH_LONG).show();
        acao.run();
    }

    private void abrir(String acao) {
        try {
            startActivity(new Intent(acao));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void abrirPacote(String acao) {
        try {
            startActivity(new Intent(acao,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            abrir(Settings.ACTION_SETTINGS);
        }
    }
}
