package br.com.korvil.kl.telinha;
import android.app.Activity;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import java.util.function.Consumer;
/** Confirmacao por digital conferida pelo Android; nada fica guardado. */
final class DigitalKai {
    private DigitalKai() { }
    static void confirmar(Activity a, Consumer<Boolean> retorno) {
        try {
            if (Build.VERSION.SDK_INT < 28) { retorno.accept(false); return; }
            BiometricPrompt prompt = new BiometricPrompt.Builder(a)
                    .setTitle("KORVIL")
                    .setSubtitle("Confirma por digital")
                    .setNegativeButton("Cancelar", a.getMainExecutor(),
                            (d, w) -> retorno.accept(false))
                    .build();
            prompt.authenticate(new CancellationSignal(), a.getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationSucceeded(
                                BiometricPrompt.AuthenticationResult r) {
                            retorno.accept(true);
                        }
                        @Override public void onAuthenticationError(
                                int codigo, CharSequence msg) {
                            retorno.accept(false);
                        }
                    });
        } catch (Exception e) { retorno.accept(false); }
    }
}
