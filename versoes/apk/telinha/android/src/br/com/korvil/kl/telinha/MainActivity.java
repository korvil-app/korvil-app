package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * KORVIL (app único): abre so o index unico canonico numa WebView.
 * Dentro dele, a bolinha do Kai: tocar nela ativa a telinha do Kai,
 * que boia sobre qualquer app e abre o playerzinho flutuante arrastável.
 */
public class MainActivity extends Activity {
    // V87: um index so, o canonico. Nenhum outro index e aberto pelo app.
    static final String INDEX_URL = "https://korvil-app.github.io/korvil-app/versoes/index.html";
    // v221: ao abrir o aplicativo, a primeira tela e o menu 3D.
    // O index do KORVIL so abre ao tocar no logo do KORVIL no menu.
    static final String MENU3D_URL = "https://korvil-app.github.io/korvil-app/funcoes/menu-3d/index.html";
    static final String ACAO_ESCOLHER_VIDEO = "br.com.korvil.kl.telinha.ESCOLHER_VIDEO";
    static final String ACAO_VER_TELA = "br.com.korvil.kl.telinha.VER_TELA";
    private static final int REQ_TELA = 44;
    static final String ACAO_ANEXAR = "br.com.korvil.kl.telinha.ANEXAR";
    static final String ACAO_ASSISTENTE = "br.com.korvil.kl.telinha.ASSISTENTE_APP";
    private static final int REQ_ANEXO = 45;
    private static final int REQ_VIDEO = 41;
    private static final int REQ_ARQUIVO_WEB = 42;
    private static final int REQ_NOTIFICACAO = 43;

    private WebView web;
    private TextView status;
    private boolean tentouReserva;
    private boolean jaAbriu;
    private ValueCallback<Uri[]> retornoArquivoWeb;
    private boolean pediuPermissaoBolha;
    private boolean telinhaAtivada;
    static volatile boolean emPrimeiroPlano;
    private long ultimaConferenciaMs;
    private long assistenteChamadoEm;
    private boolean abrirChatPendente;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        mostrarBarrasDoSistema();

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Ui.PRETO);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setDatabaseEnabled(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE); // V165: sem cache velho prendendo na tela anterior (aviso/permissoes nao apareciam)
        s.setTextZoom(100);
        web.setBackgroundColor(Ui.PRETO);
        // V167 TV box: WebView com foco para o controle remoto (D-pad/OK) chegar nos botoes.
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                if (status != null) status.setVisibility(View.GONE);
                // O index unico ocupa a tela toda do app, sem moldura.
                v.evaluateJavascript(
                    "(function(){var st=document.createElement('style');"
                    + "st.textContent='html,body{background:#050607!important;padding:0!important}"
                    + ".board{width:100%!important;padding:0!important;border-radius:0!important;"
                    + "background:#050607!important;box-shadow:none!important}"
                    + ".app{height:100dvh!important;min-height:100dvh!important;border-radius:0!important}"
                    + ".board-tools,.edit-btn,.del-btn{display:none!important}';"
                    + "document.head.appendChild(st);"
                    + "var m=document.getElementById('kaiMini');"
                    + "if(m&&!m.dataset.telinha){m.dataset.telinha='1';"
                    + "m.addEventListener('click',function(){"
                    + "if(window.KorvilApp)KorvilApp.ativarTelinha();});}"
                    + "})()", null);
                v.evaluateJavascript(Ui.JS_CHAT + Ui.JS_COFRE + Ui.JS_CAIXA_UNICA
                        + Ui.JS_TRADUTOR_V95, null);
            }
            @Override
            public void onReceivedError(WebView v, WebResourceRequest req,
                                        WebResourceError erro) {
                if (!req.isForMainFrame()) return;
                if (!tentouReserva) {
                    // Tenta de novo o mesmo index unico canonico (V87)
                    tentouReserva = true;
                    if (status != null) status.setText(
                            "Carregando o index KORVIL…");
                    String atual = req.getUrl() == null ? "" : req.getUrl().toString();
                    v.loadUrl((atual.contains("menu-3d") ? MENU3D_URL : INDEX_URL)
                            + "?t=" + System.currentTimeMillis());
                } else {
                    // Sem internet: Kai offline, mesmas caixas de
                    // API e mesmo cofre de chaves do online.
                    if (status != null) status.setVisibility(View.GONE);
                    v.loadDataWithBaseURL(INDEX_URL, OfflineKai.html(),
                            "text/html", "utf-8", null);
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest pedido) {
                // Microfone do mini chat do Kai (botão de falar).
                pedido.grant(pedido.getResources());
            }
            @Override
            public void onProgressChanged(WebView v, int progresso) {
                if (status != null && progresso < 100
                        && status.getVisibility() == View.VISIBLE) {
                    status.setText("Carregando o index KORVIL… " + progresso + "%");
                }
            }
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> retorno,
                                             FileChooserParams params) {
                retornoArquivoWeb = retorno;
                try {
                    startActivityForResult(params.createIntent(), REQ_ARQUIVO_WEB);
                    return true;
                } catch (Exception e) {
                    retornoArquivoWeb = null;
                    return false;
                }
            }
        });
        web.addJavascriptInterface(new Object() {
            @android.webkit.JavascriptInterface
            public void ativarTelinha() {
                runOnUiThread(() -> ativarTelinhaDoKai());
            }
            @android.webkit.JavascriptInterface public void falar() {
                runOnUiThread(() -> servicoVoz(OverlayService.ACAO_FALAR));
            }
            @android.webkit.JavascriptInterface public void conversaLive() {
                runOnUiThread(() -> servicoVoz(OverlayService.ACAO_LIVE));
            }
            @android.webkit.JavascriptInterface public void verTela() {
                runOnUiThread(() -> pedirVerTela());
            }
            @android.webkit.JavascriptInterface public void anexar(String tipo) {
                runOnUiThread(() -> pedirAnexo(tipo));
            }
            @android.webkit.JavascriptInterface public void sincronizarPonte(String texto) {
                PonteKai.registrarAutomatico(MainActivity.this, texto);
            }
            // V84 fila offline do index unico: edicao/config feita sem
            // internet fica enfileirada e sincroniza ao conectar.
            // Senha/chave/token nunca entra (FilaSync recusa).
            @android.webkit.JavascriptInterface public String enfileirarSync(String tipo, String chave, String valor) {
                String id = FilaSync.enfileirar(MainActivity.this, tipo, chave, valor);
                MeshKai.ligar(MainActivity.this);
                MeshKai.tentarSyncAgora();
                return id;
            }
            @android.webkit.JavascriptInterface public String resumoFilaSync() {
                return FilaSync.resumo(MainActivity.this);
            }
            @android.webkit.JavascriptInterface public String textoCopiado() {
                try {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) MainActivity.this
                                    .getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    if (cm != null && cm.hasPrimaryClip()
                            && cm.getPrimaryClip().getItemCount() > 0) {
                        CharSequence texto = cm.getPrimaryClip()
                                .getItemAt(0).coerceToText(MainActivity.this);
                        return texto != null ? texto.toString() : "";
                    }
                } catch (Exception ignorado) { }
                return "";
            }
            @android.webkit.JavascriptInterface public void salvarChaves(String json) {
                CofreChaves.salvar(MainActivity.this, json);
            }
            @android.webkit.JavascriptInterface public String chavesSalvas() {
                return CofreChaves.ler(MainActivity.this);
            }
            @android.webkit.JavascriptInterface public String exportarCofre(String senha) {
                return CofreChaves.exportarBackup(MainActivity.this, senha);
            }
            @android.webkit.JavascriptInterface public boolean importarCofre(String texto, String senha) {
                return CofreChaves.importarBackup(MainActivity.this, texto, senha);
            }
            // V148: index/telinha consultam Wi-Fi real p/ nunca
            // gastar dados moveis em segundo plano.
            @android.webkit.JavascriptInterface public boolean wifiLigado() {
                return RedeKorvil.wifiLigado(MainActivity.this);
            }
            // V149: Kai libera os botoes de todas no menu de cima;
            // cada IA abre a area nativa dela; ALFA estado.
            @android.webkit.JavascriptInterface public void adicionarBotoesTopo() {
                runOnUiThread(() -> IasNativas.pedirBotoesTopo(MainActivity.this));
            }
            @android.webkit.JavascriptInterface public void abrirAreaNativa(String ia) {
                runOnUiThread(() -> IasNativas.abrirAreaNativa(MainActivity.this, ia));
            }
            @android.webkit.JavascriptInterface public String estadoAlfa() {
                return AlfaAprendizado.estado(MainActivity.this);
            }

            // V159 criacoes dentro do botao nativo de cada IA.
            @android.webkit.JavascriptInterface public String criacoesNativas(String ia) {
                return CriacoesNativas.listar(MainActivity.this, ia);
            }
            @android.webkit.JavascriptInterface public boolean registrarCriacao(
                    String ia, String criacao) {
                return CriacoesNativas.registrar(MainActivity.this, ia, criacao);
            }
            // V159 K-EDITOR: papel de parede/cor do celular, so quando
            // ele mandar aplicar (permissao SET_WALLPAPER no manifesto).
            @android.webkit.JavascriptInterface public boolean aplicarPapelParedeCor(String hex) {
                try {
                    int cor = android.graphics.Color.parseColor(hex);
                    android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                            1080, 1920, android.graphics.Bitmap.Config.ARGB_8888);
                    bmp.eraseColor(cor);
                    android.app.WallpaperManager.getInstance(MainActivity.this)
                            .setBitmap(bmp);
                    return true;
                } catch (Exception e) { return false; }
            }
            // V160 K-EDITOR: papel de parede com imagem do dono.
            @android.webkit.JavascriptInterface public boolean aplicarPapelParedeImagem(String dataUrl) {
                try {
                    String base64 = dataUrl;
                    int virgula = base64.indexOf(',');
                    if (virgula >= 0) base64 = base64.substring(virgula + 1);
                    byte[] bytes = android.util.Base64.decode(base64,
                            android.util.Base64.DEFAULT);
                    android.graphics.Bitmap bmp = android.graphics
                            .BitmapFactory.decodeByteArray(bytes, 0,
                                    bytes.length);
                    if (bmp == null) return false;
                    android.app.WallpaperManager.getInstance(
                            MainActivity.this).setBitmap(bmp);
                    return true;
                } catch (Exception e) { return false; }
            }
            // V160: painel abre a camera do K-O.R na interface dele.
            @android.webkit.JavascriptInterface public void abrirCameraKor() {
                runOnUiThread(() -> startActivity(new Intent(
                        MainActivity.this, KorCameraActivity.class)));
            }
            // V160: configuracoes proprias do KORVIL por IA (slug).
            @android.webkit.JavascriptInterface public boolean registrarConfiguracao(
                    String ia, String nome, String valor) {
                boolean ok = ConfiguracoesProprias.registrar(
                        MainActivity.this, ia, nome, valor);
                // V160: gravacao de seguranca so apos ele aceitar a
                // configuracao propria no painel.
                String n = nome == null ? "" : nome.toLowerCase(
                        java.util.Locale.ROOT);
                if (ok && n.contains("grava")
                        && n.contains("seguran")) {
                    getSharedPreferences("kor_camera", MODE_PRIVATE)
                            .edit().putBoolean("gravacao_seguranca", true)
                            .apply();
                }
                return ok;
            }
            @android.webkit.JavascriptInterface public String configuracoesNativas(String ia) {
                return ConfiguracoesProprias.listar(
                        MainActivity.this, ia);
            }
            // V160: comandos de gesto CG por grupo, do painel/chat.
            @android.webkit.JavascriptInterface public String ativarGestos(String grupo) {
                return GestosKai.ativarGrupo(MainActivity.this, grupo);
            }
            @android.webkit.JavascriptInterface public String estadoGestos() {
                return GestosKai.estadoGrupos(MainActivity.this);
            }
            // V159 K-ONECTOR: estado real de Wi-Fi/Bluetooth do aparelho.
            @android.webkit.JavascriptInterface public String estadoRede() {
                boolean wifi = RedeKorvil.wifiLigado(MainActivity.this);
                boolean bt = false;
                try {
                    android.bluetooth.BluetoothAdapter ad =
                        android.bluetooth.BluetoothAdapter.getDefaultAdapter();
                    bt = ad != null && ad.isEnabled();
                } catch (Exception ignorado) { }
                return "{\"wifi\":" + wifi + ",\"bluetooth\":" + bt + "}";
            }
            @android.webkit.JavascriptInterface public int versaoInstalada() {
                try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; }
                catch (Exception e) { return 0; }
            }
            @android.webkit.JavascriptInterface public void atualizarApp() {
                runOnUiThread(() -> Atualizador.verificar(MainActivity.this));
            }
            // V102 Configuracoes > Verificar atualizacoes: atualiza tudo
            // (conteudo pelo repo direto no instalado; molde so se nativo novo).
            @android.webkit.JavascriptInterface public void verificarAtualizacoes() {
                runOnUiThread(() -> Atualizador.verificar(MainActivity.this));
            }
            // V102 BOTAO MESTRE em cascata: reativa tudo em sequencia.
            @android.webkit.JavascriptInterface public String listarAppsInstalados() {
                try {
                    android.content.pm.PackageManager pm = getPackageManager();
                    Intent q = new Intent(Intent.ACTION_MAIN);
                    q.addCategory(Intent.CATEGORY_LAUNCHER);
                    java.util.List<android.content.pm.ResolveInfo> lista =
                            pm.queryIntentActivities(q, 0);
                    org.json.JSONArray arr = new org.json.JSONArray();
                    java.util.Set<String> vistos = new java.util.HashSet<>();
                    for (android.content.pm.ResolveInfo ri : lista) {
                        String pacote = ri.activityInfo.packageName;
                        if (!vistos.add(pacote)) continue;
                        org.json.JSONObject o = new org.json.JSONObject();
                        o.put("nome", String.valueOf(ri.loadLabel(pm)));
                        o.put("pacote", pacote);
                        arr.put(o);
                    }
                    return arr.toString();
                } catch (Exception e) { return "[]"; }
            }
            @android.webkit.JavascriptInterface public boolean abrirAppInstalado(String pacote) {
                try {
                    Intent i = getPackageManager().getLaunchIntentForPackage(pacote);
                    if (i == null) return false;
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    return true;
                } catch (Exception e) { return false; }
            }
            @android.webkit.JavascriptInterface public void ativarTudoMestre() {
                runOnUiThread(() -> BotaoMestre.ativarTudo(MainActivity.this));
            }
            // V87 botoes CEL/PC do index unico: PC mostra/controla o PC
            // real (Mesh/espelho ja existentes); CEL volta ao original.
            // So roda quando ele toca no botao; nada sozinho.
            @android.webkit.JavascriptInterface public String espelhoPc() {
                return MeshKai.espelhoPc(MainActivity.this);
            }
            @android.webkit.JavascriptInterface public String original() {
                return MeshKai.original(MainActivity.this);
            }
            @android.webkit.JavascriptInterface public String estadoEspelho() {
                return MeshKai.estadoEspelho(MainActivity.this);
            }
            // V87 aceitar/recusar pedido em qualquer lugar (index/app):
            // aceitar salva a conexao pra sempre (so hash, sem senha).
            @android.webkit.JavascriptInterface public boolean aceitarPedidoEspelho() {
                return MeshKai.aceitarPedidoAtual(MainActivity.this);
            }
            @android.webkit.JavascriptInterface public boolean recusarPedidoEspelho() {
                return MeshKai.recusarPedidoAtual(MainActivity.this);
            }
            // V87 contato so se o index pedir aqui, destino vindo do
            // aparelho/index na hora; nenhum e-mail/telefone no codigo.
            @android.webkit.JavascriptInterface public boolean abrirContato(
                    String tipo, String destino, String texto) {
                return MeshKai.abrirContato(MainActivity.this, tipo, destino, texto);
            }
            @android.webkit.JavascriptInterface public void falarTexto(String texto) {
                // A resposta falada sai pelo serviço da telinha (dentro e fora).
                // V95: chat=true permite traduzir a voz p/ o destino.
                Intent i = new Intent(MainActivity.this, OverlayService.class);
                i.setAction(OverlayService.ACAO_VOZ);
                i.putExtra("falar", texto);
                i.putExtra("chat", true);
                runOnUiThread(() -> iniciarServico(i));
            }
            // ---- V95 tradutor no chat ----
            @android.webkit.JavascriptInterface public void abrirV95() {
                runOnUiThread(() -> startActivity(
                        new Intent(MainActivity.this, V95Activity.class)));
            }
            @android.webkit.JavascriptInterface public void traduzirV95(
                    String texto, String de, String para, String id) {
                TradutorKorvil.traduzir(MainActivity.this, texto, de, para,
                        new TradutorKorvil.Retorno() {
                    @Override public void ok(String t) {
                        entregarTraducao(id, t, null);
                    }
                    @Override public void erro(String m) {
                        entregarTraducao(id, null, m);
                    }
                });
            }
            private void entregarTraducao(String id, String texto, String erro) {
                String js = "window.__korvilTraducao&&window.__korvilTraducao("
                        + org.json.JSONObject.quote(id) + ","
                        + (texto == null ? "null" : org.json.JSONObject.quote(texto))
                        + "," + (erro == null ? "null"
                                : org.json.JSONObject.quote(erro)) + ")";
                runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
            }
            @android.webkit.JavascriptInterface public void falarTextoIdioma(
                    String texto, String idioma) {
                Intent i = new Intent(MainActivity.this, OverlayService.class);
                i.setAction(OverlayService.ACAO_VOZ);
                i.putExtra("falar", texto);
                i.putExtra("idioma", idioma);
                runOnUiThread(() -> iniciarServico(i));
            }
            @android.webkit.JavascriptInterface public void falarIdiomaEntrada(
                    String idioma) {
                Intent i = new Intent(MainActivity.this, OverlayService.class);
                i.setAction(OverlayService.ACAO_TRADUTOR_OUVIR);
                i.putExtra("idioma", idioma);
                runOnUiThread(() -> iniciarServico(i));
            }
            @android.webkit.JavascriptInterface public void definirTradutorAuto(
                    String de, String para, boolean auto) {
                TradutorKorvil.prefs(MainActivity.this).edit()
                        .putString("trad_de", de)
                        .putString("trad_para", para)
                        .putBoolean("trad_auto", auto).apply();
            }
        }, "KorvilApp");
        raiz.addView(web, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Aviso de carregamento: nunca tela preta sem explicação.
        status = new TextView(this);
        status.setText("Carregando o index KORVIL…");
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(Ui.dp(this, 24), Ui.dp(this, 24),
                Ui.dp(this, 24), Ui.dp(this, 24));
        status.setOnClickListener(v -> {
            tentouReserva = false;
            status.setText("Carregando o menu 3D KORVIL…");
            web.loadUrl(MENU3D_URL + "?t=" + System.currentTimeMillis());
        });
        raiz.addView(status, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Sem bolha nativa duplicada: o Kai é o fixo do index.
        // Botão permanente e fácil de achar: configurações e
        // permissões do Kai (assistente principal, acesso especial...).
        android.widget.Button btnPermissoes = new android.widget.Button(this);
        btnPermissoes.setText("⚙ K-A.I");
        btnPermissoes.setTextColor(0xFF00E5FF);
        btnPermissoes.setTextSize(12);
        btnPermissoes.setBackgroundColor(0xCC050B14);
        btnPermissoes.setPadding(Ui.dp(this, 10), Ui.dp(this, 4),
                Ui.dp(this, 10), Ui.dp(this, 4));
        FrameLayout.LayoutParams lpBtn = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpBtn.gravity = Gravity.BOTTOM | Gravity.START;
        lpBtn.leftMargin = Ui.dp(this, 8);
        lpBtn.bottomMargin = Ui.dp(this, 8);
        // V139 (ordem do Criador): engrenagem inferior esquerda abre
        // as Configuracoes NA MESMA TELA do index, sem pagina fora.
        btnPermissoes.setOnClickListener(v -> {
            if (web != null) web.evaluateJavascript(
                "window.KorvilConfiguracoes&&KorvilConfiguracoes.abrir()", null);
        });
        raiz.addView(btnPermissoes, lpBtn);

        setContentView(raiz);
        web.requestFocus(); // V167: foco inicial (TV box/controle)

        // V167: permissoes necessarias agrupadas de uma vez (cascata),
        // uma unica vez por versao, sem pedir uma por uma nem loop.
        // O Android ainda mostra o aceite dele; depois disso ativa tudo.
        android.content.SharedPreferences prefsPerm =
                getSharedPreferences("korvil", MODE_PRIVATE);
        if (prefsPerm.getInt("permissoes_agrupadas_versao", 0) < 167) {
            prefsPerm.edit().putInt("permissoes_agrupadas_versao", 167).apply();
            String[] necessarias = {
                "android.permission.RECORD_AUDIO",
                "android.permission.CAMERA",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.READ_CONTACTS",
                "android.permission.READ_CALENDAR",
                "android.permission.WRITE_CALENDAR",
                "android.permission.CALL_PHONE",
                "android.permission.SEND_SMS",
                "android.permission.BODY_SENSORS"
            };
            java.util.ArrayList<String> faltando = new java.util.ArrayList<>();
            for (String p : necessarias) {
                if (checkSelfPermission(p)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    faltando.add(p);
                }
            }
            if (Build.VERSION.SDK_INT >= 29
                    && checkSelfPermission("android.permission.ACTIVITY_RECOGNITION")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                faltando.add("android.permission.ACTIVITY_RECOGNITION");
            }
            if (Build.VERSION.SDK_INT >= 31
                    && checkSelfPermission("android.permission.BLUETOOTH_CONNECT")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                faltando.add("android.permission.BLUETOOTH_CONNECT");
            }
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                faltando.add("android.permission.POST_NOTIFICATIONS");
            }
            if (!faltando.isEmpty()) {
                requestPermissions(faltando.toArray(new String[0]),
                        REQ_NOTIFICACAO);
            }
        }
        // V93: funcao nativa nova pede aceitar/nao ao reabrir (1x por
        // versao); depois fica manual em Configuracoes especiais.
        android.content.SharedPreferences prefsV93 =
                getSharedPreferences("korvil", MODE_PRIVATE);
        if (prefsV93.getInt("funcao_nativa_versao_vista", 0) != 95) {
            new AlertDialog.Builder(this)
                .setTitle("KORVIL — função nativa nova")
                .setMessage("A V95 traz: tradutor de todos os idiomas no chat (botão 🌐, texto + voz no destino), ponte de armazenamento extra, K-ONVERTOR leve, lixeira KORVIL com histórico e guardião de bateria.\n\nAtivar agora? Depois dá pra mudar em Configurações especiais.")
                .setPositiveButton("Ativar agora", (d, w) -> {
                    prefsV93.edit().putInt("funcao_nativa_versao_vista", 95).apply();
                    startActivity(new Intent(this, V95Activity.class));
                })
                .setNegativeButton("Agora não", (d, w) ->
                    prefsV93.edit().putInt("funcao_nativa_versao_vista", 95).apply())
                .show();
        }
        CanaisKai.arrumar(this);
        if (!oferecerAtivacaoGuiada()) oferecerAssistentePrimario();

        TelaService.webApp = web;
        // V148 leve: sem no-cache a cada abertura (baixava o index
        // inteiro e travava). Cache do WebView + atualizacao pelo
        // Atualizador quando houver versao nova no Wi-Fi.
        if (estado == null) { web.loadUrl(MENU3D_URL + "?t=" + System.currentTimeMillis()); }
        // Kai ouvindo o nome desde que o aplicativo abre.
        servicoVoz(OverlayService.ACAO_VOZ);
        if (Automacoes.ajuste(this, "atualizacao_auto", true)) {
            Atualizador.verificar(this);
        }
        AlfaAprendizado.registrar(this, "abriu_app", "KORVIL");
        AlfaAprendizado.sincronizarRepos(this);
        MemoriaRepo.iniciar(this);
        tratarIntent(getIntent());
    }

    /** V149: botao do menu de cima / controle / atalho abre o
     *  index ja nas configuracoes daquela IA, mesma tela. */
    private void mostrarIaNoIndex(String ia) {
        if (web == null || ia == null) return;
        String nome = IasNativas.porNome(ia).nome;
        for (long espera : new long[]{450, 1200, 2500, 4500}) {
            web.postDelayed(() -> {
                if (web != null) web.evaluateJavascript(
                    "if(window.KorvilConfiguracoes){"
                    + "KorvilConfiguracoes.abrir();"
                    + "KorvilConfiguracoes.mostrar('" + nome + "');'ok'}"
                    + "else{'aguarda'}", null);
            }, espera);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        tratarIntent(intent);
    }


    /** V120: abre o chat do Kai dentro do index, tentando de novo
     *  enquanto a pagina ainda esta carregando. */
    private void chamarKaiNoIndex() {
        if (web == null) return;
        for (long espera : new long[]{450, 1200, 2500, 4500}) {
            web.postDelayed(() -> {
                if (abrirChatPendente && web != null) {
                    web.evaluateJavascript(
                        "if(window.korvilChamarKai){korvilChamarKai();'ok'}else{'aguarda'}",
                        valor -> {
                            if (valor != null && valor.contains("ok")) {
                                abrirChatPendente = false;
                            }
                        });
                }
            }, espera);
        }
    }

    private void servicoVoz(String acao) {
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(acao);
        iniciarServico(i);
    }

    private void pedirVerTela() {
        if (TelaService.aoVivo) {
            Intent parar = new Intent(this, TelaService.class);
            parar.setAction(TelaService.ACAO_PARAR); startService(parar);
            web.evaluateJavascript(
                    "window.__korvilTelaParou&&window.__korvilTelaParou()", null);
            Toast.makeText(this, "Kai parou de ver tua tela.", Toast.LENGTH_SHORT).show();
            return;
        }
        android.media.projection.MediaProjectionManager mpm =
                (android.media.projection.MediaProjectionManager)
                        getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_TELA);
    }

    private void pedirAnexo(String tipo) {
        Intent i;
        if ("camera".equals(tipo)) {
            i = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        } else {
            i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("galeria".equals(tipo) ? "image/*"
                    : "video".equals(tipo) ? "video/*"
                    : "audio".equals(tipo) ? "audio/*" : "*/*");
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        try { startActivityForResult(i, REQ_ANEXO); }
        catch (Exception e) {
            Toast.makeText(this, "Não achei aplicativo para abrir isso.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void tratarIntent(Intent intent) {
        // V149: IA vinda do botao do topo/controle/atalho do icone.
        if (intent != null) {
            String ia = intent.getStringExtra("ia");
            String acaoIa = intent.getAction();
            if (ia == null && acaoIa != null) {
                if (acaoIa.endsWith("ABRIR_KONVERSA")) ia = "K-ONVERSA";
                else if (acaoIa.endsWith("ABRIR_KOR")) ia = "K-O.R";
                else if (acaoIa.endsWith("ABRIR_KALMA")) ia = "K-ALMA";
            }
            if (ia != null) {
                AlfaAprendizado.registrar(this, "abriu_ia", ia);
                // V229: segurar botao da IA no painel superior abre as
                // configuracoes dela no index; SISTEMA K = configuracao
                // do teclado holografico (?config=teclado, conteudo v229).
                if (intent.getBooleanExtra("abrir_config", false)) {
                    String destino = "SISTEMA K".equals(ia)
                            ? "teclado" : Uri.encode(ia);
                    if (web != null) web.loadUrl(INDEX_URL
                            + "?config=" + destino
                            + "&t=" + System.currentTimeMillis());
                    return;
                }
                // V159: botao nativo da IA abre o painel dela direto
                // (renderizacao + criacoes dentro dela), mesma tela.
                String slug = intent.getStringExtra("painel");
                if (slug == null) slug = CriacoesNativas.slug(ia);
                if (web != null) web.loadUrl(
                    "https://korvil-app.github.io/korvil-app/versoes/painel.html?ia=" + slug);
                return;
            }
        }
        if (intent != null && intent.getData() != null
                && "korvil".equals(intent.getData().getScheme())) {
            String host = intent.getData().getHost();
            if ("aceitar-espelho".equals(host)) {
                // V87: aceitou pelo link, em qualquer lugar: marca aceito
                // e salva pra sempre; nao pede senha/ATIVAR de novo.
                boolean ok = MeshKai.aceitarPedidoAtual(this);
                Toast.makeText(this, ok
                        ? "Espelho aceito e salvo pra sempre."
                        : "Nenhum pedido de espelho aguardando.",
                        Toast.LENGTH_LONG).show();
            } else if ("recusar-espelho".equals(host)) {
                MeshKai.recusarPedidoAtual(this);
                Toast.makeText(this, "Pedido de espelho recusado.",
                        Toast.LENGTH_SHORT).show();
            } else if ("espelho-real".equals(host)) {
                startActivity(new Intent(this, EspelhoRealActivity.class));
            } else if ("v95".equals(host)) {
                startActivity(new Intent(this, V95Activity.class));
            } else if ("espelho".equals(host) || "computador-espelhado".equals(host)) {
                // V76 inverso: celular espelha computador JA instalado.
                // Clicar = ativar; so espelha se PC instalado/pareado no Wi-Fi.
                MeshKai.espelhoPc(this); // V87 mesmo caminho do botao PC
            } else {
                Atualizador.verificar(this); // link do navegador: atualiza por cima
            }
        } else if (intent != null && (ACAO_ASSISTENTE.equals(intent.getAction())
                || Intent.ACTION_ASSIST.equals(intent.getAction())
                || "android.intent.action.VOICE_COMMAND".equals(intent.getAction()))) {
            assistenteChamadoEm = System.currentTimeMillis();
            // V120: diagonal/assistente abre o APLICATIVO tambem e
            // fica na frente (sem moveTaskToBack), com o chat do Kai
            // aberto dentro do index. Voz do Kai escutando o comando.
            abrirChatPendente = true;
            if (web != null && (web.getUrl() == null
                    || !web.getUrl().contains("versoes/index.html"))) {
                web.loadUrl(INDEX_URL + "?t=" + System.currentTimeMillis());
            }
            servicoVoz(OverlayService.ACAO_FALAR);
            chamarKaiNoIndex();
        } else if (intent != null && ACAO_ANEXAR.equals(intent.getAction())) {
            pedirAnexo(intent.getStringExtra("tipo"));
        } else if (intent != null && ACAO_VER_TELA.equals(intent.getAction())) {
            pedirVerTela();
        } else if (intent != null && ACAO_ESCOLHER_VIDEO.equals(intent.getAction())) {
            Intent escolher = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            escolher.addCategory(Intent.CATEGORY_OPENABLE);
            escolher.setType("video/*");
            escolher.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(escolher, REQ_VIDEO);
        }
    }

    @Override
    protected void onActivityResult(int req, int resultado, Intent dados) {
        super.onActivityResult(req, resultado, dados);
        if (req == REQ_ANEXO) {
            if (resultado == RESULT_OK && dados != null) entregarAnexo(dados);
        } else if (req == REQ_TELA) {
            if (resultado == RESULT_OK && dados != null) {
                Intent servico = new Intent(this, TelaService.class);
                servico.setAction(TelaService.ACAO_INICIAR);
                servico.putExtra("codigo", resultado);
                servico.putExtra("dados", dados);
                iniciarServico(servico);
                Toast.makeText(this, "Kai está vendo tua tela ao vivo.",
                        Toast.LENGTH_LONG).show();
            }
        } else if (req == REQ_VIDEO) {
            if (resultado == RESULT_OK && dados != null && dados.getData() != null) {
                Uri uri = dados.getData();
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignorado) { }
                Intent servico = new Intent(this, OverlayService.class);
                servico.setAction(OverlayService.ACAO_PLAYER);
                servico.putExtra(OverlayService.EXTRA_URI, uri.toString());
                servico.putExtra(OverlayService.EXTRA_POSICAO, 0);
                iniciarServico(servico);
                moveTaskToBack(true); // volta para onde estava; o playerzinho fica boiando
            }
        } else if (req == REQ_ARQUIVO_WEB && retornoArquivoWeb != null) {
            Uri[] uris = null;
            if (resultado == RESULT_OK && dados != null && dados.getData() != null) {
                uris = new Uri[]{dados.getData()};
            }
            retornoArquivoWeb.onReceiveValue(uris);
            retornoArquivoWeb = null;
        }
    }

    /** Dentro do KORVIL: clicar na bolinha do Kai abre o mesmo mini chat do index
     *  do index unico (com as APIs já configuradas) e já ativa a bolinha em segundo plano. */
    private void ativarTelinhaDoKai() {
        telinhaAtivada = true;
        if (!Settings.canDrawOverlays(this)) ligarBolhaDoSistema();
        else Toast.makeText(this,
                "Kai do KORVIL ativado: ao sair do KORVIL, a bolinha dele fica flutuando.",
                Toast.LENGTH_LONG).show();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        BotaoMestre.continuarSeAtiva(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarBarrasDoSistema();
        emPrimeiroPlano = true;
        BotaoMestre.ativarAutomaticoUmaVez(this); // V107 ativa tudo sozinho, sem restaurar/resetar
        BotaoMestre.continuarSeAtiva(this); // V102 cascata do botao mestre
        // V109: fechar e abrir confere atualizacao de novo (sem cache).
        long agoraMs = System.currentTimeMillis();
        if (agoraMs - ultimaConferenciaMs > 60000) {
            ultimaConferenciaMs = agoraMs;
            Atualizador.verificar(this);
        }
        // v40: index normal do app, sem bordas neon dentro dele.
        BordasNeon.entrarNoApp(this);
        // Abrir o KORVIL religa o Kai (depois de desligar no X).
        getSharedPreferences("korvil", MODE_PRIVATE).edit()
                .putBoolean("bolinha_auto", true)
                .putBoolean("escuta_kai", true).apply();
        // V124 widget Evolucoes na tela inicial nativa (fora do
        // index): se nao estiver fixado, pede 1x nesta versao; o
        // Android mostra a confirmacao e ele confirma. Se ja
        // estiver na tela inicial, nao pede nada.
        KaiWidgetProvider.pedirWidget(this);
        if (pediuPermissaoBolha && Settings.canDrawOverlays(this)) {
            pediuPermissaoBolha = false;
            ligarBolhaDoSistema();
        }
        if (web != null) {
            web.onResume();
            web.requestFocus(); // V167: foco volta para o controle remoto
            if (jaAbriu && web.getUrl() == null) {
                // V121: nao recarrega o index inteiro a cada volta
                // (travava o app/celular); so carrega se estiver vazio.
                // Atualizacao nova entra pelo Atualizador, sem cache.
                tentouReserva = false;
                web.loadUrl(MENU3D_URL + "?t=" + System.currentTimeMillis());
            }
            jaAbriu = true;
            web.invalidate();
            web.requestLayout();
        }
        if (abrirChatPendente) chamarKaiNoIndex();
        // V112: diagonal recem-chamada nao e apagada pelo onResume.
        if (System.currentTimeMillis() - assistenteChamadoEm > 4000) {
            Intent servico = new Intent(this, OverlayService.class);
            servico.setAction(OverlayService.ACAO_OCULTAR);
            iniciarServico(servico);
        }
        {
            // Rearma a escuta do nome "Kai" toda vez que volta ao app.
            servicoVoz(OverlayService.ACAO_VOZ);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        emPrimeiroPlano = false;
        if (web != null) web.onPause(); // V121: pausa animacao fora da tela
        // v40: saiu do index -> bolinha flutuante + 4 bordas neon fora.
        BordasNeon.sairDoApp(this);
        // Saiu do app: a bolinha do Kai aparece fora automaticamente,
        // sem precisar clicar no Kai antes.
        telinhaAtivada = true;
        if (Settings.canDrawOverlays(this)
                && Automacoes.ajuste(this, "bolinha_auto", true)) {
            Intent servico = new Intent(this, OverlayService.class);
            servico.setAction(OverlayService.ACAO_BOLHA);
            iniciarServico(servico);
        }
    }

    private void ligarBolhaDoSistema() {
        if (Settings.canDrawOverlays(this)) {
            Intent servico = new Intent(this, OverlayService.class);
            servico.setAction(OverlayService.ACAO_BOLHA);
            iniciarServico(servico);
            Toast.makeText(this,
                    "Kai ligado: fora do KORVIL, toque na bolinha para abrir o mesmo mini chat do Kai.",
                    Toast.LENGTH_LONG).show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("K-A.I flutuante")
                    .setMessage("Para o Kai boiar por cima dos outros apps, o Android pede a permissão "
                            + "\"exibir sobre outros apps\" para o Kai.")
                    .setPositiveButton("Permitir", (d, w) -> {
                        pediuPermissaoBolha = true;
                        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    })
                    .setNegativeButton("Agora não", null)
                    .show();
        }
    }

    /** Primeiro uso (migração única v17 -> v18): configurações padrão
     *  já ligadas e ativação guiada das permissões em sequência.
     *  O Android exige o toque dele em cada permissão especial. */
    private boolean oferecerAtivacaoGuiada() {
        android.content.SharedPreferences prefs =
                getSharedPreferences("korvil", MODE_PRIVATE);
        if (prefs.getBoolean("restauracaoGuiadaV18", false)) return false;
        android.content.SharedPreferences.Editor ed = prefs.edit();
        String[] padroes = {"atualizacao_auto", "bolinha_auto",
                "escuta_kai", "bip_kai", "evolucao_3min",
                "evolucao_voz_hora", "vigia_inteligente"};
        for (String chave : padroes) {
            if (!prefs.contains(chave)) ed.putBoolean(chave, true);
        }
        ed.putBoolean("restauracaoGuiadaV18", true).apply();
        new AlertDialog.Builder(this)
                .setTitle("Ativar o KORVIL")
                .setMessage("Bem-vindo à v19, Criador. Tuas configurações "
                        + "padrão já estão ligadas e, daqui pra frente, "
                        + "toda versão nova atualiza sozinha por cima, "
                        + "sem desinstalar. Só nesta primeira vez o "
                        + "Android pede teu toque em cada permissão "
                        + "especial: toca em Liberar em sequência e vai "
                        + "confirmando uma por uma, sem caçar nada.")
                .setPositiveButton("Liberar em sequência", (d, w) ->
                        startActivity(new Intent(this,
                                PermissoesActivity.class)))
                .setNegativeButton("Depois (botão ⚙ K-A.I)", null)
                .show();
        return true;
    }

    /** Uma vez por versão: oferece deixar o Kai como assistente primário
     *  do celular (ele confirma na tela oficial do Android). */
    private void oferecerAssistentePrimario() {
        if (Build.VERSION.SDK_INT < 29) return;
        try {
            android.app.role.RoleManager rm =
                    (android.app.role.RoleManager) getSystemService(ROLE_SERVICE);
            if (rm == null || !rm.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)
                    || rm.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT)) return;
            android.content.SharedPreferences prefs =
                    getSharedPreferences("korvil", MODE_PRIVATE);
            if (prefs.getBoolean("assistentePedidoV20", false)) return;
            prefs.edit().putBoolean("assistentePedidoV20", true).apply();
            new AlertDialog.Builder(this)
                    .setTitle("K-A.I assistente principal")
                    .setMessage("Quer deixar o Kai como o assistente principal do celular, "
                            + "no lugar do assistente de hoje? Aí arrastar na diagonal da "
                            + "ponta para o meio e falar \"Kai\" faz ele aparecer. "
                            + "Você confirma uma vez na tela do Android.")
                    .setPositiveButton("Escolher o K-A.I", (d, w) -> {
                        try {
                            startActivity(rm.createRequestRoleIntent(
                                    android.app.role.RoleManager.ROLE_ASSISTANT));
                        } catch (Exception e) {
                            Toast.makeText(this, "Abre Configurações > Aplicativos > "
                                    + "Aplicativos padrão > Assistente digital e escolhe o Kai.",
                                    Toast.LENGTH_LONG).show();
                        }
                    })
                    .setNegativeButton("Agora não", null)
                    .setNeutralButton("Permissões do K-A.I", (d, w) ->
                            startActivity(new Intent(this,
                                    PermissoesActivity.class)))
                    .show();
        } catch (Exception ignorado) { }
    }

    private void iniciarServico(Intent i) {
        try { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i); } catch (Exception ignorado) { }
    }


    /** Arrastar a bolha de dentro do app para qualquer lugar; solta grudando na borda mais perto. */
    private void tornarArrastavel(final View v, final FrameLayout.LayoutParams lp,
                                  final FrameLayout raiz) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy, x0, y0;
            boolean moveu;
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dx = e.getRawX() - view.getX();
                        dy = e.getRawY() - view.getY();
                        x0 = e.getRawX(); y0 = e.getRawY(); moveu = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getRawX() - x0) + Math.abs(e.getRawY() - y0) > 12) moveu = true;
                        if (moveu) {
                            lp.gravity = Gravity.TOP | Gravity.START;
                            lp.leftMargin = clamp((int) (e.getRawX() - dx), 0,
                                    raiz.getWidth() - view.getWidth());
                            lp.topMargin = clamp((int) (e.getRawY() - dy), 0,
                                    raiz.getHeight() - view.getHeight());
                            lp.rightMargin = 0; lp.bottomMargin = 0;
                            view.setLayoutParams(lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moveu) view.performClick();
                        else {
                            int meio = raiz.getWidth() / 2;
                            lp.leftMargin = (lp.leftMargin + view.getWidth() / 2 < meio)
                                    ? Ui.dp(MainActivity.this, 10)
                                    : raiz.getWidth() - view.getWidth() - Ui.dp(MainActivity.this, 10);
                            view.setLayoutParams(lp);
                        }
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** V94: nunca fullscreen imersivo. Barras do sistema sempre
     *  visiveis; gesto nativo de baixo p/ cima minimiza e mostra
     *  home/recents reais. */
    private void mostrarBarrasDoSistema() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                getWindow().setDecorFitsSystemWindows(true);
                android.view.WindowInsetsController ctrl =
                        getWindow().getInsetsController();
                if (ctrl != null) {
                    ctrl.show(android.view.WindowInsets.Type.statusBars()
                            | android.view.WindowInsets.Type.navigationBars());
                }
            }
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_VISIBLE);
            getWindow().clearFlags(
                    android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        } catch (Exception ignorado) { }
    }

    @Override
    public void onBackPressed() {
        // V94: voltar na raiz MINIMIZA (moveTaskToBack), nao fecha a
        // tarefa: o app continua no segundo plano/recents real.
        if (web != null && web.canGoBack()) web.goBack();
        else moveTaskToBack(true);
    }

    private void entregarAnexo(Intent dados) {
        new Thread(() -> {
            try {
                String nome = "arquivo"; String tipo = "application/octet-stream";
                String conteudo = "";
                Uri uri = dados.getData();
                if (dados.getClipData() != null && dados.getClipData().getItemCount() > 0)
                    uri = dados.getClipData().getItemAt(0).getUri();
                if (uri != null) {
                    tipo = getContentResolver().getType(uri);
                    if (tipo == null) tipo = "application/octet-stream";
                    try (android.database.Cursor c = getContentResolver()
                            .query(uri, null, null, null, null)) {
                        if (c != null && c.moveToFirst()) {
                            int idx = c.getColumnIndex(
                                    android.provider.OpenableColumns.DISPLAY_NAME);
                            if (idx >= 0) nome = c.getString(idx);
                        }
                    }
                    java.io.InputStream entrada = getContentResolver().openInputStream(uri);
                    java.io.ByteArrayOutputStream saida = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[8192]; int lidos; long total = 0;
                    while ((lidos = entrada.read(buf)) > 0) {
                        total += lidos;
                        if (total > 8 * 1024 * 1024) break;
                        saida.write(buf, 0, lidos);
                    }
                    entrada.close();
                    if (tipo.startsWith("text/") || nome.matches(
                            "(?i).*\\.(txt|md|html|js|css|json|csv)$")) {
                        conteudo = new String(saida.toByteArray(), "UTF-8");
                    } else {
                        conteudo = "data:" + tipo + ";base64," + android.util.Base64
                                .encodeToString(saida.toByteArray(),
                                        android.util.Base64.NO_WRAP);
                    }
                } else if (dados.getExtras() != null
                        && dados.getExtras().get("data") instanceof android.graphics.Bitmap) {
                    android.graphics.Bitmap bmp =
                            (android.graphics.Bitmap) dados.getExtras().get("data");
                    java.io.ByteArrayOutputStream saida = new java.io.ByteArrayOutputStream();
                    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, saida);
                    nome = "foto-da-camera.jpg"; tipo = "image/jpeg";
                    conteudo = "data:image/jpeg;base64," + android.util.Base64
                            .encodeToString(saida.toByteArray(), android.util.Base64.NO_WRAP);
                }
                String js = "window.__korvilAnexo&&window.__korvilAnexo('"
                        + nome.replace("\\", "\\\\").replace("'", "\\'") + "','"
                        + tipo + "','" + conteudo.replace("\\", "\\\\")
                                .replace("'", "\\'").replace("\n", "\\n") + "')";
                runOnUiThread(() -> {
                    web.evaluateJavascript(js, null);
                    if (TelaService.webTelinha != null)
                        TelaService.webTelinha.evaluateJavascript(js, null);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Não consegui importar esse arquivo.", Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
