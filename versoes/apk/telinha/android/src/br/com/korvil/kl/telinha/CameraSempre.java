package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.Looper;

import java.util.Collections;

/**
 * Camera do Kai sempre ativa, sem atrapalhar nada:
 * - frames ficam so na memoria e sao descartados (nada e salvo
 *   nem enviado), so para o Kai estar vendo quando for chamado;
 * - se outro app precisar da camera (ligacao de video, camera do
 *   celular), o Android desconecta esta e ela espera, sem brigar;
 *   quando liberar, volta sozinha;
 * - sem permissao de camera, fica quieta tentando de tempos em
 *   tempos, sem tela nem aviso atrapalhando.
 * Limite honesto do Android: o indicador de camera em uso do
 * sistema pode aparecer, e com a tela apagada o sistema pode
 * pausar a camera de fundo.
 */
final class CameraSempre {
    private static CameraSempre instancia;

    private final Context contexto;
    private final Handler agenda = new Handler(Looper.getMainLooper());
    // V121: frames fora da thread principal (nao trava a tela).
    private static final android.os.HandlerThread fioCamera = criarFio();
    private static android.os.HandlerThread criarFio() {
        android.os.HandlerThread h = new android.os.HandlerThread("korvil-camera");
        h.start(); return h;
    }
    private final Handler fio = new Handler(fioCamera.getLooper());
    private long ultimoAnalise;
    private CameraDevice camera;
    private ImageReader leitor;
    private boolean tentando;
    static volatile long ultimoFrame;
    // v62: assinatura visual aHash 8x8 (so a assinatura, nunca a foto)
    static volatile long assinaturaImagem;

    private CameraSempre(Context c) {
        contexto = c.getApplicationContext();
    }

    static synchronized void ligar(Context c) {
        // V150: corvo desligado = camera nunca abre, em lugar nenhum.
        if (!Automacoes.tileTopoLigado(c)) return;
        if (instancia == null) instancia = new CameraSempre(c);
        instancia.tentar();
    }

    /** V148: stand by de verdade = camera FECHADA. So abre quando
     *  chamam o Kor/camera/gesto; desligar fecha e para o retry. */
    static synchronized void desligar() {
        if (instancia == null) return;
        // V150: ao fechar a camera, garante o flash apagado.
        ComandosKai.flash(instancia.contexto, false);
        instancia.agenda.removeCallbacksAndMessages(null);
        instancia.tentando = false;
        try {
            if (instancia.camera != null) instancia.camera.close();
        } catch (Exception ignorado) { }
        instancia.camera = null;
        try {
            if (instancia.leitor != null) instancia.leitor.close();
        } catch (Exception ignorado) { }
        instancia.leitor = null;
    }

    /** aHash 8x8 do plano de brilho: reconhece imagem parecida
     *  sem guardar foto nenhuma. */
    private static long assinatura(Image img) {
        try {
            java.nio.ByteBuffer y = img.getPlanes()[0].getBuffer();
            int largura = img.getWidth(), altura = img.getHeight();
            int passo = img.getPlanes()[0].getRowStride();
            double[] celulas = new double[64];
            for (int cy = 0; cy < 8; cy++) {
                for (int cx = 0; cx < 8; cx++) {
                    int px = Math.min(largura - 1, (cx * largura) / 8);
                    int py = Math.min(altura - 1, (cy * altura) / 8);
                    celulas[cy * 8 + cx] = y.get(py * passo + px) & 0xFF;
                }
            }
            double media = 0;
            for (double v : celulas) media += v;
            media /= 64;
            long bits = 0;
            for (int i = 0; i < 64; i++) {
                if (celulas[i] >= media) bits |= (1L << i);
            }
            return bits;
        } catch (Exception e) {
            return assinaturaImagem;
        }
    }

    private void tentar() {
        if (tentando || camera != null) return;
        if (contexto.checkSelfPermission(android.Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            agenda.postDelayed(this::tentar, 60000);
            return;
        }
        tentando = true;
        try {
            CameraManager cm = (CameraManager)
                    contexto.getSystemService(Context.CAMERA_SERVICE);
            String escolhida = null;
            for (String id : cm.getCameraIdList()) {
                Integer lente = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING);
                if (lente != null
                        && lente == CameraCharacteristics.LENS_FACING_FRONT) {
                    escolhida = id;
                    break;
                }
                if (escolhida == null) escolhida = id;
            }
            if (escolhida == null) {
                tentando = false;
                return;
            }
            leitor = ImageReader.newInstance(320, 240, ImageFormat.YUV_420_888, 2);
            leitor.setOnImageAvailableListener(r -> {
                try (Image img = r.acquireLatestImage()) {
                    if (img != null) {
                        long agora = System.currentTimeMillis();
                        ultimoFrame = agora;
                        if (agora - ultimoAnalise < 500) return;
                        ultimoAnalise = agora;
                        assinaturaImagem = assinatura(img);
                        GestosKai.analisar(contexto, img);
                    }
                } catch (Exception ignorado) { }
            }, fio);
            cm.openCamera(escolhida, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice device) {
                    camera = device;
                    tentando = false;
                    try {
                        device.createCaptureSession(
                                Collections.singletonList(leitor.getSurface()),
                                new CameraCaptureSession.StateCallback() {
                                    @Override public void onConfigured(
                                            CameraCaptureSession session) {
                                        try {
                                            CaptureRequest.Builder b = device
                                                    .createCaptureRequest(
                                                            CameraDevice.TEMPLATE_PREVIEW);
                                            b.addTarget(leitor.getSurface());
                                            // Poucos frames, sem pesar nem
                                            // atrapalhar o uso do celular.
                                            b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                                                    new android.util.Range<>(2, 5));
                                            session.setRepeatingRequest(
                                                    b.build(), null, agenda);
                                        } catch (Exception ignorado) { }
                                    }
                                    @Override public void onConfigureFailed(
                                            CameraCaptureSession session) {
                                        fechar();
                                    }
                                }, agenda);
                    } catch (Exception e) {
                        fechar();
                    }
                }
                @Override public void onDisconnected(CameraDevice device) {
                    // Outro app pegou a camera: sai sem atrapalhar e
                    // volta sozinha quando liberar.
                    fechar();
                }
                @Override public void onError(CameraDevice device, int erro) {
                    fechar();
                }
            }, agenda);
        } catch (Exception e) {
            tentando = false;
            agenda.postDelayed(this::tentar, 30000);
        }
    }

    private void fechar() {
        try { if (camera != null) camera.close(); } catch (Exception ignorado) { }
        camera = null;
        tentando = false;
        try { if (leitor != null) leitor.close(); } catch (Exception ignorado) { }
        leitor = null;
        agenda.postDelayed(this::tentar, 20000);
    }
}
