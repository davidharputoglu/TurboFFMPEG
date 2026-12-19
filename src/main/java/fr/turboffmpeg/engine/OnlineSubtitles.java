package fr.turboffmpeg.engine;

import fr.turboffmpeg.Version;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Recherche et telecharge des sous-titres depuis Internet.
 * OpenSubtitles est utilise si une cle API est renseignee, sinon LibreSubs et MySubs (gratuits, sans cle).
 * Toutes les requetes ont une limite de temps pour que l'interface ne reste jamais bloquee.
 */
public final class OnlineSubtitles {

    /** Langues proposees (codes a deux lettres). */
    public static final List<String> LANGUAGES = List.of(
            "fr", "en", "es", "pt", "it", "de", "nl", "pl", "ru", "ar", "tr", "ja", "zh", "ko",
            "sv", "da", "fi", "no", "cs", "hu", "ro", "el", "he", "hi", "id", "uk");

    private static final String UA = "TurboFFMPEG v" + Version.CURRENT;
    private static final String MYSUBS_API = "https://mysubs.org/api/v1";
    private static final String OS_API = "https://api.opensubtitles.com/api/v1";
    private static final String LIBRESUBS_API = "https://subs.afterstream.org/search";
    private static final String CINEMETA_API = "https://v3-cinemeta.strem.io/catalog/";

    private static final long REQUEST_TIMEOUT_MS = 6_000;
    private static final long MYSUBS_BUDGET_NS = 6_000_000_000L;
    private static final long SEARCH_DEADLINE_NS = 10_000_000_000L;
    private static final Pattern EPISODE_SE = Pattern.compile("(?i)(?:^|[ ._\\-\\[]*)s(\\d{1,2})[ ._\\-]*e(\\d{1,3})(?:$|[ ._\\-\\]]*)");
    private static final Pattern EPISODE_X = Pattern.compile("(?i)(?:^|[ ._\\-])(\\d{1,2})x(\\d{1,3})(?:$|[ ._\\-])");
    private static final Pattern QUALITY_TOKEN = Pattern.compile(
            "(?i)^(\\d{3,4}p|4k|8k|uhd|hdr|hdr10|dv|bluray|blu-ray|brrip|bdrip|webrip|web-dl|webdl|web|x264|x265|h264|h265|hevc|avc|aac|ac3|dts|hdrip|dvdrip|remux|multi|vff|truefrench|french|vf|vo|proper|repack)$");

    private static HttpClient client;

    private OnlineSubtitles() {
    }

    public record Result(String source, String title, Integer year, String episode,
                         String language, String release, int downloads, boolean verified,
                         long fileId, String url) {

        /** Texte affiche dans la liste des resultats. */
        public String label(String uiLanguage) {
            StringBuilder sb = new StringBuilder(title == null ? "" : title);
            if (year != null && year > 0) {
                sb.append(" (").append(year).append(")");
            }
            if (episode != null && !episode.isBlank()) {
                sb.append(" ").append(episode);
            }
            sb.append(" — ").append(languageName(language, uiLanguage));
            if (release != null && !release.isBlank()) {
                sb.append(" — ").append(shorten(release, 48));
            }
            if (downloads > 0) {
                sb.append(" · ").append(downloads);
            }
            if (verified) {
                sb.append(" ✓");
            }
            sb.append(" · ").append(source);
            return sb.toString();
        }
    }

    /** Nom de la langue dans la langue de l'interface. */
    public static String languageName(String code, String uiLanguage) {
        if (code == null || code.isBlank()) {
            return "";
        }
        Locale display = uiLanguage == null || uiLanguage.isBlank()
                ? Locale.ENGLISH : Locale.forLanguageTag(uiLanguage.replace('_', '-'));
        String name = Locale.forLanguageTag(code.replace('_', '-')).getDisplayLanguage(display);
        if (name == null || name.isBlank()) {
            name = code;
        }
        if (!name.isEmpty()) {
            name = name.substring(0, 1).toUpperCase(display) + name.substring(1);
        }
        return name;
    }

    /**
     * Cherche des sous-titres. Utilise OpenSubtitles si apiKey n'est pas vide, sinon LibreSubs et MySubs.
     * Ne renvoie jamais null.
     */
    public static List<Result> search(String apiKey, String query, String language) throws IOException {
        String raw = query == null ? "" : query.trim();
        String q = cleanQuery(raw);
        String lang = language == null || language.isBlank() ? "en" : language.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return List.of();
        }
        String key = apiKey == null ? "" : apiKey.trim();
        // Les sources sont interrogees en parallele avec une limite de temps globale :
        // l'interface recoit toujours une reponse en moins de 10 secondes.
        ExecutorService pool = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "subs-search");
            t.setDaemon(true);
            return t;
        });
        long deadline = System.nanoTime() + SEARCH_DEADLINE_NS;
        List<String> errors = new ArrayList<>();
        boolean anyOk = false;
        try {
            Future<List<Result>> osFuture = key.isEmpty() ? null
                    : pool.submit(() -> searchOpenSubtitles(key, raw, q, lang));
            Future<List<Result>> libreFuture = pool.submit(() -> searchLibreSubs(raw, q, lang));
            Future<List<Result>> mysubsFuture = pool.submit(() -> searchMySubs(q, lang));
            if (osFuture != null) {
                try {
                    List<Result> found = await(osFuture, deadline);
                    if (found != null) {
                        anyOk = true;
                        if (!found.isEmpty()) {
                            return limit(found);
                        }
                    } else {
                        errors.add("OpenSubtitles : delai depasse");
                    }
                } catch (IOException | RuntimeException e) {
                    errors.add("OpenSubtitles : " + message(e));
                }
            }
            List<Result> out = new ArrayList<>();
            try {
                List<Result> found = await(libreFuture, deadline);
                if (found != null) {
                    anyOk = true;
                    out.addAll(found);
                } else {
                    errors.add("LibreSubs : delai depasse");
                }
            } catch (IOException | RuntimeException e) {
                errors.add("LibreSubs : " + message(e));
            }
            try {
                List<Result> found = await(mysubsFuture, deadline);
                if (found != null) {
                    anyOk = true;
                    for (Result r : found) {
                        if (out.size() >= 25) {
                            break;
                        }
                        out.add(r);
                    }
                } else {
                    errors.add("MySubs : delai depasse");
                }
            } catch (IOException | RuntimeException e) {
                errors.add("MySubs : " + message(e));
            }
            if (!anyOk) {
                String detail = errors.isEmpty() ? "aucune reponse" : String.join(" ; ", errors);
                throw new IOException(detail);
            }
            return limit(out);
        } finally {
            pool.shutdownNow();
        }
    }

    private static List<Result> limit(List<Result> list) {
        return list.size() > 25 ? new ArrayList<>(list.subList(0, 25)) : list;
    }

    private static String message(Throwable e) {
        if (e instanceof LinkageError && String.valueOf(e.getMessage()).contains("java/net/http")) {
            return "module reseau java.net.http absent du paquet installe (installez la derniere version)";
        }
        return e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage();
    }

    /** Attend un resultat jusqu'a l'echeance. Renvoie null si le delai est depasse. */
    private static <T> T await(Future<T> future, long deadlineNanos) throws IOException {
        long remaining = deadlineNanos - System.nanoTime();
        if (remaining <= 0) {
            future.cancel(true);
            return null;
        }
        try {
            return future.get(remaining, TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            return null;
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("Recherche interrompue.", e);
        } catch (ExecutionException e) {
            Throwable c = e.getCause();
            if (c instanceof RuntimeException re) {
                throw re;
            }
            if (c instanceof IOException io) {
                throw io;
            }
            throw new IOException(c == null ? e.toString() : message(c), c);
        }
    }

    /** Enleve l'annee, les tags de qualite et le code episode pour garder un titre propre. */
    static String cleanQuery(String query) {
        if (query == null) {
            return "";
        }
        String[] parts = query.trim().split("\\s+");
        List<String> keep = new ArrayList<>();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (p.isEmpty()) {
                continue;
            }
            if (EPISODE_SE.matcher(p).matches() || EPISODE_X.matcher(p).matches()) {
                continue;
            }
            if (QUALITY_TOKEN.matcher(p).matches()) {
                continue;
            }
            if (i > 0 && (parts.length > 1 || !keep.isEmpty()) && p.matches("(19|20)\\d{2}")) {
                continue;
            }
            keep.add(p);
        }
        String out = String.join(" ", keep).trim();
        return out.isEmpty() ? query.trim() : out;
    }

    /** Renvoie {saison, episode} si la requete contient S01E02 ou 1x02, sinon null. */
    static int[] parseEpisode(String query) {
        if (query == null) {
            return null;
        }
        Matcher m = EPISODE_SE.matcher(query);
        if (m.find()) {
            return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
        }
        m = EPISODE_X.matcher(" " + query + " ");
        if (m.find()) {
            return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
        }
        return null;
    }

    private static List<Result> searchOpenSubtitles(String apiKey, String rawQuery, String query, String language) throws IOException {
        // 1. Recherche exacte par identifiant IMDb (trouve via Cinemeta) : evite les resultats hors sujet.
        int[] se = parseEpisode(rawQuery);
        String imdb = null;
        try {
            imdb = lookupImdb(query, se != null ? "series" : "movie");
        } catch (IOException | RuntimeException ignored) {
            // Sans IMDb, on fait la recherche par texte.
        }
        if (imdb != null) {
            String url = OS_API + "/subtitles?imdb_id=" + encode(imdb)
                    + "&languages=" + encode(language)
                    + "&order_by=download_count&order_direction=desc";
            if (se != null) {
                url += "&season_number=" + se[0] + "&episode_number=" + se[1];
            }
            HttpResponse<String> response = sendGet(url, apiKey);
            if (response.statusCode() == 200) {
                List<Result> byImdb = filterRelevant(parseOpenSubtitles(response.body()), query);
                if (!byImdb.isEmpty()) {
                    return byImdb;
                }
            } else if (response.statusCode() == 401 || response.statusCode() == 403) {
                throw new IOException("OpenSubtitles HTTP " + response.statusCode());
            }
        }
        // 2. Recherche par texte, avec filtrage sur le titre pour ecarter les episodes hors sujet.
        String url = OS_API + "/subtitles?query=" + encode(query)
                + "&languages=" + encode(language)
                + "&order_by=download_count&order_direction=desc";
        HttpResponse<String> response = sendGet(url, apiKey);
        if (response.statusCode() != 200) {
            throw new IOException("OpenSubtitles HTTP " + response.statusCode());
        }
        return filterRelevant(parseOpenSubtitles(response.body()), query);
    }

    /** Garde seulement les resultats dont le titre ou le nom du fichier correspond a la recherche. */
    static List<Result> filterRelevant(List<Result> results, String query) {
        List<Result> out = new ArrayList<>();
        for (Result r : results) {
            if (matchesQuery(r, query)) {
                out.add(r);
            }
        }
        return out;
    }

    static boolean matchesQuery(Result result, String query) {
        String q = normalize(query);
        if (q.isEmpty()) {
            return true;
        }
        String hay = normalize((result.title() == null ? "" : result.title())
                + " " + (result.release() == null ? "" : result.release()));
        if (hay.contains(q)) {
            return true;
        }
        String[] parts = q.split(" ");
        List<String> significant = new ArrayList<>();
        for (String p : parts) {
            if (p.length() >= 3 && !p.matches("\\d+")) {
                significant.add(p);
            }
        }
        if (significant.isEmpty()) {
            for (String p : parts) {
                if (p.length() >= 2) {
                    significant.add(p);
                }
            }
        }
        if (significant.isEmpty()) {
            return true;
        }
        for (String p : significant) {
            if (!hay.contains(p)) {
                return false;
            }
        }
        return true;
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Analyse la reponse JSON de OpenSubtitles (visible pour les tests). */
    static List<Result> parseOpenSubtitles(String body) {
        List<Result> out = new ArrayList<>();
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        JsonArray arr = root.has("data") && root.get("data").isJsonArray()
                ? root.getAsJsonArray("data") : new JsonArray();
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject obj = el.getAsJsonObject();
            JsonObject attr = obj.has("attributes") && obj.get("attributes").isJsonObject()
                    ? obj.getAsJsonObject("attributes") : new JsonObject();
            long fileId = 0;
            String fileName = "";
            if (attr.has("files") && attr.get("files").isJsonArray()) {
                JsonArray files = attr.getAsJsonArray("files");
                if (!files.isEmpty() && files.get(0).isJsonObject()) {
                    JsonObject f0 = files.get(0).getAsJsonObject();
                    fileId = getLong(f0, "file_id");
                    fileName = getString(f0, "file_name");
                }
            }
            if (fileId <= 0) {
                continue;
            }
            JsonObject feat = attr.has("feature_details") && attr.get("feature_details").isJsonObject()
                    ? attr.getAsJsonObject("feature_details") : new JsonObject();
            if (getString(feat, "title").isBlank() && attr.has("parent_feature_details")
                    && attr.get("parent_feature_details").isJsonObject()) {
                feat = attr.getAsJsonObject("parent_feature_details");
            }
            String title = getString(feat, "title");
            if (title.isBlank()) {
                title = getString(feat, "movie_name");
            }
            int year = (int) getLong(feat, "year");
            int season = (int) getLong(feat, "season_number");
            int episode = (int) getLong(feat, "episode_number");
            // Pour un episode de serie, le titre affiche est celui de la serie (parent).
            if (season > 0 && episode > 0 && attr.has("parent_feature_details")
                    && attr.get("parent_feature_details").isJsonObject()) {
                String parentTitle = getString(attr.getAsJsonObject("parent_feature_details"), "title");
                if (!parentTitle.isBlank()) {
                    title = parentTitle;
                }
            }
            if (title.isBlank()) {
                title = fileName;
            }
            String ep = season > 0 && episode > 0 ? String.format("S%02dE%02d", season, episode) : "";
            String lang = getString(attr, "language");
            String release = getString(attr, "release");
            if (release.isBlank()) {
                release = fileName;
            }
            out.add(new Result("OpenSubtitles", title, year > 0 ? year : null, ep, lang,
                    shorten(release, 80), (int) getLong(attr, "download_count"),
                    getBool(attr, "from_trusted"), fileId, ""));
        }
        return out;
    }

    /**
     * LibreSubs (miroir OpenSubtitles) : cherche avec l'identifiant IMDb trouve via Cinemeta.
     * Pour une serie, la requete doit contenir S01E02 ou 1x02.
     */
    private static List<Result> searchLibreSubs(String rawQuery, String title, String language) throws IOException {
        int[] se = parseEpisode(rawQuery);
        String type = se != null ? "series" : "movie";
        if (se == null && !title.equals(rawQuery) && parseEpisode(title) != null) {
            se = parseEpisode(title);
            type = "series";
        }
        if ("series".equals(type) && se == null) {
            return List.of();
        }
        String imdb = lookupImdb(title, type);
        if (imdb == null) {
            return List.of();
        }
        String url = LIBRESUBS_API + "?id=" + encode(imdb)
                + "&language=" + encode(language)
                + "&format=srt";
        if (se != null) {
            url += "&season=" + se[0] + "&episode=" + se[1];
        }
        HttpResponse<String> response = sendGet(url, null);
        if (response.statusCode() == 400 || response.statusCode() == 404) {
            return List.of();
        }
        if (response.statusCode() != 200) {
            throw new IOException("LibreSubs HTTP " + response.statusCode());
        }
        String ep = se != null ? String.format("S%02dE%02d", se[0], se[1]) : "";
        return parseLibreSubs(response.body(), ep);
    }

    /** Cherche l'identifiant IMDb d'un film ou d'une serie via Cinemeta. */
    private static String lookupImdb(String title, String type) throws IOException {
        String url = CINEMETA_API + type + "/top/search=" + encode(title) + ".json";
        HttpResponse<String> response = sendGet(url, null);
        if (response.statusCode() != 200) {
            return null;
        }
        try {
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonArray metas = root.has("metas") && root.get("metas").isJsonArray()
                    ? root.getAsJsonArray("metas") : new JsonArray();
            for (JsonElement el : metas) {
                if (!el.isJsonObject()) {
                    continue;
                }
                String id = getString(el.getAsJsonObject(), "id");
                if (id.startsWith("tt") && id.length() > 2) {
                    return id;
                }
            }
        } catch (RuntimeException ignored) {
            // Reponse illisible : pas de resultat pour cette source.
        }
        return null;
    }

    /** Analyse la reponse JSON de LibreSubs (visible pour les tests). */
    static List<Result> parseLibreSubs(String body, String episode) {
        List<Result> out = new ArrayList<>();
        JsonElement root;
        try {
            root = JsonParser.parseString(body);
        } catch (RuntimeException e) {
            return out;
        }
        if (root == null || !root.isJsonArray()) {
            return out;
        }
        for (JsonElement el : root.getAsJsonArray()) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject item = el.getAsJsonObject();
            String url = getString(item, "url");
            if (url.isBlank()) {
                continue;
            }
            if (url.startsWith("/")) {
                url = "https://subs.afterstream.org" + url;
            }
            String title = getString(item, "media");
            String lang = getString(item, "language");
            String source = getString(item, "source");
            String release = source.isBlank() ? "" : shorten(source, 80);
            out.add(new Result("LibreSubs", title, null, episode == null ? "" : episode, lang,
                    release, 0, false, 0, url));
        }
        return out;
    }

    private static List<Result> searchMySubs(String query, String language) throws IOException {
        long start = System.nanoTime();
        HttpResponse<String> response = sendGet(MYSUBS_API + "/search?q=" + encode(query), null);
        if (response.statusCode() != 200) {
            throw new IOException("MySubs HTTP " + response.statusCode());
        }
        JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
        JsonArray titles = root.has("data") && root.get("data").isJsonArray()
                ? root.getAsJsonArray("data") : new JsonArray();
        List<Result> out = new ArrayList<>();
        int tried = 0;
        for (JsonElement el : titles) {
            if (tried >= 6 || out.size() >= 25) {
                break;
            }
            if (System.nanoTime() - start > MYSUBS_BUDGET_NS) {
                break;
            }
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject t = el.getAsJsonObject();
            String slug = getString(t, "slug");
            if (slug.isBlank() || !hasLanguage(t, language)) {
                continue;
            }
            tried++;
            HttpResponse<String> subs = sendGet(MYSUBS_API + "/titles/" + encode(slug)
                    + "/subtitles?lang=" + encode(language), null);
            if (subs.statusCode() != 200) {
                continue;
            }
            out.addAll(parseMySubsSubtitles(subs.body()));
        }
        return out.size() > 25 ? new ArrayList<>(out.subList(0, 25)) : out;
    }

    private static boolean hasLanguage(JsonObject title, String language) {
        if (!title.has("languages") || !title.get("languages").isJsonArray()) {
            return true;
        }
        for (JsonElement l : title.getAsJsonArray("languages")) {
            if (l.isJsonPrimitive() && language.equalsIgnoreCase(l.getAsString())) {
                return true;
            }
        }
        return false;
    }

    /** Analyse la reponse JSON des sous-titres d'un titre MySubs (visible pour les tests). */
    static List<Result> parseMySubsSubtitles(String body) {
        List<Result> out = new ArrayList<>();
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        JsonArray arr = root.has("data") && root.get("data").isJsonArray()
                ? root.getAsJsonArray("data") : new JsonArray();
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject item = el.getAsJsonObject();
            String url = "";
            if (item.has("urls") && item.get("urls").isJsonObject()) {
                url = getString(item.getAsJsonObject("urls"), "srt");
            }
            if (url.isBlank()) {
                continue;
            }
            if (url.startsWith("/")) {
                url = "https://mysubs.org" + url;
            }
            JsonObject titleObj = item.has("title") && item.get("title").isJsonObject()
                    ? item.getAsJsonObject("title") : new JsonObject();
            String name = getString(titleObj, "name");
            int year = (int) getLong(titleObj, "year");
            String episode = "";
            if (item.has("episode") && item.get("episode").isJsonObject()) {
                episode = getString(item.getAsJsonObject("episode"), "code");
            }
            String lang = "";
            if (item.has("language") && item.get("language").isJsonObject()) {
                lang = getString(item.getAsJsonObject("language"), "code");
            }
            String release = getString(item, "uploader");
            if (release.isBlank() && item.has("file") && item.get("file").isJsonObject()) {
                String fileName = getString(item.getAsJsonObject("file"), "name");
                int slash = fileName.lastIndexOf('/');
                release = slash >= 0 ? fileName.substring(slash + 1) : fileName;
            }
            out.add(new Result("MySubs", name, year > 0 ? year : null, episode, lang,
                    shorten(release, 80), (int) getLong(item, "download_count"),
                    getBool(item, "is_verified"), 0, url));
        }
        return out;
    }

    /**
     * Telecharge le sous-titre choisi vers destination (fichier .srt).
     */
    public static void download(Result result, String apiKey, Path destination) throws IOException {
        if (result == null) {
            throw new IOException("Aucun sous-titre choisi.");
        }
        byte[] bytes;
        if ("OpenSubtitles".equals(result.source())) {
            String key = apiKey == null ? "" : apiKey.trim();
            if (key.isEmpty()) {
                throw new IOException("Cle API OpenSubtitles manquante.");
            }
            bytes = downloadOpenSubtitles(result.fileId(), key);
        } else {
            bytes = downloadDirect(result.url());
        }
        if (bytes == null || bytes.length == 0) {
            throw new IOException("Fichier de sous-titres vide.");
        }
        // Les fichiers telecharges sont souvent en Windows-1252 ou Windows-1254 :
        // on les convertit en UTF-8 pour que les accents s'affichent correctement.
        bytes = SubtitleText.toUtf8(bytes, result.language());
        Path target = destination.toAbsolutePath();
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(tmp, bytes);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }
    }

    private static byte[] downloadOpenSubtitles(long fileId, String apiKey) throws IOException {
        String body = "{\"file_id\":" + fileId + ",\"sub_format\":\"srt\"}";
        HttpRequest request = HttpRequest.newBuilder(URI.create(OS_API + "/download"))
                .timeout(Duration.ofMillis(REQUEST_TIMEOUT_MS))
                .header("Api-Key", apiKey)
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            throw new IOException("OpenSubtitles HTTP " + response.statusCode());
        }
        JsonObject root;
        try {
            root = JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Reponse OpenSubtitles illisible : " + e.getMessage(), e);
        }
        String link = getString(root, "link");
        if (link.isBlank()) {
            throw new IOException("Lien de telechargement absent.");
        }
        return downloadDirect(link);
    }

    private static byte[] downloadDirect(String url) throws IOException {
        if (url == null || url.isBlank()) {
            throw new IOException("Lien de telechargement absent.");
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(REQUEST_TIMEOUT_MS))
                .header("User-Agent", UA)
                .GET()
                .build();
        HttpResponse<byte[]> response = send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode());
        }
        return response.body();
    }

    private static HttpResponse<String> sendGet(String url, String apiKey) throws IOException {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(REQUEST_TIMEOUT_MS))
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .GET();
        if (apiKey != null && !apiKey.isBlank()) {
            b.header("Api-Key", apiKey.trim());
        }
        return send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    /**
     * Envoie une requete avec une limite de temps stricte (y compris la resolution DNS),
     * pour que l'interface ne reste jamais bloquee sur "Recherche en cours".
     */
    private static <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException {
        try {
            return client().sendAsync(request, handler).get(REQUEST_TIMEOUT_MS + 1_000, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new IOException("Delai depasse. Verifiez la connexion Internet.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Operation interrompue.", e);
        } catch (ExecutionException e) {
            Throwable c = e.getCause();
            if (c instanceof IOException io) {
                throw io;
            }
            String detail = c == null ? e.toString() : c.getClass().getSimpleName()
                    + (c.getMessage() == null ? "" : " : " + c.getMessage());
            throw new IOException(detail, c);
        }
    }

    private static synchronized HttpClient client() {
        if (client == null) {
            client = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(5))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
        }
        return client;
    }

    private static String encode(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    private static String shorten(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max - 1) + "…";
    }

    private static String getString(JsonObject o, String key) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() && o.get(key).isJsonPrimitive()
                ? o.get(key).getAsString() : "";
    }

    private static long getLong(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return 0;
        }
        try {
            String s = o.get(key).getAsString().trim();
            if (s.isEmpty()) {
                return 0;
            }
            return Math.round(Double.parseDouble(s));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static boolean getBool(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) {
            return false;
        }
        try {
            return o.get(key).getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
