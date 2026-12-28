package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * A importação cifrada compara os perfis já no formato portátil: só depois
 * do plano é que os aceitos são convertidos para o formato guardado.
 * Converter antes recifra as senhas com IV novo e a igualdade exata do
 * plano deixa de reconhecer um perfil repetido.
 */
public class ProfileImportOrderGuardTest {

    private static String readSection() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/settings/ProfileSection.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/settings/ProfileSection.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("marcador ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void portableImportPlansBeforeConvertingAcceptedProfiles()
            throws IOException {
        String decrypt = region(readSection(),
                "private void decryptImport(", "private void trackPasswordDialog(");

        int toPortable = decrypt.indexOf("ProfileCredentialTransfer.toPortableSettings(");
        int plan = decrypt.indexOf("CustomProfileImportRules.plan(");
        int toStored = decrypt.indexOf("ProfileCredentialTransfer.toStoredSettings(");

        assertTrue("existentes devem virar portátil antes do plano", toPortable >= 0);
        assertTrue("plano portable x portable ausente", plan > toPortable);
        assertTrue("só os aceitos viram stored, depois do plano",
                toStored > plan);
        assertTrue(decrypt.contains("plan.accepted"));
        assertTrue(decrypt.contains("CustomProfileStore.loadAll(appContext)"));
    }
}
