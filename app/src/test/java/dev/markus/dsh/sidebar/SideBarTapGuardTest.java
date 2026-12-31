package dev.markus.dsh.sidebar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do toque duplo na barra lateral: cada botão da barra e a abertura
 * de Configurações só podem disparar uma ação por toque repetido.
 */
public class SideBarTapGuardTest {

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
        assertTrue("marcador ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void dragButtonsGateTheirClick() throws IOException {
        String drag = read("java/dev/markus/dsh/sidebar/SideBarDragController.java");
        assertTrue(drag.contains("import android.os.SystemClock;"));
        String install = region(drag, "void installSideDrag(", "button.setOnTouchListener(");
        assertTrue(install.contains("final SideBarTapGate tapGate = new SideBarTapGate();"));
        assertTrue(install.contains("tapGate.allow(SystemClock.elapsedRealtime())"));
        assertTrue(install.contains("tapAction.run();"));
        assertFalse("clique sem guarda de repetição",
                install.contains("button.setOnClickListener(v -> tapAction.run());"));
    }

    @Test
    public void directButtonsUseTapGateHelper() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        assertTrue(controller.contains("import android.os.SystemClock;"));
        String helper = region(controller, "private void installTap(",
                "public void install()");
        assertTrue(helper.contains(
                "private void installTap(View button, Runnable action)"));
        assertTrue(helper.contains(
                "private void installTap(View button, SideBarTapGate tapGate, Runnable action)"));
        assertTrue(helper.contains("button.setOnClickListener("));
        assertTrue(helper.contains("tapGate.allow(SystemClock.elapsedRealtime())"));
        assertTrue(controller.contains("installTap(settingsFallback, listener::openSettings);"));
        assertTrue(controller.contains(
                "private final SideBarTapGate barToggleTapGate = new SideBarTapGate();"));
        assertTrue(controller.contains(
                "installTap(button, barToggleTapGate, () -> setBarHidden(true));"));
        assertTrue(controller.contains(
                "installTap(restoreBar, barToggleTapGate, () -> setBarHidden(false));"));
        assertTrue(controller.contains("installTap(floatingGrip, () -> {"));
        assertFalse("engrenagem de reserva sem guarda",
                controller.contains(
                        "settingsFallback.setOnClickListener(v -> listener.openSettings());"));
    }

    @Test
    public void settingsLaunchDoesNotStackTwice() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("private boolean settingsLaunchPending;"));
        String open = region(main, "private void openSettings()", "private void toggleFullscreen()");
        int check = open.indexOf("if (settingsLaunchPending)");
        int mark = open.indexOf("settingsLaunchPending = true;");
        int launch = open.indexOf("startActivityForResult(");
        assertTrue("verifica a flag antes de abrir", check >= 0 && mark > check);
        assertTrue("marca a flag antes de abrir", launch > mark);
        assertTrue(open.substring(launch).contains("SetupActivity.class"));
        String resume = region(main, "protected void onResume()", "protected void onPause()");
        int cleared = resume.indexOf("settingsLaunchPending = false;");
        assertTrue("limpa a flag ao voltar", cleared >= 0);
        int lockReturn = resume.indexOf("if (lockGuard != null");
        assertTrue("limpa antes dos retornos antecipados",
                lockReturn < 0 || cleared < lockReturn);
    }
}
