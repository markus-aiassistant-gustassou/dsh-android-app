package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;


/**
 * Guarda do vínculo dos seletores de Configurar e da sincronização do
 * estado de rede do WebView.
 *
 * O ouvinte de seleção do Spinner precisa ser registrado só depois do
 * vínculo inicial: um evento inicial de seleção, disparado pelo próprio
 * Spinner ao receber o adaptador, pode gravar um valor errado por cima da
 * escolha do usuário ou fazer a guarda de posição descartar a escolha real
 * (relato de barra presa em 8 atalhos na 0.50.1, sem o problema na 0.48.0).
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
    public void spinnerListenerRegisteredAfterInitialBinding() throws IOException {
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        String bind = region(panel,
                "private void bindSpinner(",
                "void updateNotifyUi()");
        assertTrue(bind.contains("spinner.post("));
        assertTrue(bind.indexOf("spinner.setSelection(safe, false);")
                < bind.indexOf("spinner.post("));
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
