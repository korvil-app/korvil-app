package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.VideoView;

/**
 * Player em tela cheia com Picture-in-Picture NATIVO do Android:
 * ao sair do app (ou tocar em PiP), o vídeo vira a janelinha do sistema
 * no canto da tela, arrastável por cima de outros apps.
 */
public class PlayerActivity extends Activity {
    private VideoView video;
    private LinearLayout botoes;
    private String uri;
    private int posicaoInicial;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        uri = getIntent().getStringExtra(OverlayService.EXTRA_URI);
        posicaoInicial = getIntent().getIntExtra(OverlayService.EXTRA_POSICAO, 0);

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF000000);
        video = new VideoView(this);
        raiz.addView(video, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        botoes = new LinearLayout(this);
        botoes.setOrientation(LinearLayout.HORIZONTAL);
        botoes.setGravity(Gravity.CENTER);
        Button btnPip = Ui.botao(this, "PiP nativo");
        Button btnBolha = Ui.botao(this, "Voltar para a bolha");
        Button btnFechar = Ui.botao(this, "Fechar");
        botoes.addView(btnPip);
        botoes.addView(btnBolha);
        botoes.addView(btnFechar);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        lp.bottomMargin = Ui.dp(this, 24);
        raiz.addView(botoes, lp);
        setContentView(raiz);

        if (uri != null) {
            video.setVideoURI(Uri.parse(uri));
            video.setOnPreparedListener(mp -> {
                if (posicaoInicial > 0) video.seekTo(posicaoInicial);
                video.start();
            });
        }

        btnPip.setOnClickListener(v -> entrarPip());
        btnBolha.setOnClickListener(v -> {
            Intent i = new Intent(this, OverlayService.class);
            i.setAction(OverlayService.ACAO_PLAYER);
            i.putExtra(OverlayService.EXTRA_URI, uri);
            i.putExtra(OverlayService.EXTRA_POSICAO, video.getCurrentPosition());
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
            finish();
        });
        btnFechar.setOnClickListener(v -> finish());
    }

    private void entrarPip() {
        if (Build.VERSION.SDK_INT >= 26) {
            PictureInPictureParams params = new PictureInPictureParams.Builder()
                    .setAspectRatio(new Rational(16, 9))
                    .build();
            enterPictureInPictureMode(params);
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (video != null && video.isPlaying()) entrarPip();
    }

    @Override
    public void onPictureInPictureModeChanged(boolean emPip, Configuration nova) {
        super.onPictureInPictureModeChanged(emPip, nova);
        botoes.setVisibility(emPip ? View.GONE : View.VISIBLE);
    }
}
