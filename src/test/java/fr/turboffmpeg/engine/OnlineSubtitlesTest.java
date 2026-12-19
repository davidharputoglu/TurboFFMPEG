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

    @Test
    void parsesLibreSubsResults() {
        String json = """
                [{"id":"45853","url":"https://subs.afterstream.org/c/de140b52/id/45853?format=srt",
                  "format":"srt","display":"French","language":"fr","media":"The Matrix",
                  "isHearingImpaired":false,"source":"opensubtitles"}]
                """;
        List<OnlineSubtitles.Result> results = OnlineSubtitles.parseLibreSubs(json, "");
        assertEquals(1, results.size());
        OnlineSubtitles.Result r = results.get(0);
        assertEquals("LibreSubs", r.source());
        assertEquals("The Matrix", r.title());
        assertEquals("fr", r.language());
        assertEquals("https://subs.afterstream.org/c/de140b52/id/45853?format=srt", r.url());
        assertTrue(r.label("fr").contains("Français"));
        assertTrue(OnlineSubtitles.parseLibreSubs("{\"code\":400,\"message\":\"No subtitles found\"}", "").isEmpty());
    }

    @Test
    void filtersOutIrrelevantOpenSubtitlesResults() {
        String json = """
                {"data":[
                 {"attributes":{"language":"fr","release":"Assassination.Classroom.S01E13.MULTI.1080p","download_count":1589,
                   "feature_details":{"title":"Assassination Classroom","year":2015,"season_number":1,"episode_number":13},
                   "files":[{"file_id":111,"file_name":"assassination.classroom.s01e13.fr.srt"}]}},
                 {"attributes":{"language":"fr","release":"13.Assassins.2010.1080p.BluRay","download_count":500,
                   "feature_details":{"title":"13 Assassins","year":2010,"season_number":0,"episode_number":0},
                   "files":[{"file_id":222,"file_name":"13.assassins.2010.fr.srt"}]}}]}
                """;
        List<OnlineSubtitles.Result> all = OnlineSubtitles.parseOpenSubtitles(json);
        assertEquals(2, all.size());
        List<OnlineSubtitles.Result> filtered = OnlineSubtitles.filterRelevant(all, "13 Assassins");
        assertEquals(1, filtered.size());
        assertEquals("13 Assassins", filtered.get(0).title());
        assertEquals(222L, filtered.get(0).fileId());
        // Un resultat qui ne correspond pas est ecarte.
        assertFalse(OnlineSubtitles.matchesQuery(all.get(0), "13 Assassins"));
    }

    @Test
    void usesParentSeriesTitleForEpisodes() {
        String json = """
                {"data":[{"attributes":{"language":"fr","release":"Breaking.Bad.S01E01","download_count":10,
                  "feature_details":{"title":"Pilot","year":2008,"season_number":1,"episode_number":1},
                  "parent_feature_details":{"title":"Breaking Bad","year":2008},
                  "files":[{"file_id":333,"file_name":"breaking.bad.s01e01.fr.srt"}]}}]}
                """;
        List<OnlineSubtitles.Result> results = OnlineSubtitles.parseOpenSubtitles(json);
        assertEquals(1, results.size());
        assertEquals("Breaking Bad", results.get(0).title());
        assertEquals("S01E01", results.get(0).episode());
        assertTrue(OnlineSubtitles.matchesQuery(results.get(0), "Breaking Bad"));
    }

    @Test
    void cleansQueryAndFindsEpisode() {
        assertEquals("The Matrix", OnlineSubtitles.cleanQuery("The Matrix 1999 1080p BluRay x264"));
        assertEquals("1917", OnlineSubtitles.cleanQuery("1917"));
        assertEquals("Breaking Bad", OnlineSubtitles.cleanQuery("Breaking.Bad.S01E02.1080p".replace('.', ' ')));
        int[] ep = OnlineSubtitles.parseEpisode("Breaking Bad S01E02 1080p");
        assertEquals(1, ep[0]);
        assertEquals(2, ep[1]);
        ep = OnlineSubtitles.parseEpisode("Show 2x05");
        assertEquals(2, ep[0]);
        assertEquals(5, ep[1]);
        assertEquals(null, OnlineSubtitles.parseEpisode("The Matrix"));
    }
}
