package dev.markus.dsh.lock;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * O bloqueio sobrevive à recriação da Activity subjacente sem abrir duas
 * LockActivity, aplica tela segura, trata uiMode e mostra erro de autenticação.
 */
public class LockLifecycleGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void appLockGuardSavesAndRestoresRequestingState() throws IOException {
        String guard = read("java/dev/markus/dsh/lock/AppLockGuard.java");
        assertTrue(guard.contains("onSaveInstanceState("));
        assertTrue(guard.contains("restoreState("));
        assertTrue(guard.contains("putBoolean("));
        assertTrue(guard.contains("getBoolean("));
        for (String screen : new String[]{
                "main/MainActivity.java",
                "settings/SetupActivity.java",
                "settings/SettingsDetailActivity.java",
                "credentials/CredentialsActivity.java",
                "credentials/AccessProfilesActivity.java",
                "credentials/AccessProfileEditorActivity.java",
                "diagnostics/DiagnosticsActivity.java"}) {
            String source = read("java/dev/markus/dsh/" + screen);
            assertTrue(screen + " não restaura lockGuard",
                    source.contains("lockGuard.restoreState("));
            assertTrue(screen + " não salva lockGuard",
                    source.contains("lockGuard.onSaveInstanceState("));
        }
    }

    @Test
    public void lockActivityIsSingleTopAndHandlesSecureScreenAndUiMode() throws IOException {
        String manifest = read("AndroidManifest.xml");
        String lockActivity = region(manifest,
                "android:name=\".lock.LockActivity\"",
                "/>");
        assertTrue(lockActivity.contains("android:launchMode=\"singleTop\""));
        String source = read("java/dev/markus/dsh/lock/LockActivity.java");
        String create = region(source, "protected void onCreate(",
                "protected void onResume(");
        assertTrue(create.contains("SecureScreen.apply(this)"));
        String resume = region(source, "protected void onResume()",
                "private void authenticate(");
        assertTrue(resume.contains("SecureScreen.apply(this)"));
        assertTrue(source.contains("onConfigurationChanged("));
        assertTrue(source.contains("ThemeUtil.isDark(this) != appliedDark"));
    }

    @Test
    public void lockActivityShowsAuthenticationErrorInsteadOfSilentFailure() throws IOException {
        String source = read("java/dev/markus/dsh/lock/LockActivity.java");
        String error = region(source, "public void onError(int errorCode)",
                "});");
        assertTrue(source.contains("R.id.lockError"));
        assertTrue(error.contains("R.string.lock_error"));
        assertTrue(error.contains("View.VISIBLE"));
        String layout = read("res/layout/activity_lock.xml");
        assertTrue(layout.contains("@+id/lockError"));
        for (String locale : new String[]{
                "values", "values-pt-rBR", "values-es", "values-zh-rCN"}) {
            String strings = read("res/" + locale + "/strings.xml");
            assertTrue(locale + " sem lock_error", strings.contains("name=\"lock_error\""));
        }
    }

    @Test
    public void systemCancelReopensLockWhileUserCancelClosesTask() throws IOException {
        String guard = read("java/dev/markus/dsh/lock/AppLockGuard.java");
        assertTrue(guard.contains(
                "RESULT_USER_CANCELED = Activity.RESULT_FIRST_USER"));
        String result = region(guard, "public boolean handleResult(",
                "private boolean shouldLock()");
        assertTrue(result.contains("else if (resultCode == RESULT_USER_CANCELED)"));
        assertTrue(result.contains("activity.finishAndRemoveTask();"));
        assertTrue(result.contains("showCover();"));
        assertTrue(result.contains("startLock();"));
        String activity = read("java/dev/markus/dsh/lock/LockActivity.java");
        String cancel = region(activity, "private void cancelAuth()",
                "private void cancelPendingPrompt()");
        assertTrue(cancel.contains("setResult(AppLockGuard.RESULT_USER_CANCELED)"));
    }
}
