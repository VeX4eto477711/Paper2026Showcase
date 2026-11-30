package dev.vex.showcase.command;

import dev.vex.showcase.Paper2026ShowcasePlugin;
import dev.vex.showcase.display.DisplayStudioManager;
import dev.vex.showcase.items.ShowcaseItemForge;
import dev.vex.showcase.util.ShowcaseEntityTag;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class ShowcaseCommand implements BasicCommand {
    private final Paper2026ShowcasePlugin plugin;

    public ShowcaseCommand(Paper2026ShowcasePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        String subcommand = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        Player player = source.getExecutor() instanceof Player executor ? executor : null;

        switch (subcommand) {
            case "menu" -> {
                if (requirePlayer(sender, player)) plugin.dialogs().open(player);
            }
            case "dialog" -> {
                if (requirePlayer(sender, player)) plugin.dialogs().openForm(player);
            }
            case "worldui" -> {
                if (requirePlayer(sender, player)) plugin.worldUi().toggleSession(player);
            }
            case "sprites" -> {
                if (player != null) plugin.sprites().preview(player);
            }
            case "item" -> {
                if (player == null) return;
                player.getInventory().addItem(
                        ShowcaseItemForge.createRelicBlade(),
                        ShowcaseItemForge.createShowcaseCrown(),
                        ShowcaseItemForge.createQuantumOrb());
                player.sendMessage("Showcase items added.");
            }
            case "pedestal" -> {
                if (player == null) return;
                String title = args.length > 1
                        ? String.join(" ", Arrays.copyOfRange(args, 1, args.length))
                        : "Quantum Relic";
                plugin.studio().spawn(player.getLocation(), player.getUniqueId(),
                        DisplayStudioManager.PedestalTheme.AMETHYST_CORE,
                        ShowcaseItemForge.createQuantumOrb(), title);
            }
            case "clear" -> clear(sender, player, args);
            default -> sender.sendMessage("/showcase <menu|dialog|worldui|item|pedestal|sprites|clear [all]>");
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return List.of("menu", "dialog", "worldui", "item", "pedestal", "sprites", "clear");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("clear")) return List.of("all");
        return List.of();
    }

    private boolean requirePlayer(CommandSender sender, Player player) {
        if (player != null) return true;
        sender.sendMessage("Players only.");
        return false;
    }

    private void clear(CommandSender sender, Player player, String[] args) {
        if (args.length > 1 && args[1].equalsIgnoreCase("all")) {
            plugin.sprites().clearAll();
            ShowcaseEntityTag.clearAllImmediate();
            sender.sendMessage("All showcase entities and previews removed.");
            return;
        }
        if (player == null) return;

        plugin.sprites().clearPlayer(player);
        plugin.worldUi().closeSession(player);
        ShowcaseEntityTag.clearPlayerEntities(player.getUniqueId());
        sender.sendMessage("Showcase cleared.");
    }
}
