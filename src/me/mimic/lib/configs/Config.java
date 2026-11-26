package me.mimic.lib.configs;

import me.mimic.lib.LibMain;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

public abstract class Config extends YamlConfiguration {
    protected File file;

    public Config(String fileName) {
        this.file = new File(LibMain.getInstance().getDataFolder(), fileName);
    }

    public void load() {
        this.options().copyDefaults(false);
        this.clearValues();
        this.initDefault();

        MemoryConfiguration defaults = new MemoryConfiguration();
        for (String key : this.getKeys(true)) {
            if (!this.isConfigurationSection(key))
                defaults.set(key, this.get(key));
        }
        this.clearValues();
        this.setDefaults(defaults);

        boolean exists = this.file.exists();
        try {
            if (exists)
                this.load(this.file);
        } catch (IOException | InvalidConfigurationException e) {
            LibMain.getInstance().getLogger().log(Level.SEVERE, "Could not load config " + this.getName() + ", using defaults", e);
            this.options().copyDefaults(true);
            return;
        }

        boolean missingDefaults = defaults.getKeys(true).stream()
                .anyMatch(key -> !defaults.isConfigurationSection(key) && !this.isSet(key));
        this.options().copyDefaults(true);
        if (!exists || missingDefaults)
            this.save();
    }

    public void save() {
        try {
            this.save(this.file);
        } catch (IOException e) {
            LibMain.getInstance().getLogger().log(Level.SEVERE, "Could not save config " + this.getName(), e);
        }
    }

    public String getName() {
        return this.file.getName();
    }

    private void clearValues() {
        for (String key : this.getKeys(false))
            this.set(key, null);
    }

    public abstract void initDefault();
}
