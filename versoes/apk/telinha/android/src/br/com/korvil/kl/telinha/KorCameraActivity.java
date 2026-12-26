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

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF02141D);
        raiz.setPadding(Ui.dp(this, 6), Ui.dp(this, 6),
                Ui.dp(this, 6), Ui.dp(this, 6));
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
        FrameLayout.LayoutParams lpB = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lpB.gravity = Gravity.BOTTOM;
        raiz.addView(botoes, lpB);
        setContentView(raiz);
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
        if (gravando) alternarVideo();
        fecharCamera();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (previa != null && previa.isAvailable() && camera == null
                && checkSelfPermission(Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
        }
    }
}
