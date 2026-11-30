package dev.vex.showcase.display;

import dev.vex.showcase.util.ShowcaseEntityTag;
import dev.vex.showcase.util.TextComponents;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;

public final class DisplayStudioManager {
    public enum PedestalTheme {
        AMETHYST_CORE,
        OBSIDIAN_FORGE,
        PRISMARINE_VAULT,
        SOLAR_BEACON
    }

    private final Plugin plugin;

    public DisplayStudioManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public Entity spawnPedestal(Location base, UUID owner, PedestalTheme theme, ItemStack item, String title) {
        return spawn(base, owner, theme, item, title);
    }

    public Entity spawnPedestal(Location base, UUID owner, PedestalTheme theme, ItemStack item, String title,
                                float scale, boolean particles) {
        return spawn(base, owner, theme, item, title, scale, particles);
    }

    public Entity spawn(Location base, UUID owner, PedestalTheme theme, ItemStack item, String title) {
        return spawn(base, owner, theme, item, title, 1.0f, true);
    }

    public Entity spawn(Location base, UUID owner, PedestalTheme theme, ItemStack item, String title,
                        float scale, boolean orbitParticles) {
        World world = base.getWorld();
        if (world == null) return null;

        Material lowerBlock = switch (theme) {
            case AMETHYST_CORE -> Material.POLISHED_DEEPSLATE;
            case OBSIDIAN_FORGE -> Material.POLISHED_BLACKSTONE;
            case PRISMARINE_VAULT -> Material.PRISMARINE_BRICKS;
            case SOLAR_BEACON -> Material.SMOOTH_SANDSTONE;
        };
        Material upperBlock = switch (theme) {
            case AMETHYST_CORE -> Material.AMETHYST_BLOCK;
            case OBSIDIAN_FORGE -> Material.CRYING_OBSIDIAN;
            case PRISMARINE_VAULT -> Material.PRISMARINE;
            case SOLAR_BEACON -> Material.GLOWSTONE;
        };

        BlockDisplay centerpiece = ShowcaseEntityTag.tag(world.spawn(base, BlockDisplay.class, display -> {
            display.setBlock(lowerBlock.createBlockData());
            display.setTransformation(new Transformation(new Vector3f(-.5f, 0, -.5f), new Quaternionf(),
                    new Vector3f(1, .35f, 1), new Quaternionf()));
        }), owner);

        Location tierLocation = base.clone().add(0, .35, 0);
        ShowcaseEntityTag.tag(world.spawn(tierLocation, BlockDisplay.class, display -> {
            display.setBlock(upperBlock.createBlockData());
            display.setTransformation(new Transformation(new Vector3f(-.5f, 0, -.5f), new Quaternionf(),
                    new Vector3f(.72f, .28f, .72f), new Quaternionf()));
        }), owner);

        Location cardLocation = base.clone().add(0, 2.28, 0);
        ShowcaseEntityTag.tag(world.spawn(cardLocation, TextDisplay.class, display -> {
            display.text(TextComponents.mm("<gold><bold>" + TextComponents.escape(title)
                    + "</bold></gold><newline><gray>3D Display Studio</gray>"));
            display.setBillboard(Display.Billboard.CENTER);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
        }), owner);

        float itemScale = Math.max(.2f, Math.min(2.0f, scale));
        Location itemLocation = base.clone().add(0, 1.42, 0);
        ItemDisplay itemDisplay = ShowcaseEntityTag.tag(world.spawn(itemLocation, ItemDisplay.class, display -> {
            display.setItemStack(item);
            display.setBillboard(Display.Billboard.FIXED);
            display.setTransformation(new Transformation(new Vector3f(-.25f * itemScale, 0, -.25f * itemScale),
                    new Quaternionf(), new Vector3f(.5f * itemScale), new Quaternionf()));
        }), owner);

        // The entity scheduler keeps display and particle updates on the pedestal's Folia region.
        centerpiece.getScheduler().runAtFixedRate(plugin, task -> {
            if (!centerpiece.isValid()) {
                task.cancel();
                return;
            }
            float angle = (System.currentTimeMillis() % 60000L) / 60000f * (float) Math.PI * 2;
            itemDisplay.setRotation(angle * 57.2958f, 0);
            if (orbitParticles) {
                for (int i = 0; i < 8; i++) {
                    double particleAngle = angle + i * Math.PI / 4;
                    Location particleLocation = base.clone().add(Math.cos(particleAngle) * .8,
                            1.3 + Math.sin(particleAngle * 2) * .08, Math.sin(particleAngle) * .8);
                    world.spawnParticle(Particle.END_ROD, particleLocation, 1, 0, 0, 0, 0);
                }
            }
        }, null, 1L, 2L);

        return centerpiece;
    }
}
