package br.com.korvil.kl.telinha;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Botão KORVIL no menu superior do Android (painel rápido):
 * tocar liga/desliga o Kai (escuta do nome + bolinha), mostrando
 * estado ativo/inativo. Ele adiciona uma vez editando o painel.
 */
public class KorvilTileService extends TileService {
    @Override
    public void onStartListening() {
        atualizarTile();
    }

    @Override
    public void onClick() {
        if (OverlayService.rodando) {
            Intent desligar = new Intent(this, OverlayService.class);
            desligar.setAction(OverlayService.ACAO_DESLIGAR);
            startService(desligar);
        } else if (Settings.canDrawOverlays(this)) {
            Intent ligar = new Intent(this, OverlayService.class);
            ligar.setAction(OverlayService.ACAO_BOLHA);
            startForegroundService(ligar);
            Intent voz = new Intent(this, OverlayService.class);
            voz.setAction(OverlayService.ACAO_VOZ);
            startForegroundService(voz);
        } else {
            Intent app = new Intent(this, PermissoesActivity.class);
            app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(app);
        }
        new android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed(this::atualizarTile, 600);
    }

    private void atualizarTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean ligado = OverlayService.rodando;
        tile.setLabel("KORVIL");
        tile.setIcon(Icon.createWithResource(this, R.drawable.kai));
        tile.setState(ligado ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(ligado ? "Kai ligado" : "Kai desligado");
        }
        tile.updateTile();
    }
}
