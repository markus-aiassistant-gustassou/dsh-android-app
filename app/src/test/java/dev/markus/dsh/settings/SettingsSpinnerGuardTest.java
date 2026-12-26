package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;


/**
 * Guardas dos seletores de Configurar (hoje em diálogo Material) e da
 * sincronização do estado de rede do WebView.
 *
 * A página do DSH lê `navigator.onLine` ao carregar e escuta os eventos
 * online e offline para reconectar. Se o Chromium começar uma carga com
 * rede vista como indisponível mas sem uma transição posterior, o cliente
 * do DSH fica em Disconnected para sempre. A tela principal sincroniza o
 * estado com a conectividade real do Android antes de carregar e ao
 * voltar ao primeiro plano.
 */
public class SettingsSpinnerGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String startMarker, String endMarker) {
        int start = source.indexOf(startMarker);
        int end = source.indexOf(endMarker, start);
        assertTrue(start >= 0 ? end > start : end >= 0);
        return source.substring(start, end);
    }

    @Test
    public void choicesUseMaterialDialogAndAreDismissedOnShutdown() throws IOException {
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        assertTrue(!panel.contains("spinner.post("));
        assertTrue(!panel.contains("import android.widget.Spinner;"));
        assertTrue(panel.contains("new MaterialAlertDialogBuilder(activity)"));
        assertTrue(panel.contains(".setSingleChoiceItems("));
        assertTrue(panel.contains("activeChoiceDialog"));
        String shutdown = region(panel, "void shutdown()", "private void applyModuleChange(");
        assertTrue(shutdown.contains("dismissChoiceDialog()"));
    }

    @Test
    public void mainSyncsWebViewNetworkFromAndroidConnectivity() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String sync = region(main,
                "private void syncWebViewNetworkAvailable()",
                "private void loadPath(");
        assertTrue(sync.contains("web.setNetworkAvailable("));
        assertTrue(sync.contains("ConnectivityInspector.read("));
        // Antes de carregar (novo documento lê o estado certo) e ao retomar.
        assertTrue(region(main,
                "private void loadPath(String path)",
                "private void resetTouchBlockers()")
                .contains("syncWebViewNetworkAvailable();"));
        assertTrue(region(main,
                "protected void onResume()",
                "private boolean refreshAppliedSettings()")
                .contains("syncWebViewNetworkAvailable();"));
    }
}
