package dev.vex.showcase.sprites;

import dev.vex.showcase.util.TextComponents;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Pack-free previews using vanilla item-atlas sprites and player-head object contents. */
public final class SpriteShowcaseService {
    private static final List<String> VERIFIED_ITEM_SPRITES = List.of(
            "item/nether_star", "item/diamond_sword", "item/amethyst_shard", "item/totem_of_undying");
    private static final Set<String> VERIFIED = Set.copyOf(VERIFIED_ITEM_SPRITES);
    private static final int PREVIEW_STEPS = 10;
    private static final long STEP_TICKS = 10L;

    private final Plugin plugin;
    private final Map<UUID, ActivePreview> previews = new ConcurrentHashMap<>();

    private static final class ActivePreview {
        private final Player player;
        private final BossBar bar;
        private final AtomicInteger steps = new AtomicInteger();
        private volatile ScheduledTask task;

        private ActivePreview(Player player, BossBar bar) { this.player = player; this.bar = bar; }
    }

    public SpriteShowcaseService(Plugin plugin) { this.plugin = plugin; }

    /** Unknown sprite names safely fall back to a known vanilla sprite instead of a missing-texture tile. */
    public Component itemSprite(String key) {
        String path = key == null ? "" : key.trim().toLowerCase(java.util.Locale.ROOT);
        if (!path.startsWith("item/")) path = "item/" + path;
        if (!VERIFIED.contains(path)) path = "item/nether_star";
        return TextComponents.mm("<sprite:\"minecraft:items\":" + path + ">");
    }

    public void preview(Player player) { sendShowcasePreview(player); }

    public void sendShowcasePreview(Player player) {
        clearPlayer(player);
        UUID id = player.getUniqueId();
        Component head = Component.object(net.kyori.adventure.text.object.ObjectContents.playerHead(id));
        Component sword = itemSprite("item/diamond_sword");
        Component shard = itemSprite("item/amethyst_shard");
        Component star = itemSprite("item/nether_star");
        Component totem = itemSprite("item/totem_of_undying");
        player.sendMessage(Component.text("Sprite preview: ").append(head).append(Component.text("  "))
                .append(sword).append(Component.text("  ")).append(shard).append(Component.text("  "))
                .append(star).append(Component.text("  ")).append(totem));

        BossBar bar = BossBar.bossBar(Component.text(" ").append(head).append(Component.text(" Sprite showcase ")).append(star),
                1.0f, BossBar.Color.PURPLE, BossBar.Overlay.PROGRESS);
        ActivePreview active = new ActivePreview(player, bar);
        previews.put(id, active);
        player.showBossBar(bar);
        active.task = player.getScheduler().runAtFixedRate(plugin, task -> {
            if (previews.get(id) != active) { task.cancel(); return; }
            if (!player.isOnline()) { finish(id, active); task.cancel(); return; }
            int step = active.steps.incrementAndGet();
            Component sprite = switch ((step - 1) % VERIFIED_ITEM_SPRITES.size()) {
                case 0 -> sword;
                case 1 -> shard;
                case 2 -> star;
                default -> totem;
            };
            player.sendActionBar(Component.text("◈ ").append(head).append(Component.text(" ")).append(sprite));
            if (step >= PREVIEW_STEPS) finish(id, active);
        }, null, STEP_TICKS, STEP_TICKS);
        if (active.task == null) finish(id, active);
    }

    /** Stops the player's animation and clears both client-side status displays. */
    public void clearPlayer(Player player) {
        ActivePreview active = previews.get(player.getUniqueId());
        if (active != null) finish(player.getUniqueId(), active);
        else player.sendActionBar(Component.empty());
    }

    /** Stops every online preview; call during plugin shutdown as well as command cleanup. */
    public void clearAll() {
        for (var entry : List.copyOf(previews.entrySet())) finish(entry.getKey(), entry.getValue());
    }

    private void finish(UUID id, ActivePreview active) {
        if (!previews.remove(id, active)) return;
        ScheduledTask task = active.task;
        if (task != null && !task.isCancelled()) task.cancel();
        active.player.hideBossBar(active.bar);
        active.player.sendActionBar(Component.empty());
    }
}
