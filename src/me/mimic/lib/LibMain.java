package me.mimic.lib;

import me.mimic.lib.ui.UIListener;
import org.bukkit.plugin.java.JavaPlugin;

public class LibMain {
    public static JavaPlugin instance = null;

    public static void init(JavaPlugin plugin) {
        instance = plugin;
        UIListener.register(plugin);
    }

    public static JavaPlugin getInstance() {
        if (instance == null)
            throw new IllegalStateException("mimic-lib is not initialized, call LibMain.init(this) in your plugin's onEnable()");
        return instance;
    }
}
