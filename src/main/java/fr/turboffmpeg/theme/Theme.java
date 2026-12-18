package fr.turboffmpeg.theme;

/**
 * Palette de couleurs d'un thème.
 */
public record Theme(
        String id,
        String name,
        boolean builtin,
        String bg,
        String surface,
        String surfaceAlt,
        String border,
        String text,
        String textMuted,
        String accent,
        String accentText,
        String danger,
        String success) {

    /**
     * Style appliqué à la racine : définit les couleurs utilisées par app.css.
     */
    public String rootStyle() {
        return "-t-bg: " + bg + ";"
                + "-t-surface: " + surface + ";"
                + "-t-surface-alt: " + surfaceAlt + ";"
                + "-t-border: " + border + ";"
                + "-t-text: " + text + ";"
                + "-t-text-muted: " + textMuted + ";"
                + "-t-accent: " + accent + ";"
                + "-t-accent-text: " + accentText + ";"
                + "-t-danger: " + danger + ";"
                + "-t-success: " + success + ";";
    }

    public Theme withId(String newId) {
        return new Theme(newId, name, false, bg, surface, surfaceAlt, border, text, textMuted,
                accent, accentText, danger, success);
    }

    public Theme withName(String newName) {
        return new Theme(id, newName, false, bg, surface, surfaceAlt, border, text, textMuted,
                accent, accentText, danger, success);
    }
}
