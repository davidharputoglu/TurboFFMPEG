package fr.turboffmpeg.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import fr.turboffmpeg.engine.CommandBuilder;
import fr.turboffmpeg.engine.FfmpegLocator;
import fr.turboffmpeg.engine.FfmpegTask;
import fr.turboffmpeg.engine.ProbeService;
import fr.turboffmpeg.engine.ProgressListener;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Serveur web intégré : une page de conversion pour navigateur (mode Docker, Raspberry Pi ou poste local).
 * N'utilise aucune classe JavaFX : il tourne sans affichage.
 */
public final class WebServer {

    public static final int DEFAULT_PORT = 8080;

    private static final Set<String> CONTAINERS =
            Set.of("mp4", "mkv", "webm", "mov", "avi", "mp3", "wav", "flac", "m4a", "gif");
    private static final Set<String> VIDEO_CODECS =
            Set.of("copy", "libx264", "libx265", "libvpx-vp9", "libaom-av1");
    private static final Set<String> AUDIO_CODECS =
            Set.of("copy", "aac", "libmp3lame", "libopus", "flac", "pcm_s16le");

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private final Map<String, Job> jobs = new ConcurrentHashMap<>();
    private final ExecutorService httpPool = Executors.newVirtualThreadPerTaskExecutor();
    private final ExecutorService jobPool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "web-ffmpeg");
        t.setDaemon(true);
        return t;
    });
    private HttpServer server;
    private Path baseDir;

    public static void main(String[] args) throws Exception {
        int port = portFromEnv();
        if (args != null && args.length > 0 && args[0].matches("\\d+")) {
            port = Integer.parseInt(args[0]);
        }
        WebServer ws = new WebServer();
        ws.start(port);
        System.out.println("TurboFFMPEG mode web : http://localhost:" + ws.port() + "/");
        new CountDownLatch(1).await();
    }

    private static int portFromEnv() {
        String env = System.getenv("TURBOFFMPEG_WEB_PORT");
        if (env != null && env.trim().matches("\\d+")) {
            try {
                return Integer.parseInt(env.trim());
            } catch (NumberFormatException ignored) {
                // Port invalide : port par défaut.
            }
        }
        return DEFAULT_PORT;
    }

    /**
     * Démarre le serveur. Le port 0 choisit un port libre (utile pour les tests).
     */
    public synchronized void start(int port) throws IOException {
        if (server != null) {
            return;
        }
        baseDir = Path.of(System.getProperty("java.io.tmpdir"), "turboffmpeg-web");
        Files.createDirectories(baseDir);
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(httpPool);
        server.createContext("/", this::handle);
        server.start();
    }

    public int port() {
        return server == null ? -1 : server.getAddress().getPort();
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        jobPool.shutdownNow();
        httpPool.shutdownNow();
        for (Job job : jobs.values()) {
            if (job.task != null) {
                job.task.cancel();
            }
        }
        jobs.clear();
    }

    // ------------------------------------------------------------------
    // Routage HTTP
    // ------------------------------------------------------------------

    private void handle(HttpExchange ex) {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
            if ("GET".equals(method) && ("/".equals(path) || "/index.html".equals(path))) {
                sendResource(ex, "/web/index.html", "text/html; charset=utf-8");
            } else if ("GET".equals(method) && ("/logo.png".equals(path) || "/favicon.ico".equals(path))) {
                sendResource(ex, "/turboffmpeg.png", "image/png");
            } else if ("/api/jobs".equals(path) && "POST".equals(method)) {
                createJob(ex);
            } else if (path.startsWith("/api/jobs/")) {
                handleJobRoute(ex, method, path.substring("/api/jobs/".length()));
            } else {
                sendJson(ex, 404, Map.of("error", "Page introuvable."));
            }
        } catch (Exception e) {
            try {
                sendJson(ex, 500, Map.of("error", e.getMessage() == null ? e.toString() : e.getMessage()));
            } catch (IOException ignored) {
                // Réponse déjà envoyée ou connexion fermée.
            }
        } finally {
            ex.close();
        }
    }

    private void handleJobRoute(HttpExchange ex, String method, String rest) throws IOException {
        String[] parts = rest.split("/");
        String id = parts.length > 0 ? parts[0] : "";
        Job job = jobs.get(id);
        if (job == null) {
            sendJson(ex, 404, Map.of("error", "Tâche introuvable."));
            return;
        }
        if (parts.length == 1 && "GET".equals(method)) {
            sendJson(ex, 200, job.status());
        } else if (parts.length == 1 && "DELETE".equals(method)) {
            deleteJob(job);
            sendJson(ex, 200, Map.of("deleted", true));
        } else if (parts.length == 2 && "download".equals(parts[1]) && "GET".equals(method)) {
            downloadJob(ex, job);
        } else {
            sendJson(ex, 404, Map.of("error", "Page introuvable."));
        }
    }

    // ------------------------------------------------------------------
    // Création et suivi des tâches
    // ------------------------------------------------------------------

    private void createJob(HttpExchange ex) throws IOException {
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        String container = value(q, "container", "mp4");
        String vcodec = value(q, "vcodec", "libx264");
        String acodec = value(q, "acodec", "aac");
        String filename = value(q, "filename", "video." + container);
        String crfText = value(q, "crf", "23");

        if (!CONTAINERS.contains(container)) {
            sendJson(ex, 400, Map.of("error", "Format inconnu : " + container));
            return;
        }
        if (!VIDEO_CODECS.contains(vcodec)) {
            sendJson(ex, 400, Map.of("error", "Codec vidéo inconnu : " + vcodec));
            return;
        }
        if (!AUDIO_CODECS.contains(acodec)) {
            sendJson(ex, 400, Map.of("error", "Codec audio inconnu : " + acodec));
            return;
        }
        int crf;
        try {
            crf = Integer.parseInt(crfText.trim());
        } catch (NumberFormatException e) {
            sendJson(ex, 400, Map.of("error", "Qualité CRF invalide."));
            return;
        }
        if (crf < 0 || crf > 51) {
            sendJson(ex, 400, Map.of("error", "La qualité CRF doit être entre 0 et 51."));
            return;
        }
        if (CommandBuilder.isAudioContainer(container) && "copy".equals(acodec)) {
            sendJson(ex, 400, Map.of("error", "Choisissez un codec audio pour un fichier audio seul."));
            return;
        }
        if (("mp4".equals(container) || "mov".equals(container))
                && ("libvpx-vp9".equals(vcodec) || "libaom-av1".equals(vcodec))) {
            sendJson(ex, 400, Map.of("error", "Ce codec vidéo nécessite le conteneur mkv ou webm."));
            return;
        }

        String id = UUID.randomUUID().toString().replace("-", "");
        Path dir = baseDir.resolve(id);
        Path outDir = dir.resolve("out");
        Files.createDirectories(outDir);
        String ext = safeExtension(filename, container);
        Path input = dir.resolve("input." + ext);

        // Le corps de la requête est le fichier : copie directe sur disque, sans chargement en mémoire.
        try (InputStream in = ex.getRequestBody()) {
            Files.copy(in, input, StandardCopyOption.REPLACE_EXISTING);
        }
        if (!Files.isRegularFile(input) || Files.size(input) == 0) {
            deleteQuietly(dir);
            sendJson(ex, 400, Map.of("error", "Fichier vide ou manquant."));
            return;
        }

        String base = safeBaseName(filename);
        String outputName = base + "." + container;
        Job job = new Job(id, dir, input, outDir.resolve(outputName), outputName, container, vcodec, acodec, crf);
        jobs.put(id, job);
        job.future = jobPool.submit(() -> runJob(job));
        System.out.println("[web] tâche " + id + " : " + filename + " -> " + outputName);
        sendJson(ex, 200, Map.of("id", id));
    }

    private void runJob(Job job) {
        if (job.cancelRequested) {
            job.setState("cancelled", 0, "Annulé", null);
            return;
        }
        job.setState("running", 0, "Conversion en cours", null);
        try {
            FfmpegLocator.Binaries binaries = FfmpegLocator.locate(null);
            if (binaries == null) {
                throw new IOException("FFmpeg est introuvable sur le serveur.");
            }
            Files.createDirectories(job.output.getParent());
            double duration = 0;
            if (binaries.ffprobe() != null) {
                try {
                    duration = ProbeService.probe(binaries.ffprobe(), job.input).durationSeconds();
                } catch (Exception ignored) {
                    // Durée inconnue : progression indéterminée.
                }
            }
            List<String> args = CommandBuilder.convert(new CommandBuilder.ConvertSpec(
                    job.input, job.output, job.container, job.vcodec, job.acodec, job.crf,
                    "auto", "auto", "192k", false));
            FfmpegTask task = new FfmpegTask(binaries.ffmpeg(), args, duration, new ProgressListener() {
                @Override
                public void onProgress(double fraction, long outMicros) {
                    if (!"running".equals(job.state)) {
                        return;
                    }
                    int pct = fraction >= 0 ? (int) Math.round(fraction * 100) : -1;
                    job.percent = Math.max(0, Math.min(100, pct));
                }

                @Override
                public void onLog(String line) {
                    // Journal ffmpeg ignoré pour le mode web.
                }
            });
            job.task = task;
            if (job.cancelRequested) {
                task.cancel();
            }
            FfmpegTask.Result result = task.run();
            if (result.cancelled() || job.cancelRequested) {
                job.setState("cancelled", job.percent, "Annulé", null);
            } else if (result.success()) {
                job.setState("done", 100, "Terminé", null);
                System.out.println("[web] tâche " + job.id + " terminée : " + job.outputName);
            } else {
                String err = result.errorSummary() == null || result.errorSummary().isBlank()
                        ? "ffmpeg a échoué (code " + result.exitCode() + ")." : result.errorSummary();
                job.setState("failed", 0, "Échec", err);
                System.out.println("[web] tâche " + job.id + " en échec : " + err);
            }
        } catch (Exception e) {
            if (job.cancelRequested) {
                job.setState("cancelled", 0, "Annulé", null);
            } else {
                String err = e.getMessage() == null ? e.toString() : e.getMessage();
                job.setState("failed", 0, "Échec", err);
                System.out.println("[web] tâche " + job.id + " en échec : " + err);
            }
        } finally {
            job.task = null;
            if (job.deleteRequested) {
                deleteQuietly(job.dir);
                jobs.remove(job.id);
            }
        }
    }

    private void deleteJob(Job job) {
        job.deleteRequested = true;
        if ("queued".equals(job.state) && job.future != null) {
            job.future.cancel(false);
            job.setState("cancelled", 0, "Annulé", null);
            deleteQuietly(job.dir);
            jobs.remove(job.id);
            return;
        }
        if (job.task != null) {
            job.cancelRequested = true;
            job.task.cancel();
            return;
        }
        deleteQuietly(job.dir);
        jobs.remove(job.id);
    }

    private void downloadJob(HttpExchange ex, Job job) throws IOException {
        if (!"done".equals(job.state) || !Files.isRegularFile(job.output)) {
            sendJson(ex, 404, Map.of("error", "Fichier de sortie non disponible."));
            return;
        }
        long size = Files.size(job.output);
        ex.getResponseHeaders().set("Content-Type", "application/octet-stream");
        ex.getResponseHeaders().set("Content-Disposition",
                "attachment; filename=\"" + job.outputName.replace("\"", "") + "\"");
        ex.sendResponseHeaders(200, size);
        try (OutputStream out = ex.getResponseBody()) {
            Files.copy(job.output, out);
        }
    }

    // ------------------------------------------------------------------
    // Utilitaires
    // ------------------------------------------------------------------

    private static final class Job {
        final String id;
        final Path dir;
        final Path input;
        final Path output;
        final String outputName;
        final String container;
        final String vcodec;
        final String acodec;
        final int crf;
        volatile String state = "queued";
        volatile int percent = 0;
        volatile String message = "En attente";
        volatile String error;
        volatile FfmpegTask task;
        volatile boolean cancelRequested;
        volatile boolean deleteRequested;
        volatile Future<?> future;

        Job(String id, Path dir, Path input, Path output, String outputName,
            String container, String vcodec, String acodec, int crf) {
            this.id = id;
            this.dir = dir;
            this.input = input;
            this.output = output;
            this.outputName = outputName;
            this.container = container;
            this.vcodec = vcodec;
            this.acodec = acodec;
            this.crf = crf;
        }

        void setState(String newState, int newPercent, String newMessage, String newError) {
            this.state = newState;
            this.percent = newPercent;
            this.message = newMessage;
            this.error = newError;
        }

        Map<String, Object> status() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("state", state);
            m.put("percent", percent);
            m.put("message", message == null ? "" : message);
            m.put("output", "done".equals(state) ? outputName : "");
            m.put("error", error == null ? "" : error);
            return m;
        }
    }

    private void sendResource(HttpExchange ex, String resource, String contentType) throws IOException {
        try (InputStream in = WebServer.class.getResourceAsStream(resource)) {
            if (in == null) {
                sendJson(ex, 404, Map.of("error", "Ressource introuvable."));
                return;
            }
            byte[] bytes = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.getResponseHeaders().set("Cache-Control", "no-store");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = ex.getResponseBody()) {
                out.write(bytes);
            }
        }
    }

    private void sendJson(HttpExchange ex, int code, Object body) throws IOException {
        byte[] bytes = GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq >= 0 ? pair.substring(0, eq) : pair;
            String val = eq >= 0 ? pair.substring(eq + 1) : "";
            try {
                map.put(URLDecoder.decode(key, StandardCharsets.UTF_8),
                        URLDecoder.decode(val, StandardCharsets.UTF_8));
            } catch (IllegalArgumentException ignored) {
                // Paramètre mal encodé : ignoré.
            }
        }
        return map;
    }

    private static String value(Map<String, String> q, String key, String def) {
        String v = q.get(key);
        return v == null || v.isBlank() ? def : v.trim();
    }

    private static String safeBaseName(String filename) {
        String name = filename == null ? "" : filename;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        String cleaned = name.replaceAll("[^A-Za-z0-9._-]", "_").replaceAll("^[._]+", "").replaceAll("[._]+$", "");
        if (cleaned.isBlank()) {
            cleaned = "video";
        }
        return cleaned.length() > 80 ? cleaned.substring(0, 80) : cleaned;
    }

    private static String safeExtension(String filename, String fallback) {
        String name = filename == null ? "" : filename;
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        ext = ext.replaceAll("[^a-z0-9]", "");
        if (ext.isBlank() || ext.length() > 8) {
            ext = fallback;
        }
        return ext;
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            List<Path> paths = new ArrayList<>(stream.sorted((a, b) -> b.getNameCount() - a.getNameCount()).toList());
            for (Path p : paths) {
                Files.deleteIfExists(p);
            }
        } catch (IOException ignored) {
            // Nettoyage au mieux.
        }
    }
}
