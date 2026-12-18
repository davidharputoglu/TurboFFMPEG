package fr.turboffmpeg.installer;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Point d'entrée de l'installateur graphique.
 */
public final class InstallerMain {

    private InstallerMain() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Apparence par défaut.
            }
            new InstallerWizard().setVisible(true);
        });
    }
}
