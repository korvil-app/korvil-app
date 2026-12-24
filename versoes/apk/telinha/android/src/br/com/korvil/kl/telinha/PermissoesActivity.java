package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Permissões do Kai: libera cada uma uma vez, aqui, com instrução curta.
 * Depois disso ele executa os comandos de voz sem tocar na tela.
 */
public class PermissoesActivity extends Activity {
    private LinearLayout lista;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackgroundColor(Ui.PRETO);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 20), Ui.dp(this, 24),
                Ui.dp(this, 20), Ui.dp(this, 24));
        rolagem.addView(lista);
        setContentView(rolagem);
    }

    @Override
    protected void onResume() {
        super.onResume();
        montar();
    }

    private void montar() {
        lista.removeAllViews();
        TextView titulo = new TextView(this);
        titulo.setText("Permissões do Kai");
        titulo.setTextColor(0xFFFFFFFF);
        titulo.setTextSize(24);
        lista.addView(titulo);
        TextView ajuda = new TextView(this);
        ajuda.setText("Libera cada uma uma vez, Criador. Depois o Kai "
                + "executa os comandos de voz sem você tocar na tela.");
        ajuda.setTextColor(Ui.PRATA);
        ajuda.setTextSize(15);
        ajuda.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 18));
        lista.addView(ajuda);

        item("Acessibilidade do Kai", acessibilidadeLigada(),
                "Para ligar/desligar Wi-Fi, Bluetooth, dados móveis, modo "
                + "avião, localização, NFC, ponto de acesso e economia de "
                + "bateria pelo painel de cima. Na tela que abrir: "
                + "Aplicativos instalados > Kai > ativar.",
                () -> abrir(Settings.ACTION_ACCESSIBILITY_SETTINGS));

        item("Assistente primário (Kai)", assistentePrimario(),
                "Para falar \"Kai\" ou arrastar da diagonal para o meio e "
                + "ele aparecer, no lugar do Gemini.",
                this::pedirAssistente);

        item("Exibir sobre outros apps",
                Settings.canDrawOverlays(this),
                "Para a bolinha e o chat do Kai flutuarem em segundo plano.",
                () -> abrirPacote(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));

        item("Microfone",
                checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED,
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

        if (Build.VERSION.SDK_INT >= 33) {
            item("Notificações",
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                            == android.content.pm.PackageManager.PERMISSION_GRANTED,
                    "Para o aviso fixo do Kai ligado em segundo plano.",
                    () -> requestPermissions(new String[]{
                            android.Manifest.permission.POST_NOTIFICATIONS}, 62));
        }

        Button voltar = Ui.botao(this, "Voltar para o KORVIL");
        voltar.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 22);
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

    private boolean acessibilidadeLigada() {
        if (KaiAcessibilidadeService.instancia != null) return true;
        String ligados = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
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
        new AlertDialog.Builder(this)
                .setTitle("Kai assistente primário")
                .setMessage("Abre Configurações > Aplicativos > Aplicativos "
                        + "padrão > Assistente digital e escolhe o Kai.")
                .setPositiveButton("Beleza", null)
                .show();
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
