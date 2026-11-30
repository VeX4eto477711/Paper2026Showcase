package dev.vex.showcase.worldui;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldUiManager {
    private final Plugin plugin;
    private final ConcurrentHashMap<UUID, WorldUiSession> sessions = new ConcurrentHashMap<>();

    public WorldUiManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public WorldUiSession openSession(Player player) {
        closeSession(player);
        WorldUiSession session = new WorldUiSession(plugin, player, this);
        sessions.put(player.getUniqueId(), session);
        session.open();
        return session;
    }

    public void toggleSession(Player player) {
        if (getSession(player.getUniqueId()) == null) openSession(player);
        else closeSession(player);
    }

    public void closeSession(Player player) {
        closeSession(player.getUniqueId());
    }

    public void closeSession(UUID playerId) {
        WorldUiSession session = sessions.remove(playerId);
        if (session != null) session.close();
    }

    void sessionClosed(WorldUiSession session) {
        sessions.remove(session.getPlayerId(), session);
    }

    public WorldUiSession getSession(UUID playerId) {
        return sessions.get(playerId);
    }

    public void closeAll() {
        for (UUID playerId : List.copyOf(sessions.keySet())) closeSession(playerId);
    }
}
