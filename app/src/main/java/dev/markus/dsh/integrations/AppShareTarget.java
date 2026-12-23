package dev.markus.dsh.integrations;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;



/**
 * Liga ou desliga o componente que recebe compartilhamentos, para o DSH
 * aparecer ou sumir da lista de destinos do Android.
 */
public final class AppShareTarget {

    private AppShareTarget() {
    }

    public static void sync(Context context) {
        boolean enabled = AppModules.isEnabled(context, ModuleId.SHARE_TARGET);
        ComponentName component = new ComponentName(context, ShareReceiveActivity.class);
        int state = enabled
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        try {
            int current = context.getPackageManager()
                    .getComponentEnabledSetting(component);
            if (current != state) {
                context.getPackageManager().setComponentEnabledSetting(
                        component, state, PackageManager.DONT_KILL_APP);
            }
        } catch (Exception ignored) {
            // O sistema pode recusar enquanto o pacote está sendo atualizado.
        }
    }
}
