package dev.vex.showcase.worldui;

public enum WorldUiCategory {
    ALL("All"),
    THREE_D_VFX("3D & VFX"),
    ITEMS("Items"),
    DIALOGS_UI("Dialogs & UI");

    private final String label;

    WorldUiCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
