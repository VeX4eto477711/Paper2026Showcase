package dev.vex.showcase.worldui;

import dev.vex.showcase.sprites.SpriteShowcaseService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldUiListener implements Listener {
    private static final long CLICK_DEBOUNCE_MS = 160;
    private static final long SNEAK_DOUBLE_TAP_MS = 450;

    private final WorldUiManager manager;
    private final SpriteShowcaseService sprites;
    private final Map<UUID, Long> lastClicks = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSneakTap = new ConcurrentHashMap<>();

    public WorldUiListener(WorldUiManager manager, SpriteShowcaseService sprites) {
        this.manager = manager;
        this.sprites = sprites;
    }

    @EventHandler
    public void interact(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) return;

        WorldUiSession session = manager.getSession(event.getPlayer().getUniqueId());
        if (session == null) return;
        primaryClick(event.getPlayer(), session);
        event.setCancelled(true);
    }

    @EventHandler
    public void swing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        WorldUiSession session = manager.getSession(event.getPlayer().getUniqueId());
        if (session != null) primaryClick(event.getPlayer(), session);
    }

    private void primaryClick(Player player, WorldUiSession session) {
        long now = System.currentTimeMillis();
        UUID playerId = player.getUniqueId();
        long previous = lastClicks.getOrDefault(playerId, 0L);
        if (now - previous < CLICK_DEBOUNCE_MS) return;
        lastClicks.put(playerId, now);
        session.handlePrimaryClick();
    }

    @EventHandler
    public void sneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        UUID playerId = event.getPlayer().getUniqueId();
        long now = System.currentTimeMillis();
        long previous = lastSneakTap.getOrDefault(playerId, 0L);
        if (now - previous <= SNEAK_DOUBLE_TAP_MS) {
            lastSneakTap.remove(playerId);
            manager.closeSession(playerId);
        } else {
            lastSneakTap.put(playerId, now);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cleanup(event.getPlayer());
        sprites.clearPlayer(event.getPlayer());
        manager.closeSession(event.getPlayer());
    }

    @EventHandler
    public void death(PlayerDeathEvent event) {
        cleanup(event.getEntity());
        sprites.clearPlayer(event.getEntity());
        manager.closeSession(event.getEntity());
    }

    @EventHandler
    public void world(PlayerChangedWorldEvent event) {
        cleanup(event.getPlayer());
        sprites.clearPlayer(event.getPlayer());
        manager.closeSession(event.getPlayer());
    }

    private void cleanup(Player player) {
        UUID playerId = player.getUniqueId();
        lastClicks.remove(playerId);
        lastSneakTap.remove(playerId);
    }
}
