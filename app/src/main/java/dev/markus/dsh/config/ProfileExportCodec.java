package dev.markus.dsh.config;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Properties;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Envelope cifrado da exportação de perfis: PBKDF2 com HMAC-SHA256 deriva a
 * chave da senha escolhida pelo usuário e AES-GCM cifra o pacote. A senha do
 * arquivo nunca é guardada; sem ela o payload não abre.
 */
public final class ProfileExportCodec {

    public static final int MAX_ENVELOPE_CHARS = 1024 * 1024;
    public static final int MAX_PLAINTEXT_BYTES = 512 * 1024;
    public static final int MIN_PASSWORD_LENGTH = 4;
    public static final int MAX_PASSWORD_LENGTH = 200;

    private static final String FORMAT = "dsh-profiles";
    private static final String VERSION = "2";
    private static final String KDF = "pbkdf2-hmac-sha256";
    private static final String CIPHER_NAME = "aes-256-gcm";
    private static final int ITERATIONS = 120000;
    private static final int MIN_ITERATIONS = 10000;
    private static final int MAX_ITERATIONS = 1000000;
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int KEY_BITS = 256;
    private static final int TAG_BITS = 128;

    private static final String KEY_FORMAT = "format";
    private static final String KEY_VERSION = "version";
    private static final String KEY_KDF = "kdf";
    private static final String KEY_ITERATIONS = "iterations";
    private static final String KEY_CIPHER = "cipher";
    private static final String KEY_SALT = "salt";
    private static final String KEY_IV = "iv";
    private static final String KEY_PAYLOAD = "payload";

    private ProfileExportCodec() {
    }

    public static boolean isEncrypted(String raw) {
        Properties header = parse(raw);
        return header != null
                && FORMAT.equals(header.getProperty(KEY_FORMAT))
                && VERSION.equals(header.getProperty(KEY_VERSION));
    }

    public static String encrypt(String plaintext, char[] password) {
        if (plaintext == null || password == null
                || password.length < MIN_PASSWORD_LENGTH
                || password.length > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("senha ou pacote inválido");
        }
        byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);
        if (plainBytes.length > MAX_PLAINTEXT_BYTES) {
            throw new IllegalArgumentException("pacote grande demais");
        }
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_BYTES];
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(salt);
        random.nextBytes(iv);
        try {
            SecretKeySpec key = deriveKey(password, salt, ITERATIONS);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plainBytes);
            Properties envelope = new Properties();
            envelope.setProperty(KEY_FORMAT, FORMAT);
            envelope.setProperty(KEY_VERSION, VERSION);
            envelope.setProperty(KEY_KDF, KDF);
            envelope.setProperty(KEY_ITERATIONS, String.valueOf(ITERATIONS));
            envelope.setProperty(KEY_CIPHER, CIPHER_NAME);
            envelope.setProperty(KEY_SALT, Base64.getEncoder().encodeToString(salt));
            envelope.setProperty(KEY_IV, Base64.getEncoder().encodeToString(iv));
            envelope.setProperty(KEY_PAYLOAD,
                    Base64.getEncoder().encodeToString(ciphertext));
            StringWriter writer = new StringWriter();
            envelope.store(writer, null);
            return writer.toString();
        } catch (GeneralSecurityException | IOException error) {
            throw new IllegalStateException(error);
        }
    }

    public static String decrypt(String raw, char[] password) {
        if (password == null || password.length < MIN_PASSWORD_LENGTH
                || password.length > MAX_PASSWORD_LENGTH) {
            return null;
        }
        Properties envelope = parse(raw);
        if (envelope == null
                || !FORMAT.equals(envelope.getProperty(KEY_FORMAT))
                || !VERSION.equals(envelope.getProperty(KEY_VERSION))
                || !KDF.equals(envelope.getProperty(KEY_KDF))
                || !CIPHER_NAME.equals(envelope.getProperty(KEY_CIPHER))) {
            return null;
        }
        int iterations;
        byte[] salt;
        byte[] iv;
        byte[] ciphertext;
        try {
            iterations = Integer.parseInt(
                    envelope.getProperty(KEY_ITERATIONS, "").trim());
            salt = Base64.getDecoder().decode(envelope.getProperty(KEY_SALT, ""));
            iv = Base64.getDecoder().decode(envelope.getProperty(KEY_IV, ""));
            ciphertext = Base64.getDecoder().decode(envelope.getProperty(KEY_PAYLOAD, ""));
        } catch (IllegalArgumentException invalid) {
            return null;
        }
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS
                || salt.length != SALT_BYTES || iv.length != IV_BYTES
                || ciphertext.length == 0
                || ciphertext.length > MAX_PLAINTEXT_BYTES + TAG_BITS / 8) {
            return null;
        }
        try {
            SecretKeySpec key = deriveKey(password, salt, iterations);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] plain = cipher.doFinal(ciphertext);
            if (plain.length > MAX_PLAINTEXT_BYTES) {
                return null;
            }
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException wrongPasswordOrTampered) {
            return null;
        }
    }

    private static SecretKeySpec deriveKey(char[] password, byte[] salt, int iterations)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
        try {
            byte[] encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return new SecretKeySpec(encoded, "AES");
        } finally {
            spec.clearPassword();
        }
    }

    private static Properties parse(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > MAX_ENVELOPE_CHARS) {
            return null;
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(raw));
        } catch (IOException | IllegalArgumentException invalid) {
            return null;
        }
        return properties;
    }
}
