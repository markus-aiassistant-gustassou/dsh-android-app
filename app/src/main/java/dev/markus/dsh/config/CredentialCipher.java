package dev.markus.dsh.config;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Cifra a senha do proxy com uma chave AES/GCM guardada no AndroidKeyStore.
 * Se o keystore não estiver disponível, devolve o texto sem derrubar o app.
 */
public final class CredentialCipher {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "dsh.credential.key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

    private CredentialCipher() {
    }

    public static final class EncryptResult {
        public final String stored;
        public final boolean plaintextFallback;

        private EncryptResult(String stored, boolean plaintextFallback) {
            this.stored = stored;
            this.plaintextFallback = plaintextFallback;
        }
    }

    public static synchronized String encrypt(Context context, String plain) {
        return encryptWithStatus(context, plain).stored;
    }

    public static synchronized EncryptResult encryptWithStatus(Context context, String plain) {
        if (plain == null || plain.isEmpty()) {
            return new EncryptResult(plain == null ? "" : plain, false);
        }
        try {
            SecretKey key = getOrCreateKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] ciphertext = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return new EncryptResult(
                    CredentialFormat.encode(cipher.getIV(), ciphertext), false);
        } catch (Exception | LinkageError error) {
            Log.w("DSH", "keystore indisponível; fallback sem criptografia");
            // Sem keystore, preserva a senha em texto para não deixar o app inutilizável.
            return new EncryptResult(plain, true);
        }
    }

    public static synchronized String decrypt(Context context, String stored) {
        CredentialFormat.Parsed parsed = CredentialFormat.decode(stored);
        if (parsed == null) {
            return null;
        }
        try {
            SecretKey key = getExistingKey();
            if (key == null) {
                return null;
            }
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(GCM_TAG_BITS, parsed.iv));
            byte[] plain = cipher.doFinal(parsed.ciphertext);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception | LinkageError error) {
            return null;
        }
    }

    private static synchronized SecretKey getOrCreateKey() throws Exception {
        SecretKey existing = getExistingKey();
        if (existing != null) {
            return existing;
        }
        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    private static SecretKey getExistingKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            Object key = keyStore.getKey(KEY_ALIAS, null);
            if (key instanceof SecretKey) {
                return (SecretKey) key;
            }
        }
        return null;
    }
}
