package fr.turboffmpeg.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebServerTest {

    private WebServer server;
    private String base;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void start() throws Exception {
        server = new WebServer();
        server.start(0);
        base = "http://127.0.0.1:" + server.port();
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void servesConversionPage() throws Exception {
        HttpResponse<String> res = client.send(
                HttpRequest.newBuilder(URI.create(base + "/")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, res.statusCode());
        assertTrue(res.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        assertTrue(res.body().contains("<form") || res.body().contains("id=\"run\""));
        assertTrue(res.body().contains("/api/jobs"));
    }

    @Test
    void servesLogoAndFaviconAsPng() throws Exception {
        for (String path : new String[]{"/logo.png", "/favicon.ico"}) {
            HttpResponse<byte[]> res = client.send(
                    HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, res.statusCode(), path);
            assertEquals("image/png", res.headers().firstValue("Content-Type").orElse(""));
            byte[] body = res.body();
            assertTrue(body.length > 8);
            assertEquals((byte) 0x89, body[0]);
            assertEquals('P', body[1]);
            assertEquals('N', body[2]);
            assertEquals('G', body[3]);
        }
    }

    @Test
    void unknownJobReturns404Json() throws Exception {
        HttpResponse<String> res = client.send(
                HttpRequest.newBuilder(URI.create(base + "/api/jobs/inconnu")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(404, res.statusCode());
        assertTrue(res.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(res.body().contains("error"));
    }

    @Test
    void invalidParametersReturn400() throws Exception {
        HttpResponse<String> badContainer = client.send(
                HttpRequest.newBuilder(URI.create(base + "/api/jobs?container=exe"))
                        .POST(HttpRequest.BodyPublishers.ofString("data")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(400, badContainer.statusCode());

        HttpResponse<String> badCrf = client.send(
                HttpRequest.newBuilder(URI.create(base + "/api/jobs?container=mp4&crf=99"))
                        .POST(HttpRequest.BodyPublishers.ofString("data")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(400, badCrf.statusCode());

        HttpResponse<String> badCodec = client.send(
                HttpRequest.newBuilder(URI.create(base + "/api/jobs?container=mp4&vcodec=inconnu"))
                        .POST(HttpRequest.BodyPublishers.ofString("data")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(400, badCodec.statusCode());
    }

    @Test
    void deleteUnknownJobReturns404() throws Exception {
        HttpResponse<String> res = client.send(
                HttpRequest.newBuilder(URI.create(base + "/api/jobs/inconnu"))
                        .DELETE().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(404, res.statusCode());
    }
}
