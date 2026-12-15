package dev.markus.dsh;

/**
 * Perfil salvo pelo usuário. A identidade é numérica e estável para que
 * renomear ou atualizar não mude a ordem da lista.
 */
final class CustomProfile {

    private final long id;
    private final String name;
    private final ProfileSettings settings;

    CustomProfile(long id, String name, ProfileSettings settings) {
        this.id = id;
        this.name = name;
        this.settings = settings;
    }

    long id() {
        return id;
    }

    String name() {
        return name;
    }

    ProfileSettings settings() {
        return settings;
    }

    CustomProfile withName(String newName) {
        return new CustomProfile(id, newName, settings);
    }

    CustomProfile withSettings(ProfileSettings newSettings) {
        return new CustomProfile(id, name, newSettings);
    }
}
