package br.com.korvil.kl.telinha;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Botão do corvo KORVIL no menu superior do Android.
 * V121: ALTERNA liga/desliga a cada toque: ligado abre o pop-up e
 * liga a voz; desligado some da tela e desliga a voz, sem travar.
 * Segurar abre as configurações (QS_TILE_PREFERENCES).
 */
public class KorvilTileService extends TileService {
    @Override
    public void onStartListening() {
        atualizarTile();
    }

    @Override
    public void onClick() {
        if (Settings.canDrawOverlays(this)) {
            Intent chamar = new Intent(this, OverlayService.class);
            chamar.setAction(OverlayService.ACAO_POPUP);
            try {
                startForegroundService(chamar);
            } catch (Exception e) {
                Intent app = new Intent(this, MainActivity.class);
                app.setAction(MainActivity.ACAO_ASSISTENTE);
                app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivityAndCollapse(app);
            }
        } else {
            Intent permissoes = new Intent(this, PermissoesActivity.class);
            permissoes.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(permissoes);
        }
        new android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed(this::atualizarTile, 600);
    }

    private void atualizarTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean ouvindo = Automacoes.tileTopoLigado(this); // V123 estado guardado
        tile.setLabel("KORVIL");
        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_corvo_kai));
        tile.setState(ouvindo ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(ouvindo
                    ? "Ligado — toque para desligar"
                    : "Desligado — toque para ligar");
        }
        tile.updateTile();
    }
}
