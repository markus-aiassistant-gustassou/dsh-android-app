package dev.markus.dsh.integrations;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import dev.markus.dsh.R;
import dev.markus.dsh.main.MainActivity;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotifyService;

/**
 * Bloco das Configurações Rápidas que reflete a sessão/monitoramento e abre o
 * app quando tocado.
 */
public class DshTileService extends TileService {

    public static void refresh(Context context) {
        if (context == null) {
            return;
        }
        try {
            TileService.requestListeningState(context,
                    new ComponentName(context, DshTileService.class));
        } catch (Exception ignored) {
            // O bloco pode não estar disponível neste Android.
        }
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean active = TileRules.isActive(
                NotificationCenter.isSessionActive(),
                NotifyService.isRunning());
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setSubtitle(getString(active
                ? R.string.tile_subtitle_active
                : R.string.tile_subtitle_inactive));
        tile.updateTile();
    }

    @Override
    @SuppressLint("StartActivityAndCollapseDeprecated")
    public void onClick() {
        super.onClick();
        updateTile();
        Intent intent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            PendingIntent pending = PendingIntent.getActivity(this, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            try {
                startActivityAndCollapse(pending);
                return;
            } catch (Exception ignored) {
                // Alguns fabricantes recusam o PendingIntent; cai no caminho legado.
            }
        }
        try {
            startActivityAndCollapse(intent);
        } catch (Exception ignored) {
            // Sem permissão/estado para abrir; o bloco continua inativo.
        }
    }
}
