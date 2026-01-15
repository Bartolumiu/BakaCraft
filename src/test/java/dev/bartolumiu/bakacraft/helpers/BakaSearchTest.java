package dev.bartolumiu.bakacraft.helpers;

import dev.bartolumiu.bakacraft.BakaCraft;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BakaSearchTest {

    @Test
    void formattedResponse_parsesTopLevelFields() {
        String sample = "{" +
                "\"data\": [" +
                "  {\"id\": 123, \"type\": \"manga\", \"title\": \"Sample Title\", \"romanized_title\": \"RomTitle\", \"native_title\": \"ネイティブ\"}," +
                "  {\"id\": 456, \"type\": \"novel\", \"attributes\": { \"title\": \"Attr Title\", \"romanized_title\": \"AttrRom\" }}" +
                "]}";

        BakaSearch search = new BakaSearch(null);
        List<SearchResult> results = search.formattedResponse(sample);
        assertNotNull(results);
        assertNotNull(results);
        assertEquals(2, results.size());

        SearchResult a = results.get(0);
        assertEquals("123", a.id());
        assertEquals("manga", a.type());
        assertEquals("Sample Title", a.title());
        assertEquals("RomTitle", a.romanized_title());
        assertEquals("ネイティブ", a.native_title());

        SearchResult b = results.get(1);
        assertEquals("456", b.id());
        assertEquals("novel", b.type());
        assertEquals("Attr Title", b.title());
        assertEquals("AttrRom", b.romanized_title());
        assertNull(b.native_title());
    }

    @Test
    void parseSeriesJson_parsesDetailedFields() {
        String sample = "{" +
                "\"data\": {" +
                "  \"id\": 222," +
                "  \"type\": \"manga\"," +
                "  \"title\": \"The Apothecary Diaries\"," +
                "  \"romanized_title\": \"Kusuriya no Hitorigoto\"," +
                "  \"native_title\": \"薬屋のひとりごと\"," +
                "  \"description\": \"A long description...\"," +
                "  \"year\": 2017," +
                "  \"status\": \"releasing\"," +
                "  \"rating\": 85.8," +
                "  \"authors\": [\"Erika Ikeda\", \"Natsu Hyuuga\"]," +
                "  \"links\": [\"https://mangabaka.org/222\"]," +
                "  \"cover\": { \"x250\": { \"x1\": \"https://cdn.mangabaka.org/cover_222_x1.jpg\" } }" +
                " } }";

        BakaSearch search = new BakaSearch(null);
        SeriesDetail d = search.parseSeriesJson(sample);
        assertNotNull(d);
        assertEquals("222", d.id());
        assertEquals("manga", d.type());
        assertEquals("The Apothecary Diaries", d.title());
        assertEquals("Kusuriya no Hitorigoto", d.romanized_title());
        assertEquals("薬屋のひとりごと", d.native_title());
        assertEquals("A long description...", d.description());
        assertEquals(2017, d.year());
        assertEquals("releasing", d.status());
        assertEquals(85.8, d.rating(), 1e-6);
        assertEquals(2, d.authors().size());
        assertTrue(d.links().contains("https://mangabaka.org/222"));
        assertEquals("https://cdn.mangabaka.org/cover_222_x1.jpg", d.coverX250());
    }

    @Test
    void formattedResponse_emptyArray_returnsEmptyList() {
        String sample = "{\"data\": []}";
        BakaSearch search = new BakaSearch(null);
        var results = search.formattedResponse(sample);
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void buildQueryParams_encodesAndOmitsTypeWhenAny() {
        BakaSearch s = new BakaSearch(null);
        String q1 = s.buildQueryParams("any", "One Piece");
        assertTrue(q1.startsWith("?q=One+Piece"));
        assertFalse(q1.contains("&type="));

        String q2 = s.buildQueryParams("manga", "Apothecary Diaries");
        assertTrue(q2.startsWith("?q=Apothecary+Diaries"));
        assertTrue(q2.contains("&type=manga"));

        String q3 = s.buildQueryParams("manga", "A & B / C");
        assertTrue(q3.contains("A+%26+B+%2F+C"));
    }

    @Test
    void formattedResponse_invalidJson_returnsNull() {
        String sample = "not json";
        BakaSearch search = new BakaSearch(null);
        var results = search.formattedResponse(sample);
        assertNull(results);
    }

    @Test
    void formattedResponse_secondaryTitlesFallback_usesEnglishAlt() {
        String sample = "{" +
                "\"data\": [ { \"id\": 1, \"type\": \"manga\", \"secondary_titles\": { \"en\": [ { \"type\": \"alternative\", \"title\": \"Alt Title\" } ] } } ] }";
        BakaSearch search = new BakaSearch(null);
        var results = search.formattedResponse(sample);
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("Alt Title", results.getFirst().title());
    }

    @Test
    void formattedResponse_missingId_fieldIsNull() {
        String sample = "{" +
                "\"data\": [ { \"type\": \"manga\", \"title\": \"No ID\" } ] }";
        BakaSearch search = new BakaSearch(null);
        var results = search.formattedResponse(sample);
        assertNotNull(results);
        assertEquals(1, results.size());
        assertNull(results.getFirst().id());
    }

    @Test
    void parseSeriesJson_missingOptionalFields_returnsDefaults() {
        String sample = "{" +
                "\"data\": { \"id\": 100, \"type\": \"novel\", \"title\": \"Test\" } }";
        BakaSearch search = new BakaSearch(null);
        SeriesDetail d = search.parseSeriesJson(sample);
        assertNotNull(d);
        assertEquals("100", d.id());
        assertEquals("novel", d.type());
        assertEquals("Test", d.title());
        assertTrue(d.authors().isEmpty());
        assertTrue(d.links().isEmpty());
        assertNull(d.coverX250());
        assertNull(d.description());
        assertNull(d.year());
        assertNull(d.rating());
    }

    @Test
    void parseSeriesJson_invalidJson_returnsNull() {
        String sample = "invalid";
        BakaSearch search = new BakaSearch(null);
        SeriesDetail d = search.parseSeriesJson(sample);
        assertNull(d);
    }

    @Test
    void handleApiResponse_returnsBodyOn200() {
        BakaSearch search = new BakaSearch(null);
        String body = "{\"data\": []}";
        String res = search.handleApiResponse(200, body, java.net.URI.create("https://api.mangabaka.dev/test"));
        assertEquals(body, res);
    }

    @Test
    void handleApiResponse_logsAndReturnsNullOnError() {
        java.util.logging.Logger logger = mock(java.util.logging.Logger.class);
        BakaCraft bc = mock(BakaCraft.class);
        when(bc.getLogger()).thenReturn(logger);

        BakaSearch search = new BakaSearch(bc);
        String res = search.handleApiResponse(404, "{\"message\":\"not found\"}", java.net.URI.create("https://api.mangabaka.dev/test"));
        assertNull(res);
        verify(logger, times(1)).warning(contains("HTTP 404"));
    }

    @Test
    void handleApiResponse_emptyBodyUsesPlaceholderInLog() {
        java.util.logging.Logger logger = mock(java.util.logging.Logger.class);
        BakaCraft bc = mock(BakaCraft.class);
        when(bc.getLogger()).thenReturn(logger);

        BakaSearch search = new BakaSearch(bc);
        String res = search.handleApiResponse(500, "", java.net.URI.create("https://api.mangabaka.dev/test"));
        assertNull(res);
        verify(logger).warning(contains("<empty>"));
    }

    @Test
    void handleApiResponse_rateLimitLogsAndReturnsNull() {
        java.util.logging.Logger logger = mock(java.util.logging.Logger.class);
        BakaCraft bc = mock(BakaCraft.class);
        when(bc.getLogger()).thenReturn(logger);

        BakaSearch search = new BakaSearch(bc);
        String res = search.handleApiResponse(429, "{\"message\":\"too many requests\"}", java.net.URI.create("https://api.mangabaka.dev/test"));
        assertNull(res);
        verify(logger).warning(contains("HTTP 429"));
        verify(logger).warning(contains("too many requests"));
    }
}

