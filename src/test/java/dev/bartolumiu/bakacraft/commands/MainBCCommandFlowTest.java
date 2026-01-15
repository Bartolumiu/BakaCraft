package dev.bartolumiu.bakacraft.commands;

import dev.bartolumiu.bakacraft.helpers.BakaSearch;
import dev.bartolumiu.bakacraft.helpers.SearchResult;
import dev.bartolumiu.bakacraft.helpers.SeriesDetail;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MainBCCommandFlowTest {

    @Test
    void searchCommand_runsAsync_and_sendsMessage() {
        try (MockedStatic<Bukkit> mk = Mockito.mockStatic(Bukkit.class)) {
            // use helper to mock scheduler to run runnables immediately
            dev.bartolumiu.bakacraft.testutils.TestBukkitUtils.mockImmediateScheduler(mk);

            BakaSearch mockSearch = mock(BakaSearch.class);
            when(mockSearch.fetchAPIData(eq("any"), anyString())).thenReturn(List.of(new SearchResult("222", "manga", "The Apothecary Diaries", "Kusuriya no Hitorigoto", "薬屋")));

            // Build MainBC with injected mock search factory
            MainBC main = dev.bartolumiu.bakacraft.testutils.TestCommandUtils.mainWithMockSearch(mockSearch);

            Player player = dev.bartolumiu.bakacraft.testutils.TestCommandUtils.mockPlayerOnline();

            Command cmd = mock(Command.class);
            String[] args = {"search", "any", "Kusuriya", "no", "Hitorigoto"};

            boolean ok = main.onCommand(player, cmd, "bakacraft", args);
            assertTrue(ok);

            // verify player got a component message
            verify(player, atLeastOnce()).sendMessage(any(Component.class));
        }
    }

    @Test
    void viewCommand_fetchesSeries_and_sendsDetails() {
        try (MockedStatic<Bukkit> mk = Mockito.mockStatic(Bukkit.class)) {
            // use helper to mock scheduler to run runnables immediately
            dev.bartolumiu.bakacraft.testutils.TestBukkitUtils.mockImmediateScheduler(mk);

            BakaSearch mockSearch = mock(BakaSearch.class);
            when(mockSearch.fetchSeriesById("222")).thenReturn(new SeriesDetail("222","manga","The Apothecary Diaries","Kusuriya no Hitorigoto","薬屋","Desc",2017,"releasing",85.8,List.of("A"),List.of("https://mangabaka.org/222"),"https://cdn.example/222.jpg"));

            MainBC main = dev.bartolumiu.bakacraft.testutils.TestCommandUtils.mainWithMockSearch(mockSearch);

            Player player = dev.bartolumiu.bakacraft.testutils.TestCommandUtils.mockPlayerOnline();

            Command cmd = mock(Command.class);
            String[] args = {"view", "222"};

            boolean ok = main.onCommand(player, cmd, "bakacraft", args);
            assertTrue(ok);

            verify(player, atLeastOnce()).sendMessage(any(Component.class));
        }
    }
}
