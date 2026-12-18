package fr.turboffmpeg.installer;

import java.nio.file.Path;

/**
 * Choix de l'utilisateur dans l'installateur.
 */
public record InstallOptions(
        Mode mode,
        String language,
        Path targetDir,
        boolean desktopShortcut,
        boolean applicationsMenu,
        boolean installBundledFfmpeg,
        boolean launchAfterInstall) {

    public enum Mode { CUSTOM, PORTABLE }
}
