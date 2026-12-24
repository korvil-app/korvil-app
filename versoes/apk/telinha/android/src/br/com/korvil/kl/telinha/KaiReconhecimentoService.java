package br.com.korvil.kl.telinha;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionService;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

/**
 * Reconhecimento de voz do assistente Kai (exigido pelo Android para o
 * Kai poder ser o assistente primário). Usa o reconhecedor no aparelho
 * quando existe; o ditado comum do celular continua no serviço do sistema
 * (selectableAsDefault=false no XML).
 */
public class KaiReconhecimentoService extends RecognitionService {
    private SpeechRecognizer reconhecedor;
    private Callback retorno;

    @Override
    protected void onStartListening(Intent intent, Callback callback) {
        retorno = callback;
        if (Build.VERSION.SDK_INT < 31
                || !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            try { callback.error(SpeechRecognizer.ERROR_RECOGNIZER_BUSY); }
            catch (Exception ignorado) { }
            return;
        }
        try {
            if (reconhecedor != null) reconhecedor.destroy();
            reconhecedor = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            reconhecedor.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle p) {
                    try { retorno.readyForSpeech(p); } catch (Exception i) { }
                }
                @Override public void onBeginningOfSpeech() {
                    try { retorno.beginningOfSpeech(); } catch (Exception i) { }
                }
                @Override public void onRmsChanged(float v) {
                    try { retorno.rmsChanged(v); } catch (Exception i) { }
                }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() {
                    try { retorno.endOfSpeech(); } catch (Exception i) { }
                }
                @Override public void onError(int erro) {
                    try { retorno.error(erro); } catch (Exception i) { }
                }
                @Override public void onResults(Bundle r) {
                    try { retorno.results(r); } catch (Exception i) { }
                }
                @Override public void onPartialResults(Bundle p) {
                    try { retorno.partialResults(p); } catch (Exception i) { }
                }
                @Override public void onEvent(int t, Bundle p) { }
            });
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
            reconhecedor.startListening(i);
        } catch (Exception e) {
            try { callback.error(SpeechRecognizer.ERROR_CLIENT); }
            catch (Exception ignorado) { }
        }
    }

    @Override
    protected void onCancel(Callback callback) {
        if (reconhecedor != null) reconhecedor.cancel();
    }

    @Override
    protected void onStopListening(Callback callback) {
        if (reconhecedor != null) reconhecedor.stopListening();
    }

    @Override
    public void onDestroy() {
        if (reconhecedor != null) reconhecedor.destroy();
        super.onDestroy();
    }
}
