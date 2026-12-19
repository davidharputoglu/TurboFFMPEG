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

/**
 * Recherche et telecharge des sous-titres depuis Internet.
 * OpenSubtitles est utilise si une cle API est renseignee, sinon MySubs (gratuit, sans cle).
 */
public final class OnlineSubtitles {

    /** Langues proposees (codes a deux lettres). */
    public static final List<String> LANGUAGES = List.of(
            "fr", "en", "es", "pt", "it", "de", "nl", "pl", "ru", "ar", "tr", "ja", "zh", "ko",
            "sv", "da", "fi", "no", "cs", "hu", "ro", "el", "he", "hi", "id", "uk");

    private static final String UA = "TurboFFMPEG v" + Version.CURRENT;
    private static final String MYSUBS_API = "https://mysubs.org/api/v1";
    private static final String OS_API = "https://api.opensubtitles.com/api/v1";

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
     * Cherche des sous-titres. Utilise OpenSubtitles si apiKey n'est pas vide, avec MySubs en secours.
     * Ne renvoie jamais null.
     */
    public static List<Result> search(String apiKey, String query, String language) throws IOException {
        String q = query == null ? "" : query.trim();
        String lang = language == null || language.isBlank() ? "en" : language.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return List.of();
        }
        String key = apiKey == null ? "" : apiKey.trim();
        if (!key.isEmpty()) {
            try {
                List<Result> found = searchOpenSubtitles(key, q, lang);
                if (!found.isEmpty()) {
                    return found;
                }
            } catch (IOException | RuntimeException ignored) {
                // On tente MySubs en secours.
            }
        }
        return searchMySubs(q, lang);
    }

    private static List<Result> searchOpenSubtitles(String apiKey, String query, String language) throws IOException {
        String url = OS_API + "/subtitles?query=" + encode(query)
                + "&languages=" + encode(language)
                + "&order_by=download_count&order_direction=desc";
        HttpResponse<String> response = sendGet(url, apiKey);
        if (response.statusCode() != 200) {
            throw new IOException("OpenSubtitles HTTP " + response.statusCode());
        }
        return parseOpenSubtitles(response.body());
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
            if (title.isBlank()) {
                title = fileName;
            }
            int year = (int) getLong(feat, "year");
            int season = (int) getLong(feat, "season_number");
            int episode = (int) getLong(feat, "episode_number");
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

    private static List<Result> searchMySubs(String query, String language) throws IOException {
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
        try {
            String body = "{\"file_id\":" + fileId + ",\"sub_format\":\"srt\"}";
            HttpRequest request = HttpRequest.newBuilder(URI.create(OS_API + "/download"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Api-Key", apiKey)
                    .header("User-Agent", UA)
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200 && response.statusCode() != 201) {
                throw new IOException("OpenSubtitles HTTP " + response.statusCode());
            }
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            String link = getString(root, "link");
            if (link.isBlank()) {
                throw new IOException("Lien de telechargement absent.");
            }
            return downloadDirect(link);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Telechargement interrompu.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Reponse OpenSubtitles illisible : " + e.getMessage(), e);
        }
    }

    private static byte[] downloadDirect(String url) throws IOException {
        if (url == null || url.isBlank()) {
            throw new IOException("Lien de telechargement absent.");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("User-Agent", UA)
                    .GET()
                    .build();
            HttpResponse<byte[]> response = client().send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Telechargement interrompu.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Telechargement impossible : " + e.getMessage(), e);
        }
    }

    private static HttpResponse<String> sendGet(String url, String apiKey) throws IOException {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", UA)
                    .header("Accept", "application/json")
                    .GET();
            if (apiKey != null && !apiKey.isBlank()) {
                b.header("Api-Key", apiKey.trim());
            }
            return client().send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Recherche interrompue.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Recherche impossible : " + e.getMessage(), e);
        }
    }

    private static synchronized HttpClient client() {
        if (client == null) {
            client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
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
