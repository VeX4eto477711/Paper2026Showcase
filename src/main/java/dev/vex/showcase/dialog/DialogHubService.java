package dev.vex.showcase.dialog;

import dev.vex.showcase.Paper2026ShowcasePlugin;
import dev.vex.showcase.display.DisplayStudioManager;
import dev.vex.showcase.items.ShowcaseItemForge;
import dev.vex.showcase.util.ShowcaseEntityTag;
import dev.vex.showcase.util.TextComponents;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class DialogHubService {
    private final Plugin plugin;
    private final DisplayStudioManager studio;

    public DialogHubService(Plugin plugin, DisplayStudioManager studio) {
        this.plugin = plugin;
        this.studio = studio;
    }

    public void open(Player player) {
        Paper2026ShowcasePlugin showcase = (Paper2026ShowcasePlugin) plugin;
        List<ActionButton> actions = List.of(
                button("item/nether_star", "3D World HUD", target -> showcase.worldUi().openSession(target)),
                button("item/amethyst_shard", "Pedestal & Relic Studio", this::openForgeForm),
                button("item/diamond_sword", "Quick 3D Pedestal", this::spawnQuickPedestal),
                button("item/totem_of_undying", "Sprites & Heads", showcase.sprites()::sendShowcasePreview),
                button("item/amethyst_shard", "Data Component Kit", DialogHubService::giveKit),
                button("item/nether_star", "Clear Showcase Entities", target -> clearShowcase(showcase, target))
        );

        Component greeting = Component.object(net.kyori.adventure.text.object.ObjectContents.playerHead(player.getUniqueId()))
                .append(Component.text("  Welcome to the showcase.\nExplore Paper's display entities, item components, and dialogs."));
        List<DialogBody> body = List.of(
                DialogBody.plainMessage(greeting),
                DialogBody.item(ShowcaseItemForge.createQuantumOrb(), null, false, false, 96, 96)
        );
        ActionButton close = button("item/nether_star", "Close", target -> { });
        Dialog dialog = Dialog.create(factory -> {
            DialogRegistryEntry.Builder builder = factory.empty();
            builder.base(DialogBase.builder(TextComponents.mm("<dark_purple><bold>Paper 2026 Showcase</bold></dark_purple>"))
                    .body(body).build())
                    .type(DialogType.multiAction(actions, close, 2));
        });
        player.showDialog(dialog);
    }

    public void openHub(Player player) {
        open(player);
    }

    private ActionButton button(String sprite, String title, Consumer<Player> action) {
        // Custom callbacks avoid command-template actions, which require a $(...) input variable.
        return ActionButton.create(spriteLabel(sprite, title), Component.empty(), 200,
                DialogAction.customClick((view, audience) -> {
                    if (audience instanceof Player target) action.accept(target);
                }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()));
    }

    private void spawnQuickPedestal(Player player) {
        Location location = player.getLocation();
        Location base = location.clone().add(location.getDirection().multiply(2.0));
        studio.spawnPedestal(base, player.getUniqueId(), DisplayStudioManager.PedestalTheme.AMETHYST_CORE,
                ShowcaseItemForge.createQuantumOrb(), "Quantum Resonance");
    }

    private static void giveKit(Player player) {
        player.getInventory().addItem(
                ShowcaseItemForge.createRelicBlade(),
                ShowcaseItemForge.createShowcaseCrown(),
                ShowcaseItemForge.createQuantumOrb(),
                ShowcaseItemForge.createPlayerHead(player.getPlayerProfile())
        );
    }

    private static void clearShowcase(Paper2026ShowcasePlugin showcase, Player player) {
        showcase.worldUi().closeSession(player);
        showcase.sprites().clearPlayer(player);
        ShowcaseEntityTag.clearPlayerEntities(player.getUniqueId());
    }

    public void openForm(Player player) {
        List<DialogInput> inputs = List.of(
                DialogInput.text("relic_name", 220, Component.text("Relic name"), true, "Relic", 32, null),
                DialogInput.singleOption("theme", 220, List.of(
                        io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput.OptionEntry.create("amethyst", Component.text("Amethyst Core"), true),
                        io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput.OptionEntry.create("obsidian", Component.text("Obsidian Forge"), false),
                        io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput.OptionEntry.create("prismarine", Component.text("Prismarine Vault"), false),
                        io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput.OptionEntry.create("solar", Component.text("Solar Beacon"), false)
                ), Component.text("Pedestal theme"), false),
                DialogInput.numberRange("scale", 220, Component.text("Display scale"), "Scale: %s", 0.5f, 2.0f, 1f, 0.1f),
                DialogInput.bool("particles", Component.text("Orbiting particles"), true, "On", "Off")
        );
        DialogAction forgeAction = DialogAction.customClick((response, audience) -> {
            if (!(audience instanceof Player target)) return;
            String name = response.getText("relic_name");
            String theme = response.getText("theme");
            Boolean particles = response.getBoolean("particles");
            Float scale = response.getFloat("scale");
            create(target, name, theme, scale == null ? 1.0f : scale, particles == null || particles);
        }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build());
        ActionButton forge = ActionButton.create(spriteLabel("item/amethyst_shard", "Forge Relic"),
                Component.empty(), 200, forgeAction);
        ActionButton cancel = ActionButton.create(spriteLabel("item/nether_star", "Cancel"), Component.empty(), 200,
                DialogAction.customClick((response, audience) -> { },
                        ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()));

        Dialog dialog = Dialog.create(factory -> {
            DialogRegistryEntry.Builder builder = factory.empty();
            builder.base(DialogBase.builder(Component.text("Forge a relic"))
                    .body(List.of(DialogBody.plainMessage(plugin instanceof Paper2026ShowcasePlugin showcase
                            ? showcase.sprites().itemSprite("item/diamond_sword").append(Component.text(" Choose a theme, name, size, and particle effect."))
                            : Component.text("Choose a theme, name, size, and particle effect."))))
                    .inputs(inputs).build())
                    .type(DialogType.confirmation(forge, cancel));
        });
        player.showDialog(dialog);
    }

    public void openForgeForm(Player player) {
        openForm(player);
    }

    private Component spriteLabel(String sprite, String title) {
        if (plugin instanceof Paper2026ShowcasePlugin showcase) {
            return showcase.sprites().itemSprite(sprite).append(Component.text(" ")).append(Component.text(title));
        }
        return Component.text(title);
    }

    private void create(Player player, String name, String theme, float scale, boolean particles) {
        DisplayStudioManager.PedestalTheme preset = switch (theme == null ? "amethyst" : theme.toLowerCase(Locale.ROOT)) {
            case "obsidian" -> DisplayStudioManager.PedestalTheme.OBSIDIAN_FORGE;
            case "prismarine" -> DisplayStudioManager.PedestalTheme.PRISMARINE_VAULT;
            case "solar" -> DisplayStudioManager.PedestalTheme.SOLAR_BEACON;
            default -> DisplayStudioManager.PedestalTheme.AMETHYST_CORE;
        };
        String clean = name == null || name.isBlank() ? "Custom Relic" : name;
        studio.spawnPedestal(player.getLocation(), player.getUniqueId(), preset,
                ShowcaseItemForge.createCustomRelic(clean, "Forged by " + player.getName(), Material.AMETHYST_SHARD),
                clean, scale, particles);
        player.getInventory().addItem(ShowcaseItemForge.createCustomRelic(
                clean, "Forged by " + player.getName(), Material.AMETHYST_SHARD));
    }
}
