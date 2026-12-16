package dev.markus.dsh.config;

import java.util.Base64;

/**
 * Formato textual versionado da senha cifrada: prefixo "v1:" seguido de IV e
 * ciphertext em Base64, separados por dois-pontos.
 */
public final class CredentialFormat {

    public static final String PREFIX = "v1:";

    public static final class Parsed {
        public final byte[] iv;
        public final byte[] ciphertext;

        Parsed(byte[] iv, byte[] ciphertext) {
            this.iv = iv;
            this.ciphertext = ciphertext;
        }
    }

    private CredentialFormat() {
    }

    public static boolean isEnvelope(String raw) {
        return raw != null && raw.startsWith(PREFIX);
    }

    public static String encode(byte[] iv, byte[] ciphertext) {
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + encoder.encodeToString(iv) + ":" + encoder.encodeToString(ciphertext);
    }

    public static Parsed decode(String raw) {
        if (!isEnvelope(raw)) {
            return null;
        }
        String body = raw.substring(PREFIX.length());
        int separator = body.indexOf(':');
        if (separator <= 0 || separator == body.length() - 1
                || body.indexOf(':', separator + 1) >= 0) {
            return null;
        }
        try {
            Base64.Decoder decoder = Base64.getDecoder();
            byte[] iv = decoder.decode(body.substring(0, separator));
            byte[] ciphertext = decoder.decode(body.substring(separator + 1));
            if (iv.length == 0 || ciphertext.length == 0) {
                return null;
            }
            return new Parsed(iv, ciphertext);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
