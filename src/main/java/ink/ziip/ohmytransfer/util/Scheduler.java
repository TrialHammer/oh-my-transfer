package ink.ziip.ohmytransfer.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;

/**
 * Paper/Folia aware task scheduling helpers.
 * <p>
 * These schedulers are implemented by Paper as well, so the same call sites work
 * unchanged on Paper and on Folia.
 */
public final class Scheduler {

    private Scheduler() {
    }

    /** One-shot global-region task. */
    public static ScheduledTask runGlobal(Plugin plugin, Runnable task) {
        return Bukkit.getGlobalRegionScheduler().run(plugin, scheduled -> task.run());
    }

    /** Repeating async task; {@code initialDelayTicks} and {@code periodTicks} are converted to milliseconds. */
    public static ScheduledTask runAsyncTimer(Plugin plugin, Runnable task, long initialDelayTicks, long periodTicks) {
        return Bukkit.getAsyncScheduler().runAtFixedRate(plugin,
                scheduled -> task.run(),
                Math.max(0L, initialDelayTicks * 50L),
                Math.max(50L, periodTicks * 50L),
                TimeUnit.MILLISECONDS);
    }

    /** Repeating task bound to an entity; follows the entity across regions on Folia. */
    public static ScheduledTask runEntityTimer(Plugin plugin, Entity entity, Runnable task, long initialDelayTicks, long periodTicks) {
        return entity.getScheduler().runAtFixedRate(plugin,
                scheduled -> task.run(), null,
                Math.max(1L, initialDelayTicks), Math.max(1L, periodTicks));
    }

    public static void cancel(ScheduledTask task) {
        if (task != null) {
            task.cancel();
        }
    }
}
