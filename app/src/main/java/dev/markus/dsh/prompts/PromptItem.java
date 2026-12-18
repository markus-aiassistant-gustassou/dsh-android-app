package dev.markus.dsh.prompts;

import java.util.Objects;

/**
 * Prompt salvo pelo usuário. O nome aparece no menu e o texto é inserido no
 * compositor somente depois que o app confirma a escolha.
 */
public final class PromptItem {

    private final long id;
    private final String name;
    private final String text;

    public PromptItem(long id, String name, String text) {
        this.id = id;
        this.name = name;
        this.text = text;
    }

    public long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String text() {
        return text;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PromptItem)) {
            return false;
        }
        PromptItem prompt = (PromptItem) other;
        return id == prompt.id
                && Objects.equals(name, prompt.name)
                && Objects.equals(text, prompt.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, text);
    }
}
