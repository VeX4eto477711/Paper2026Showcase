package dev.vex.showcase.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public final class TextComponents {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private TextComponents() {
    }

    public static Component mm(String text) {
        return MINI_MESSAGE.deserialize(text);
    }

    public static String escape(String text) {
        return MINI_MESSAGE.escapeTags(text == null ? "" : text);
    }
}
