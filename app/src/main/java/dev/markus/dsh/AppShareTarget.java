package dev.markus.dsh;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Liga ou desliga o componente que recebe compartilhamentos, para o DSH
 * aparecer ou sumir da lista de destinos do Android.
 */
final class AppShareTarget {

    private AppShareTarget() {
    }

    static void sync(Context context) {
        boolean enabled = AppModules.isEnabled(context, ModuleId.SHARE_TARGET);
        ComponentName component = new ComponentName(context, ShareReceiveActivity.class);
        int state = enabled
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        try {
            context.getPackageManager().setComponentEnabledSetting(
                    component, state, PackageManager.DONT_KILL_APP);
        } catch (Exception ignored) {
            // O sistema pode recusar enquanto o pacote está sendo atualizado.
        }
    }
}
