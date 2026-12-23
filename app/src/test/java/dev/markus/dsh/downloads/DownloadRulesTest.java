package dev.markus.dsh.downloads;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class DownloadRulesTest {

    @Test
    public void classifiesSchemes() {
        assertEquals(DownloadRules.Scheme.HTTP, DownloadRules.schemeOf("http://x/a"));
        assertEquals(DownloadRules.Scheme.HTTP, DownloadRules.schemeOf("HTTPS://x/a"));
        assertEquals(DownloadRules.Scheme.BLOB, DownloadRules.schemeOf("blob:http://x/1"));
        assertEquals(DownloadRules.Scheme.DATA, DownloadRules.schemeOf("data:text/plain,oi"));
        assertEquals(DownloadRules.Scheme.OTHER, DownloadRules.schemeOf("file:///a"));
    }

    @Test
    public void readsDispositionFileName() {
        assertEquals("relatorio.pdf", DownloadRules.fileNameFromDisposition(
                "attachment; filename=\"relatorio.pdf\"; size=10"));
        assertEquals("relatorio final.pdf", DownloadRules.fileNameFromDisposition(
                "attachment; filename=relatorio final.pdf"));
        assertEquals("meu arquivo.pdf", DownloadRules.fileNameFromDisposition(
                "attachment; filename*=UTF-8''meu%20arquivo.pdf"));
        assertEquals("relatório 2026.xlsx", DownloadRules.fileNameFromDisposition(
                "attachment; filename*=UTF-8''relat%C3%B3rio%202026.xlsx"));
    }

    @Test
    public void suggestsNameFromUrlOrMime() {
        assertEquals("foto.png", DownloadRules.suggestName(
                "http://192.0.2.10/arquivos/foto.png?x=1", null, "image/png"));
        assertEquals("download.pdf", DownloadRules.suggestName(
                "http://192.0.2.10/", null, "application/pdf"));
        assertEquals("anexo.pdf", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", "attachment; filename=\"anexo.pdf\"",
                "application/octet-stream"));
        assertEquals("download.txt", DownloadRules.suggestName(
                "data:text/plain;base64,b2k=", null, "text/plain"));
        assertEquals("download.png", DownloadRules.suggestName(
                "data:image/png;base64,b2s=", null, null));
    }

    @Test
    public void doesNotInventBinForMissingOrWildcardMime() {
        assertEquals("baixar", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, null));
        assertEquals("baixar", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "image/*"));
        assertEquals("baixar.bin", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "application/octet-stream"));
        assertEquals("baixar", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "text/javascript"));
        assertEquals("baixar", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "application/sql"));
        assertEquals("download.txt", DownloadRules.suggestName(
                "data:;base64,b2s=", null, null));
        assertEquals("", DownloadRules.concreteMime("image/*"));
        assertEquals("", DownloadRules.concreteMime(null));
        assertEquals("image/png", DownloadRules.concreteMime("image/png; charset=utf-8"));
    }

    @Test
    public void extensionForMimeCoversDocumentsAndMedia() {
        assertEquals("baixar.md", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "text/markdown"));
        assertEquals("baixar.xml", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "application/xml"));
        assertEquals("baixar.avif", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null, "image/avif"));
        assertEquals("baixar.docx", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
        assertEquals("baixar.xlsx", DownloadRules.suggestName(
                "http://192.0.2.10/baixar", null,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        assertEquals("download.txt", DownloadRules.suggestName(
                "data:,oi", null, null));
    }

    @Test
    public void pendingDownloadNameExpires() {
        assertTrue(DownloadRules.isPendingNameFresh(1000L, 1000L));
        assertTrue(DownloadRules.isPendingNameFresh(
                1000L, 1000L + DownloadRules.PENDING_NAME_TTL_MS));
        assertFalse(DownloadRules.isPendingNameFresh(
                1000L, 1000L + DownloadRules.PENDING_NAME_TTL_MS + 1L));
        assertFalse(DownloadRules.isPendingNameFresh(0L, 2000L));
        assertFalse(DownloadRules.isPendingNameFresh(2000L, 1000L));
    }

    @Test
    public void suggestsBlobNameWithoutForcingBin() {
        assertEquals("123e4567-e89b-12d3-a456-426614174000",
                DownloadRules.suggestBlobName(
                        "blob:http://192.0.2.10/123e4567-e89b-12d3-a456-426614174000"));
        assertEquals("foto.png",
                DownloadRules.suggestBlobName("blob:http://192.0.2.10/foto.png?v=1"));
        assertEquals("", DownloadRules.suggestBlobName(null));
    }

    @Test
    public void sanitizesTraversalAndReservedCharacters() {
        assertEquals("passwd", DownloadRules.sanitize("../../etc/passwd"));
        assertEquals("a_b_c.txt", DownloadRules.sanitize("a:b?c.txt"));
        assertEquals("_CON", DownloadRules.sanitize("CON"));
        assertEquals("", DownloadRules.sanitize(".."));
        assertEquals(100, DownloadRules.sanitize(
                "nome_muito_longo_para_teste_de_limite_" + repeat('x', 120)
                        + ".pdf").length());
        assertTrue(DownloadRules.sanitize(repeat('x', 120) + ".pdf").endsWith(".pdf"));
    }

    @Test
    public void suggestsNameForLocalFileWithoutUrlParsing() {
        assertEquals("relatorio_.pdf#1",
                DownloadRules.suggestNameForFile(
                        "relatorio?.pdf#1", null, "application/pdf"));
        assertEquals("um%20dois#3.txt",
                DownloadRules.suggestNameForFile(
                        "um%20dois#3", null, "text/plain"));
        assertEquals("anexo.pdf",
                DownloadRules.suggestNameForFile(
                        "ignorado.png", "attachment; filename=\"anexo.pdf\"",
                        "image/png"));
        assertEquals("download.png",
                DownloadRules.suggestNameForFile("", null, "image/png"));
    }

    @Test
    public void respectsBlobSizeLimit() {
        assertTrue(DownloadRules.isAllowedBlobSize(0));
        assertTrue(DownloadRules.isAllowedBlobSize(DownloadRules.MAX_BLOB_BYTES));
        assertFalse(DownloadRules.isAllowedBlobSize(DownloadRules.MAX_BLOB_BYTES + 1));
        assertFalse(DownloadRules.isAllowedBlobSize(-1));
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            builder.append(value);
        }
        return builder.toString();
    }
}
