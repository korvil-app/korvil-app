package br.com.korvil.kl.telinha;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.speech.tts.TextToSpeech;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.MediaStore;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * V160: camera do K-O.R dentro do aplicativo KORVIL (sem aplicativo
 * separado). Abre ja na interface do K-O.R (borda, icone, botoes e
 * funcoes dele) usando a camera nativa do aparelho (Camera2):
 * trocar frente/tras, foto e video salvando no aparelho, deteccao de
 * rosto quando o aparelho oferece (STATISTICS_FACE_DETECT_MODE).
 * Aparece como opcao de camera padrao onde o Android permite, pelos
 * intent-filters IMAGE_CAPTURE / IMAGE_CAPTURE_SECURE / VIDEO_CAPTURE
 * / STILL_IMAGE_CAMERA no manifesto. Limite honesto: quem escolhe o
 * padrao e o Android/o dono nas configuracoes; nenhum aplicativo
 * troca o padrao sozinho.
 */
public class KorCameraActivity extends Activity {
    private static final int REQ_CAMERA = 1601;
    private TextureView previa;
    private TextView info;
    private CameraDevice camera;
    private CameraCaptureSession sessao;
    private ImageReader leitorFoto;
    private MediaRecorder gravador;
    private File arquivoVideo;
    private boolean gravando;
    private boolean frente;
    private String idCamera;
    private HandlerThread fio;
    private Handler agenda;
    private boolean faceDetect;
    private TextView hud;
    private ImageView iconeKor;
    private LinearLayout railIas;
    private LinearLayout camsCaixa;
    private Button bordinhaChamada;
    private String idForcado;
    private TextView mira;
    private TextView scannerCaixa;
    // V161: resumo holografico, detalhe/miniatura, analise e sensores.
    private TextView resumo161;
    private ImageView detalhe161;
    private TextView detalheTexto161;
    private TextToSpeech voz161;
    private SensorManager sensores161;
    private SensorEventListener ouvinteSensor161;
    private double ultimaMagnitude161 = 9.8;
    private float ultimaArea161;
    private float ultimaLargura161;
    private int ultimosRostos161;
    private boolean zoomSeguindo161;
    private final android.os.Handler relogio161 =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable analise161 = new Runnable() {
        @Override public void run() {
            analisarQuadro161();
            relogio161.postDelayed(this, 2500);
        }
    };

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF02141D);
        raiz.setPadding(0, 0, 0, 0); // V162: so a visao da camera, tela cheia
        previa = new TextureView(this);
        raiz.addView(previa, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout topo = new LinearLayout(this);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icone = new ImageView(this);
        icone.setImageResource(R.drawable.ia_kor);
        topo.addView(icone, new LinearLayout.LayoutParams(
                Ui.dp(this, 30), Ui.dp(this, 30)));
        TextView titulo = new TextView(this);
        titulo.setText(" K-O.R — câmera dele");
        titulo.setTextColor(0xFF22C8F2);
        titulo.setTextSize(17);
        titulo.setTypeface(null, android.graphics.Typeface.BOLD);
        topo.addView(titulo);
        FrameLayout.LayoutParams lpTopo = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpTopo.gravity = Gravity.TOP | Gravity.START;
        raiz.addView(topo, lpTopo);
        info = new TextView(this);
        info.setTextColor(0xFFBFEFFF);
        info.setTextSize(12);
        FrameLayout.LayoutParams lpInfo = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpInfo.gravity = Gravity.TOP | Gravity.END;
        raiz.addView(info, lpInfo);
        LinearLayout botoes = new LinearLayout(this);
        botoes.setOrientation(LinearLayout.HORIZONTAL);
        botoes.setGravity(Gravity.CENTER);
        botoes.addView(botao("📸 Foto", v -> tirarFoto()));
        botoes.addView(botao("🎥 Vídeo", v -> alternarVideo()));
        botoes.addView(botao("🔄 Frente/trás", v -> trocarLente()));
        botoes.addView(botao("Fechar", v -> finish()));
        LinearLayout botoes2 = new LinearLayout(this);
        botoes2.setOrientation(LinearLayout.HORIZONTAL);
        botoes2.setGravity(Gravity.CENTER);
        botoes2.addView(botao("🔤 Ler", v -> lerTextoCodigo161()));
        botoes2.addView(botao("🗣 Descrever", v -> descrever161()));
        botoes2.addView(botao("📏 Medir", v -> medir161()));
        botoes2.addView(botao("🔎 Zoom", v -> zoom161()));
        botoes2.addView(botao("▸ Resumo", v -> alternarResumo161()));
        FrameLayout.LayoutParams lpB2 = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpB2.gravity = Gravity.BOTTOM;
        lpB2.bottomMargin = Ui.dp(this, 52);
        raiz.addView(botoes2, lpB2);
        FrameLayout.LayoutParams lpB = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpB.gravity = Gravity.BOTTOM;
        raiz.addView(botoes, lpB);
        // V160: barra das IAs a esquerda, escondível pela setinha.
        railIas = new LinearLayout(this);
        railIas.setOrientation(LinearLayout.VERTICAL);
        railIas.setVisibility(android.view.View.GONE);
        android.widget.ScrollView rolagemRail =
                new android.widget.ScrollView(this);
        rolagemRail.addView(railIas);
        FrameLayout.LayoutParams lpRail = new FrameLayout.LayoutParams(
                Ui.dp(this, 64), FrameLayout.LayoutParams.MATCH_PARENT);
        lpRail.gravity = Gravity.START;
        lpRail.topMargin = Ui.dp(this, 44);
        lpRail.bottomMargin = Ui.dp(this, 64);
        raiz.addView(rolagemRail, lpRail);
        for (IasNativas.Ia ia : IasNativas.TODAS) {
            Button b = new Button(this);
            b.setText(ia.nome);
            b.setTextSize(8);
            b.setTextColor(0xFFBFEFFF);
            b.setBackgroundColor(0xCC02141D);
            try {
                android.graphics.drawable.Drawable d =
                        getDrawable(ia.icone);
                if (d != null) {
                    d.setBounds(0, 0, Ui.dp(this, 24), Ui.dp(this, 24));
                    b.setCompoundDrawables(null, d, null, null);
                }
            } catch (Exception ignorado) { }
            final String nomeIa = ia.nome;
            b.setOnClickListener(v -> startActivity(
                    IasNativas.intentAbrir(this, nomeIa)));
            railIas.addView(b);
        }
        Button seta = botao("›", v -> {
            boolean mostrar = railIas.getVisibility()
                    != android.view.View.VISIBLE;
            railIas.setVisibility(mostrar
                    ? android.view.View.VISIBLE
                    : android.view.View.GONE);
            ((Button) v).setText(mostrar ? "‹" : "›");
        });
        FrameLayout.LayoutParams lpSeta = new FrameLayout.LayoutParams(
                Ui.dp(this, 28), Ui.dp(this, 44));
        lpSeta.gravity = Gravity.TOP | Gravity.START;
        lpSeta.topMargin = Ui.dp(this, 44);
        raiz.addView(seta, lpSeta);
        // Quadradinhos das cameras do aparelho (contraria + lista).
        camsCaixa = new LinearLayout(this);
        camsCaixa.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams lpCams = new FrameLayout.LayoutParams(
                Ui.dp(this, 56), FrameLayout.LayoutParams.WRAP_CONTENT);
        lpCams.gravity = Gravity.TOP | Gravity.START;
        lpCams.leftMargin = Ui.dp(this, 70);
        lpCams.topMargin = Ui.dp(this, 44);
        raiz.addView(camsCaixa, lpCams);
        montarQuadradinhosCameras();
        // Visao HUD: holograma azul neon transparente.
        hud = new TextView(this);
        hud.setTextColor(0xFFBFFCFF);
        hud.setTextSize(12);
        hud.setBackgroundColor(0x3322C8F2);
        hud.setPadding(Ui.dp(this, 10), Ui.dp(this, 10),
                Ui.dp(this, 10), Ui.dp(this, 10));
        hud.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpHud = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpHud.gravity = Gravity.TOP;
        lpHud.leftMargin = Ui.dp(this, 134);
        lpHud.rightMargin = Ui.dp(this, 12);
        lpHud.topMargin = Ui.dp(this, 44);
        raiz.addView(hud, lpHud);
        if (getIntent() != null
                && getIntent().getBooleanExtra("hud", false)) {
            alternarHud(true);
        }
        // Bordinha de chamada a direita (abre o app da chamada).
        bordinhaChamada = botao("📞 chamada", v -> {
            try {
                if (KaiNotificacoesService.chamadaIntent != null) {
                    KaiNotificacoesService.chamadaIntent.send();
                }
            } catch (Exception ignorado) { }
            bordinhaChamada.setVisibility(android.view.View.GONE);
        });
        bordinhaChamada.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpChamada =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT);
        lpChamada.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        raiz.addView(bordinhaChamada, lpChamada);
        // Icone do K-O.R arrastavel, padrao canto inferior direito,
        // posicao salva; toque liga/desliga o HUD.
        iconeKor = new ImageView(this);
        iconeKor.setImageResource(R.drawable.ia_kor);
        iconeKor.setBackgroundColor(0xCC02141D);
        FrameLayout.LayoutParams lpIcone = new FrameLayout.LayoutParams(
                Ui.dp(this, 52), Ui.dp(this, 52));
        android.content.SharedPreferences prefsIcone =
                getSharedPreferences("kor_camera", MODE_PRIVATE);
        int posX = prefsIcone.getInt("icone_x", -1);
        int posY = prefsIcone.getInt("icone_y", -1);
        if (posX >= 0 && posY >= 0) {
            lpIcone.gravity = Gravity.TOP | Gravity.START;
            lpIcone.leftMargin = posX;
            lpIcone.topMargin = posY;
        } else {
            lpIcone.gravity = Gravity.BOTTOM | Gravity.END;
            lpIcone.rightMargin = Ui.dp(this, 10);
            lpIcone.bottomMargin = Ui.dp(this, 70);
        }
        raiz.addView(iconeKor, lpIcone);
        final float[] toque = new float[4];
        iconeKor.setOnTouchListener((v, e) -> {
            FrameLayout.LayoutParams lp =
                    (FrameLayout.LayoutParams) v.getLayoutParams();
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                toque[0] = e.getRawX() - lp.leftMargin;
                toque[1] = e.getRawY() - lp.topMargin;
                toque[2] = e.getRawX();
                toque[3] = e.getRawY();
                lp.gravity = Gravity.TOP | Gravity.START;
                if (lp.leftMargin == 0 && lp.topMargin == 0) {
                    lp.leftMargin = v.getLeft();
                    lp.topMargin = v.getTop();
                    toque[0] = e.getRawX() - lp.leftMargin;
                    toque[1] = e.getRawY() - lp.topMargin;
                }
                return true;
            }
            if (e.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                lp.leftMargin = Math.max(0,
                        (int) (e.getRawX() - toque[0]));
                lp.topMargin = Math.max(0,
                        (int) (e.getRawY() - toque[1]));
                v.setLayoutParams(lp);
                return true;
            }
            if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                getSharedPreferences("kor_camera", MODE_PRIVATE)
                        .edit()
                        .putInt("icone_x", lp.leftMargin)
                        .putInt("icone_y", lp.topMargin)
                        .apply();
                if (Math.abs(e.getRawX() - toque[2])
                        + Math.abs(e.getRawY() - toque[3]) < 12) {
                    alternarHud(hud.getVisibility()
                            != android.view.View.VISIBLE);
                }
                return true;
            }
            return false;
        });
        // V160 ARMAGEDOM vigia: mira bem transparente + scanner
        // minimizado no canto superior direito.
        mira = new TextView(this);
        mira.setText("⌖");
        mira.setTextColor(0x88F87171);
        mira.setTextSize(34);
        mira.setGravity(Gravity.CENTER);
        mira.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpMira = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        raiz.addView(mira, lpMira);
        scannerCaixa = new TextView(this);
        scannerCaixa.setTextColor(0xFFFECACA);
        scannerCaixa.setTextSize(10);
        scannerCaixa.setBackgroundColor(0xCC02141D);
        scannerCaixa.setPadding(Ui.dp(this, 6), Ui.dp(this, 6),
                Ui.dp(this, 6), Ui.dp(this, 6));
        scannerCaixa.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpScanner =
                new FrameLayout.LayoutParams(Ui.dp(this, 110),
                        FrameLayout.LayoutParams.WRAP_CONTENT);
        lpScanner.gravity = Gravity.TOP | Gravity.END;
        lpScanner.topMargin = Ui.dp(this, 44);
        lpScanner.rightMargin = Ui.dp(this, 6);
        raiz.addView(scannerCaixa, lpScanner);
        scannerCaixa.setOnClickListener(v -> scannerCaixa.setText(
                "Resultado do scanner: "
                + getSharedPreferences("gestos_v67", MODE_PRIVATE)
                        .getString("scanner_resultado",
                                "ainda analisando")));
        if (getIntent() != null
                && getIntent().getBooleanExtra("vigia", false)) {
            mira.setVisibility(android.view.View.VISIBLE);
        }
        String objetivoScanner = getIntent() != null
                ? getIntent().getStringExtra("scanner") : null;
        if (objetivoScanner != null && !objetivoScanner.isEmpty()) {
            scannerCaixa.setText("🔎 procurando: " + objetivoScanner);
            scannerCaixa.setVisibility(android.view.View.VISIBLE);
            mira.setVisibility(android.view.View.VISIBLE);
        }
        // V161: caixinha holografica transparente de resumo (arrastar
        // para a direita mostra, arrastar de novo some) e detalhe com
        // miniatura em contraste real por alguns segundos.
        resumo161 = new TextView(this);
        resumo161.setTextColor(0xFFDFFAFF);
        resumo161.setTextSize(11);
        resumo161.setBackgroundColor(0x5522C8F2);
        resumo161.setPadding(Ui.dp(this, 8), Ui.dp(this, 8),
                Ui.dp(this, 8), Ui.dp(this, 8));
        resumo161.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpResumo = new FrameLayout.LayoutParams(
                Ui.dp(this, 210), FrameLayout.LayoutParams.WRAP_CONTENT);
        lpResumo.gravity = Gravity.TOP | Gravity.END;
        lpResumo.topMargin = Ui.dp(this, 96);
        lpResumo.rightMargin = Ui.dp(this, 6);
        raiz.addView(resumo161, lpResumo);
        detalhe161 = new ImageView(this);
        detalhe161.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpDetalhe = new FrameLayout.LayoutParams(
                Ui.dp(this, 92), Ui.dp(this, 92));
        lpDetalhe.gravity = Gravity.BOTTOM | Gravity.END;
        lpDetalhe.bottomMargin = Ui.dp(this, 112);
        lpDetalhe.rightMargin = Ui.dp(this, 8);
        raiz.addView(detalhe161, lpDetalhe);
        detalheTexto161 = new TextView(this);
        detalheTexto161.setTextColor(0xFFDFFAFF);
        detalheTexto161.setTextSize(10);
        detalheTexto161.setBackgroundColor(0xCC02141D);
        detalheTexto161.setVisibility(android.view.View.GONE);
        FrameLayout.LayoutParams lpDetTexto = new FrameLayout.LayoutParams(
                Ui.dp(this, 140), FrameLayout.LayoutParams.WRAP_CONTENT);
        lpDetTexto.gravity = Gravity.BOTTOM | Gravity.END;
        lpDetTexto.bottomMargin = Ui.dp(this, 204);
        lpDetTexto.rightMargin = Ui.dp(this, 8);
        raiz.addView(detalheTexto161, lpDetTexto);
        final float[] inicioArrasto = new float[1];
        previa.setOnTouchListener((v, e) -> {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                inicioArrasto[0] = e.getX();
            } else if (e.getAction()
                    == android.view.MotionEvent.ACTION_UP) {
                if (e.getX() - inicioArrasto[0] > Ui.dp(this, 60)) {
                    alternarResumo161();
                }
            }
            return true;
        });
        voz161 = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                voz161.setLanguage(new java.util.Locale("pt", "BR"));
            }
        });
        ligarSensor161();
        setContentView(raiz);
        // V162: imersivo, somente a visao da camera com a interface
        // do K-O.R por cima; barras do sistema escondidas.
        getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                | android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        pedirPermissoesNovas162();
        vozStandby163();
        mostrarConfigKor163();
        previa.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(
                    SurfaceTexture s, int w, int h) { pedirEAbrir(); }
            @Override public void onSurfaceTextureSizeChanged(
                    SurfaceTexture s, int w, int h) { }
            @Override public boolean onSurfaceTextureDestroyed(
                    SurfaceTexture s) { fecharCamera(); return true; }
            @Override public void onSurfaceTextureUpdated(SurfaceTexture s) { }
        });
    }

    private void alternarHud(boolean ligar) {
        if (hud == null) return;
        hud.setVisibility(ligar ? android.view.View.VISIBLE
                : android.view.View.GONE);
        if (ligar) {
            hud.setText("K-O.R · visão HUD\n"
                    + GestosKai.estadoGrupos(this)
                    + "\n26 IAs juntas · K-ONVERSA voz · K-LONE ouvindo"
                    + "\nfala \"K-O.R, visão HUD\" para ligar/desligar");
        }
        getSharedPreferences("gestos_v67", MODE_PRIVATE).edit()
                .putBoolean("hud", ligar).apply();
    }

    /** Quadradinhos: camera contraria + cameras que o aparelho expoe.
     *  Camera de outro aparelho so pareada/autorizada que o sistema
     *  expor (Bluetooth/Wi-Fi com permissao dele); nada de invadir. */
    private void montarQuadradinhosCameras() {
        if (camsCaixa == null) return;
        camsCaixa.removeAllViews();
        Button contraria = botao(frente ? "traseira" : "frontal", v -> {
            idForcado = null;
            trocarLente();
            montarQuadradinhosCameras();
        });
        contraria.setTextSize(9);
        camsCaixa.addView(contraria);
        try {
            CameraManager cm = (CameraManager)
                    getSystemService(CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                Integer lente = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING);
                String rotulo = "cam " + id
                        + (lente != null && lente
                                == CameraCharacteristics.LENS_FACING_FRONT
                                ? " frontal" : " traseira");
                final String idCam = id;
                Button b = botao(rotulo, v -> {
                    idForcado = idCam;
                    fecharCamera();
                    abrirCamera();
                });
                b.setTextSize(9);
                camsCaixa.addView(b);
            }
        } catch (Exception ignorado) { }
    }

    private void verificarChamada() {
        if (bordinhaChamada == null) return;
        long quando = KaiNotificacoesService.chamadaQuando;
        if (quando > 0
                && System.currentTimeMillis() - quando < 120000) {
            bordinhaChamada.setText("📞 "
                    + (KaiNotificacoesService.chamadaTitulo == null
                            ? "chamada"
                            : KaiNotificacoesService.chamadaTitulo));
            bordinhaChamada.setVisibility(android.view.View.VISIBLE);
        }
    }

    private Button botao(String texto, android.view.View.OnClickListener acao) {
        Button b = Ui.botao(this, texto);
        b.setOnClickListener(acao);
        return b;
    }

    private void pedirEAbrir() {
        if (checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("K-O.R — câmera")
                .setMessage("O K-O.R usa a câmera do aparelho para "
                        + "enxergar, tirar foto e gravar vídeo aqui "
                        + "na interface dele. Permitir?")
                .setPositiveButton("Aceitar", (d, w) ->
                        requestPermissions(new String[]{
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO},
                                REQ_CAMERA))
                .setNegativeButton("Recusar", (d, w) -> finish())
                .show();
    }

    @Override public void onRequestPermissionsResult(int codigo,
            String[] permissoes, int[] resultados) {
        super.onRequestPermissionsResult(codigo, permissoes, resultados);
        if (codigo == REQ_CAMERA && resultados.length > 0
                && resultados[0] == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
        } else if (codigo == REQ_CAMERA) {
            Toast.makeText(this, "Sem permissão de câmera o K-O.R "
                    + "não enxerga. Dá para permitir depois nas "
                    + "configurações do aplicativo.",
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void abrirCamera() {
        try {
            if (fio == null) {
                fio = new HandlerThread("kor-camera");
                fio.start();
                agenda = new Handler(fio.getLooper());
            }
            CameraManager cm = (CameraManager)
                    getSystemService(CAMERA_SERVICE);
            String escolhida = null;
            int quer = frente ? CameraCharacteristics.LENS_FACING_FRONT
                    : CameraCharacteristics.LENS_FACING_BACK;
            for (String id : cm.getCameraIdList()) {
                Integer lente = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING);
                if (lente != null && lente == quer) { escolhida = id; break; }
                if (escolhida == null) escolhida = id;
            }
            if (idForcado != null) escolhida = idForcado;
            if (escolhida == null) {
                Toast.makeText(this, "Nenhuma câmera neste aparelho.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            idCamera = escolhida;
            CameraCharacteristics car = cm.getCameraCharacteristics(idCamera);
            int[] modos = car.get(CameraCharacteristics
                    .STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES);
            faceDetect = false;
            if (modos != null) {
                for (int m : modos) {
                    if (m == CameraCharacteristics
                            .STATISTICS_FACE_DETECT_MODE_SIMPLE) {
                        faceDetect = true;
                    }
                }
            }
            leitorFoto = ImageReader.newInstance(1920, 1080,
                    ImageFormat.JPEG, 2);
            leitorFoto.setOnImageAvailableListener(leitor -> {
                Image img = leitor.acquireLatestImage();
                if (img != null) {
                    salvarFoto(img);
                    img.close();
                }
            }, agenda);
            cm.openCamera(idCamera, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice c) {
                    camera = c;
                    iniciarPrevia(null);
                    // Gravacao de seguranca: so se ele aceitou a
                    // configuracao propria; trecho curto local.
                    if (getSharedPreferences("kor_camera", MODE_PRIVATE)
                            .getBoolean("gravacao_seguranca", false)
                            && !gravando) {
                        agenda.postDelayed(() -> {
                            if (!gravando) {
                                alternarVideo();
                                agenda.postDelayed(() -> {
                                    if (gravando) alternarVideo();
                                }, 10000);
                            }
                        }, 800);
                    }
                }
                @Override public void onDisconnected(CameraDevice c) {
                    c.close(); camera = null;
                }
                @Override public void onError(CameraDevice c, int erro) {
                    c.close(); camera = null;
                    runOnUiThread(() -> Toast.makeText(
                            KorCameraActivity.this,
                            "A câmera não abriu agora (erro " + erro + ").",
                            Toast.LENGTH_LONG).show());
                }
            }, agenda);
        } catch (Exception e) {
            Toast.makeText(this, "A câmera não abriu: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void iniciarPrevia(Surface superficieVideo) {
        try {
            SurfaceTexture tex = previa.getSurfaceTexture();
            if (tex == null || camera == null) return;
            tex.setDefaultBufferSize(1280, 720);
            Surface previaSurface = new Surface(tex);
            List<Surface> superficies = new ArrayList<>();
            superficies.add(previaSurface);
            superficies.add(leitorFoto.getSurface());
            if (superficieVideo != null) superficies.add(superficieVideo);
            camera.createCaptureSession(superficies,
                    new CameraCaptureSession.StateCallback() {
                        @Override public void onConfigured(
                                CameraCaptureSession s) {
                            sessao = s;
                            try {
                                CaptureRequest.Builder pedido =
                                        camera.createCaptureRequest(
                                                superficieVideo == null
                                                ? CameraDevice.TEMPLATE_PREVIEW
                                                : CameraDevice.TEMPLATE_RECORD);
                                pedido.addTarget(previaSurface);
                                if (superficieVideo != null) {
                                    pedido.addTarget(superficieVideo);
                                }
                                if (faceDetect) {
                                    pedido.set(CaptureRequest
                                            .STATISTICS_FACE_DETECT_MODE,
                                            CaptureRequest
                                            .STATISTICS_FACE_DETECT_MODE_SIMPLE);
                                }
                                s.setRepeatingRequest(pedido.build(),
                                        new CameraCaptureSession.CaptureCallback() {
                                            @Override public void onCaptureCompleted(
                                                    CameraCaptureSession ses,
                                                    CaptureRequest req,
                                                    TotalCaptureResult res) {
                                                android.hardware.camera2.params.Face[] rostos =
                                                        res.get(CaptureResult.STATISTICS_FACES);
                                                if (rostos != null) {
                                                    runOnUiThread(() -> info.setText(
                                                            rostos.length + " rosto(s)"));
                                                }
                                            }
                                        }, agenda);
                            } catch (Exception ignorado) { }
                        }
                        @Override public void onConfigureFailed(
                                CameraCaptureSession s) { }
                    }, agenda);
        } catch (Exception ignorado) { }
    }


    // ---------- V161: analise, resumo, leitura, medida, zoom ----------
    private void alternarResumo161() {
        boolean mostrar = resumo161.getVisibility()
                != android.view.View.VISIBLE;
        resumo161.setVisibility(mostrar
                ? android.view.View.VISIBLE : android.view.View.GONE);
        if (mostrar) atualizarResumo161();
    }

    private void atualizarResumo161() {
        if (resumo161 == null) return;
        android.content.SharedPreferences prefs =
                getSharedPreferences("kor_camera", MODE_PRIVATE);
        resumo161.setText("Resumo ao vivo\n"
                + "Câmera: " + (camera != null ? "ativa" : "parada")
                + " · rostos: " + ultimosRostos161 + "\n"
                + "Vigia: " + (mira.getVisibility()
                        == android.view.View.VISIBLE ? "ligado" : "standby")
                + "\nConhecidos cadastrados: "
                + prefs.getStringSet("conhecidos161",
                        new java.util.HashSet<>()).size()
                + "\n" + prefs.getString("ultima_exec161", "")
                + "\narrasta para a direita de novo para sumir");
    }

    private void registrarExec161(String texto) {
        getSharedPreferences("kor_camera", MODE_PRIVATE).edit()
                .putString("ultima_exec161",
                        new java.text.SimpleDateFormat("HH:mm:ss",
                                new java.util.Locale("pt", "BR"))
                                .format(new java.util.Date())
                                + " — " + texto)
                .apply();
        atualizarResumo161();
    }

    private void mostrarDetalhe161(String titulo, Bitmap miniatura) {
        if (miniatura != null) {
            detalhe161.setImageBitmap(miniatura);
            detalhe161.setAlpha(1f);
            detalhe161.setVisibility(android.view.View.VISIBLE);
        }
        detalheTexto161.setText(titulo);
        detalheTexto161.setAlpha(1f);
        detalheTexto161.setVisibility(android.view.View.VISIBLE);
        relogio161.postDelayed(() -> {
            detalhe161.setAlpha(0.38f);
            detalheTexto161.setAlpha(0.38f);
            relogio161.postDelayed(() -> {
                detalhe161.setVisibility(android.view.View.GONE);
                detalheTexto161.setVisibility(android.view.View.GONE);
            }, 2500);
        }, 3000);
    }

    private String assinatura161(Bitmap bmp) {
        Bitmap pequeno = Bitmap.createScaledBitmap(bmp, 8, 8, true);
        int[] pixels = new int[64];
        pequeno.getPixels(pixels, 0, 8, 0, 0, 8, 8);
        double soma = 0;
        double[] cinza = new double[64];
        for (int i = 0; i < 64; i++) {
            cinza[i] = (android.graphics.Color.red(pixels[i])
                    + android.graphics.Color.green(pixels[i])
                    + android.graphics.Color.blue(pixels[i])) / 3.0;
            soma += cinza[i];
        }
        double media = soma / 64;
        StringBuilder sb = new StringBuilder();
        for (double v : cinza) sb.append(v >= media ? '1' : '0');
        return sb.toString();
    }

    private double comparar161(String a, String b) {
        if (a == null || b == null || a.length() != b.length()
                || a.isEmpty()) return 0;
        int iguais = 0;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) == b.charAt(i)) iguais++;
        }
        return (double) iguais / a.length();
    }

    private void analisarQuadro161() {
        if (previa == null || !previa.isAvailable()) return;
        try {
            Bitmap quadro = previa.getBitmap(320, 240);
            if (quadro == null) return;
            Bitmap rgb = quadro.copy(Bitmap.Config.RGB_565, false);
            android.media.FaceDetector detector =
                    new android.media.FaceDetector(
                            rgb.getWidth(), rgb.getHeight(), 5);
            android.media.FaceDetector.Face[] rostos =
                    new android.media.FaceDetector.Face[5];
            int n = detector.findFaces(rgb, rostos);
            ultimosRostos161 = n;
            if (n > 0 && rostos[0] != null) {
                float largura = rostos[0].eyesDistance() * 2.2f;
                ultimaLargura161 = largura;
                float area = largura * largura;
                if (ultimaArea161 > 0 && area > ultimaArea161 * 1.45f
                        && mira.getVisibility()
                                == android.view.View.VISIBLE) {
                    registrarExec161("aproximação rápida na câmera");
                    Toast.makeText(this,
                            "ARMAGEDOM: aproximação rápida da câmera.",
                            Toast.LENGTH_SHORT).show();
                }
                ultimaArea161 = area;
                android.graphics.PointF meio =
                        new android.graphics.PointF();
                rostos[0].getMidPoint(meio);
                if (zoomSeguindo161) {
                    previa.setPivotX(previa.getWidth()
                            * meio.x / rgb.getWidth());
                    previa.setPivotY(previa.getHeight()
                            * meio.y / rgb.getHeight());
                    previa.setScaleX(1.8f);
                    previa.setScaleY(1.8f);
                }
                // Conhecido: so quem ele cadastrou local (nome=assinatura).
                String assinatura = assinatura161(quadro);
                java.util.Set<String> conhecidos =
                        getSharedPreferences("kor_camera", MODE_PRIVATE)
                                .getStringSet("conhecidos161",
                                        new java.util.HashSet<>());
                for (String item : conhecidos) {
                    int corte = item.indexOf('=');
                    if (corte <= 0) continue;
                    double nota = comparar161(assinatura,
                            item.substring(corte + 1));
                    if (nota >= 0.82) {
                        String nome = item.substring(0, corte);
                        registrarExec161("conhecido na câmera: " + nome);
                        mostrarDetalhe161(nome + " na câmera ("
                                + Math.round(nota * 100) + "%)", quadro);
                        break;
                    }
                }
            } else {
                ultimaArea161 = 0;
            }
            atualizarResumo161();
        } catch (Exception ignorado) { }
    }

    private void lerTextoCodigo161() {
        // Android sem OCR/codigo embutido neste codigo: honesto, sem
        // fingir leitura. Onde o aparelho oferecer leitor, entra aqui.
        registrarExec161("leitura pedida na câmera nativa");
        Toast.makeText(this, "Leitura de texto/código: neste aparelho "
                + "sem leitor embutido aqui — no painel, onde o "
                + "navegador oferece, o K-O.R lê na hora.",
                Toast.LENGTH_LONG).show();
    }

    private void descrever161() {
        String texto = "Ambiente agora: câmera "
                + (camera != null ? "ativa" : "parada") + ", "
                + ultimosRostos161 + " rosto(s) na frente. Vigia "
                + (mira.getVisibility() == android.view.View.VISIBLE
                        ? "ligado" : "em standby") + ".";
        registrarExec161("descrição do ambiente falada");
        Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
        if (voz161 != null) {
            voz161.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "kor161");
        }
    }

    private void medir161() {
        if (ultimaLargura161 <= 0) {
            Toast.makeText(this, "Marca um rosto na câmera primeiro "
                    + "para medir.", Toast.LENGTH_SHORT).show();
            return;
        }
        double distancia = 0.16 * 320 / ultimaLargura161;
        String texto = "Distância aproximada: "
                + String.format(new java.util.Locale("pt", "BR"),
                        "%.2f", distancia)
                + " m (rosto de referência 0,16 m).";
        registrarExec161("medida: " + texto);
        Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
    }

    private void zoom161() {
        zoomSeguindo161 = !zoomSeguindo161;
        if (!zoomSeguindo161) {
            previa.setScaleX(1f);
            previa.setScaleY(1f);
        }
        registrarExec161("zoom seguindo "
                + (zoomSeguindo161 ? "ligado" : "desligado"));
    }

    private void ligarSensor161() {
        try {
            sensores161 = (SensorManager)
                    getSystemService(SENSOR_SERVICE);
            Sensor acelerometro = sensores161.getDefaultSensor(
                    Sensor.TYPE_ACCELEROMETER);
            if (acelerometro == null) return;
            ouvinteSensor161 = new SensorEventListener() {
                @Override public void onSensorChanged(SensorEvent e) {
                    double mag = Math.sqrt(e.values[0] * e.values[0]
                            + e.values[1] * e.values[1]
                            + e.values[2] * e.values[2]);
                    if (mag > 25 && ultimaMagnitude161 < 12) {
                        registrarExec161("possível queda detectada");
                        Toast.makeText(KorCameraActivity.this,
                                "ARMAGEDOM: possível queda detectada. "
                                        + "Está tudo bem?",
                                Toast.LENGTH_LONG).show();
                    }
                    ultimaMagnitude161 = mag;
                }
                @Override public void onAccuracyChanged(
                        Sensor s, int precisao) { }
            };
            sensores161.registerListener(ouvinteSensor161,
                    acelerometro, SensorManager.SENSOR_DELAY_NORMAL);
        } catch (Exception ignorado) { }
    }

    private void tirarFoto() {
        if (camera == null || sessao == null) return;
        try {
            CaptureRequest.Builder pedido = camera.createCaptureRequest(
                    CameraDevice.TEMPLATE_STILL_CAPTURE);
            pedido.addTarget(leitorFoto.getSurface());
            pedido.set(CaptureRequest.JPEG_ORIENTATION, 90);
            sessao.capture(pedido.build(), null, agenda);
        } catch (Exception e) {
            Toast.makeText(this, "Foto não saiu: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void salvarFoto(Image img) {
        try {
            ByteBuffer buf = img.getPlanes()[0].getBuffer();
            byte[] bytes = new byte[buf.remaining()];
            buf.get(bytes);
            Uri saida = getIntent() != null
                    ? (Uri) getIntent().getParcelableExtra(
                            MediaStore.EXTRA_OUTPUT) : null;
            if (saida != null) {
                OutputStream out = getContentResolver()
                        .openOutputStream(saida);
                if (out != null) { out.write(bytes); out.close(); }
            } else {
                // V161: foto com marca de hora guardada por seguranca.
                try {
                    Bitmap bmp = BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.length);
                    if (bmp != null) {
                        Bitmap copia = bmp.copy(
                                Bitmap.Config.ARGB_8888, true);
                        android.graphics.Canvas tela =
                                new android.graphics.Canvas(copia);
                        android.graphics.Paint tinta =
                                new android.graphics.Paint();
                        tinta.setColor(0xCC02141D);
                        tela.drawRect(0, copia.getHeight() - 44,
                                copia.getWidth(), copia.getHeight(),
                                tinta);
                        tinta.setColor(0xFFBFFCFF);
                        tinta.setTextSize(30);
                        tela.drawText(new java.text.SimpleDateFormat(
                                "dd/MM/yyyy HH:mm:ss",
                                new java.util.Locale("pt", "BR"))
                                .format(new java.util.Date())
                                + " · K-O.R", 12,
                                copia.getHeight() - 14, tinta);
                        java.io.ByteArrayOutputStream saidaBytes =
                                new java.io.ByteArrayOutputStream();
                        copia.compress(Bitmap.CompressFormat.JPEG, 90,
                                saidaBytes);
                        bytes = saidaBytes.toByteArray();
                    }
                } catch (Exception ignorado) { }
                ContentValues valores = new ContentValues();
                valores.put(MediaStore.Images.Media.DISPLAY_NAME,
                        "KOR-" + System.currentTimeMillis() + ".jpg");
                valores.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                if (Build.VERSION.SDK_INT >= 29) {
                    valores.put(MediaStore.Images.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_PICTURES + "/KORVIL");
                }
                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores);
                if (uri != null) {
                    OutputStream out = getContentResolver()
                            .openOutputStream(uri);
                    if (out != null) { out.write(bytes); out.close(); }
                }
            }
            CriacoesNativas.registrar(this, "K-O.R",
                    "Foto tirada na câmera do K-O.R");
            runOnUiThread(() -> Toast.makeText(this,
                    "Foto do K-O.R salva no aparelho.",
                    Toast.LENGTH_SHORT).show());
            String acao = getIntent() != null ? getIntent().getAction() : null;
            if (MediaStore.ACTION_IMAGE_CAPTURE.equals(acao)
                    || MediaStore.ACTION_IMAGE_CAPTURE_SECURE.equals(acao)) {
                Intent resultado = new Intent();
                if (saida == null) {
                    Bitmap bmp = BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.length);
                    if (bmp != null) {
                        resultado.putExtra("data", Bitmap.createScaledBitmap(
                                bmp, 240, 180, true));
                    }
                }
                setResult(RESULT_OK, resultado);
                finish();
            }
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(this,
                    "Não salvou a foto: " + e.getMessage(),
                    Toast.LENGTH_LONG).show());
        }
    }

    private void alternarVideo() {
        if (gravando) {
            try { gravador.stop(); } catch (Exception ignorado) { }
            try { gravador.release(); } catch (Exception ignorado) { }
            gravador = null;
            gravando = false;
            CriacoesNativas.registrar(this, "K-O.R",
                    "Vídeo gravado na câmera do K-O.R");
            Toast.makeText(this, "Vídeo do K-O.R salvo: "
                    + (arquivoVideo != null ? arquivoVideo.getName() : ""),
                    Toast.LENGTH_LONG).show();
            String acao = getIntent() != null ? getIntent().getAction() : null;
            if (MediaStore.ACTION_VIDEO_CAPTURE.equals(acao)
                    && arquivoVideo != null) {
                Intent resultado = new Intent();
                resultado.setData(Uri.fromFile(arquivoVideo));
                setResult(RESULT_OK, resultado);
                finish();
                return;
            }
            iniciarPrevia(null);
            return;
        }
        try {
            File pasta = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
            if (pasta == null) pasta = getFilesDir();
            arquivoVideo = new File(pasta,
                    "KOR-" + System.currentTimeMillis() + ".mp4");
            gravador = new MediaRecorder();
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                gravador.setAudioSource(MediaRecorder.AudioSource.MIC);
            }
            gravador.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            gravador.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            gravador.setOutputFile(arquivoVideo.getAbsolutePath());
            gravador.setVideoEncodingBitRate(8000000);
            gravador.setVideoFrameRate(30);
            gravador.setVideoSize(1280, 720);
            gravador.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                gravador.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            }
            gravador.prepare();
            iniciarPrevia(gravador.getSurface());
            agenda.postDelayed(() -> {
                try { gravador.start(); gravando = true;
                    runOnUiThread(() -> info.setText("gravando…"));
                } catch (Exception ignorado) { }
            }, 400);
        } catch (Exception e) {
            Toast.makeText(this, "Vídeo não começou: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void trocarLente() {
        frente = !frente;
        fecharCamera();
        abrirCamera();
    }

    private void fecharCamera() {
        try { if (sessao != null) sessao.close(); } catch (Exception i) { }
        sessao = null;
        try { if (camera != null) camera.close(); } catch (Exception i) { }
        camera = null;
        try { if (leitorFoto != null) leitorFoto.close(); }
        catch (Exception i) { }
        leitorFoto = null;
    }

    @Override protected void onPause() {
        relogio161.removeCallbacks(analise161);
        if (gravando) alternarVideo();
        fecharCamera();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        relogio161.removeCallbacks(analise161);
        relogio161.postDelayed(analise161, 1500);
        verificarChamada();
        if (previa != null && previa.isAvailable() && camera == null
                && checkSelfPermission(Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
        }
    }


    // V162: ao abrir a versao nova, pedidos de permissao das novas
    // configuracoes nativas do K-O.R, um por um, com explicacao curta
    // e Aceitar/Recusar. Ja aceita nao pede de novo. Pedido real do
    // Android apos o Aceitar; sobreposicao/papel de parede sao telas
    // nativas do sistema.
    private void pedirPermissoesNovas162() {
        android.content.SharedPreferences prefs =
                getSharedPreferences("kor_v162", MODE_PRIVATE);
        if (prefs.getInt("versao_vista", 0) >= 162) return;
        String[][] fila = {
            {Manifest.permission.CAMERA, "Câmera do K-O.R",
             "Ativa os olhos dele: câmera em tela cheia, HUD, scanner e vigia."},
            {Manifest.permission.RECORD_AUDIO, "Microfone (K-LONE/K-ONVERSA)",
             "Ele ouve você falar, transcreve em tempo real e executa."},
            {Manifest.permission.ACCESS_FINE_LOCATION, "Localização",
             "Radar do ARMAGEDOM, foto com lugar e memória de onde você está."},
        };
        if (Build.VERSION.SDK_INT >= 33) {
            String[][] comNotif = new String[fila.length + 1][];
            System.arraycopy(fila, 0, comNotif, 0, fila.length);
            comNotif[fila.length] = new String[]{
                "android.permission.POST_NOTIFICATIONS", "Notificações",
                "Avisos de evolução, radar e chamada, sem atrapalhar."};
            fila = comNotif;
        }
        pedirProxima162(fila, 0);
    }

    private void pedirProxima162(String[][] fila, int i) {
        if (i >= fila.length) {
            getSharedPreferences("kor_v162", MODE_PRIVATE).edit()
                    .putInt("versao_vista", 162).apply();
            new AlertDialog.Builder(this)
                .setTitle("Aparecer sobre outros aplicativos")
                .setMessage("Ícone do Kai e borda neon fora do aplicativo. "
                        + "É uma chave nativa do Android; você liga na tela "
                        + "do sistema, se quiser.")
                .setPositiveButton("Abrir tela do Android", (d, w) -> {
                    try {
                        startActivity(new Intent(
                            android.provider.Settings
                                .ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                    } catch (Exception e) { /* sem essa tela no aparelho */ }
                })
                .setNegativeButton("Agora não", null)
                .show();
            return;
        }
        String permissao = fila[i][0];
        if (checkSelfPermission(permissao)
                == PackageManager.PERMISSION_GRANTED) {
            pedirProxima162(fila, i + 1);
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle("Permissão nova — " + fila[i][1])
            .setMessage(fila[i][2])
            .setPositiveButton("Aceitar", (d, w) -> {
                requestPermissions(new String[]{permissao}, 1620 + i);
                pedirProxima162(fila, i + 1);
            })
            .setNegativeButton("Recusar",
                    (d, w) -> pedirProxima162(fila, i + 1))
            .show();
    }


    // V163: voz em standby dentro da camera do K-O.R (K-ONVERSA +
    // K-LONE ouvindo, indicador do sistema visivel, sem esconder).
    // Comandos executam na hora, sem clicar em botao.
    private android.speech.SpeechRecognizer reconhecedor163;

    private void vozStandby163() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) return;
        if (!android.speech.SpeechRecognizer
                .isRecognitionAvailable(this)) return;
        reconhecedor163 = android.speech.SpeechRecognizer
                .createSpeechRecognizer(this);
        reconhecedor163.setRecognitionListener(
                new android.speech.RecognitionListener() {
            public void onResults(Bundle r) {
                java.util.ArrayList<String> textos = r.getStringArrayList(
                        android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                if (textos != null && !textos.isEmpty())
                    comandoVoz163(textos.get(0));
                ouvirDeNovo163();
            }
            public void onError(int erro) { ouvirDeNovo163(); }
            public void onReadyForSpeech(Bundle p) {}
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle p) {}
            public void onEvent(int t, Bundle p) {}
        });
        ouvirDeNovo163();
    }

    private void ouvirDeNovo163() {
        if (reconhecedor163 == null || isFinishing()) return;
        Intent ouvir = new Intent(
                android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        ouvir.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        ouvir.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,
                "pt-BR");
        try { reconhecedor163.startListening(ouvir); }
        catch (Exception e) { /* standby retoma ao reabrir */ }
    }

    private void comandoVoz163(String bruto) {
        String t = bruto == null ? "" : bruto.toLowerCase()
                .replace("core", "kor").replace("cor ", "kor ");
        if (t.contains("ativar cg") || t.contains("ativa cg")) {
            String grupo = t.contains("cgmov") ? "movimento"
                    : t.contains("cgm") ? "mãos e movimento"
                    : t.contains("cgc") ? "corporal"
                    : t.contains("cgf") ? "facial"
                    : "todos (mãos, movimento, corpo, facial e voz)";
            Toast.makeText(this, "K-O.R: gestos CG ativos — " + grupo,
                    Toast.LENGTH_LONG).show();
            getSharedPreferences("kor_v163", MODE_PRIVATE).edit()
                    .putString("gestos", grupo).apply();
        } else if (t.contains("hud") || t.contains("holograma")) {
            if (hud != null) alternarHud(true);
            Toast.makeText(this, "K-O.R: visão HUD azul neon, "
                    + "turquesa e ciano transparente",
                    Toast.LENGTH_LONG).show();
        } else if (t.contains("escaneia") || t.contains("scanner")) {
            if (mira != null) mira.setVisibility(android.view.View.VISIBLE);
            if (scannerCaixa != null) {
                scannerCaixa.setText("🔎 escaneando em tempo real…");
                scannerCaixa.setVisibility(android.view.View.VISIBLE);
            }
        } else if (t.contains("configura")) {
            mostrarConfigKor163(true);
        }
    }

    // V163: configuracoes novas do K-O.R listadas para aceitar ou
    // recusar cada funcionamento, ao atualizar por cima.
    private void mostrarConfigKor163() { mostrarConfigKor163(false); }

    private void mostrarConfigKor163(boolean forcado) {
        android.content.SharedPreferences prefs =
                getSharedPreferences("kor_v163", MODE_PRIVATE);
        if (!forcado && prefs.getInt("versao_vista", 0) >= 163) return;
        String[] funcoes = {
            "Permissão de câmera", "Scanner em tempo real",
            "Visão HUD", "Gestos CG", "Vigia do ARMAGEDOM",
            "Gravação de segurança", "Leitura de texto/código",
            "Medição e zoom seguindo", "Voz em standby",
            "Duas câmeras no HUD"};
        boolean[] marcadas = new boolean[funcoes.length];
        for (int i = 0; i < funcoes.length; i++)
            marcadas[i] = prefs.getBoolean("cfg_" + i, false);
        new AlertDialog.Builder(this)
            .setTitle("Configurações novas do K-O.R")
            .setMultiChoiceItems(funcoes, marcadas,
                    (d, qual, marcado) -> marcadas[qual] = marcado)
            .setPositiveButton("Pronto", (d, w) -> {
                android.content.SharedPreferences.Editor ed = prefs.edit();
                for (int i = 0; i < funcoes.length; i++)
                    ed.putBoolean("cfg_" + i, marcadas[i]);
                ed.putInt("versao_vista", 163).apply();
                vozStandby163();
            })
            .setNegativeButton("Agora não", (d, w) ->
                    prefs.edit().putInt("versao_vista", 163).apply())
            .show();
    }
}
