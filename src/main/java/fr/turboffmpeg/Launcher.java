package fr.turboffmpeg;

/**
 * Point d'entrée sans module JavaFX, utilisé pour un lancement depuis un jar classique.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
