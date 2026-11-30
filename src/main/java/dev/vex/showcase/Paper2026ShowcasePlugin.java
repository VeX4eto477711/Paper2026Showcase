package dev.vex.showcase;

import dev.vex.showcase.command.ShowcaseCommand;
import dev.vex.showcase.dialog.DialogHubService;
import dev.vex.showcase.display.DisplayStudioManager;
import dev.vex.showcase.sprites.SpriteShowcaseService;
import dev.vex.showcase.util.ShowcaseEntityTag;
import dev.vex.showcase.worldui.WorldUiListener;
import dev.vex.showcase.worldui.WorldUiManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

public final class Paper2026ShowcasePlugin extends JavaPlugin {
    private DisplayStudioManager studio;
    private DialogHubService dialogs;
    private SpriteShowcaseService sprites;
    private WorldUiManager worldUi;

    @Override
    public void onEnable() {
        ShowcaseEntityTag.initialize(this);
        studio = new DisplayStudioManager(this);
        dialogs = new DialogHubService(this, studio);
        sprites = new SpriteShowcaseService(this);
        worldUi = new WorldUiManager(this);

        getServer().getPluginManager().registerEvents(new WorldUiListener(worldUi, sprites), this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,
                event -> event.registrar().register("showcase", new ShowcaseCommand(this)));
    }

    @Override
    public void onDisable() {
        if (sprites != null) sprites.clearAll();
        ShowcaseEntityTag.clearAllImmediate();
        if (worldUi != null) worldUi.closeAll();
    }

    public DisplayStudioManager studio() {
        return studio;
    }

    public DialogHubService dialogs() {
        return dialogs;
    }

    public SpriteShowcaseService sprites() {
        return sprites;
    }

    public WorldUiManager worldUi() {
        return worldUi;
    }
}
