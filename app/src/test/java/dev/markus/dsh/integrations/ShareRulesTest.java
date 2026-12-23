package dev.markus.dsh.integrations;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShareRulesTest {

    @Test
    public void combinesSubjectAndTextWithoutDuplicatingTheTitle() {
        assertEquals("Assunto\n\nTexto",
                ShareRules.combineSubjectAndText("Assunto", "Texto"));
        assertEquals("Texto", ShareRules.combineSubjectAndText(null, "Texto"));
        assertEquals("Texto", ShareRules.combineSubjectAndText("  ", "Texto"));
        assertEquals("Assunto", ShareRules.combineSubjectAndText("Assunto", null));
        assertEquals("Texto com Assunto dentro",
                ShareRules.combineSubjectAndText("Assunto", "Texto com Assunto dentro"));
        assertEquals("texto com assunto dentro",
                ShareRules.combineSubjectAndText("Assunto", "texto com assunto dentro"));
    }

    @Test
    public void acceptsImagesTextsDocumentsAndGenericFiles() {
        assertTrue(ShareRules.isSupportedMime("image/png"));
        assertTrue(ShareRules.isSupportedMime("text/plain"));
        assertTrue(ShareRules.isSupportedMime("text/html"));
        assertTrue(ShareRules.isSupportedMime("application/pdf"));
        assertTrue(ShareRules.isSupportedMime("application/json"));
        assertTrue(ShareRules.isSupportedMime("application/zip"));
        assertTrue(ShareRules.isSupportedMime("application/octet-stream"));
        assertTrue(ShareRules.isSupportedMime(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
        assertFalse(ShareRules.isSupportedMime("video/mp4"));
        assertFalse(ShareRules.isSupportedMime(""));
        assertFalse(ShareRules.isSupportedMime(null));
    }

    @Test
    public void enforcesFileAndTotalLimits() {
        assertTrue(ShareRules.isAllowedFileSize(0));
        assertTrue(ShareRules.isAllowedFileSize(ShareRules.MAX_FILE_BYTES));
        assertFalse(ShareRules.isAllowedFileSize(ShareRules.MAX_FILE_BYTES + 1));
        assertFalse(ShareRules.isAllowedFileSize(-1));

        assertTrue(ShareRules.canAcceptFile(0, 0, 100));
        assertTrue(ShareRules.canAcceptFile(ShareRules.MAX_FILES - 1,
                ShareRules.MAX_TOTAL_BYTES - 100, 100));
        assertFalse(ShareRules.canAcceptFile(ShareRules.MAX_FILES, 0, 1));
        assertFalse(ShareRules.canAcceptFile(0, ShareRules.MAX_TOTAL_BYTES, 1));
        assertFalse(ShareRules.canAcceptFile(0, 0, ShareRules.MAX_FILE_BYTES + 1));
    }

    @Test
    public void sanitizesNamesAndCountsTransferChunks() {
        assertEquals("relatorio.pdf", ShareRules.sanitizeName("../../relatorio.pdf"));
        assertEquals("arquivo", ShareRules.sanitizeName(".."));
        assertEquals(0, ShareRules.chunkCount(0));
        assertEquals(1, ShareRules.chunkCount(1));
        assertEquals(1, ShareRules.chunkCount(ShareRules.CHUNK_BYTES));
        assertEquals(2, ShareRules.chunkCount(ShareRules.CHUNK_BYTES + 1));
    }

    @Test
    public void extractsExtensionForGenericMimeResolution() {
        assertEquals("pdf", ShareRules.extensionOf("relatorio.PDF"));
        assertEquals("gz", ShareRules.extensionOf("backup.tar.gz"));
        assertEquals("", ShareRules.extensionOf("sem_extensao"));
        assertEquals("", ShareRules.extensionOf("ponto_final."));
        assertEquals("", ShareRules.extensionOf(".oculto"));
        assertEquals("", ShareRules.extensionOf("nome.com espaco"));
        assertEquals("", ShareRules.extensionOf(null));
    }
}
