package fr.turboffmpeg.engine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lance une commande ffmpeg, lit sa progression et permet de l'annuler.
 */
public final class FfmpegTask {

    public record Result(int exitCode, boolean cancelled, String errorSummary) {
        public boolean success() {
            return !cancelled && exitCode == 0;
        }
    }

    private final Path ffmpeg;
    private final List<String> args;
    private final double durationSeconds;
    private final ProgressListener listener;
    private final AtomicReference<Process> processRef = new AtomicReference<>();
    private volatile boolean cancelled;
    private volatile boolean paused;

    public FfmpegTask(Path ffmpeg, List<String> args, double durationSeconds, ProgressListener listener) {
        this.ffmpeg = ffmpeg;
        this.args = List.copyOf(args);
        this.durationSeconds = durationSeconds;
        this.listener = listener;
    }

    /**
     * Commande complète, pour affichage ou copie.
     */
    public static List<String> withGlobalArgs(Path ffmpeg, List<String> args) {
        List<String> full = new ArrayList<>();
        full.add(ffmpeg.toString());
        full.add("-hide_banner");
        full.add("-y");
        full.add("-progress");
        full.add("pipe:1");
        full.add("-nostats");
        full.addAll(args);
        return full;
    }

    public Result run() throws IOException, InterruptedException {
        List<String> full = withGlobalArgs(ffmpeg, args);
        ProcessBuilder pb = new ProcessBuilder(full);
        pb.redirectErrorStream(false);
        Process process = pb.start();
        processRef.set(process);
        if (cancelled) {
            process.destroyForcibly();
        }

        List<String> errors = new ArrayList<>();
        Thread errReader = new Thread(() -> {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    synchronized (errors) {
                        if (errors.size() < 200) {
                            errors.add(line);
                        }
                    }
                    listener.onLog(line);
                }
            } catch (IOException ignored) {
                // Flux fermé après arrêt du processus.
            }
        }, "ffmpeg-stderr");
        errReader.setDaemon(true);
        errReader.start();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                handleProgressLine(line);
            }
        } catch (IOException ignored) {
            // Flux fermé après l'arrêt du processus (annulation ou fin brutale).
            // Le code de sortie du processus donne le résultat final.
        }

        boolean finished = process.waitFor(10, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            process.waitFor(5, TimeUnit.SECONDS);
        }
        errReader.join(3000);

        int exit = process.exitValue();
        String summary = "";
        if (exit != 0 && !cancelled) {
            synchronized (errors) {
                summary = String.join("\n", errors.subList(Math.max(0, errors.size() - 6), errors.size()));
            }
        }
        return new Result(exit, cancelled, summary);
    }

    private void handleProgressLine(String line) {
        int eq = line.indexOf('=');
        if (eq < 0) {
            return;
        }
        String key = line.substring(0, eq).trim();
        String value = line.substring(eq + 1).trim();
        if ("out_time_us".equals(key) || "out_time_ms".equals(key)) {
            try {
                long micros = Long.parseLong(value);
                if (micros < 0) {
                    micros = 0;
                }
                double fraction = -1;
                if (durationSeconds > 0) {
                    fraction = Math.min(1.0, micros / 1_000_000.0 / durationSeconds);
                }
                listener.onProgress(fraction, micros);
            } catch (NumberFormatException ignored) {
                // Ligne de progression incomplète.
            }
        } else if ("progress".equals(key) && "end".equals(value)) {
            listener.onProgress(durationSeconds > 0 ? 1.0 : -1, (long) (durationSeconds * 1_000_000));
        }
    }

    /**
     * Met la conversion en pause (SIGSTOP sur Linux et macOS).
     */
    public void pause() {
        if (cancelled) {
            return;
        }
        paused = true;
        Process p = processRef.get();
        if (p != null) {
            signal(p, "STOP");
        }
    }

    /**
     * Reprend une conversion en pause (SIGCONT sur Linux et macOS).
     */
    public void resume() {
        paused = false;
        Process p = processRef.get();
        if (p != null) {
            signal(p, "CONT");
        }
    }

    public boolean isPaused() {
        return paused;
    }

    private static void signal(Process process, String name) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return;
        }
        try {
            Process kill = new ProcessBuilder("kill", "-" + name, String.valueOf(process.pid()))
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            kill.waitFor(2, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // Signal non disponible : la pause est ignorée.
        }
    }

    public void cancel() {
        cancelled = true;
        if (paused) {
            resume();
        }
        Process p = processRef.get();
        if (p != null) {
            p.destroy();
            try {
                if (!p.waitFor(2, TimeUnit.SECONDS)) {
                    p.destroyForcibly();
                }
            } catch (InterruptedException e) {
                p.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Affichage lisible d'une commande : argument avec espaces entre guillemets.
     */
    public static String render(List<String> command) {
        StringBuilder sb = new StringBuilder();
        for (String a : command) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            if (a.isEmpty() || a.matches(".*[\\s\"'].*")) {
                sb.append('"').append(a.replace("\"", "\\\"")).append('"');
            } else {
                sb.append(a);
            }
        }
        return sb.toString();
    }
}
