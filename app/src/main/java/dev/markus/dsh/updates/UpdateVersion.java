package dev.markus.dsh.updates;



/**
 * Comparação simples de versões numéricas separadas por ponto. Aceita o
 * prefixo "v" usado nas tags do GitHub.
 */
public final class UpdateVersion {

    private UpdateVersion() {
    }

    static String normalize(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("versão ausente");
        }
        String value = raw.trim();
        if (value.startsWith("v") || value.startsWith("V")) {
            value = value.substring(1);
        }
        if (value.isEmpty()) {
            throw new IllegalArgumentException("versão vazia");
        }
        for (String part : value.split("\\.", -1)) {
            if (part.isEmpty()) {
                throw new IllegalArgumentException("versão inválida: " + raw);
            }
            for (int index = 0; index < part.length(); index++) {
                if (!Character.isDigit(part.charAt(index))) {
                    throw new IllegalArgumentException("versão inválida: " + raw);
                }
            }
        }
        return value;
    }

    static int compare(String left, String right) {
        String[] a = normalize(left).split("\\.");
        String[] b = normalize(right).split("\\.");
        int size = Math.max(a.length, b.length);
        for (int index = 0; index < size; index++) {
            int av = index < a.length ? Integer.parseInt(a[index]) : 0;
            int bv = index < b.length ? Integer.parseInt(b[index]) : 0;
            if (av != bv) {
                return av < bv ? -1 : 1;
            }
        }
        return 0;
    }

    static boolean isNewer(String latest, String current) {
        return compare(latest, current) > 0;
    }
}
