package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Conexão nomeada salva pelo usuário. A senha fica no formato armazenado
 * (normalmente cifrado), nunca em texto dentro desta classe.
 */
public final class AccessProfile {

    private final long id;
    private final String name;
    private final String url;
    private final List<String> alternativeUrls;
    private final String username;
    private final String storedPassword;
    private final boolean passwordUnreadable;

    public AccessProfile(long id, String name, String url,
                         List<String> alternativeUrls, String username,
                         String storedPassword, boolean passwordUnreadable) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.url = url == null ? "" : url;
        this.alternativeUrls = Collections.unmodifiableList(
                new ArrayList<>(alternativeUrls == null
                        ? Collections.emptyList() : alternativeUrls));
        this.username = username == null ? "" : username;
        this.storedPassword = storedPassword == null ? "" : storedPassword;
        this.passwordUnreadable = passwordUnreadable;
    }

    public long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String url() {
        return url;
    }

    public List<String> alternativeUrls() {
        return alternativeUrls;
    }

    public String username() {
        return username;
    }

    public String storedPassword() {
        return storedPassword;
    }

    public boolean passwordUnreadable() {
        return passwordUnreadable;
    }

    public AccessProfile withName(String newName) {
        return new AccessProfile(id, newName, url, alternativeUrls, username,
                storedPassword, passwordUnreadable);
    }

    public AccessProfile withDetails(String newName, String newUrl,
                                     List<String> newAlternatives, String newUsername,
                                     String newStoredPassword,
                                     boolean newPasswordUnreadable) {
        return new AccessProfile(id, newName, newUrl, newAlternatives, newUsername,
                newStoredPassword, newPasswordUnreadable);
    }
}
