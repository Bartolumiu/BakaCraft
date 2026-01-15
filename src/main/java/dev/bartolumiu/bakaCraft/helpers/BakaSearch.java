package dev.bartolumiu.bakacraft.helpers;

import dev.bartolumiu.bakacraft.BakaCraft;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BakaSearch {
    private final BakaCraft bc;
    private static final String BASE_URL = "https://api.mangabaka.dev/v1/series/search";

    public BakaSearch(BakaCraft bc) {
        this.bc = bc;
    }

    /**
     * Perform a search on the MangaBaka API
     * If the response code is not 200 OK, returns null to indicate failure
     * Otherwise, returns the response data as a String
     *
     * @param type Entry type (e.g., "manga", "manhwa", "any")
     * @param query Search query
     * @return Response data as String or null if failed
     */
    public java.util.List<SearchResult> fetchAPIData(String type, String query) {
        // Build API request URL
        String queryUrl = buildApiUrl(type, query);

        // Create HTTP connection
        String responseData;
        try {
            URI uri = new URI(queryUrl);
            responseData = getApiResponse(uri);
            if (responseData == null) {
                bc.getLogger().warning(bc.pluginName + " > Empty or error response from MangaBaka API for URL: " + queryUrl);
                return null;
            }
        } catch (URISyntaxException e) {
            bc.getLogger().warning(bc.pluginName + " > Invalid URI syntax: " + e.getMessage());
            return null;
        } catch (IOException e) {
            bc.getLogger().warning(bc.pluginName + " > Error fetching data from MangaBaka API: " + e.getMessage());
            return null;
        }

        return formattedResponse(responseData);
    }

    List<SearchResult> formattedResponse(String responseData) {
        // From the array "data", return only the following attributes:
        // id, type, title, romanized_title, native_title
        if (responseData == null) return null;

        try {
            JsonElement root = JsonParser.parseString(responseData);
            if (!root.isJsonObject()) return null;

            JsonObject rootObj = root.getAsJsonObject();
            JsonArray dataArray = rootObj.has("data") && rootObj.get("data").isJsonArray()
                    ? rootObj.getAsJsonArray("data") : null;

            if (dataArray == null) return null;

            java.util.List<SearchResult> results = new java.util.ArrayList<>();
            for (JsonElement element : dataArray) {
                if (!element.isJsonObject()) continue;
                JsonObject item = element.getAsJsonObject();

                String id = item.has("id") && item.get("id").isJsonPrimitive() ? item.get("id").getAsString() : null;
                String itemType = item.has("type") && item.get("type").isJsonPrimitive() ? item.get("type").getAsString() : null;

                String title = null;
                String romanized = null;
                String nativeTitle = null;

                // Top-level fields (per API schema)
                if (item.has("title") && !item.get("title").isJsonNull()) {
                    JsonElement t = item.get("title");
                    title = t.isJsonPrimitive() ? t.getAsString() : t.toString();
                }
                if (item.has("romanized_title") && !item.get("romanized_title").isJsonNull()) {
                    JsonElement r = item.get("romanized_title");
                    romanized = r.isJsonPrimitive() ? r.getAsString() : r.toString();
                }
                if (item.has("native_title") && !item.get("native_title").isJsonNull()) {
                    JsonElement n = item.get("native_title");
                    nativeTitle = n.isJsonPrimitive() ? n.getAsString() : n.toString();
                }

                // Attributes object fallback (older or different endpoints)
                JsonObject attrs = item.has("attributes") && item.get("attributes").isJsonObject()
                        ? item.getAsJsonObject("attributes") : null;
                if (attrs != null) {
                    if (title == null && attrs.has("title") && !attrs.get("title").isJsonNull())
                        title = attrs.get("title").isJsonPrimitive() ? attrs.get("title").getAsString() : attrs.get("title").toString();
                    if (romanized == null && attrs.has("romanized_title") && !attrs.get("romanized_title").isJsonNull())
                        romanized = attrs.get("romanized_title").isJsonPrimitive() ? attrs.get("romanized_title").getAsString() : attrs.get("romanized_title").toString();
                    if (nativeTitle == null && attrs.has("native_title") && !attrs.get("native_title").isJsonNull())
                        nativeTitle = attrs.get("native_title").isJsonPrimitive() ? attrs.get("native_title").getAsString() : attrs.get("native_title").toString();
                }

                // Secondary titles fallback (e.g., English alternative titles)
                if (title == null && item.has("secondary_titles") && item.get("secondary_titles").isJsonObject()) {
                    JsonObject sec = item.getAsJsonObject("secondary_titles");
                    if (sec.has("en") && sec.get("en").isJsonArray()) {
                        JsonArray en = sec.getAsJsonArray("en");
                        if (!en.isEmpty() && en.get(0).isJsonObject()) {
                            JsonObject first = en.get(0).getAsJsonObject();
                            if (first.has("title") && !first.get("title").isJsonNull()) {
                                JsonElement ft = first.get("title");
                                title = ft.isJsonPrimitive() ? ft.getAsString() : ft.toString();
                            }
                        }
                    }
                }

                if (title != null && title.isBlank()) title = null;
                if (romanized != null && romanized.isBlank()) romanized = null;
                if (nativeTitle != null && nativeTitle.isBlank()) nativeTitle = null;

                results.add(new SearchResult(id, itemType, title, romanized, nativeTitle));
            }

            return results;
        } catch (JsonSyntaxException e) {
            if (bc != null) bc.getLogger().warning(bc.pluginName + " > Invalid JSON from MangaBaka API: " + e.getMessage());
            return null;
        }
    }

    private String getApiResponse(URI uri) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "BakaCraftPlugin/" + bc.version);
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(10_000);

        int code = connection.getResponseCode();
        java.io.InputStream stream = (code >= 200 && code < 300) ? connection.getInputStream() : connection.getErrorStream();

        StringBuilder responseData = new StringBuilder();
        if (stream != null) {
            try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    responseData.append(line);
                }
            }
        }

        String bodyStr = !responseData.isEmpty() ? responseData.toString() : null;
        return handleApiResponse(code, bodyStr, uri);
    }

    // Package-visible for unit testing
    String handleApiResponse(int code, String body, URI uri) {
        if (code != 200) {
            String bodyText = (body == null || body.isBlank()) ? "<empty>" : body;
            if (bc != null) bc.getLogger().warning(bc.pluginName + " > MangaBaka API returned HTTP " + code + " for " + uri + ": " + bodyText);
            return null;
        }
        return body;
    }

    private String buildApiUrl(String type, String query) {
        return BASE_URL + buildQueryParams(type, query);
    }

    /**
     * Fetch full details for a single series by its id.
     * @param id series id (string or number)
     * @return SeriesDetail or null on error
     */
    public SeriesDetail fetchSeriesById(String id) {
        String url = "https://api.mangabaka.dev/v1/series/" + java.net.URLEncoder.encode(id, java.nio.charset.StandardCharsets.UTF_8);
        String responseData;
        try {
            URI uri = new URI(url);
            responseData = getApiResponse(uri);
            if (responseData == null) {
                bc.getLogger().warning(bc.pluginName + " > Empty or error response from MangaBaka API for URL: " + url);
                return null;
            }
        } catch (URISyntaxException e) {
            bc.getLogger().warning(bc.pluginName + " > Invalid URI syntax: " + e.getMessage());
            return null;
        } catch (IOException e) {
            bc.getLogger().warning(bc.pluginName + " > Error fetching data from MangaBaka API: " + e.getMessage());
            return null;
        }

        return parseSeriesJson(responseData);
    }

    SeriesDetail parseSeriesJson(String responseData) {
        if (responseData == null) return null;
        try {
            JsonElement root = JsonParser.parseString(responseData);
            if (!root.isJsonObject()) return null;
            JsonObject rootObj = root.getAsJsonObject();
            JsonObject data = rootObj.has("data") && rootObj.get("data").isJsonObject() ? rootObj.getAsJsonObject("data") : null;
            if (data == null) return null;

            String sid = data.has("id") && data.get("id").isJsonPrimitive() ? data.get("id").getAsString() : null;
            String type = data.has("type") && data.get("type").isJsonPrimitive() ? data.get("type").getAsString() : null;
            String title = data.has("title") && !data.get("title").isJsonNull() ? (data.get("title").isJsonPrimitive() ? data.get("title").getAsString() : data.get("title").toString()) : null;
            String roman = data.has("romanized_title") && !data.get("romanized_title").isJsonNull() ? (data.get("romanized_title").isJsonPrimitive() ? data.get("romanized_title").getAsString() : data.get("romanized_title").toString()) : null;
            String nativeTitle = data.has("native_title") && !data.get("native_title").isJsonNull() ? (data.get("native_title").isJsonPrimitive() ? data.get("native_title").getAsString() : data.get("native_title").toString()) : null;
            String description = data.has("description") && !data.get("description").isJsonNull() ? (data.get("description").isJsonPrimitive() ? data.get("description").getAsString() : data.get("description").toString()) : null;
            Integer year = data.has("year") && data.get("year").isJsonPrimitive() ? data.get("year").getAsInt() : null;
            String status = data.has("status") && data.get("status").isJsonPrimitive() ? data.get("status").getAsString() : null;
            Double rating = data.has("rating") && data.get("rating").isJsonPrimitive() ? data.get("rating").getAsDouble() : null;

            java.util.List<String> authors = new ArrayList<>();
            if (data.has("authors") && data.get("authors").isJsonArray()) {
                for (JsonElement e : data.getAsJsonArray("authors")) {
                    if (e.isJsonPrimitive()) authors.add(e.getAsString());
                }
            }

            java.util.List<String> links = new ArrayList<>();
            if (data.has("links") && data.get("links").isJsonArray()) {
                for (JsonElement e : data.getAsJsonArray("links")) {
                    if (e.isJsonPrimitive()) links.add(e.getAsString());
                }
            }

            String coverX250 = null;
            if (data.has("cover") && data.get("cover").isJsonObject()) {
                JsonObject cover = data.getAsJsonObject("cover");
                if (cover.has("x250") && cover.get("x250").isJsonObject()) {
                    JsonObject x250 = cover.getAsJsonObject("x250");
                    if (x250.has("x1") && x250.get("x1").isJsonPrimitive()) coverX250 = x250.get("x1").getAsString();
                }
                // fallback to raw.url
                if (coverX250 == null && cover.has("raw") && cover.get("raw").isJsonObject()) {
                    JsonObject raw = cover.getAsJsonObject("raw");
                    if (raw.has("url") && raw.get("url").isJsonPrimitive()) coverX250 = raw.get("url").getAsString();
                }
            }

            return new SeriesDetail(sid, type, title, roman, nativeTitle, description, year, status, rating, authors, links, coverX250);
        } catch (JsonSyntaxException e) {
            if (bc != null) bc.getLogger().warning(bc.pluginName + " > Invalid JSON from MangaBaka API (series): " + e.getMessage());
            return null;
        }
    }

    String buildQueryParams(String type, String query) {
        String encodedQuery = java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);
        return "?q=" + encodedQuery + (!Objects.equals(type, "any") ? "&type=" + java.net.URLEncoder.encode(type, java.nio.charset.StandardCharsets.UTF_8) : "");
    }
}
