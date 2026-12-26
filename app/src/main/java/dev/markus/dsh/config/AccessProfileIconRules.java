package dev.markus.dsh.config;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Escolha do ícone de um perfil de acesso a partir do nome digitado pelo
 * usuário. Regra pura: a primeira palavra reconhecida na leitura decide,
 * e qualquer nome sem combinação cai no ícone de conta.
 */
public final class AccessProfileIconRules {

    public enum Kind {
        ACCOUNT, COMPUTER, PHONE, HOME, WORK
    }

    private static final Set<String> COMPUTER_WORDS = words(
            "computador", "pc", "desktop", "notebook", "laptop", "mac", "imac");
    private static final Set<String> PHONE_WORDS = words(
            "celular", "telefone", "phone", "smartphone", "moto", "galaxy",
            "iphone", "android");
    private static final Set<String> HOME_WORDS = words("casa", "home", "lar");
    private static final Set<String> WORK_WORDS = words(
            "trabalho", "work", "escritorio", "office", "empresa");

    private AccessProfileIconRules() {
    }

    public static Kind kindForName(String name) {
        if (name == null) {
            return Kind.ACCOUNT;
        }
        String normalized = SettingsSearchRules.normalize(name);
        if (normalized.isEmpty()) {
            return Kind.ACCOUNT;
        }
        for (String token : normalized.split("[^a-z0-9]+")) {
            if (token.isEmpty()) {
                continue;
            }
            if (COMPUTER_WORDS.contains(token)) {
                return Kind.COMPUTER;
            }
            if (PHONE_WORDS.contains(token)) {
                return Kind.PHONE;
            }
            if (HOME_WORDS.contains(token)) {
                return Kind.HOME;
            }
            if (WORK_WORDS.contains(token)) {
                return Kind.WORK;
            }
        }
        return Kind.ACCOUNT;
    }

    private static Set<String> words(String... values) {
        return new HashSet<>(Arrays.asList(values));
    }
}
