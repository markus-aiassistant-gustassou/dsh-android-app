package dev.markus.dsh.main;

/**
 * Decide a orientação pedida ao sair da tabela em tela cheia. Com a rotação
 * automática ligada, a Activity volta a seguir o sensor (UNSPECIFIED vale
 * -1). Com ela desligada, vale a orientação concreta guardada ao entrar,
 * nunca a rotação atual do aparelho, que ainda é a paisagem da tabela.
 */
final class TableOrientationRules {

    private TableOrientationRules() {
    }

    static int restoreOrientation(boolean autoRotation, int previousOrientation,
                                  int currentConcreteOrientation) {
        if (autoRotation) {
            return -1;
        }
        return previousOrientation != -1
                ? previousOrientation
                : currentConcreteOrientation;
    }
}
