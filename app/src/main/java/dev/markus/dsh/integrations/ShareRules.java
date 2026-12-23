package dev.markus.dsh.integrations;

import java.util.Locale;
import dev.markus.dsh.downloads.DownloadRules;

/**
 * Regras puras do compartilhamento de texto, imagens e documentos para o DSH.
 */
public final class ShareRules {

    public static final int MAX_FILES = 10;
    public static final long MAX_FILE_BYTES = 50L * 1024 * 1024;
    public static final long MAX_TOTAL_BYTES = 100L * 1024 * 1024;
    public static final int CHUNK_BYTES = 128 * 1024;

    private ShareRules() {
    }

    public static String combineSubjectAndText(String subject, String text) {
        String safeSubject = subject == null ? "" : subject.trim();
        String safeText = text == null ? "" : text.trim();
        if (safeSubject.isEmpty()) {
            return safeText;
        }
        if (safeText.isEmpty()) {
            return safeSubject;
        }
        if (safeText.toLowerCase(Locale.ROOT)
                .contains(safeSubject.toLowerCase(Locale.ROOT))) {
            return safeText;
        }
        return safeSubject + "\n\n" + safeText;
    }

    public static boolean isSupportedMime(String mime) {
        if (mime == null) {
            return false;
        }
        String normalized = mime.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return false;
        }
        if (normalized.startsWith("image/") || normalized.startsWith("text/")) {
            return true;
        }
        if ("application/pdf".equals(normalized)
                || "application/json".equals(normalized)
                || "application/zip".equals(normalized)
                || "application/x-zip-compressed".equals(normalized)
                || "application/octet-stream".equals(normalized)
                || "application/rtf".equals(normalized)
                || "application/epub+zip".equals(normalized)
                || "application/msword".equals(normalized)
                || "application/vnd.ms-excel".equals(normalized)
                || "application/vnd.ms-powerpoint".equals(normalized)
                || "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        .equals(normalized)
                || "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        .equals(normalized)
                || "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        .equals(normalized)
                || "application/vnd.oasis.opendocument.text".equals(normalized)
                || "application/vnd.oasis.opendocument.spreadsheet".equals(normalized)
                || "application/vnd.oasis.opendocument.presentation".equals(normalized)) {
            return true;
        }
        return false;
    }

    public static boolean isAllowedFileSize(long size) {
        return size >= 0 && size <= MAX_FILE_BYTES;
    }

    public static boolean canAcceptFile(int currentCount, long currentTotal, long newSize) {
        if (currentCount < 0 || currentCount >= MAX_FILES
                || currentTotal < 0 || currentTotal > MAX_TOTAL_BYTES
                || !isAllowedFileSize(newSize)) {
            return false;
        }
        return newSize <= MAX_TOTAL_BYTES - currentTotal;
    }

    public static String sanitizeName(String raw) {
        String safe = DownloadRules.sanitize(raw);
        return safe.isEmpty() ? "arquivo" : safe;
    }

    public static String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        String name = fileName.trim().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        String extension = name.substring(dot + 1);
        return extension.matches("[a-z0-9]+") ? extension : "";
    }

    public static int chunkCount(long size) {
        if (size <= 0) {
            return 0;
        }
        return (int) ((size + CHUNK_BYTES - 1L) / CHUNK_BYTES);
    }
}
