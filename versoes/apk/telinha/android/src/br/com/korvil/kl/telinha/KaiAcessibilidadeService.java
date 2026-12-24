package br.com.korvil.kl.telinha;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.List;
import java.util.function.Consumer;

/**
 * Acessibilidade do Kai: executa comandos de voz sem ele tocar na tela.
 * Para os botões do menu de cima (Wi-Fi, Bluetooth, dados móveis, modo
 * avião, localização, NFC, ponto de acesso, economia de bateria), abre o
 * painel rápido e clica no botão certo pelo texto/descrição, conferindo
 * o estado antes/depois quando o Android mostra.
 * Ele libera uma vez em Configurações > Acessibilidade > Kai.
 */
public class KaiAcessibilidadeService extends AccessibilityService {
    static volatile KaiAcessibilidadeService instancia;

    @Override
    protected void onServiceConnected() {
        instancia = this;
    }

    private String ultimoApp = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent evento) {
        if (evento == null || evento.getEventType()
                != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pacote = evento.getPackageName();
        if (pacote == null) return;
        String app = pacote.toString();
        if (app.equals(ultimoApp) || app.equals(getPackageName())) return;
        ultimoApp = app;
        Automacoes.disparar(this, "app aberto", app);
        // Modo foco automático: app da lista dele -> não perturbe.
        if (Automacoes.ajuste(this, "modo_foco", false)) {
            String lista = Automacoes.prefs(this)
                    .getString("foco_apps", "");
            if (lista != null && !lista.trim().isEmpty()) {
                for (String nome : lista.split(",")) {
                    if (app.toLowerCase(java.util.Locale.ROOT)
                            .contains(nome.trim().toLowerCase(
                                    java.util.Locale.ROOT))) {
                        Automacoes.executar(this, "nao perturbe ligar", "");
                        break;
                    }
                }
            }
        }
    }

    /** Texto visível da tela atual (tradutor/resumo falado de tela). */
    static String textoDaTela() {
        KaiAcessibilidadeService s = instancia;
        if (s == null) {
            return "(acessibilidade do K-A.I desligada: libera nas "
                    + "permissões para ele ler a tela)";
        }
        StringBuilder sb = new StringBuilder();
        try {
            java.util.List<AccessibilityWindowInfo> janelas = s.getWindows();
            if (janelas != null) {
                for (AccessibilityWindowInfo janela : janelas) {
                    coletarTexto(janela.getRoot(), sb, 0);
                    if (sb.length() > 4000) break;
                }
            }
        } catch (Exception ignorado) { }
        String texto = sb.toString().trim();
        return texto.isEmpty() ? "(nenhum texto visível nesta tela)"
                : texto.substring(0, Math.min(4000, texto.length()));
    }

    private static void coletarTexto(AccessibilityNodeInfo no,
                                     StringBuilder sb, int nivel) {
        if (no == null || nivel > 12 || sb.length() > 4000) return;
        CharSequence texto = no.getText();
        if (texto == null) texto = no.getContentDescription();
        if (texto != null && texto.length() > 0) {
            sb.append(texto).append("\n");
        }
        for (int i = 0; i < no.getChildCount(); i++) {
            coletarTexto(no.getChild(i), sb, nivel + 1);
        }
    }

    @Override
    public void onInterrupt() { }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        instancia = null;
        return super.onUnbind(intent);
    }

    /** Liga/desliga um botão do painel rápido pelo nome. */
    void alternarPainel(String nomeFalado, String[] rotulos, boolean ligar,
                        Consumer<String> falar) {
        boolean abriu = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
        if (!abriu) {
            falar.accept("Não consegui abrir o painel de cima, Criador.");
            return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(
                () -> procurarEClicar(nomeFalado, rotulos, ligar, falar, 0), 1100);
    }

    private void procurarEClicar(String nomeFalado, String[] rotulos,
                                 boolean ligar, Consumer<String> falar,
                                 int tentativa) {
        AccessibilityNodeInfo no = acharNo(rotulos);
        if (no == null) {
            // Wi-Fi/dados podem estar dentro do botão "Internet".
            if (tentativa == 0 && (nomeFalado.contains("Wi-Fi")
                    || nomeFalado.contains("dados"))) {
                AccessibilityNodeInfo internet = acharNo(
                        new String[]{"internet"});
                if (internet != null && clicar(internet)) {
                    new Handler(Looper.getMainLooper()).postDelayed(
                            () -> procurarEClicar(nomeFalado, rotulos, ligar,
                                    falar, 1), 1100);
                    return;
                }
            }
            fecharPainel();
            falar.accept("Não achei o botão " + nomeFalado
                    + " no painel de cima, Criador. Ele pode não estar "
                    + "nos atalhos de cima.");
            return;
        }
        Boolean estado = estadoDoNo(no);
        if (estado != null && estado == ligar) {
            fecharPainel();
            falar.accept(nomeFalado + " já estava "
                    + (ligar ? "ligado" : "desligado") + ", Criador.");
            return;
        }
        android.graphics.Rect limites = new android.graphics.Rect();
        no.getBoundsInScreen(limites);
        AnimacaoKai.destacar(this, limites);
        AnimacaoKai.voarAte(this, limites, false, () -> {
            if (!clicar(no)) {
                fecharPainel();
                falar.accept("Achei o botão " + nomeFalado
                        + ", mas não consegui clicar nele, Criador.");
            }
        }, null);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            AccessibilityNodeInfo depois = acharNo(rotulos);
            Boolean novo = depois != null ? estadoDoNo(depois) : null;
            fecharPainel();
            if (novo != null) {
                falar.accept(nomeFalado + " "
                        + (novo ? "ligado" : "desligado") + ", Criador.");
            } else {
                falar.accept("Apertei o botão " + nomeFalado
                        + " pra " + (ligar ? "ligar" : "desligar")
                        + ", Criador.");
            }
        }, 1900);
    }

    private void fecharPainel() {
        performGlobalAction(GLOBAL_ACTION_BACK);
    }

    private AccessibilityNodeInfo acharNo(String[] rotulos) {
        try {
            List<AccessibilityWindowInfo> janelas = getWindows();
            if (janelas != null) {
                for (AccessibilityWindowInfo janela : janelas) {
                    AccessibilityNodeInfo raiz = janela.getRoot();
                    AccessibilityNodeInfo achado = buscar(raiz, rotulos);
                    if (achado != null) return achado;
                }
            }
            return buscar(getRootInActiveWindow(), rotulos);
        } catch (Exception e) {
            return null;
        }
    }

    private AccessibilityNodeInfo buscar(AccessibilityNodeInfo no,
                                         String[] rotulos) {
        if (no == null) return null;
        String texto = ComandosKai.normalizar(
                (no.getText() != null ? no.getText().toString() : "")
                + " " + (no.getContentDescription() != null
                        ? no.getContentDescription().toString() : ""));
        for (String rotulo : rotulos) {
            if (!texto.isEmpty()
                    && texto.contains(ComandosKai.normalizar(rotulo))) {
                return no;
            }
        }
        for (int i = 0; i < no.getChildCount(); i++) {
            AccessibilityNodeInfo achado = buscar(no.getChild(i), rotulos);
            if (achado != null) return achado;
        }
        return null;
    }

    private Boolean estadoDoNo(AccessibilityNodeInfo no) {
        AccessibilityNodeInfo atual = no;
        for (int i = 0; i < 4 && atual != null; i++) {
            if (atual.isCheckable()) return atual.isChecked();
            String desc = ComandosKai.normalizar(
                    (atual.getText() != null ? atual.getText().toString() : "")
                    + " " + (atual.getContentDescription() != null
                            ? atual.getContentDescription().toString() : ""));
            if (desc.contains("desligado") || desc.contains("desativado")
                    || desc.contains(", off") || desc.endsWith(" off")) {
                return Boolean.FALSE;
            }
            if (desc.contains("ligado") || desc.contains("ativado")
                    || desc.contains(", on") || desc.endsWith(" on")) {
                return Boolean.TRUE;
            }
            atual = atual.getParent();
        }
        return null;
    }

    private boolean clicar(AccessibilityNodeInfo no) {
        AccessibilityNodeInfo atual = no;
        for (int i = 0; i < 5 && atual != null; i++) {
            if (atual.isClickable()) {
                return atual.performAction(
                        AccessibilityNodeInfo.ACTION_CLICK);
            }
            atual = atual.getParent();
        }
        return no.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    // ---------- comandos na tela, em qualquer aplicativo ----------
    void clicarTexto(String rotulo, Consumer<String> falar) {
        AccessibilityNodeInfo no = acharNo(new String[]{rotulo});
        if (no == null) {
            falar.accept("Não achei \"" + rotulo + "\" na tela, Criador.");
            return;
        }
        android.graphics.Rect limites = new android.graphics.Rect();
        no.getBoundsInScreen(limites);
        AnimacaoKai.destacar(this, limites);
        AnimacaoKai.voarAte(this, limites, false, () -> {
            boolean ok = clicar(no);
            falar.accept(ok ? "Cliquei em " + rotulo + ", Criador."
                    : "Achei " + rotulo + ", mas não consegui clicar, Criador.");
        }, null);
    }

    void rolar(boolean paraBaixo, Consumer<String> falar) {
        android.graphics.Point tela = new android.graphics.Point();
        android.view.WindowManager wm = (android.view.WindowManager)
                getSystemService(WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealSize(tela);
        int x = tela.x / 2;
        int deY = paraBaixo ? (int) (tela.y * 0.75) : (int) (tela.y * 0.3);
        int paraY = paraBaixo ? (int) (tela.y * 0.3) : (int) (tela.y * 0.75);
        gesto(x, deY, x, paraY, 450, () ->
                falar.accept("Rolei pra " + (paraBaixo ? "baixo" : "cima")
                        + ", Criador."));
    }

    void digitar(String texto, Consumer<String> falar) {
        AccessibilityNodeInfo foco = null;
        try {
            foco = getRootInActiveWindow() != null
                    ? getRootInActiveWindow().findFocus(
                            AccessibilityNodeInfo.FOCUS_INPUT) : null;
        } catch (Exception ignorado) { }
        if (foco != null && foco.isEditable()) {
            android.os.Bundle args = new android.os.Bundle();
            args.putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    texto);
            if (foco.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                falar.accept("Digitei, Criador.");
                return;
            }
        }
        android.content.ClipboardManager clip =
                (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
        if (clip != null) {
            clip.setPrimaryClip(android.content.ClipData
                    .newPlainText("Kai", texto));
        }
        if (foco != null && foco.performAction(
                AccessibilityNodeInfo.ACTION_PASTE)) {
            falar.accept("Digitei, Criador.");
        } else {
            falar.accept("Copiei o texto, Criador. Toca no campo e cola, "
                    + "ou me pede de novo com o campo aberto.");
        }
    }

    /** Arrastar segurando com as garras: pressiona e move na direção. */
    void arrastarTexto(String rotulo, String direcao,
                       Consumer<String> falar) {
        AccessibilityNodeInfo no = acharNo(new String[]{rotulo});
        if (no == null) {
            falar.accept("Não achei \"" + rotulo + "\" na tela, Criador.");
            return;
        }
        android.graphics.Rect limites = new android.graphics.Rect();
        no.getBoundsInScreen(limites);
        AnimacaoKai.destacar(this, limites);
        AnimacaoKai.voarAte(this, limites, true, () -> {
            int deX = limites.centerX();
            int deY = limites.centerY();
            int passo = 320;
            int paraX = deX, paraY = deY;
            if (direcao.contains("direita")) paraX = deX + passo;
            else if (direcao.contains("esquerda")) paraX = deX - passo;
            else if (direcao.contains("cima")) paraY = deY - passo;
            else paraY = deY + passo;
            gestoSegurando(deX, deY, paraX, paraY, () ->
                    falar.accept("Arrastei " + rotulo + ", Criador."));
        }, null);
    }

    private void gesto(int deX, int deY, int paraX, int paraY, long duracao,
                       Runnable fim) {
        android.graphics.Path caminho = new android.graphics.Path();
        caminho.moveTo(deX, deY);
        caminho.lineTo(paraX, paraY);
        dispatchGesture(new android.accessibilityservice.GestureDescription
                .Builder().addStroke(new android.accessibilityservice
                        .GestureDescription.StrokeDescription(
                                caminho, 0, duracao)).build(),
                new GestureResultCallback() {
                    @Override public void onCompleted(
                            android.accessibilityservice.GestureDescription g) {
                        fim.run();
                    }
                    @Override public void onCancelled(
                            android.accessibilityservice.GestureDescription g) {
                        fim.run();
                    }
                }, null);
    }

    private void gestoSegurando(int deX, int deY, int paraX, int paraY,
                                Runnable fim) {
        android.graphics.Path caminho = new android.graphics.Path();
        caminho.moveTo(deX, deY);
        caminho.lineTo(deX, deY);
        caminho.lineTo(paraX, paraY);
        dispatchGesture(new android.accessibilityservice.GestureDescription
                .Builder().addStroke(new android.accessibilityservice
                        .GestureDescription.StrokeDescription(
                                caminho, 0, 1400)).build(),
                new GestureResultCallback() {
                    @Override public void onCompleted(
                            android.accessibilityservice.GestureDescription g) {
                        fim.run();
                    }
                    @Override public void onCancelled(
                            android.accessibilityservice.GestureDescription g) {
                        fim.run();
                    }
                }, null);
    }
}
