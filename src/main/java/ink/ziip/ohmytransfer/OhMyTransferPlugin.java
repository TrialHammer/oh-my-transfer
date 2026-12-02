package ink.ziip.ohmytransfer;

import ink.ziip.ohmytransfer.command.OmtCommand;
import ink.ziip.ohmytransfer.command.OmtCommandRegistration;
import ink.ziip.ohmytransfer.command.SuggestionFilterListener;
import ink.ziip.ohmytransfer.config.ConfigUpdater;
import ink.ziip.ohmytransfer.config.Settings;
import ink.ziip.ohmytransfer.listener.TicketVerifyListener;
import ink.ziip.ohmytransfer.map.MapCompatListener;
import ink.ziip.ohmytransfer.ticket.NonceCache;
import ink.ziip.ohmytransfer.ticket.TransferTicketService;
import ink.ziip.ohmytransfer.util.Scheduler;
import ink.ziip.ohmytransfer.wormholes.WormholesBridge;
import org.bukkit.plugin.java.JavaPlugin;

public final class OhMyTransferPlugin extends JavaPlugin {

    private static final long PURGE_INTERVAL_TICKS = 20L * 60;

    private final NonceCache nonces = new NonceCache();
    private volatile Settings settings;
    private MapCompatListener mapCompatListener;
    private WormholesBridge wormholesBridge;
    private OmtCommandRegistration commandRegistration;

    @Override
    public void onEnable() {
        // Install the login guard even when an invalid config prevents ticket verification.
        TicketVerifyListener listener = new TicketVerifyListener(this, nonces);
        getServer().getPluginManager().registerEvents(listener, this);
        try {
            settings = ConfigUpdater.load(this, true);
        } catch (IllegalArgumentException e) {
            getLogger().severe("Invalid config.yml: " + e.getMessage()
                    + ". Logins are blocked until the configuration is fixed and the server restarted.");
            return;
        }

        if (!getServer().isAcceptingTransfers()) {
            getLogger().warning("accepts-transfers=false in server.properties: this server can send players "
                    + "with /omt but cannot receive transferred players.");
        }

        SuggestionFilterListener suggestionFilter = new SuggestionFilterListener(this);
        getServer().getPluginManager().registerEvents(suggestionFilter, this);
        mapCompatListener = new MapCompatListener(this);
        getServer().getPluginManager().registerEvents(mapCompatListener, this);
        mapCompatListener.reload();

        TransferTicketService tickets = new TransferTicketService();
        wormholesBridge = new WormholesBridge(this, tickets);
        getServer().getPluginManager().registerEvents(wormholesBridge, this);
        wormholesBridge.reload();

        commandRegistration = new OmtCommandRegistration(this, new OmtCommand(this, tickets), suggestionFilter);
        commandRegistration.start();

        Scheduler.runAsyncTimer(this, () -> {
            long now = System.currentTimeMillis();
            nonces.purgeExpired(now);
            listener.purgeStaleCookieClears(now);
        }, PURGE_INTERVAL_TICKS, PURGE_INTERVAL_TICKS);
    }

    /**
     * Reloads config.yml. The previous settings stay active if the new configuration is invalid.
     *
     * @throws IllegalArgumentException if the configuration is invalid
     */
    public synchronized void reloadSettings() {
        settings = ConfigUpdater.load(this, false);
        if (mapCompatListener != null) {
            mapCompatListener.reload();
        }
        if (wormholesBridge != null) {
            wormholesBridge.reload();
        }
    }

    @Override
    public void onDisable() {
        if (commandRegistration != null) {
            commandRegistration.stop();
            commandRegistration = null;
        }
        if (wormholesBridge != null) {
            wormholesBridge.shutdown();
            wormholesBridge = null;
        }
        if (mapCompatListener != null) {
            mapCompatListener.shutdown();
        }
    }

    public Settings settings() {
        return settings;
    }

}
