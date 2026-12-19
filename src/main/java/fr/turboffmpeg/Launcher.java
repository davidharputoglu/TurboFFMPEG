package fr.turboffmpeg;

/**
 * Point d'entrée sans module JavaFX, utilisé pour un lancement depuis un jar classique.
 * Option --web : démarre le serveur web à la place de l'interface JavaFX.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        // Applique une mise à jour silencieuse preparee au demarrage precedent.
        // Si une nouvelle instance a ete lancee, le processus courant s'arrete.
        try {
            if (fr.turboffmpeg.engine.AutoUpdater.applyPendingUpdate()) {
                return;
            }
        } catch (RuntimeException e) {
            System.err.println("Mise a jour : " + e.getMessage());
        }
        // AppImage : cree le raccourci de menu avec le logo (sans effet pour les autres paquets).
        try {
            DesktopIntegration.installAppImageShortcut();
        } catch (RuntimeException e) {
            System.err.println("Raccourci bureau : " + e.getMessage());
        }
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                if ("--web".equals(args[i])) {
                    Integer port = portFromArgs(args, i);
                    try {
                        fr.turboffmpeg.web.WebServer.main(port == null ? new String[0] : new String[]{String.valueOf(port)});
                    } catch (Exception e) {
                        System.err.println("Serveur web : " + e.getMessage());
                        System.exit(1);
                    }
                    return;
                }
            }
        }
        App.main(args);
    }

    private static Integer portFromArgs(String[] args, int webIndex) {
        for (int j = 0; j < args.length; j++) {
            String arg = args[j];
            if ("--port".equals(arg) && j + 1 < args.length && args[j + 1].matches("\\d+")) {
                return Integer.parseInt(args[j + 1]);
            }
            if (arg.startsWith("--port=") && arg.substring("--port=".length()).matches("\\d+")) {
                return Integer.parseInt(arg.substring("--port=".length()));
            }
            if (j == webIndex + 1 && arg.matches("\\d+")) {
                return Integer.parseInt(arg);
            }
        }
        return null;
    }
}
