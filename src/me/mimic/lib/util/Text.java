package me.mimic.lib.util;

import org.bukkit.ChatColor;

import java.util.List;

public final class Text {

    private Text() {}

    public static String color(String text) {
        return text == null ? null : ChatColor.translateAlternateColorCodes('&', text);
    }

    public static List<String> color(List<String> lines) {
        return lines.stream().map(Text::color).toList();
    }

    public static String strip(String text) {
        return ChatColor.stripColor(text);
    }
}
