package dev.vex.showcase.worldui;

public enum WorldUiTab {
    OVERVIEW("Overview"),
    DEMOS("3D Demos"),
    SPRITES("Sprites"),
    ITEM_FORGE("Item Forge");

    private final String label;

    WorldUiTab(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
