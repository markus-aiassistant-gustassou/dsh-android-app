package dev.markus.dsh.downloads;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;



/**
 * Regras puras para nomes, tipos e limites de download.
 */
public final class DownloadRules {

    public enum Scheme {
        HTTP,
        BLOB,
        DATA,
        OTHER
    }

    static final long MAX_BLOB_BYTES = 100L * 1024L * 1024L;
    public static final long PENDING_NAME_TTL_MS = 5000L;
    public static final long BLOB_SESSION_IDLE_MS = 5L * 60L * 1000L;
    private static final int MAX_NAME_LENGTH = 100;

    private DownloadRules() {
    }

    public static Scheme schemeOf(String url) {
        String value = url == null ? "" : url.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith("http://") || value.startsWith("https://")) {
            return Scheme.HTTP;
        }
        if (value.startsWith("blob:")) {
            return Scheme.BLOB;
        }
        if (value.startsWith("data:")) {
            return Scheme.DATA;
        }
        return Scheme.OTHER;
    }

    public static boolean isAllowedBlobSize(long bytes) {
        return bytes >= 0 && bytes <= MAX_BLOB_BYTES;
    }

    /**
     * A conclusão de um download blob só vale quando o total escrito bate
     * com o tamanho que a página declarou no início. Declarado inválido
     * (negativo) nunca fecha a conta.
     */
    public static boolean matchesDeclaredSize(long expected, long written) {
        return expected >= 0 && written == expected;
    }

    /**
     * Lê um tamanho declarado pela página sem aceitar NaN, infinito,
     * negativos ou frações. JSONObject.optLong converte Double.NaN em 0L,
     * então a checagem precisa acontecer antes da conversão.
     */
    public static long validatedSize(Number value) {
        if (value == null) {
            return -1L;
        }
        double number = value.doubleValue();
        if (Double.isNaN(number) || Double.isInfinite(number)
                || number < 0d || number != Math.floor(number)
                || number > (double) Long.MAX_VALUE) {
            return -1L;
        }
        return (long) number;
    }

    public static boolean isPendingNameFresh(long savedAtMs, long nowMs) {
        return savedAtMs > 0L && nowMs >= savedAtMs
                && nowMs - savedAtMs <= PENDING_NAME_TTL_MS;
    }

    /**
     * Uma sessao de download blob so expira por ociosidade. O relogio para
     * tras nao pode encerrar um download valido, e o limite exato ainda vale.
     */
    public static boolean isBlobSessionExpired(long lastActivityMs, long nowMs) {
        return nowMs > lastActivityMs
                && nowMs - lastActivityMs > BLOB_SESSION_IDLE_MS;
    }

    public static String concreteMime(String mimeType) {
        String mime = mimeType == null ? "" : mimeType.trim().toLowerCase(Locale.ROOT);
        int semicolon = mime.indexOf(';');
        if (semicolon >= 0) {
            mime = mime.substring(0, semicolon).trim();
        }
        if (mime.isEmpty() || mime.indexOf('*') >= 0) {
            return "";
        }
        int slash = mime.indexOf('/');
        if (slash <= 0 || slash == mime.length() - 1
                || mime.indexOf('/', slash + 1) >= 0) {
            return "";
        }
        return mime.matches("[a-z0-9.+-]+/[a-z0-9.+-]+") ? mime : "";
    }

    public static String suggestBlobName(String url) {
        return sanitize(fileNameFromUrl(url));
    }

    public static String suggestName(String url, String contentDisposition, String mimeType) {
        if (url != null && url.trim().toLowerCase(Locale.ROOT).startsWith("data:")) {
            String value = url.trim().substring("data:".length());
            int comma = value.indexOf(',');
            String header = comma >= 0 ? value.substring(0, comma) : value;
            int semicolon = header.indexOf(';');
            String mime = semicolon >= 0 ? header.substring(0, semicolon) : header;
            if (mime.isEmpty()) {
                return "download.txt";
            }
            String extension = extensionForMime(mime);
            return "download." + (extension.isEmpty() ? "bin" : extension);
        }
        String name = fileNameFromDisposition(contentDisposition);
        if (name.isEmpty()) {
            name = fileNameFromUrl(url);
        }
        return finishName(name, mimeType);
    }

    /**
     * Nome sugerido por um arquivo local já conhecido (por exemplo,
     * a[download] ou um blob). Não passa pela análise de URL.
     */
    public static String suggestNameForFile(String fileName, String contentDisposition,
                                            String mimeType) {
        String name = fileNameFromDisposition(contentDisposition);
        if (name.isEmpty()) {
            name = fileName == null ? "" : fileName;
        }
        return finishName(name, mimeType);
    }

    private static String finishName(String rawName, String mimeType) {
        String name = rawName == null ? "" : rawName;
        String sanitized = sanitize(name);
        if (sanitized.isEmpty()) {
            sanitized = "download";
        }
        int dot = sanitized.lastIndexOf('.');
        if (dot <= 0 || dot == sanitized.length() - 1) {
            String extension = extensionForMime(mimeType);
            if (!extension.isEmpty()) {
                sanitized = sanitized + "." + extension;
            }
        }
        return sanitize(sanitized);
    }

    static String fileNameFromDisposition(String header) {
        if (header == null || header.isEmpty()) {
            return "";
        }
        String lower = header.toLowerCase(Locale.ROOT);
        int star = lower.indexOf("filename*=");
        if (star >= 0) {
            String value = parameterValue(header, star + "filename*=".length());
            int firstTick = value.indexOf('\'');
            if (firstTick >= 0) {
                int secondTick = value.indexOf('\'', firstTick + 1);
                if (secondTick >= 0) {
                    value = value.substring(secondTick + 1);
                }
            }
            String decoded = percentDecode(value);
            if (!decoded.trim().isEmpty()) {
                return decoded.trim();
            }
        }
        int plain = lower.indexOf("filename=");
        if (plain >= 0) {
            String value = parameterValue(header, plain + "filename=".length());
            if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length() - 1);
            }
            value = value.replace("\\\"", "\"");
            if (!value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    static String fileNameFromUrl(String url) {
        if (url == null) {
            return "";
        }
        String value = url.trim();
        int query = value.indexOf('?');
        if (query >= 0) {
            value = value.substring(0, query);
        }
        int fragment = value.indexOf('#');
        if (fragment >= 0) {
            value = value.substring(0, fragment);
        }
        int slash = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        String last = slash >= 0 ? value.substring(slash + 1) : value;
        return percentDecode(last).trim();
    }

    public static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        int slash = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        if (slash >= 0) {
            value = value.substring(slash + 1);
        }
        StringBuilder clean = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 32 || c == 127 || c == '<' || c == '>' || c == ':'
                    || c == '"' || c == '|' || c == '?' || c == '*') {
                clean.append('_');
            } else {
                clean.append(c);
            }
        }
        String result = clean.toString().trim();
        while (result.endsWith(".") || result.endsWith(" ")) {
            result = result.substring(0, result.length() - 1);
        }
        if (result.isEmpty() || ".".equals(result) || "..".equals(result)) {
            return "";
        }
        String upper = result.toUpperCase(Locale.ROOT);
        int dot = upper.indexOf('.');
        String base = dot >= 0 ? upper.substring(0, dot) : upper;
        if (base.matches("CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]")) {
            result = "_" + result;
        }
        if (result.length() > MAX_NAME_LENGTH) {
            int extensionDot = result.lastIndexOf('.');
            String extension = extensionDot > 0
                    && result.length() - extensionDot <= 16
                    ? result.substring(extensionDot) : "";
            int keep = MAX_NAME_LENGTH - extension.length();
            int cut = Math.max(1, keep);
            if (cut < result.length()
                    && Character.isHighSurrogate(result.charAt(cut - 1))
                    && Character.isLowSurrogate(result.charAt(cut))) {
                cut--;
            }
            String stem = result.substring(0, Math.max(0, cut));
            while (stem.endsWith(" ") || stem.endsWith(".")) {
                stem = stem.substring(0, stem.length() - 1);
            }
            if (stem.isEmpty()) {
                stem = "_";
            }
            result = stem + extension;
        }
        return result;
    }

    static String extensionForMime(String mimeType) {
        String mime = concreteMime(mimeType);
        if (mime.isEmpty()) {
            return "";
        }
        switch (mime) {
            case "image/jpeg":
            case "image/jpg":
                return "jpg";
            case "image/png":
                return "png";
            case "image/webp":
                return "webp";
            case "image/gif":
                return "gif";
            case "image/svg+xml":
                return "svg";
            case "application/pdf":
                return "pdf";
            case "text/plain":
                return "txt";
            case "text/html":
                return "html";
            case "application/json":
                return "json";
            case "text/csv":
                return "csv";
            case "application/zip":
                return "zip";
            case "application/gzip":
                return "gz";
            case "video/mp4":
                return "mp4";
            case "audio/mpeg":
                return "mp3";
            case "audio/mp4":
                return "m4a";
            case "text/markdown":
            case "text/x-markdown":
                return "md";
            case "application/xml":
            case "text/xml":
                return "xml";
            case "image/avif":
                return "avif";
            case "image/bmp":
                return "bmp";
            case "video/webm":
                return "webm";
            case "audio/aac":
                return "aac";
            case "application/x-7z-compressed":
                return "7z";
            case "application/msword":
                return "doc";
            case "application/vnd.ms-excel":
                return "xls";
            case "application/vnd.ms-powerpoint":
                return "ppt";
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document":
                return "docx";
            case "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet":
                return "xlsx";
            case "application/vnd.openxmlformats-officedocument.presentationml.presentation":
                return "pptx";
            case "application/vnd.oasis.opendocument.text":
                return "odt";
            case "application/vnd.oasis.opendocument.spreadsheet":
                return "ods";
            case "application/vnd.oasis.opendocument.presentation":
                return "odp";
            case "application/octet-stream":
                return "bin";
            default:
                return "";
        }
    }

    private static String parameterValue(String header, int start) {
        int end = start;
        boolean quoted = false;
        while (end < header.length()) {
            char c = header.charAt(end);
            if (c == '"' && (end == start || header.charAt(end - 1) != '\\')) {
                quoted = !quoted;
            } else if (c == ';' && !quoted) {
                break;
            }
            end++;
        }
        return header.substring(start, end).trim();
    }

    private static String percentDecode(String value) {
        if (value == null || value.indexOf('%') < 0) {
            return value == null ? "" : value;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '%' && i + 2 < value.length()) {
                int high = Character.digit(value.charAt(i + 1), 16);
                int low = Character.digit(value.charAt(i + 2), 16);
                if (high >= 0 && low >= 0) {
                    out.write((high << 4) + low);
                    i += 2;
                    continue;
                }
            }
            byte[] bytes = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
            out.write(bytes, 0, bytes.length);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
