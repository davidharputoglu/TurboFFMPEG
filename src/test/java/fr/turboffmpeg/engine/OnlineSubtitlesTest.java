package fr.turboffmpeg.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OnlineSubtitlesTest {

    @Test
    void parsesOpenSubtitlesResults() {
        String json = """
                {"data":[{"id":"123","attributes":{
                  "language":"fr","release":"The.Matrix.1999.1080p.BluRay.x264",
                  "download_count":4321,"from_trusted":true,
                  "feature_details":{"title":"The Matrix","year":1999,"season_number":0,"episode_number":0},
                  "files":[{"file_id":98765,"file_name":"matrix.fr.srt"}]}}],
                 "total_count":1}
                """;
        List<OnlineSubtitles.Result> results = OnlineSubtitles.parseOpenSubtitles(json);
        assertEquals(1, results.size());
        OnlineSubtitles.Result r = results.get(0);
        assertEquals("OpenSubtitles", r.source());
        assertEquals("The Matrix", r.title());
        assertEquals(1999, r.year());
        assertEquals("fr", r.language());
        assertEquals(98765L, r.fileId());
        assertTrue(r.verified());
        assertEquals(4321, r.downloads());
        assertTrue(r.label("fr").contains("The Matrix (1999)"));
        assertTrue(r.label("fr").contains("Français"));
    }

    @Test
    void parsesMySubsSubtitles() {
        String json = """
                {"data":[{"id":48213,"language":{"code":"en","name":"English"},
                  "title":{"slug":"breaking-bad-2008","name":"Breaking Bad","year":2008,"type":"tv-series"},
                  "episode":{"season":2,"number":5,"code":"s02e05"},
                  "file":{"name":"breaking-bad-2008-s02e05-en-48213.srt","format":"srt"},
                  "is_default":true,"is_verified":false,"download_count":4120,
                  "urls":{"srt":"https://mysubs.org/s/48213.srt"}}]}
                """;
        List<OnlineSubtitles.Result> results = OnlineSubtitles.parseMySubsSubtitles(json);
        assertEquals(1, results.size());
        OnlineSubtitles.Result r = results.get(0);
        assertEquals("MySubs", r.source());
        assertEquals("Breaking Bad", r.title());
        assertEquals(2008, r.year());
        assertEquals("s02e05", r.episode());
        assertEquals("en", r.language());
        assertEquals("https://mysubs.org/s/48213.srt", r.url());
        assertFalse(r.verified());
        assertEquals(4120, r.downloads());
        assertTrue(r.label("fr").contains("Anglais"));
    }

    @Test
    void ignoresRowsWithoutDownloadLink() {
        assertTrue(OnlineSubtitles.parseMySubsSubtitles("{\"data\":[{\"id\":1,\"urls\":{}}]}").isEmpty());
        assertTrue(OnlineSubtitles.parseOpenSubtitles("{\"data\":[{\"attributes\":{\"files\":[]}}]}").isEmpty());
    }
}
