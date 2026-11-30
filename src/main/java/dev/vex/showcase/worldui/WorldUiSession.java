package dev.vex.showcase.worldui;

import dev.vex.showcase.Paper2026ShowcasePlugin;
import dev.vex.showcase.display.DisplayStudioManager;
import dev.vex.showcase.items.ShowcaseItemForge;
import dev.vex.showcase.util.ShowcaseEntityTag;
import dev.vex.showcase.util.TextComponents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

public final class WorldUiSession {
    private static final double HALF_WIDTH = 2.2;
    private static final double HALF_HEIGHT = 1.15;
    private final Plugin plugin;
    private final Player player;
    private final WorldUiManager manager;
    private final List<Entity> entities = new ArrayList<>();
    private final List<InteractiveWidget> widgets = new ArrayList<>();
    private Location planeOrigin;
    private Vector rightAxis = new Vector(1, 0, 0), upAxis = new Vector(0, 1, 0), forwardAxis = new Vector(0, 0, 1);
    private Vector planeNormal = new Vector(0, 0, -1);
    private TextDisplay cursorDisplay;
    private double lastCursorX;
    private double lastCursorY;
    private InteractiveWidget hovered;
    private String hoveredWidgetId;
    private WorldUiTab activeTab = WorldUiTab.OVERVIEW;
    private WorldUiCategory activeCategory = WorldUiCategory.ALL;
    private boolean open;

    private enum WidgetKind { TAB, CLOSE, CATEGORY, CARD }
    private enum CardAction { HUB, FORGE, PEDESTAL, SPRITES, KIT, CLEAR }
    private record Card(String title, String subtitle, Material icon, WorldUiCategory category, CardAction action) { }

    private static final class InteractiveWidget {
        final WidgetKind kind;
        final double minX, maxX, minY, maxY, z;
        final TextDisplay background;
        final TextDisplay labelDisplay;
        final ItemDisplay icon;
        final WorldUiTab tab;
        final WorldUiCategory category;
        final CardAction action;
        final String label;
        final String id;
        final Color baseColor;

        InteractiveWidget(WidgetKind kind, double minX, double maxX, double minY, double maxY, double z,
                          TextDisplay background, TextDisplay labelDisplay, ItemDisplay icon, WorldUiTab tab, WorldUiCategory category,
                          CardAction action, String label, Color baseColor) {
            this.kind = kind; this.minX = minX; this.maxX = maxX; this.minY = minY; this.maxY = maxY; this.z = z;
            this.background = background; this.labelDisplay = labelDisplay; this.icon = icon; this.tab = tab; this.category = category; this.action = action;
            this.label = label; this.id = kind.name() + ":" + label; this.baseColor = baseColor;
        }
        boolean contains(double x, double y) { return x >= minX && x <= maxX && y >= minY && y <= maxY; }
    }

    public WorldUiSession(Plugin plugin, Player player, WorldUiManager manager) {
        this.plugin = plugin; this.player = player; this.manager = manager;
    }

    public void open() {
        if (open) return;
        open = true;
        calibratePlane();
        render();
        player.getScheduler().runAtFixedRate(plugin, task -> {
            if (!open || !player.isOnline()) { task.cancel(); return; }
            tickRaycast();
        }, null, 1L, 1L);
    }

    /** Calibrates one upright plane in front of the player; widget rebuilds never call this. */
    private void calibratePlane() {
        Location eye = player.getEyeLocation();
        float clampedPitch = 0.0f;
        float playerYaw = eye.getYaw();
        float displayYaw = playerYaw + 180.0f;
        forwardAxis = new Location(eye.getWorld(), 0, 0, 0, playerYaw, clampedPitch).getDirection().normalize();
        planeNormal = forwardAxis.clone().multiply(-1);
        rightAxis = forwardAxis.clone().crossProduct(new Vector(0, 1, 0)).normalize();
        upAxis = rightAxis.clone().crossProduct(forwardAxis).normalize();
        planeOrigin = new Location(eye.getWorld(), eye.getX(), eye.getY(), eye.getZ(), displayYaw, 0.0f)
                .add(forwardAxis.clone().multiply(2.35));
    }

    /** Rebuilds widgets at the existing plane after tab/category changes. */
    public void render() {
        clearEntities();
        hovered = null;
        hoveredWidgetId = null;
        if (planeOrigin == null) calibratePlane();
        World world = planeOrigin.getWorld();
        if (world == null) return;

        // TextDisplay backgrounds are separate quads; explicit depth offsets keep labels and icons in front.
        addPanel(world, 0, -HALF_HEIGHT, HALF_WIDTH * 2, HALF_HEIGHT * 2, Color.fromARGB(110, 8, 11, 16), -.10);
        addPanel(world, 0, .60, HALF_WIDTH * 2, .40, Color.fromARGB(238, 18, 22, 32), -.05);
        String shortName = player.getName().substring(0, Math.min(8, player.getName().length()));
        Component playerLabel = TextComponents.mm("<head:" + player.getUniqueId() + "> <white>" + TextComponents.escape(shortName));
        addComponentLabel(world, playerLabel, -1.58, .80, .05, .45f, 400);
        addWidget(world, WidgetKind.CLOSE, "✕", "Close", 1.49, 1.81, .64, .96, .00,
                null, null, null, null, Color.fromARGB(240, 85, 37, 46));

        double[] tabCenters = {-.86, -.27, .32, .91};
        double tabWidth = .50;
        WorldUiTab[] tabs = WorldUiTab.values();
        for (int i = 0; i < tabs.length; i++) {
            double x = tabCenters[i] - tabWidth / 2;
            WorldUiTab tab = tabs[i];
            addWidget(world, WidgetKind.TAB, tab.label(), "", x, x + tabWidth, .64, .96, .00,
                    tab, null, null, null, tab == activeTab ? Color.fromARGB(235, 47, 77, 116) : Color.fromARGB(210, 31, 38, 53));
        }

        double chipStart = -1.90, chipWidth = .88, chipGap = .12;
        WorldUiCategory[] categories = WorldUiCategory.values();
        for (int i = 0; i < categories.length; i++) {
            double x = chipStart + i * (chipWidth + chipGap);
            WorldUiCategory c = categories[i];
            addWidget(world, WidgetKind.CATEGORY, c.label(), "", x, x + chipWidth, .20, .50, .00,
                    null, c, null, null, c == activeCategory ? Color.fromARGB(220, 32, 96, 93) : Color.fromARGB(205, 31, 39, 51));
        }

        List<Card> cards = cardsFor(activeTab).stream().filter(card -> activeCategory == WorldUiCategory.ALL || card.category() == activeCategory).limit(4).toList();
        if (cards.size() < 2) cards = cardsFor(activeTab).stream().limit(2).toList();
        int count = Math.max(2, cards.size());
        double width = count == 2 ? 1.90 : count == 3 ? 1.28 : .95;
        double gap = count == 2 ? .30 : count == 3 ? .16 : .13;
        if (count == 4) width = .93;
        double total = count * width + (count - 1) * gap;
        double left = Math.max(-HALF_WIDTH + .05, -total / 2);
        double cardBottom = -HALF_HEIGHT + .25;
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            double x = left + i * (width + gap);
            addWidget(world, WidgetKind.CARD, card.title(), card.subtitle(), x, x + width, cardBottom, cardBottom + .84, .00,
                    null, null, card.action(), card.icon(), Color.fromARGB(222, 35, 44, 61));
        }
        cursorDisplay = spawn(world, toWorldLocation(0, 0, .14), TextDisplay.class, d -> {
            d.text(Component.text("◈", NamedTextColor.AQUA)); d.setBillboard(Display.Billboard.FIXED);
            d.setAlignment(TextDisplay.TextAlignment.CENTER); d.setDefaultBackground(false);
            d.setTransformation(transform(0, 0, 0, .8f)); d.setInterpolationDuration(1); d.setInterpolationDelay(0); d.setTeleportDuration(1);
        });
        lastCursorX = 0;
        lastCursorY = 0;
    }

    private List<Card> cardsFor(WorldUiTab tab) {
        return switch (tab) {
            case OVERVIEW -> List.of(
                    new Card("Open Hub", "Native dialogs", Material.AMETHYST_SHARD, WorldUiCategory.DIALOGS_UI, CardAction.HUB),
                    new Card("Forge Relic", "Relic forging", Material.NETHERITE_SWORD, WorldUiCategory.ITEMS, CardAction.FORGE),
                    new Card("Display Studio", "3D pedestal", Material.AMETHYST_BLOCK, WorldUiCategory.THREE_D_VFX, CardAction.PEDESTAL),
                    new Card("Sprite Preview", "Chat + status bars", Material.PAINTING, WorldUiCategory.DIALOGS_UI, CardAction.SPRITES));
            case DEMOS -> List.of(
                    new Card("Amethyst Core", "Rotating relic", Material.AMETHYST_BLOCK, WorldUiCategory.THREE_D_VFX, CardAction.PEDESTAL),
                    new Card("Obsidian Forge", "Obsidian display", Material.CRYING_OBSIDIAN, WorldUiCategory.THREE_D_VFX, CardAction.PEDESTAL),
                    new Card("Prismarine Vault", "Ocean theme", Material.PRISMARINE_BRICKS, WorldUiCategory.THREE_D_VFX, CardAction.PEDESTAL),
                    new Card("Solar Beacon", "Solar display", Material.GLOWSTONE, WorldUiCategory.THREE_D_VFX, CardAction.PEDESTAL));
            case SPRITES -> List.of(
                    new Card("Sprite Preview", "Chat + status bars", Material.PAINTING, WorldUiCategory.DIALOGS_UI, CardAction.SPRITES),
                    new Card("Open Dialog Hub", "Multi-action dialog", Material.WRITABLE_BOOK, WorldUiCategory.DIALOGS_UI, CardAction.HUB),
                    new Card("Forge Form", "Dialog input", Material.BOOK, WorldUiCategory.DIALOGS_UI, CardAction.FORGE));
            case ITEM_FORGE -> List.of(
                    new Card("Give Showcase Kit", "Blade, crown, orb", Material.NETHERITE_SWORD, WorldUiCategory.ITEMS, CardAction.KIT),
                    new Card("Forge Custom Relic", "Relic form", Material.AMETHYST_SHARD, WorldUiCategory.ITEMS, CardAction.FORGE),
                    new Card("Display Relic", "Orb display", Material.ITEM_FRAME, WorldUiCategory.THREE_D_VFX, CardAction.PEDESTAL),
                    new Card("Clear My Displays", "Remove displays", Material.BARRIER, WorldUiCategory.THREE_D_VFX, CardAction.CLEAR));
        };
    }

    private void addWidget(World world, WidgetKind kind, String title, String subtitle,
                           double minX, double maxX, double minY, double maxY, double z,
                           WorldUiTab tab, WorldUiCategory category, CardAction action, Material iconMaterial,
                           Color background) {
        double w = maxX - minX, h = maxY - minY, centerX = (minX + maxX) / 2;
        double centerY = (minY + maxY) / 2;
        TextDisplay panel = spawn(world, toWorldLocation(centerX, centerY, z), TextDisplay.class, d -> {
            d.text(Component.text("  ")); d.setAlignment(TextDisplay.TextAlignment.CENTER); d.setBillboard(Display.Billboard.FIXED);
            d.setBackgroundColor(background); d.setDefaultBackground(false); d.setLineWidth(400);
            d.setTransformation(backgroundTransform(w, h, false));
            d.setInterpolationDuration(3); d.setInterpolationDelay(0);
        });
        double labelY = kind == WidgetKind.CARD ? minY + .16 : centerY;
        String text = kind == WidgetKind.CARD ? TextComponents.escape(title) + "\n" + TextComponents.escape(subtitle) : title;
        TextDisplay foreground = spawn(world, toWorldLocation(centerX, labelY, z + .05), TextDisplay.class, d -> {
            d.text(Component.text(text)); d.setAlignment(TextDisplay.TextAlignment.CENTER); d.setBillboard(Display.Billboard.FIXED);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0)); d.setDefaultBackground(false); d.setLineWidth(400);
            d.setTransformation(labelTransform(kind, false));
            d.setInterpolationDuration(3); d.setInterpolationDelay(0);
        });
        ItemDisplay icon = null;
        if (kind == WidgetKind.CARD) {
            ItemStack item = iconFor(iconMaterial);
            icon = spawn(world, toWorldLocation(centerX, minY + h * .70 + .05, z + .09), ItemDisplay.class, d -> {
                d.setItemStack(item); d.setBillboard(Display.Billboard.FIXED);
                d.setTransformation(new Transformation(new Vector3f(-.16f, -.16f, 0), new Quaternionf(), new Vector3f(.32f), new Quaternionf()));
                d.setInterpolationDuration(3); d.setInterpolationDelay(0);
            });
        }
        widgets.add(new InteractiveWidget(kind, minX, maxX, minY, maxY, z, panel, foreground, icon, tab, category, action, title, background));
    }

    private void addPanel(World world, double centerX, double bottomY, double width, double height, Color color, double z) {
        spawn(world, toWorldLocation(centerX, bottomY + height / 2, z), TextDisplay.class, d -> {
            d.text(Component.text("  ")); d.setAlignment(TextDisplay.TextAlignment.CENTER); d.setBillboard(Display.Billboard.FIXED);
            d.setBackgroundColor(color); d.setDefaultBackground(false); d.setLineWidth(400);
            d.setTransformation(backgroundTransform(width, height, false));
        });
    }

    private void addComponentLabel(World world, Component text, double x, double y, double z, float scale, int lineWidth) {
        spawn(world, toWorldLocation(x, y, z), TextDisplay.class, d -> {
            d.text(text); d.setAlignment(TextDisplay.TextAlignment.CENTER); d.setBillboard(Display.Billboard.FIXED);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0)); d.setDefaultBackground(false); d.setLineWidth(lineWidth);
            d.setTransformation(new Transformation(new Vector3f(0, -.055f, 0), new Quaternionf(), new Vector3f(scale), new Quaternionf()));
        });
    }

    private Transformation backgroundTransform(double width, double height, boolean hover) {
        float factor = hover ? 1.04f : 1f;
        return new Transformation(new Vector3f(0, (float) (-height * factor / 2), 0), new Quaternionf(),
                new Vector3f((float) (width * 5 * factor), (float) (height / .225 * factor), 1), new Quaternionf());
    }

    private Transformation labelTransform(WidgetKind kind, boolean hover) {
        float scale = (kind == WidgetKind.CARD ? .38f : .45f) * (hover ? 1.04f : 1f);
        float y = kind == WidgetKind.CARD ? -.055f : -.055f;
        return new Transformation(new Vector3f(0, y, 0), new Quaternionf(), new Vector3f(scale), new Quaternionf());
    }

    private ItemStack iconFor(Material material) {
        if (material == Material.NETHERITE_SWORD) return ShowcaseItemForge.createRelicBlade();
        if (material == Material.AMETHYST_SHARD) return ShowcaseItemForge.createQuantumOrb();
        return new ItemStack(material == null ? Material.AMETHYST_SHARD : material);
    }

    private Transformation transform(float x, float y, float z, float scale) {
        return new Transformation(new Vector3f(x, y, z), new Quaternionf(), new Vector3f(scale), new Quaternionf());
    }

    private Location toWorldLocation(double localX, double localY, double localZ) {
        return planeOrigin.clone().add(rightAxis.clone().multiply(localX)).add(upAxis.clone().multiply(localY)).add(planeNormal.clone().multiply(localZ));
    }

    private <T extends Entity> T spawn(World world, Location location, Class<T> type, java.util.function.Consumer<T> setup) {
        T entity = ShowcaseEntityTag.tag(world.spawn(location, type, setup), player.getUniqueId());
        entities.add(entity);
        return entity;
    }

    public void tickRaycast() {
        if (planeOrigin == null || cursorDisplay == null || !cursorDisplay.isValid()) return;
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();
        double denominator = direction.dot(forwardAxis);
        InteractiveWidget next = null;
        Vector local = null;
        if (Math.abs(denominator) > 1.0e-5) {
            double distance = planeOrigin.toVector().subtract(eye.toVector()).dot(forwardAxis) / denominator;
            if (Double.isFinite(distance) && distance > 0 && distance < 64) {
                Vector hit = eye.toVector().add(direction.multiply(distance)).subtract(planeOrigin.toVector());
                double x = hit.dot(rightAxis), y = hit.dot(upAxis), z = hit.dot(planeNormal);
                local = hit;
                for (InteractiveWidget widget : widgets) {
                    if (Math.abs(z - widget.z) <= .12 && widget.contains(x, y)) { next = widget; break; }
                }
            }
        }
        String nextWidgetId = next == null ? null : next.id;
        if (!Objects.equals(nextWidgetId, hoveredWidgetId)) {
            hoveredWidgetId = nextWidgetId;
            cursorDisplay.text(Component.text(next == null ? "◈" : "◉", next == null ? NamedTextColor.AQUA : NamedTextColor.GREEN));
        }
        if (next != hovered) {
            if (hovered != null) animate(hovered, false);
            hovered = next;
            if (hovered != null) {
                animate(hovered, true);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, .22f, 1.65f);
            }
        }
        if (local != null) {
            double localX = local.dot(rightAxis);
            double localY = local.dot(upAxis);
            // Ignore sub-pixel gaze jitter so a stationary cursor sends no teleport updates.
            if (Math.abs(localX - lastCursorX) > .002 || Math.abs(localY - lastCursorY) > .002) {
                Location destination = toWorldLocation(localX, localY, .14);
                TextDisplay cursor = cursorDisplay;
                cursor.getScheduler().run(plugin, task -> {
                    if (open && cursorDisplay == cursor && cursor.isValid()) cursor.teleport(destination);
                }, null);
                lastCursorX = localX;
                lastCursorY = localY;
            }
        }
    }

    private void animate(InteractiveWidget widget, boolean hover) {
        widget.background.setBackgroundColor(hover ? Color.fromARGB(245, 50, 123, 108) : widget.baseColor);
        double width = widget.maxX - widget.minX, height = widget.maxY - widget.minY;
        widget.background.setTransformation(backgroundTransform(width, height, hover));
        widget.labelDisplay.setTransformation(labelTransform(widget.kind, hover));
        widget.background.setInterpolationDuration(3); widget.background.setInterpolationDelay(0);
        widget.labelDisplay.setInterpolationDuration(3); widget.labelDisplay.setInterpolationDelay(0);
        if (widget.icon != null) {
            Quaternionf tilt = new Quaternionf().rotateZ(hover ? -.11f : 0f);
            widget.icon.setTransformation(new Transformation(new Vector3f(-.16f, -.16f, 0), tilt, new Vector3f(hover ? .3328f : .32f), new Quaternionf()));
            widget.icon.setInterpolationDuration(3); widget.icon.setInterpolationDelay(0);
        }
    }

    public void handlePrimaryClick() {
        InteractiveWidget widget = hovered;
        if (!open || widget == null) return;
        switch (widget.kind) {
            case CLOSE -> close();
            case TAB -> { activeTab = widget.tab; render(); }
            case CATEGORY -> { activeCategory = widget.category; render(); }
            case CARD -> launch(widget.action);
        }
    }

    private void launch(CardAction action) {
        if (!(plugin instanceof Paper2026ShowcasePlugin showcase)) return;
        switch (action) {
            case HUB -> showcase.dialogs().openHub(player);
            case FORGE -> showcase.dialogs().openForgeForm(player);
            case PEDESTAL -> showcase.studio().spawnPedestal(player.getLocation(), player.getUniqueId(), themeFor(hovered == null ? "" : hovered.label), ShowcaseItemForge.createQuantumOrb(), hovered == null ? "Quantum Resonance" : hovered.label);
            case SPRITES -> showcase.sprites().sendShowcasePreview(player);
            case KIT -> ShowcaseItemForge.giveShowcaseKit(player);
            case CLEAR -> { manager.closeSession(player); showcase.sprites().clearPlayer(player); ShowcaseEntityTag.clearPlayerEntities(player.getUniqueId()); }
        }
    }

    private DisplayStudioManager.PedestalTheme themeFor(String label) {
        return switch (label) { case "Obsidian Forge" -> DisplayStudioManager.PedestalTheme.OBSIDIAN_FORGE; case "Prismarine Vault" -> DisplayStudioManager.PedestalTheme.PRISMARINE_VAULT; case "Solar Beacon" -> DisplayStudioManager.PedestalTheme.SOLAR_BEACON; default -> DisplayStudioManager.PedestalTheme.AMETHYST_CORE; };
    }

    UUID getPlayerId() { return player.getUniqueId(); }

    public void close() {
        if (!open && entities.isEmpty()) return;
        open = false; hovered = null; clearEntities(); manager.sessionClosed(this);
    }

    private void clearEntities() {
        for (Entity entity : List.copyOf(entities)) ShowcaseEntityTag.remove(entity);
        entities.clear(); widgets.clear(); cursorDisplay = null;
    }
}
