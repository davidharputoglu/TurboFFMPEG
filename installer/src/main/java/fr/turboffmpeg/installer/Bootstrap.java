package fr.turboffmpeg.installer;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Point d'entrée du jar unique : lance l'installateur, ou l'application si le jar
 * est dans un dossier installé (fichier distribution.properties voisin).
 * Options : --app pour forcer l'application, --install pour forcer l'installateur.
 */
public final class Bootstrap {

    private Bootstrap() {
    }

    public static void main(String[] args) throws Exception {
        boolean forceInstall = false;
        boolean forceApp = false;
        List<String> forwarded = new ArrayList<>();
        if (args != null) {
            for (String arg : args) {
                if ("--install".equals(arg)) {
                    forceInstall = true;
                } else if ("--app".equals(arg)) {
                    forceApp = true;
                } else {
                    forwarded.add(arg);
                }
            }
        }
        String[] rest = forwarded.toArray(new String[0]);
        if (forceApp || (!forceInstall && isInstalledApp())) {
            Class<?> launcher = Class.forName("fr.turboffmpeg.Launcher");
            Method main = launcher.getMethod("main", String[].class);
            main.invoke(null, (Object) rest);
        } else {
            InstallerMain.main(rest);
        }
    }

    static boolean isInstalledApp() {
        try {
            var codeSource = Bootstrap.class.getProtectionDomain().getCodeSource();
            if (codeSource == null || codeSource.getLocation() == null) {
                return false;
            }
            Path location = Path.of(codeSource.getLocation().toURI());
            Path dir = Files.isDirectory(location) ? location : location.getParent();
            return dir != null && Files.isRegularFile(dir.resolve("distribution.properties"));
        } catch (Exception e) {
            return false;
        }
    }
}
