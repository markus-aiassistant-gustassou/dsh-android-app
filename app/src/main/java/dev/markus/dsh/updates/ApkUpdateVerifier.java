package dev.markus.dsh.updates;

import dev.markus.dsh.R;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import java.io.File;
import java.util.HashSet;
import java.util.Set;




/**
 * Confere se o APK baixado é uma versão mais nova do próprio app e se a
 * assinatura combina com a do pacote instalado.
 */
public final class ApkUpdateVerifier {

    private ApkUpdateVerifier() {
    }

    /**
     * Devolve 0 quando o APK pode ser instalado ou o recurso da mensagem de
     * erro quando alguma verificação falha.
     */
    static int verify(Context context, File apk) {
        PackageManager manager = context.getPackageManager();
        String packageName = context.getPackageName();
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? PackageManager.GET_SIGNING_CERTIFICATES
                : PackageManager.GET_SIGNATURES;
        PackageInfo installed;
        PackageInfo archive;
        try {
            installed = manager.getPackageInfo(packageName, flags);
            archive = manager.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        } catch (Exception error) {
            return R.string.update_error_package;
        }
        if (archive == null || !packageName.equals(archive.packageName)) {
            return R.string.update_error_package;
        }
        if (versionCode(archive) <= versionCode(installed)) {
            return R.string.update_error_version;
        }
        if (!sameSignatures(installed, archive)) {
            return R.string.update_error_signature;
        }
        return 0;
    }

    @SuppressWarnings("deprecation")
    private static long versionCode(PackageInfo info) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return info.getLongVersionCode();
        }
        return info.versionCode;
    }

    @SuppressWarnings("deprecation")
    private static Set<String> signatures(PackageInfo info) {
        Signature[] values;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (info.signingInfo == null) {
                return new HashSet<>();
            }
            values = info.signingInfo.getApkContentsSigners();
        } else {
            values = info.signatures;
        }
        Set<String> result = new HashSet<>();
        if (values != null) {
            for (Signature signature : values) {
                result.add(signature.toCharsString());
            }
        }
        return result;
    }

    private static boolean sameSignatures(PackageInfo installed, PackageInfo archive) {
        Set<String> installedSignatures = signatures(installed);
        Set<String> archiveSignatures = signatures(archive);
        return !installedSignatures.isEmpty()
                && installedSignatures.equals(archiveSignatures);
    }
}
