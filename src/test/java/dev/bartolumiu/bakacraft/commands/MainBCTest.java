package dev.bartolumiu.bakacraft.commands;

import dev.bartolumiu.bakacraft.helpers.SearchResult;
import dev.bartolumiu.bakacraft.helpers.SeriesDetail;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MainBCTest {

    @Test
    void buildSearchResultsComponent_containsClickEventAndHover() {
        MainBC main = new MainBC(null);
        List<SearchResult> results = List.of(
                new SearchResult("222", "manga", "The Apothecary Diaries", "Kusuriya no Hitorigoto", "薬屋のひとりごと")
        );

        Component comp = main.buildSearchResultsComponent("Kusuriya no Hitorigoto", results);
        String serialized = LegacyComponentSerializer.legacySection().serialize(comp);
        assertTrue(serialized.contains("Search results for"));
        assertTrue(serialized.contains("The Apothecary Diaries"));

        // Find a component with the expected click event
        var opt = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.findComponentWithClickAction(comp, ClickEvent.Action.RUN_COMMAND, v -> "/bakacraft view 222".equals(v));
        assertTrue(opt.isPresent(), "Expected a component with clickEvent '/bakacraft view 222'");
        Component foundComponent = opt.get();

        // Verify hover text exists and contains instruction
        String hoverSerialized = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.serializeHover(foundComponent);
        assertTrue(hoverSerialized.contains("Click to view details"));
    }

    @Test
    void buildSeriesDetailComponent_includesOpenUrlClick() {
        MainBC main = new MainBC(null);
        SeriesDetail detail = new SeriesDetail("222", "manga", "The Apothecary Diaries", "Kusuriya no Hitorigoto", "薬屋のひとりごと", "Desc", 2017, "releasing", 85.8, List.of("A"), List.of("https://mangabaka.org/222"), "https://cdn.example/222.jpg");

        Component comp = main.buildSeriesDetailComponent(detail);
        String serialized = LegacyComponentSerializer.legacySection().serialize(comp);
        assertTrue(serialized.contains("The Apothecary Diaries"));
        assertTrue(serialized.contains("Open in browser"));

        var opt = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.findComponentWithClickAction(comp, ClickEvent.Action.OPEN_URL, v -> v.contains("mangabaka"));
        assertTrue(opt.isPresent());
        Component clickable = opt.get();
        String hover = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.serializeHover(clickable);
        assertTrue(hover.contains("Open link in your browser"));
    }

    @Test
    void buildSeriesDetailComponent_masksDisplayedLinkButClickHasUtmWhenEnabled_canonical() {
        // Mock plugin with analytics enabled
        dev.bartolumiu.bakacraft.BakaCraft bc = org.mockito.Mockito.mock(dev.bartolumiu.bakacraft.BakaCraft.class);
        org.bukkit.configuration.file.FileConfiguration cfg = org.mockito.Mockito.mock(org.bukkit.configuration.file.FileConfiguration.class);
        org.mockito.Mockito.when(cfg.getBoolean("analytics.enabled", false)).thenReturn(true);
        org.mockito.Mockito.when(cfg.getString("analytics.utm_source", "")).thenReturn("bakacraft-test");
        org.mockito.Mockito.when(bc.getConfig()).thenReturn(cfg);

        MainBC main = new MainBC(bc);
        SeriesDetail detail = new SeriesDetail("222", "manga", "The Apothecary Diaries", "Kusuriya no Hitorigoto", "薬屋のひとりごと", "Desc", 2017, "releasing", 85.8, List.of("A"), List.of(), "https://cdn.example/222.jpg");

        Component comp = main.buildSeriesDetailComponent(detail);
        var opt = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.findComponentWithClickAction(comp, ClickEvent.Action.OPEN_URL, v -> v.contains("mangabaka"));
        assertTrue(opt.isPresent());
        Component clickable = opt.get();

        // Click target includes utm param
        assertEquals("https://mangabaka.org/222?utm_source=bakacraft-test", clickable.clickEvent().value());

        // Display text does not expose utm param
        String serialized = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.serialize(clickable);
        assertFalse(serialized.contains("utm_source="));
    }

    @Test
    void buildSeriesDetailComponent_masksDisplayedLinkButClickHasUtmWhenEnabled_fallback() {
        dev.bartolumiu.bakacraft.BakaCraft bc = org.mockito.Mockito.mock(dev.bartolumiu.bakacraft.BakaCraft.class);
        org.bukkit.configuration.file.FileConfiguration cfg = org.mockito.Mockito.mock(org.bukkit.configuration.file.FileConfiguration.class);
        org.mockito.Mockito.when(cfg.getBoolean("analytics.enabled", false)).thenReturn(true);
        org.mockito.Mockito.when(cfg.getString("analytics.utm_source", "")).thenReturn("new-utm");
        org.mockito.Mockito.when(bc.getConfig()).thenReturn(cfg);

        MainBC main = new MainBC(bc);
        SeriesDetail detail = new SeriesDetail(null, "manga", "Title", "Rom", "Native", "Desc", 2020, "finished", 90.0, List.of("A"), List.of("https://mangabaka.org/222?utm_source=old"), "https://cdn.example/222.jpg");

        Component comp = main.buildSeriesDetailComponent(detail);
        var opt = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.findComponentWithClickAction(comp, ClickEvent.Action.OPEN_URL, v -> v.contains("mangabaka"));
        assertTrue(opt.isPresent());
        Component clickable = opt.get();

        // Click target uses new utm and replaces old one
        assertEquals("https://mangabaka.org/222?utm_source=new-utm", clickable.clickEvent().value());

        // Display hides utm param
        String serialized = dev.bartolumiu.bakacraft.testutils.TestComponentUtils.serialize(clickable);
        assertFalse(serialized.contains("utm_source="));
    }

    @Test
    void buildSeriesUrl_constructsCanonicalLink() {
        MainBC main = new MainBC(null);
        assertEquals("https://mangabaka.org/222", main.buildSeriesUrl("222"));
        assertEquals("https://mangabaka.org/123+abc", main.buildSeriesUrl("123 abc"));
    }

    @Test
    void buildSeriesUrlWithConfig_appendsUtmWhenEnabled() {
        // Mock a BakaCraft instance with config
        dev.bartolumiu.bakacraft.BakaCraft bc = org.mockito.Mockito.mock(dev.bartolumiu.bakacraft.BakaCraft.class);
        org.bukkit.configuration.file.FileConfiguration cfg = org.mockito.Mockito.mock(org.bukkit.configuration.file.FileConfiguration.class);
        org.mockito.Mockito.when(cfg.getBoolean("analytics.enabled", false)).thenReturn(true);
        org.mockito.Mockito.when(cfg.getString("analytics.utm_source", "")).thenReturn("bakacraft-test");
        org.mockito.Mockito.when(bc.getConfig()).thenReturn(cfg);

        MainBC main = new MainBC(bc);
        String url = main.buildSeriesUrlWithConfig("222");
        assertEquals("https://mangabaka.org/222?utm_source=bakacraft-test", url);
    }

    @Test
    void buildSeriesUrlWithConfig_respectsDisabledSetting() {
        dev.bartolumiu.bakacraft.BakaCraft bc = org.mockito.Mockito.mock(dev.bartolumiu.bakacraft.BakaCraft.class);
        org.bukkit.configuration.file.FileConfiguration cfg = org.mockito.Mockito.mock(org.bukkit.configuration.file.FileConfiguration.class);
        org.mockito.Mockito.when(cfg.getBoolean("analytics.enabled", false)).thenReturn(false);
        org.mockito.Mockito.when(cfg.getString("analytics.utm_source", "")).thenReturn("bakacraft-test");
        org.mockito.Mockito.when(bc.getConfig()).thenReturn(cfg);

        MainBC main = new MainBC(bc);
        String url = main.buildSeriesUrlWithConfig("222");
        assertEquals("https://mangabaka.org/222", url);
    }

    @Test
    void buildSeriesUrlWithConfig_encodesUtmSource() {
        dev.bartolumiu.bakacraft.BakaCraft bc = org.mockito.Mockito.mock(dev.bartolumiu.bakacraft.BakaCraft.class);
        org.bukkit.configuration.file.FileConfiguration cfg = org.mockito.Mockito.mock(org.bukkit.configuration.file.FileConfiguration.class);
        org.mockito.Mockito.when(cfg.getBoolean("analytics.enabled", false)).thenReturn(true);
        org.mockito.Mockito.when(cfg.getString("analytics.utm_source", "")).thenReturn("my source");
        org.mockito.Mockito.when(bc.getConfig()).thenReturn(cfg);

        MainBC main = new MainBC(bc);
        String url = main.buildSeriesUrlWithConfig("123 abc");
        // Both id and utm should be URL-encoded (space -> +)
        assertEquals("https://mangabaka.org/123+abc?utm_source=my+source", url);
    }

    @Test
    void markdownFormatting_isAppliedToDeserializedStrings() {
        MainBC main = new MainBC(null);
        Component comp = main.deserializeWithMarkdown("This is **bold**, *italic* and ***both*** text.");
        String s = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(comp);
        // Expect legacy formatting codes for bold (\u00A7l) and italic (\u00A7o)
        assertTrue(s.contains("\u00A7l") && s.contains("bold"));
        assertTrue(s.contains("\u00A7o") && s.contains("italic"));
        assertTrue(s.contains("both"));
    }

    @Test
    void markdownFormatting_preservesColorAfterClose() {
        MainBC main = new MainBC(null);
        // Color §e (yellow) should be preserved after bold close
        Component comp = main.deserializeWithMarkdown("§eColored **bold** text");
        String s = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(comp);
        // ensure bold exists
        assertTrue(s.contains("§l") && s.contains("bold"));
        // ensure color code is reapplied after the bold close
        int idx = s.indexOf("bold") + "bold".length();
        assertTrue(s.indexOf("§e", idx) != -1, "Expected color code §e re-applied after bold close: " + s);
    }

    @Test
    void parseQueryParamsExcludingUtm_encodesAndExcludesUtm() {
        MainBC main = new MainBC(null);
        String query = "utm_source=old&a=1&b=two%20words&utm_medium=abc";
        var map = main.parseQueryParamsExcludingUtm(query);
        assertEquals(2, map.size());
        assertEquals("1", map.get("a"));
        assertEquals("two words", map.get("b"));
        String encoded = main.encodeParams(map);
        assertTrue(encoded.contains("a=1"));
        assertTrue(encoded.contains("b=two+words") || encoded.contains("b=two%20words"));
    }
}
