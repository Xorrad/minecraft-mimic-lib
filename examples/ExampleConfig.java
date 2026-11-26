package me.mimic.example.configs;

import me.mimic.lib.configs.Config;

public class ExampleConfig extends Config {

    public ExampleConfig() {
        super("example.yml");
    }

    @Override
    public void initDefault() {
        set("test", 1);
    }

}
