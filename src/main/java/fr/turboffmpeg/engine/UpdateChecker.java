package fr.turboffmpeg.engine;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Vérifie la dernière version publiée sur GitHub.
 */
public final class UpdateChecker {

    public record Release(String tag, String url) {
    }

    private static final String API_URL =
            "https://api.github.com/repos/davidharputoglu/TurboFFMPEG/releases/latest";

    private UpdateChecker() {
    }

    public static Release latest() throws IOException {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(8))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(API_URL))
                    .timeout(Duration.ofSeconds(8))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "TurboFFMPEG")
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IOException("Réponse HTTP " + response.statusCode());
            }
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            String tag = root.has("tag_name") && !root.get("tag_name").isJsonNull()
                    ? root.get("tag_name").getAsString() : "";
            String url = root.has("html_url") && !root.get("html_url").isJsonNull()
                    ? root.get("html_url").getAsString() : "https://github.com/davidharputoglu/TurboFFMPEG/releases";
            if (tag.isBlank()) {
                throw new IOException("Version absente de la réponse.");
            }
            return new Release(tag, url);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Vérification interrompue.", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Réponse illisible : " + e.getMessage(), e);
        }
    }

    /**
     * Compare deux versions de type 0.1.13 (négatif si a < b, 0 si égales, positif si a > b).
     */
    public static int compareVersions(String a, String b) {
        int[] pa = parts(a);
        int[] pb = parts(b);
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int va = i < pa.length ? pa[i] : 0;
            int vb = i < pb.length ? pb[i] : 0;
            if (va != vb) {
                return Integer.compare(va, vb);
            }
        }
        return 0;
    }

    public static boolean isNewer(String current, String latest) {
        return compareVersions(latest, current) > 0;
    }

    private static int[] parts(String version) {
        if (version == null) {
            return new int[0];
        }
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1);
        }
        int suffix = v.indexOf('-');
        if (suffix >= 0) {
            v = v.substring(0, suffix);
        }
        if (v.isBlank()) {
            return new int[0];
        }
        String[] tokens = v.split("\\.");
        int[] out = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            try {
                out[i] = Integer.parseInt(tokens[i].trim());
            } catch (NumberFormatException e) {
                out[i] = 0;
            }
        }
        return out;
    }
}
