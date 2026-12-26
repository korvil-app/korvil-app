package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.provider.Settings;
import android.service.controls.Control;
import android.service.controls.ControlsProviderService;
import android.service.controls.DeviceTypes;
import android.service.controls.actions.ControlAction;
import android.service.dreams.DreamService;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Flow;
import java.util.concurrent.SubmissionPublisher;
import java.util.function.Consumer;

/**
 * V149 (ordem do Criador): TODAS as 26 IAs dentro do nativo do
 * celular, um aplicativo so (KORVIL), sem ele configurar cada uma.
 * O Kai configura o geral e libera cada parte: botao de cada IA no
 * menu de cima (Quick Settings), area nativa de cada uma nas
 * configuracoes, controles nativos, protecao de tela do ALFA e
 * ARMAGEDOM nas chamadas. Limite real do Android: nenhum app de
 * terceiro entra DENTRO da tela de Configuracoes do sistema; o
 * mais perto possivel e isto: botoes no menu de cima, listas
 * nativas (assistente, acessibilidade, notificacoes, sonho,
 * chamadas, controles) e atalho direto para a area nativa certa.
 */
final class IasNativas {
    private IasNativas() {}

    static final class Ia {
        final String nome, funcao, area;
        final String[] acoesNativas;
        final int icone;
        final Class<?> tile;
        Ia(String n, String f, String a, String[] ac, int i, Class<?> t) {
            nome = n; funcao = f; area = a; acoesNativas = ac;
            icone = i; tile = t;
        }
    }

    // Lateral oficial de 26, ordem e funcao originais dele.
    static final Ia[] TODAS = {
        new Ia("KORVIL","Todas juntas","Configurações do celular",new String[]{"android.settings.SETTINGS"},R.drawable.ic_korvil_simbolo,TileKorvil.class),
        new Ia("K-ALMA","Saúde e bem-estar","Saúde / Health Connect",new String[]{"android.settings.HEALTH_CONNECT_SETTINGS","android.settings.PRIVACY_SETTINGS"},R.drawable.ia_kalma,TileKalma.class),
        new Ia("K-AFORTUNADO","Empreendedorismo e finanças","Pagamentos / carteira",new String[]{"android.settings.NFC_PAYMENT_SETTINGS","android.settings.NFC_SETTINGS"},R.drawable.ia_kafortunado,TileKafortunado.class),
        new Ia("K-TP","Fitness e performance total","Saúde / atividade",new String[]{"android.settings.HEALTH_CONNECT_SETTINGS","android.settings.LOCATION_SOURCE_SETTINGS"},R.drawable.ia_ktp,TileKtp.class),
        new Ia("SISTEMA K","Serviços, sistema e tecnologia","Sistema / sobre o aparelho",new String[]{"android.settings.DEVICE_INFO_SETTINGS","android.settings.SETTINGS"},R.drawable.ia_sistema_k,TileSistemaK.class),
        new Ia("GENESIS","Criação e prompts","Aplicativos",new String[]{"android.settings.MANAGE_APPLICATIONS_SETTINGS"},R.drawable.ia_genesis,TileGenesis.class),
        new Ia("K-O.D","Linguagem K","Teclado e idiomas",new String[]{"android.settings.INPUT_METHOD_SETTINGS"},R.drawable.ia_kod,TileKod.class),
        new Ia("K-ONECTOR","Conexões","Rede e conexões",new String[]{"android.settings.WIRELESS_SETTINGS"},R.drawable.ia_konector,TileKonector.class),
        new Ia("ESTRUTUARIO","Esqueleto e armazenamento","Armazenamento",new String[]{"android.settings.INTERNAL_STORAGE_SETTINGS"},R.drawable.ia_estrutuario,TileEstrutuario.class),
        new Ia("K-UANTUS","Fluxo e parte financeira","Rede móvel e dados",new String[]{"android.settings.DATA_ROAMING_SETTINGS","android.settings.WIRELESS_SETTINGS"},R.drawable.ia_kuantus,TileKuantus.class),
        new Ia("S.O.K","Sistema operacional KORVIL","Sistema",new String[]{"android.settings.DEVICE_INFO_SETTINGS"},R.drawable.ia_sok,TileSok.class),
        new Ia("ALFA","Cabeça, cérebro, memória e conhecimento","Privacidade e acesso de uso",new String[]{"android.settings.USAGE_ACCESS_SETTINGS","android.settings.PRIVACY_SETTINGS"},R.drawable.ia_alfa,TileAlfa.class),
        new Ia("K-LONE","Clone e ouvidos","Wi-Fi e internet",new String[]{"android.settings.WIFI_SETTINGS"},R.drawable.ia_klone,TileKlone.class),
        new Ia("K-O.R","Olhos, câmera e scanner","Tela e câmera",new String[]{"android.settings.DISPLAY_SETTINGS","android.settings.PRIVACY_SETTINGS"},R.drawable.ia_kor,TileKor.class),
        new Ia("K-B.D","Banco de dados e lógicas","Senhas e preenchimento",new String[]{"android.settings.AUTOFILL_SETTINGS","android.settings.PRIVACY_SETTINGS"},R.drawable.ia_kbd,TileKbd.class),
        new Ia("K-ONVERSA","Boca, voz, som e áudio","Som e vibração",new String[]{"android.settings.SOUND_SETTINGS"},R.drawable.ia_konversa,TileKonversa.class),
        new Ia("ARMAGEDOM","Coração vigia, alarmes e avisos","Notificações e alarmes",new String[]{"android.settings.NOTIFICATION_SETTINGS"},R.drawable.ia_armagedom,TileArmagedom.class),
        new Ia("FORJA","Núcleo gerador e ferramentas","Opções de tecnologia",new String[]{"android.settings.APPLICATION_DEVELOPMENT_SETTINGS","android.settings.MANAGE_APPLICATIONS_SETTINGS"},R.drawable.ia_forja,TileForja.class),
        new Ia("K-OMFOME","Comida e nutrição","Localização (perto de você)",new String[]{"android.settings.LOCATION_SOURCE_SETTINGS"},R.drawable.ia_komfome,TileKomfome.class),
        new Ia("K-A.I","Arquiteto, usa todas","Assistente e entrada de voz",new String[]{"android.settings.VOICE_INPUT_SETTINGS","android.settings.SETTINGS"},R.drawable.kai,TileKai.class),
        new Ia("K-EDITOR","Mãos, edição visual e escrita","Tela",new String[]{"android.settings.DISPLAY_SETTINGS"},R.drawable.ia_keditor,TileKeditor.class),
        new Ia("ESCRITUARIO","Livro A-Z, histórico e calendário","Data, hora e calendário",new String[]{"android.settings.DATE_SETTINGS"},R.drawable.ia_escrituario,TileEscrituario.class),
        new Ia("APOCALIPSE","Movimentar e acelerar","Bateria e desempenho",new String[]{"android.settings.BATTERY_SAVER_SETTINGS","android.settings.SETTINGS"},R.drawable.ia_apocalipse,TileApocalipse.class),
        new Ia("OMEGA","Finalizar, caminhar e viajar","Localização",new String[]{"android.settings.LOCATION_SOURCE_SETTINGS"},R.drawable.ia_omega,TileOmega.class),
        new Ia("K.L","Loja e vendas","Pagamentos",new String[]{"android.settings.NFC_PAYMENT_SETTINGS","android.settings.NFC_SETTINGS"},R.drawable.ia_kl,TileKl.class),
        new Ia("K-ARA","Corpo com armadura","Segurança",new String[]{"android.settings.SECURITY_SETTINGS"},R.drawable.ia_kara,TileKara.class),
    };

    static Ia porNome(String nome) {
        if (nome != null) for (Ia ia : TODAS)
            if (ia.nome.equalsIgnoreCase(nome.trim())) return ia;
        return TODAS[19]; // K-A.I
    }

    /** IA dona do contexto pelo app aberto (funcao original). */
    static String iaDoApp(String pacote) {
        if (pacote == null) return null;
        String p = pacote.toLowerCase(java.util.Locale.ROOT);
        if (p.contains("camera")) return "K-O.R";
        if (p.contains("settings")) return "SISTEMA K";
        if (p.contains("music") || p.contains("audio")
                || p.contains("spotify") || p.contains("sound"))
            return "K-ONVERSA";
        if (p.contains("health") || p.contains("fitness")
                || p.contains("saude")) return "K-ALMA";
        if (p.contains("clock") || p.contains("alarm")
                || p.contains("calendar")) return "ARMAGEDOM";
        if (p.contains("maps") || p.contains("navigation"))
            return "OMEGA";
        if (p.contains("browser") || p.contains("chrome"))
            return "K-LONE";
        if (p.contains("gallery") || p.contains("photos")
                || p.contains("editor")) return "K-EDITOR";
        if (p.contains("files") || p.contains("documents")
                || p.contains("drive")) return "ESTRUTUARIO";
        if (p.contains("keyboard") || p.contains("inputmethod"))
            return "K-O.D";
        if (p.contains("whatsapp") || p.contains("messaging")
                || p.contains("telegram")) return "K-ONVERSA";
        if (p.contains("bank") || p.contains("finance")
                || p.contains("wallet") || p.contains("pay"))
            return "K-AFORTUNADO";
        if (p.contains("food") || p.contains("delivery")
                || p.contains("ifood")) return "K-OMFOME";
        if (p.contains("shop") || p.contains("store")
                || p.contains("mercado")) return "K.L";
        if (p.contains("dialer") || p.contains("telecom")
                || p.contains("contacts")) return "ARMAGEDOM";
        return null;
    }

    /** Tocar no botao da IA: abre o KORVIL ja nas configuracoes
     *  dela, na mesma tela do index. Sem varios aplicativos. */
    static Intent intentAbrir(Context c, String nome) {
        Intent i = new Intent(c, MainActivity.class);
        i.setAction("br.com.korvil.kl.telinha.ABRIR_IA");
        i.putExtra("ia", porNome(nome).nome);
        i.putExtra("painel", CriacoesNativas.slug(nome));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return i;
    }

    static void abrirIa(Context c, String nome) {
        AlfaAprendizado.registrar(c, "abriu_ia", porNome(nome).nome);
        c.startActivity(intentAbrir(c, nome));
    }

    /** Abre a area NATIVA do celular daquela IA (som p/ K-ONVERSA,
     *  saude p/ K-ALMA, sistema p/ SISTEMA K etc.). */
    static void abrirAreaNativa(Context c, String nome) {
        Ia ia = porNome(nome);
        AlfaAprendizado.registrar(c, "area_nativa", ia.nome);
        for (String acao : ia.acoesNativas) {
            try {
                Intent i = new Intent(acao);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return;
            } catch (Exception ignorado) { }
        }
        try {
            Intent i = new Intent(Settings.ACTION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignorado) { }
    }

    /** Kai libera geral: pede ao Android para colocar os botoes de
     *  TODAS no menu de cima, um depois do outro. O Android exige
     *  a confirmacao dele em cada botao (nenhum app coloca sozinho
     *  sem confirmar); quem ja estiver la e pulado na hora. */
    static void pedirBotoesTopo(Activity a) {
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(a, "Puxa o menu de cima, toca no lapis "
                    + "de editar e arrasta os botoes das IAs do "
                    + "KORVIL para cima, Criador.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(a, "Kai liberando os botoes de todas as IAs "
                + "no menu de cima, Criador. Confirma cada um.",
                Toast.LENGTH_LONG).show();
        pedirUm(a, 0);
    }

    private static void pedirUm(Activity a, int indice) {
        if (indice >= TODAS.length) {
            Toast.makeText(a, "Pronto, Criador: botoes de todas as "
                    + "IAs liberados no menu de cima.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Ia ia = TODAS[indice];
        try {
            android.app.StatusBarManager sbm =
                    (android.app.StatusBarManager) a.getSystemService(
                            Context.STATUS_BAR_SERVICE);
            if (sbm == null) { pedirUm(a, indice + 1); return; }
            sbm.requestAddTileService(
                    new ComponentName(a, ia.tile),
                    ia.nome,
                    Icon.createWithResource(a, ia.icone),
                    a.getMainExecutor(),
                    resultado -> pedirUm(a, indice + 1));
        } catch (Exception e) {
            pedirUm(a, indice + 1);
        }
    }

    /** Botao generico de cada IA no menu de cima. O KORVIL (tile
     *  original) continua ligando/desligando tudo; os outros abrem
     *  a IA dela. Segurar abre as configuracoes do KORVIL. */
    public static abstract class IaTile extends TileService {
        abstract String ia();

        @Override public void onStartListening() {
            Tile t = getQsTile();
            if (t == null) return;
            Ia info = porNome(ia());
            t.setLabel(info.nome);
            t.setIcon(Icon.createWithResource(this, info.icone));
            boolean ligado = Automacoes.tileTopoLigado(this);
            t.setState(ligado ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            if (Build.VERSION.SDK_INT >= 29) {
                int n = CriacoesNativas.contar(this, info.nome);
                t.setSubtitle(n > 0 ? info.funcao + " · " + n + " criacao(oes) dentro"
                        : info.funcao);
            }
            t.updateTile();
        }

        @Override public void onClick() {
            // V151 TRAVA: tocar numa IA so abre a pagina dela.
            // Nao religa corvo/escuta/camera/flash sozinho;
            // quem liga tudo e so o botao do corvo, por ele.
            Intent servico = new Intent(this, OverlayService.class);
            servico.setAction(OverlayService.ACAO_VOZ);
            try { startForegroundService(servico); }
            catch (Exception e) {
                try { startService(servico); }
                catch (Exception ignorado) { }
            }
            Intent abrir = intentAbrir(this, ia());
            AlfaAprendizado.registrar(this, "botao_topo", ia());
            if (Build.VERSION.SDK_INT >= 34) {
                PendingIntent pi = PendingIntent.getActivity(this,
                        ia().hashCode(), abrir,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE);
                startActivityAndCollapse(pi);
            } else {
                startActivityAndCollapse(abrir);
            }
        }
    }

    // Alias p/ o tile original do KORVIL entrar na mesma lista.
    public static class TileKorvil extends KorvilTileService { }

    public static class TileKalma extends IaTile {
        @Override String ia() { return "K-ALMA"; }
    }
    public static class TileKafortunado extends IaTile {
        @Override String ia() { return "K-AFORTUNADO"; }
    }
    public static class TileKtp extends IaTile {
        @Override String ia() { return "K-TP"; }
    }
    public static class TileSistemaK extends IaTile {
        @Override String ia() { return "SISTEMA K"; }
    }
    public static class TileGenesis extends IaTile {
        @Override String ia() { return "GENESIS"; }
    }
    public static class TileKod extends IaTile {
        @Override String ia() { return "K-O.D"; }
    }
    public static class TileKonector extends IaTile {
        @Override String ia() { return "K-ONECTOR"; }
    }
    public static class TileEstrutuario extends IaTile {
        @Override String ia() { return "ESTRUTUARIO"; }
    }
    public static class TileKuantus extends IaTile {
        @Override String ia() { return "K-UANTUS"; }
    }
    public static class TileSok extends IaTile {
        @Override String ia() { return "S.O.K"; }
    }
    public static class TileAlfa extends IaTile {
        @Override String ia() { return "ALFA"; }
    }
    public static class TileKlone extends IaTile {
        @Override String ia() { return "K-LONE"; }
    }
    public static class TileKor extends IaTile {
        @Override String ia() { return "K-O.R"; }
        // V160: botao do K-O.R abre direto a camera dele.
        @Override public void onClick() {
            AlfaAprendizado.registrar(this, "botao_topo_camera_kor",
                    "K-O.R");
            Intent abrir = new Intent(this, KorCameraActivity.class);
            abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (Build.VERSION.SDK_INT >= 34) {
                PendingIntent pi = PendingIntent.getActivity(this,
                        1601, abrir, PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE);
                startActivityAndCollapse(pi);
            } else {
                startActivityAndCollapse(abrir);
            }
        }
    }
    public static class TileKbd extends IaTile {
        @Override String ia() { return "K-B.D"; }
    }
    public static class TileKonversa extends IaTile {
        @Override String ia() { return "K-ONVERSA"; }
    }
    public static class TileArmagedom extends IaTile {
        @Override String ia() { return "ARMAGEDOM"; }
    }
    public static class TileForja extends IaTile {
        @Override String ia() { return "FORJA"; }
    }
    public static class TileKomfome extends IaTile {
        @Override String ia() { return "K-OMFOME"; }
    }
    public static class TileKai extends IaTile {
        @Override String ia() { return "K-A.I"; }
    }
    public static class TileKeditor extends IaTile {
        @Override String ia() { return "K-EDITOR"; }
    }
    public static class TileEscrituario extends IaTile {
        @Override String ia() { return "ESCRITUARIO"; }
    }
    public static class TileApocalipse extends IaTile {
        @Override String ia() { return "APOCALIPSE"; }
    }
    public static class TileOmega extends IaTile {
        @Override String ia() { return "OMEGA"; }
    }
    public static class TileKl extends IaTile {
        @Override String ia() { return "K.L"; }
    }
    public static class TileKara extends IaTile {
        @Override String ia() { return "K-ARA"; }
    }

    /** Controles nativos (painel de controles do Android): as 26
     *  aparecem la, tocar abre a IA no KORVIL. */
    public static class Controles extends ControlsProviderService {
        private Control controle(Ia ia) {
            PendingIntent pi = PendingIntent.getActivity(this,
                    ia.nome.hashCode(), intentAbrir(this, ia.nome),
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            return new Control.StatelessBuilder(ia.nome, pi)
                    .setTitle(ia.nome)
                    .setSubtitle(ia.funcao)
                    .setStructure("KORVIL")
                    .setDeviceType(DeviceTypes.TYPE_UNKNOWN)
                    .build();
        }

        @Override public Flow.Publisher<Control>
                createPublisherForAllAvailable() {
            SubmissionPublisher<Control> pub =
                    new SubmissionPublisher<>();
            for (Ia ia : TODAS) pub.submit(controle(ia));
            pub.close();
            return pub;
        }

        @Override public Flow.Publisher<Control>
                createPublisherFor(List<String> ids) {
            SubmissionPublisher<Control> pub =
                    new SubmissionPublisher<>();
            for (String id : ids) pub.submit(controle(porNome(id)));
            return pub;
        }

        @Override public void performControlAction(String id,
                ControlAction acao, Consumer<Integer> resposta) {
            AlfaAprendizado.registrar(this, "controle_nativo", id);
            resposta.accept(ControlAction.RESPONSE_OK);
        }
    }

    /** Protecao de tela nativa: ALFA memoria ativa no descanso. */
    public static class SonhoAlfa extends DreamService {
        @Override public void onAttachedToWindow() {
            super.onAttachedToWindow();
            setInteractive(false);
            setFullscreen(true);
            TextView t = new TextView(this);
            t.setTextColor(0xFF7DD7FF);
            t.setTextSize(20);
            t.setGravity(android.view.Gravity.CENTER);
            t.setBackgroundColor(0xFF050B14);
            t.setText("KORVIL\nALFA memoria ativa\n"
                    + AlfaAprendizado.estado(this));
            setContentView(t);
        }
    }

    /** ARMAGEDOM vigia nas chamadas: aparece na lista nativa de
     *  identificador de chamadas; nao bloqueia nada sozinho. */
    public static class ArmagedomChamadas extends CallScreeningService {
        @Override public void onScreenCall(Call.Details detalhes) {
            AlfaAprendizado.registrar(this, "chamada_vigiada",
                    "ARMAGEDOM");
            respondToCall(detalhes,
                    new CallResponse.Builder().build());
        }
    }
}
