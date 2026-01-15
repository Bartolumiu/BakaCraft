package dev.bartolumiu.bakacraft.testutils;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.mockito.MockedStatic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/**
 * Helpers to mock Bukkit scheduler behavior in tests.
 */
public final class TestBukkitUtils {
    private TestBukkitUtils() {}

    /**
     * Mocks Bukkit.getScheduler() and configures the returned scheduler so that
     * runTaskAsynchronously(...) and runTask(...) execute the provided Runnable immediately.
     * Returns the mocked BukkitScheduler instance.
     */
    public static BukkitScheduler mockImmediateScheduler(MockedStatic<Bukkit> bukkitStatic) {
        BukkitScheduler sched = mock(BukkitScheduler.class);
        bukkitStatic.when(Bukkit::getScheduler).thenReturn(sched);

        doAnswer(invocation -> {
            Runnable r = invocation.getArgument(1);
            r.run();
            return null;
        }).when(sched).runTaskAsynchronously(any(Plugin.class), any(Runnable.class));

        doAnswer(invocation -> {
            Runnable r = invocation.getArgument(1);
            r.run();
            return null;
        }).when(sched).runTask(any(Plugin.class), any(Runnable.class));

        return sched;
    }
}
