package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Fotografia completa dos perfis de acesso: a lista e qual deles está ativo.
 * É o que entra dentro de um perfil salvo e dentro da exportação.
 */
public final class AccessProfileSnapshot {

    private final List<AccessProfile> profiles;
    private final long activeId;

    public AccessProfileSnapshot(List<AccessProfile> profiles, long activeId) {
        this.profiles = Collections.unmodifiableList(new ArrayList<>(
                profiles == null ? Collections.emptyList() : profiles));
        this.activeId = activeId;
    }

    public List<AccessProfile> profiles() {
        return profiles;
    }

    public long activeId() {
        return activeId;
    }

    public AccessProfile active() {
        for (AccessProfile profile : profiles) {
            if (profile.id() == activeId) {
                return profile;
            }
        }
        return null;
    }

    public boolean isEmpty() {
        return profiles.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AccessProfileSnapshot)) {
            return false;
        }
        AccessProfileSnapshot that = (AccessProfileSnapshot) other;
        return activeId == that.activeId && profiles.equals(that.profiles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(profiles, activeId);
    }
}
