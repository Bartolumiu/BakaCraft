package dev.bartolumiu.bakacraft;

import dev.bartolumiu.bakacraft.commands.MainBC;
import dev.bartolumiu.bakacraft.events.PlayerEvent;
import io.papermc.paper.plugin.configuration.PluginMeta;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Objects;

/**
 * Main class for the BakaCraft plugin.
 * This class is responsible for loading commands, events, and the config file.
 */
public final class BakaCraft extends JavaPlugin {
    private String configPath;
    final PluginMeta pdf = getPluginMeta();
    public final String version = pdf.getVersion();
    public final String pluginName = pdf.getName();
    public final Component pluginPrefix = MiniMessage.miniMessage().deserialize("<obfuscated>[<reset><gold><bold>" + pluginName + "<reset><obfuscated>]<reset> ");


    @Override
    public void onEnable() {
        if (Bukkit.getLogger().isLoggable(java.util.logging.Level.INFO)) {
            // Check if the server is running Paper
            if (!Bukkit.getName().equalsIgnoreCase("Paper")) {
                Bukkit.getLogger().warning(pluginName + " > This plugin is designed to run on Paper servers.");
                Bukkit.getLogger().warning(pluginName + " > Please consider using Paper for the best experience.");
                Bukkit.getLogger().warning(pluginName + " > The plugin may not work as expected on other server software.");
                Bukkit.getLogger().warning(pluginName + " > You are currently running a " + Bukkit.getName() + " server.");
            }

            // Plugin startup logic
            Bukkit.getLogger().info("\u001B[32m<-------------------------------------->\u001B[37m");
            Bukkit.getLogger().info("\u001B[33m" + pluginName + " \u001B[32m(version " + version + ")\u001B[37m");
            Bukkit.getLogger().info("\u001B[32mCreated by: " + pdf.getAuthors().get(0) + "\u001B[37m");
            Bukkit.getLogger().info("\u001B[32mWebsite: " + pdf.getWebsite() + "\u001B[37m");
            Bukkit.getLogger().info("\u001B[32m<-------------------------------------->\u001B[37m");
            PluginManager manager = Bukkit.getServer().getPluginManager();

            // Register commands and events
            Bukkit.getLogger().info(pluginName + " > Loading commands.");
            commandRegister();

            Bukkit.getLogger().info(pluginName + " > Loading events.");
            manager.registerEvents(new PlayerEvent(this), this);

            // Load configuration
            Bukkit.getLogger().info(pluginName + " > Loading configuration.");
            configRegister();

            // Notify that the plugin has been loaded successfully
            Bukkit.getLogger().info(pluginName + " > Plugin loaded successfully!");
        } else {
            Bukkit.getLogger().warning(pluginName + " > This plugin requires INFO level logging to work properly.");
            Bukkit.getLogger().warning(pluginName + " > Please set the server log level to INFO in the server.properties file.");
        }

    }

    /**
     * Called when the plugin is disabled.
     * This method notifies the user that the plugin is shutting down.
     */
    @Override
    public void onDisable() {
        if (Bukkit.getLogger().isLoggable(java.util.logging.Level.INFO)) {
            // Plugin shutdown logic
            Bukkit.getLogger().info("<--------------------------------------------->");
            Bukkit.getLogger().info("Shutting down " + pluginName + " (version " + version + ")");
            Bukkit.getLogger().info("Thank you for using this plugin!");
            Bukkit.getLogger().info("<--------------------------------------------->");
        }
    }

    /**
     * Register commands for the plugin.
     */
    public void commandRegister() {
        Objects.requireNonNull(this.getCommand("bakacraft")).setExecutor(new MainBC(this));
        Objects.requireNonNull(this.getCommand("bakacraft")).setTabCompleter(new MainBC(this));
    }

    /**
     * Load the config file for the plugin.
     */
    public void configRegister() {
        File config = new File(this.getDataFolder(), "config.yml");
        configPath = config.getPath();
        if (!config.exists()) {
            if (Bukkit.getLogger().isLoggable(java.util.logging.Level.INFO)) Bukkit.getLogger().info(pluginName + " > Configuration file not found, creating a new one.");
            this.getConfig().options().copyDefaults(true);
            saveConfig();
        }
    }

    /**
     * Get the path to the config file.
     * @return Path to the config file.
     */
    public String getConfigPath() {
        return configPath;
    }
}
