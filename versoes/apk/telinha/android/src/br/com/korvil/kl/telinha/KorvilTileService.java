package br.com.korvil.kl.telinha;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Botão KORVIL no menu superior do Android (painel rápido).
 * v18: UM toque chama o Kai (bolinha + chat aberto + escuta, bip e
 * "Estou te ouvindo, Criador") — antes um toque desligava o serviço
 * e parecia que nada acontecia. Segurar abre as configurações e
 * permissões do Kai (QS_TILE_PREFERENCES no manifesto).
 * O que esse botão vai virar depois ele ainda vai definir; por
 * enquanto chamar o Kai é o comportamento mínimo, sem inventar modos.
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
            chamar.setAction(OverlayService.ACAO_ASSISTENTE);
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
        boolean ouvindo = OverlayService.rodando;
        tile.setLabel("KORVIL");
        tile.setIcon(Icon.createWithResource(this, R.drawable.kai));
        tile.setState(ouvindo ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(ouvindo
                    ? "K-A.I ouvindo — toque para chamar"
                    : "Toque para chamar o K-A.I");
        }
        tile.updateTile();
    }
}
