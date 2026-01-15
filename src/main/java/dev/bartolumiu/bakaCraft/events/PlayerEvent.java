package dev.bartolumiu.bakacraft.events;

import dev.bartolumiu.bakacraft.BakaCraft;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerEvent implements Listener {
    private final BakaCraft bc;

    public PlayerEvent(BakaCraft bc) {
        this.bc = bc;
    }

    private String getPlayerName(Player player) {
        Component playerNameComponent = player.displayName();
        return ((TextComponent) playerNameComponent).content();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String playerName = getPlayerName(player);
        if (bc.getConfig().getBoolean("welcome.enabled")) {
            String welcomeMessage = bc.getConfig().getString("welcome.message");
            if (welcomeMessage != null) {
                welcomeMessage = welcomeMessage.replace("{player}", playerName);
                player.sendMessage(bc.pluginPrefix.append(Component.text(welcomeMessage)));
            }
            if (bc.getConfig().getBoolean("welcome.broadcast.enabled")) {
                String broadcastMessage = bc.getConfig().getString("welcome.broadcast.message");
                if (broadcastMessage != null) {
                    broadcastMessage = broadcastMessage.replace("{player}", playerName);
                    bc.getServer().broadcast(bc.pluginPrefix.append(Component.text(broadcastMessage)));
                }
            }
        }
    }
}
