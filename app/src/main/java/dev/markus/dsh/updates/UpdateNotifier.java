package dev.markus.dsh.updates;

import android.content.Context;

import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.notifications.NotificationCenter;

/**
 * Aviso do Android para uma versão nova do app. A deduplicação é feita pela
 * última versão avisada, guardada no arquivo do aviso de atualização.
 */
final class UpdateNotifier {

    private UpdateNotifier() {
    }

    static boolean notifyIfNeeded(Context context, String availableVersion) {
        Context app = context.getApplicationContext();
        String installed = UpdateChecker.installedVersion(app);
        boolean updateNotify = AppModules.isEnabled(app, ModuleId.UPDATE_NOTIFY);
        boolean androidNotify = AppModules.isEnabled(
                app, ModuleId.UPDATE_NOTIFY_ANDROID);
        if (!UpdateNoticeRules.shouldShowAndroidNotification(
                updateNotify, androidNotify, availableVersion, installed,
                UpdateNoticeStore.lastNotifiedVersion(app))) {
            return false;
        }
        if (!NotificationCenter.notifyUpdateAvailable(app, availableVersion)) {
            return false;
        }
        UpdateNoticeStore.setLastNotifiedVersion(app, availableVersion);
        return true;
    }

    static void cancelAndReset(Context context) {
        Context app = context.getApplicationContext();
        NotificationCenter.cancelUpdateAvailable(app);
        UpdateNoticeStore.clearLastNotifiedVersion(app);
    }
}
