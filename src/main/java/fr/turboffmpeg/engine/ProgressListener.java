package fr.turboffmpeg.engine;

/**
 * Reçoit la progression et les lignes du journal pendant une tâche ffmpeg.
 */
public interface ProgressListener {

    /**
     * @param fraction progression entre 0 et 1 (ou -1 si inconnue)
     * @param outMicros temps de sortie en microsecondes
     */
    void onProgress(double fraction, long outMicros);

    void onLog(String line);
}
