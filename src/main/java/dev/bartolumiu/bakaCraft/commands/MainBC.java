package dev.bartolumiu.bakacraft.commands;

import dev.bartolumiu.bakacraft.BakaCraft;
import dev.bartolumiu.bakacraft.helpers.BakaSearch;
import dev.bartolumiu.bakacraft.helpers.SearchResult;
import dev.bartolumiu.bakacraft.helpers.SeriesDetail;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Main command class for the BakaCraft plugin.
 * This class is responsible for handling the main command and its subcommands.
 */
public class MainBC implements CommandExecutor, TabCompleter {
    private final BakaCraft bc;
    private BukkitTask startTask;

    // Factory to create BakaSearch instances, injectable for testing
    @FunctionalInterface
    public static interface BakaSearchFactory {
        BakaSearch create(BakaCraft bc, String type, String query);
    }

    private BakaSearchFactory bakaSearchFactory = (b, t, q) -> new BakaSearch(b);

    // Public setter for tests and external use
    /**
     * Set the BakaSearchFactory to use for creating BakaSearch instances.
     *
     * @param f The BakaSearchFactory to set.
     */
    public void setBakaSearchFactory(BakaSearchFactory f) { this.bakaSearchFactory = f; }

    /**
     * Constructor
     * @param bc BakaCraft instance
     */
    public MainBC(BakaCraft bc) {
        this.bc = bc;
    }

    /**
     * Handles the main command and its subcommands.
     *
     * @param commandSender The sender of the command.
     * @param command       The command being executed.
     * @param s             The command label.
     * @param args          The command arguments.
     * @return true if the command was handled successfully, false otherwise.
     */
    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
        if (!(commandSender instanceof Player player)) {
            if (Bukkit.getLogger().isLoggable(Level.INFO)) Bukkit.getLogger().info(bc.pluginName + "\\u001B[31m > Command not available in Console!\\u001B[37m");
            return false;
        }

        if (args.length == 0) {
            displayInfo(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "cmd" -> displayCommandList(player);
            case "version" -> displayVersion(player);
            case "search" -> {
                if (args.length < 3) {
                    sendMessage(player, "§cUsage: §6/bakacraft search <type> <query>");
                    break;
                }

                String type = args[1].equalsIgnoreCase("all") ? "any" : args[1];
                String query = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)).trim();
                if (query.isEmpty()) {
                    sendMessage(player, "§cPlease provide a search query.");
                    break;
                }

                sendMessage(player, "§aSearching MangaBaka for §e" + query + " §a...");

                Bukkit.getScheduler().runTaskAsynchronously(bc, () -> {
                    BakaSearch search = bakaSearchFactory.create(bc, type, query);
                    List<SearchResult> results = search.fetchAPIData(type, query);

                    if (results == null) {
                        Bukkit.getScheduler().runTask(bc, () -> {
                            if (!player.isOnline()) return;
                            sendMessage(player, "§cError fetching search results. Please try again later.");
                        });
                        return;
                    }

                    if (results.isEmpty()) {
                        Bukkit.getScheduler().runTask(bc, () -> {
                            if (!player.isOnline()) return;
                            sendMessage(player, "§eNo results found for §6" + query);
                        });
                        return;
                    }

                    Component combined = buildSearchResultsComponent(query, results);

                    Bukkit.getScheduler().runTask(bc, () -> {
                        if (!player.isOnline()) return;
                        sendMessage(player, combined);
                    });
                });
            }
            case "view" -> {
                if (args.length < 2) {
                    sendMessage(player, "§cUsage: §6/bakacraft view <id>");
                    break;
                }
                String id = args[1];
                sendMessage(player, "§aFetching details for §e" + id + " §a...");

                Bukkit.getScheduler().runTaskAsynchronously(bc, () -> {
                    BakaSearch search = bakaSearchFactory.create(bc, "any", "");
                    SeriesDetail detail = search.fetchSeriesById(id);

                    if (detail == null) {
                        Bukkit.getScheduler().runTask(bc, () -> {
                            if (!player.isOnline()) return;
                            sendMessage(player, "§cError fetching series details. Please try again later.");
                        });
                        return;
                    }

                    Component combined = buildSeriesDetailComponent(detail);

                    Bukkit.getScheduler().runTask(bc, () -> {
                        if (!player.isOnline()) return;
                        sendMessage(player, combined);
                    });
                });
            }
            case "reload" -> reloadConfig(player);
            default -> sendMessage(player, "§4Unknown command. Use §6/bakacraft cmd §4for a list of commands");
        }

        return true;
    }

    /**
     * Displays information about the BakaCraft plugin to the specified player.
     *
     * @param player The player to whom the information will be displayed.
     */
    private void displayInfo(Player player) {
        sendMessage(player, String.join("\n",
                "§6---------------------------------",
                "§6§lBakaCraft §aplugin by MangaBaka",
                "§aVersion: §b" + bc.version,
                "§aUse §b/bakacraft cmd §ato see the command list",
                "§aAliases: §b/bc§a, §b/baka",
                "§6--------------------------------"
        ));
    }

    /**
     * Displays a list of available commands to the specified player.
     * The list of commands is based on the permissions of the player.
     *
     * @param player The player to whom the command list will be displayed.
     */
    private void displayCommandList(Player player) {
        List<String> commands = new ArrayList<>(List.of(
                "§6---------------------------------",
                "§aCommand List",
                "§6/bakacraft§a: Main Command",
                "§6/bakacraft cmd§a: Displays this list",
                "§6/bakacraft version§a: Get the plugin version"
        ));
        if (hasPermission(player, "bc.config.reload")) commands.add("§6/bakacraft reload§a: Reloads the plugin config");
        commands.add("§6---------------------------------");

        sendMessage(player, String.join("\n", commands));
    }

    /**
     * Sends a message to the specified player displaying the current version of the BakaCraft plugin.
     *
     * @param player The player to whom the version message will be sent.
     */
    private void displayVersion(Player player) {
        sendMessage(player, "BakaCraft for Paper (version" + bc.version + ")");
    }

    /**
     * Checks if the player has the specified permission.
     * If the player does not have the permission, a message is sent to them.
     *
     * @param player     The player whose permissions are being checked.
     * @param permission The permission to check for.
     * @return true if the player has the permission, false otherwise.
     */
    private boolean hasPermission(Player player, String permission) {
        if (!player.hasPermission(permission)) {
            sendMessage(player, "§4You do not have permission to use this command.");
            return false;
        }
        return true;
    }

    /**
     * Reloads the plugin configuration if the player has the required permission.
     *
     * @param player The player requesting the config reload.
     */
    private void reloadConfig(Player player) {
        if (!hasPermission(player, "bc.config.reload")) return;
        bc.reloadConfig();
        sendMessage(player, "Config reloaded!");
    }

    /**
     * Converts markdown (bold/italic) to legacy format and sends a message to the player with the plugin prefix.
     * @param player The player to send the message to.
     * @param message The message to send (supports **bold**, *italic*, and ***both***).
     */
    private void sendMessage(Player player, String message) {
        Component prefix = bc == null ? Component.empty() : bc.pluginPrefix;
        player.sendMessage(prefix.append(deserializeWithMarkdown(message)));
    }

    /**
     * Sends a Component message to the player with the plugin prefix.
     *
     * @param player The player to send the message to.
     * @param component The Component message to send.
     */
    private void sendMessage(Player player, Component component) {
        Component prefix = bc == null ? Component.empty() : bc.pluginPrefix;
        player.sendMessage(prefix.append(component));
    }

    /* Markdown helpers: convert **bold**, *italic*, and ***bold+italic*** into legacy section codes for in-game display */

    /**
     * Convert markdown syntax to legacy format codes.
     *
     * @param input The input string with markdown.
     * @return The converted string with legacy format codes.
     */
    String markdownToLegacy(String input) {
        if (input == null || input.isEmpty()) return "";
        String s = input;
        // Strip markdown links [text](url) -> text
        s = s.replaceAll("(?s)\\[([^]]+)]\\([^)]*\\)", "$1");

        // Helper to find last color code (e.g., §e) in the prefix before a match
        UnaryOperator<String> lastColor = prefix -> {
            if (prefix == null || prefix.isEmpty()) return "";
            for (int i = prefix.length() - 1; i >= 0; i--) {
                if (prefix.charAt(i) == '§' && i + 1 < prefix.length()) {
                    char c = Character.toLowerCase(prefix.charAt(i + 1));
                    if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')) {
                        return "§" + c;
                    }
                }
            }
            return "";
        };

        // Iteratively replace patterns while preserving preceding color codes
        java.util.regex.Pattern pCombined = java.util.regex.Pattern.compile("(?s)(\\*\\*\\*|___)(.+?)\\1");
        java.util.regex.Matcher m = pCombined.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String prefix = s.substring(0, m.start());
            String color = lastColor.apply(prefix);
            String repl = "§l§o" + m.group(2) + "§r" + color;
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(repl));
        }
        m.appendTail(sb);
        s = sb.toString();

        java.util.regex.Pattern pBold = java.util.regex.Pattern.compile("(?s)(\\*\\*|__)(.+?)\\1");
        m = pBold.matcher(s);
        sb = new StringBuilder();
        while (m.find()) {
            String prefix = s.substring(0, m.start());
            String color = lastColor.apply(prefix);
            String repl = "§l" + m.group(2) + "§r" + color;
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(repl));
        }
        m.appendTail(sb);
        s = sb.toString();

        java.util.regex.Pattern pItalic = java.util.regex.Pattern.compile("(?s)([*_])(.+?)\\1");
        m = pItalic.matcher(s);
        sb = new StringBuilder();
        while (m.find()) {
            String prefix = s.substring(0, m.start());
            String color = lastColor.apply(prefix);
            String repl = "§o" + m.group(2) + "§r" + color;
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(repl));
        }
        m.appendTail(sb);
        s = sb.toString();

        return s;
    }

    /**
     * Deserialize text with markdown into a Component using legacy format.
     *
     * @param text The input text with markdown.
     * @return A Component representing the deserialized text.
     */
    Component deserializeWithMarkdown(String text) {
        String converted = markdownToLegacy(text == null ? "" : text);
        return LegacyComponentSerializer.legacySection().deserialize(converted);
    }

    /**
     * Build a search results component from a list of SearchResult
     *
     * @param query The original search query.
     * @param results The list of search results.
     * @return A Component representing the search results.
     */
    Component buildSearchResultsComponent(String query, List<SearchResult> results) {
        int limit = Math.min(10, results.size());
        java.util.List<Component> components = new java.util.ArrayList<>();
        components.add(deserializeWithMarkdown("§6---Search results for: §e" + query + "§6---"));

        for (int i = 0; i < limit; i++) {
            var r = results.get(i);
            String title;
            if (r.title() != null) {
                title = r.title();
            } else if (r.romanized_title() != null) {
                title = r.romanized_title();
            } else {
                title = r.native_title();
            }
            String roman = r.romanized_title() != null && !r.romanized_title().isBlank() ? " (" + r.romanized_title() + ")" : "";
            String legacyLine = "§a" + (i + 1) + ". §e" + (title != null ? title : "<unknown>") + roman + " §7[" + (r.type() != null ? r.type() : "?") + "]";

            Component line = deserializeWithMarkdown(legacyLine)
                    .hoverEvent(HoverEvent.showText(deserializeWithMarkdown("§7Click to view details")))
                    .clickEvent(ClickEvent.runCommand("/bakacraft view " + r.id()));
            components.add(line);
        }

        if (results.size() > limit) {
            components.add(deserializeWithMarkdown("§aAnd " + (results.size() - limit) + " more results. Refine your query or view for more."));
        }

        // Use a manual join helper to avoid the Adventure API scheduled for removal
        return joinComponentsWithSeparator(Component.text("\n"), components);
    }

    /**
     * Build a detailed series component from SeriesDetail
     *
     * @param detail The series detail object.
     * @return A Component representing the detailed series information.
     */
    Component buildSeriesDetailComponent(SeriesDetail detail) {
        java.util.List<Component> out = new java.util.ArrayList<>();
        String title;
        if (detail.title() != null) {
            title = detail.title();
        } else if (detail.romanized_title() != null) {
            title = detail.romanized_title();
        } else {
            title = detail.native_title();
        }
        out.add(deserializeWithMarkdown("§6---Series: §e" + (title != null ? title : "<unknown>") + "§6---"));

        if (detail.romanized_title() != null && !detail.romanized_title().isBlank()) {
            out.add(deserializeWithMarkdown("§7Romanized: §e" + detail.romanized_title()));
        }
        if (detail.native_title() != null && !detail.native_title().isBlank()) {
            out.add(deserializeWithMarkdown("§7Native: §e" + detail.native_title()));
        }

        out.add(deserializeWithMarkdown("§7Type: §e" + (detail.type() != null ? detail.type() : "?") + " §7| Year: §e" + (detail.year() != null ? detail.year() : "?") + " §7| Status: §e" + (detail.status() != null ? detail.status() : "?")));


        if (detail.rating() != null) {
            out.add(deserializeWithMarkdown(String.format("§7Rating: §e%.2f%%", detail.rating())));
        }

        if (!detail.authors().isEmpty()) {
            out.add(deserializeWithMarkdown("§7Authors: §e" + String.join(", ", detail.authors())));
        }

        if (detail.description() != null && !detail.description().isBlank()) {
            String desc = detail.description();
            if (desc.length() > 300) desc = desc.substring(0, 297) + "...";
            out.add(deserializeWithMarkdown("§7Description: §e" + desc));
        }

        // Build link pair (display masked link + click target with analytics) using helper
        var lp = buildLinkPair(detail);
        if (lp != null) {
            out.add(makeClickableUrlComponent(lp.display(), lp.click()));
        }

        // Use a manual join helper to avoid the Adventure API scheduled for removal
        return joinComponentsWithSeparator(Component.text("\n"), out);
    }

    /**
     * Build the canonical MangaBaka url for a series id: https://mangabaka.org/{id}
     *
     * @param id The series ID.
     * @return The canonical series URL, or null if id is null/blank.
     */
    String buildSeriesUrl(String id) {
        if (id == null || id.isBlank()) return null;
        String encoded = URLEncoder.encode(id, StandardCharsets.UTF_8);
        return "https://mangabaka.org/" + encoded;
    }

    /**
     * Build the canonical series url and optionally append analytics params based on plugin config.
     * If the plugin or config is null or analytics is disabled, falls back to `buildSeriesUrl`.
     *
     * @param id The series ID.
     * @return The series URL with analytics params if enabled, otherwise the base series URL.
     */
    String buildSeriesUrlWithConfig(String id) {
        String base = buildSeriesUrl(id);
        if (base == null) return null;

        try {
            String utm = getEnabledUtmSource();
            if (utm == null) return base;

            String encoded = URLEncoder.encode(utm, StandardCharsets.UTF_8);
            // If base already has query params, append with &, otherwise with ?
            String sep = base.contains("?") ? "&" : "?";
            return base + sep + "utm_source=" + encoded;
        } catch (Exception ex) {
            // On any failure, return the base url
            if (Logger.getLogger(MainBC.class.getName()).isLoggable(Level.WARNING)) {
                Logger.getLogger(MainBC.class.getName()).log(Level.WARNING, "Failed to build series URL with config", ex);
            }
            return base;
        }
    }

    /**
     * Append or replace any existing utm_* params with the configured utm_source, when analytics are enabled.
     * Returns the original url if analytics are disabled or config is unavailable.
     *
     * @param url The input URL to modify.
     * @return The modified URL with the utm_source appended or replaced, or the original URL if analytics are disabled.
     */
    String appendOrReplaceUtmIfEnabled(String url) {
        if (url == null || url.isBlank()) return url;
        try {
            String utm = getEnabledUtmSource();
            if (utm == null) return url;

            URI uri = new URI(url);
            String base = buildBaseFromUri(uri);
            Map<String, String> params = parseQueryParamsExcludingUtm(uri.getQuery());

            params.put("utm_source", utm);
            String q = encodeParams(params);
            return !q.isEmpty() ? base + "?" + q : base;
        } catch (Exception ex) {
            if (Logger.getLogger(MainBC.class.getName()).isLoggable(Level.WARNING)) {
                Logger.getLogger(MainBC.class.getName()).log(Level.WARNING, "Failed to append UTM to url", ex);
            }
            return url;
        }
    }

    /**
     * Removes any utm_* parameters from the provided URL for safe display masking.
     *
     * @param url The input URL from which to remove UTM parameters.
     * @return The URL without UTM parameters, or the original URL if parsing fails.
     */
    String removeUtmParams(String url) {
        if (url == null || url.isBlank()) return url;
        try {
            URI uri = new URI(url);
            String base = buildBaseFromUri(uri);
            Map<String, String> params = parseQueryParamsExcludingUtm(uri.getQuery());
            String q = encodeParams(params);
            return q.isEmpty() ? base : base + "?" + q;
        } catch (Exception ex) {
            return url; // best-effort: return original on parse issues
        }
    }

    /**
     * Encode params map to query string using URLEncoder (UTF-8). Returns empty string for empty map.
     *
     * @param sender The command sender.
     * @param command The command.
     * @param label The command label.
     * @param args The command arguments.
     * @return A list of tab completion options based on the current arguments.
     */
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NonNull [] args) {
        List<String> options = new ArrayList<>();

        if (args.length == 1) {
            addMainCommandOptions(sender, options);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("search")) {
            addSearchOptions(sender, options);
        }
        return filterOptions(args[args.length - 1], options);
    }

    /**
     * Adds main command options to the provided list based on the sender's permissions.
     *
     * @param sender The command sender.
     * @param options The list of options to add main command options to.
     */
    private void addMainCommandOptions(@NotNull CommandSender sender, List<String> options) {
        options.addAll(List.of("cmd", "version", "search", "view"));
        if (sender.hasPermission("bc.config.reload")) options.add("reload");
    }

    /**
     * Adds search options to the provided list based on the sender's permissions.
     * @param sender The command sender.
     * @param options The list of options to add search options to.
     */
    private void addSearchOptions(@NotNull CommandSender sender, List<String> options) {
        options.addAll(List.of("all", "manga", "manhwa", "manhua", "oel", "novel", "other"));
    }

    /**
     * Filters a list of option to include only those that start with the given input string.
     *
     * @param input The input string to filter options by. The comparison is case-insensitive.
     * @param options The list of options to filter.
     * @return A list of options that start with the input string.
     */
    private List<String> filterOptions(String input, List<String> options) {
        return options.stream().filter(opt -> opt.startsWith(input.toLowerCase())).toList();
    }

    /**
     * Join an iterable of components with a separator component, avoiding use of deprecated Adventure API.
     *
     * @param separator The component to use as a separator.
     * @param items The iterable of components to join.
     * @return A single component representing the joined components with separators.
     */
    Component joinComponentsWithSeparator(Component separator, Iterable<? extends Component> items) {
        if (items == null) return Component.empty();
        java.util.Iterator<? extends Component> it = items.iterator();
        if (!it.hasNext()) return Component.empty();
        Component result = it.next();
        while (it.hasNext()) {
            result = result.append(separator).append(it.next());
        }
        return result;
    }

    /**
     * Returns the configured UTM source if analytics are enabled, otherwise null.
     *
     * @return The UTM source string or null if analytics are disabled or not configured.
     */
    String getEnabledUtmSource() {
        if (bc == null) return null;
        org.bukkit.configuration.file.FileConfiguration cfg = bc.getConfig();
        boolean enabled = cfg.getBoolean("analytics.enabled", false);
        if (!enabled) return null;
        String utm = cfg.getString("analytics.utm_source", "");
        if (utm.isBlank()) return null;
        return utm;
    }

    /**
     * Small pair of display url (masked) and click url (actual target)
     *
     * @param display The display URL (masked)
     * @param click The clickable URL (actual target)
     */
    record LinkPair(String display, String click) {}

    /**
     * Build a LinkPair for a series detail: prefer canonical, else use fallback. Handles analytics enabling and masking.
     *
     * @param detail The series detail object.
     * @return A LinkPair with display and click URLs, or null if no valid links are available.
     */
    LinkPair buildLinkPair(SeriesDetail detail) {
        if (detail == null) return null;
        // Prefer canonical
        String canonical = buildSeriesUrl(detail.id());
        if (canonical != null && !canonical.isBlank()) {
            String click = appendOrReplaceUtmIfEnabled(canonical);
            return new LinkPair(removeUtmParams(click), click);
        }

        // Fallback to provided links
        String fallback = null;
        for (String l : detail.links()) {
            if (l != null && l.contains("mangabaka")) { fallback = l; break; }
        }
        if (fallback == null && !detail.links().isEmpty()) fallback = detail.links().getFirst();
        if (fallback == null) return null;
        String click = appendOrReplaceUtmIfEnabled(fallback);
        return new LinkPair(removeUtmParams(click), click);
    }

    /**
     * Build a clickable component line showing the visible text but opening the actual target on click
     *
     * @param visible The visible text to display (can be null/blank to use url)
     * @param url The actual URL to open on click (must be non-null)
     * @return A Component with hover and click events set
     */
    Component makeClickableUrlComponent(String visible, String url) {
        String vis;
        if (visible == null || visible.isBlank()) {
            vis = (url == null) ? "" : url;
        } else {
            vis = visible;
        }
        assert url != null;
        return deserializeWithMarkdown("§7Open in browser: §e" + vis)
                .hoverEvent(openLinkHover())
                .clickEvent(ClickEvent.openUrl(url));
    }

    Component openLinkHover() {
        return deserializeWithMarkdown("§7Open link in your browser");
    }

    /**
     * Build base URI (scheme://authority/path) without query or fragment
     *
     * @param uri The input URI
     * @return The base URI as a string, or empty string if input is null
     */
    String buildBaseFromUri(URI uri) {
        if (uri == null) return "";
        try {
            return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null).toString();
        } catch (Exception ex) {
            return uri.toString();
        }
    }

    /**
     * Parse query string into ordered map, excluding any utm_* parameters. Returns empty map if query null/empty.
     *
     * @param query The query string to parse
     * @return An ordered map of query parameters excluding utm_* parameters
     */
    Map<String, String> parseQueryParamsExcludingUtm(String query) {
        Map<String, String> params = new LinkedHashMap<>();
        if (query == null || query.isEmpty()) return params;
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            String k = URLDecoder.decode(part.substring(0, eq), StandardCharsets.UTF_8);
            String v = URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8);
            if (k.toLowerCase().startsWith("utm_")) continue;
            params.put(k, v);
        }
        return params;
    }

    /**
     * Encode params map to query string using URLEncoder (UTF-8). Returns empty string for empty map.
     *
     * @param params The map of query parameters to encode
     * @return The encoded query string
     */
    String encodeParams(Map<String, String> params) {
        if (params == null || params.isEmpty()) return "";
        StringBuilder q = new StringBuilder();
        for (var e : params.entrySet()) {
            if (!q.isEmpty()) q.append('&');
            q.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8));
            q.append('=');
            q.append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        return q.toString();
    }
}
