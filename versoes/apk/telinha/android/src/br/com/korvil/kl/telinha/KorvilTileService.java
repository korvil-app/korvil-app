package br.com.korvil.kl.telinha;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Botão do corvo KORVIL no menu superior do Android.
 * V137 (ordem do Criador 25/12): clicar SO liga ou desliga o
 * funcionamento do KORVIL e do Kai juntos. Ao ativar NAO mostra
 * nenhum menu na tela e NAO abre menu de configuracoes do Kai.
 * E so ligar/desligar. Segurar abre as configurações
 * (QS_TILE_PREFERENCES), como antes.
 */
public class KorvilTileService extends TileService {
    @Override
    public void onStartListening() {
        atualizarTile();
    }

    @Override
    public void onClick() {
        // V137: so liga/desliga. Nenhum menu na tela ao ativar,
        // nenhum menu de configuracoes do Kai, nenhuma tela aberta.
        Intent chamar = new Intent(this, OverlayService.class);
        chamar.setAction(OverlayService.ACAO_POPUP);
        try {
            startForegroundService(chamar);
        } catch (Exception e) {
            try { startService(chamar); } catch (Exception ignorado) { }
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
