package dev.vex.showcase.items;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import io.papermc.paper.datacomponent.item.UseCooldown;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemRarity;

import java.util.List;

public final class ShowcaseItemForge {
    private ShowcaseItemForge() {
    }

    private static ItemStack build(Material material, Component name, List<Component> lore, int maxStackSize,
                                   boolean unbreakable) {
        ItemStack item = new ItemStack(material);
        item.setData(DataComponentTypes.ITEM_NAME, name);
        item.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
        item.setData(DataComponentTypes.MAX_STACK_SIZE, maxStackSize);
        if (unbreakable) item.setData(DataComponentTypes.UNBREAKABLE);
        else item.unsetData(DataComponentTypes.UNBREAKABLE);
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        item.setData(DataComponentTypes.RARITY, ItemRarity.EPIC);
        if (material == Material.NETHERITE_SWORD) {
            item.setData(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(.8f));
        }
        return item;
    }

    public static ItemStack createRelicBlade() {
        ItemStack item = build(Material.NETHERITE_SWORD,
                Component.text("2026 Relic Blade", NamedTextColor.LIGHT_PURPLE),
                List.of(Component.text("A blade from the showcase era.", NamedTextColor.GRAY)), 1, true);
        item.addUnsafeEnchantment(Enchantment.SHARPNESS, 7);
        return item;
    }

    public static ItemStack createShowcaseCrown() {
        return build(Material.GOLDEN_HELMET, Component.text("Showcase Crown", NamedTextColor.GOLD),
                List.of(Component.text("A royal display piece.", NamedTextColor.YELLOW)), 1, true);
    }

    public static ItemStack createQuantumOrb() {
        return build(Material.AMETHYST_SHARD, Component.text("Quantum Resonance Orb", NamedTextColor.AQUA),
                List.of(Component.text("Resonates between states.", NamedTextColor.GRAY)), 16, false);
    }

    public static ItemStack createPlayerHead(PlayerProfile profile) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile(profile));
        return head;
    }

    public static ItemStack createCustomRelic(String name, String description, Material material) {
        Component displayName = Component.text(name == null || name.isBlank() ? "Custom Relic" : name);
        String loreText = description == null ? "" : description;
        return build(material, displayName, List.of(Component.text(loreText, NamedTextColor.GRAY)), 1, true);
    }

    public static void giveShowcaseKit(Player player) {
        player.getInventory().addItem(createRelicBlade(), createShowcaseCrown(), createQuantumOrb());
    }
}
