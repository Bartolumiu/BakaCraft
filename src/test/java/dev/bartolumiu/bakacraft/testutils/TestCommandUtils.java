package dev.bartolumiu.bakacraft.testutils;

import org.bukkit.entity.Player;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Small helpers for command tests (mock player and testable MainBC factory wiring).
 */
public final class TestCommandUtils {
    private TestCommandUtils() {}

    public static Player mockPlayerOnline() {
        Player p = mock(Player.class);
        when(p.isOnline()).thenReturn(true);
        when(p.hasPermission(anyString())).thenReturn(true);
        return p;
    }

    public static dev.bartolumiu.bakacraft.commands.MainBC mainWithMockSearch(dev.bartolumiu.bakacraft.helpers.BakaSearch mockSearch) {
        dev.bartolumiu.bakacraft.commands.MainBC main = new dev.bartolumiu.bakacraft.commands.MainBC(null);
        main.setBakaSearchFactory((b, t, q) -> mockSearch);
        return main;
    }
}
