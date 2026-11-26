package me.mimic.lib.commands;

import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Arguments {

    private final Map<String, Object> values;
    private final Object[] raw;

    Arguments(List<CommandParameter> parameters, Object[] raw) {
        this.values = new LinkedHashMap<>();
        this.raw = raw;
        for (int i = 0; i < parameters.size() && i < raw.length; i++)
            this.values.put(parameters.get(i).getLabel(), raw[i]);
    }

    public boolean has(String label) {
        return this.values.get(label) != null;
    }

    public Object get(String label) {
        return this.values.get(label);
    }

    public <T> T get(String label, Class<T> type) {
        Object value = this.values.get(label);
        return value == null ? null : type.cast(value);
    }

    @SuppressWarnings("unchecked")
    public <T> T getOrDefault(String label, T fallback) {
        Object value = this.values.get(label);
        return value == null ? fallback : (T) value;
    }

    public String getString(String label) {
        Object value = this.values.get(label);
        return value == null ? null : value.toString();
    }

    public int getInt(String label) {
        return this.number(label).intValue();
    }

    public long getLong(String label) {
        return this.number(label).longValue();
    }

    public float getFloat(String label) {
        return this.number(label).floatValue();
    }

    public double getDouble(String label) {
        return this.number(label).doubleValue();
    }

    public boolean getBoolean(String label) {
        return (Boolean) this.require(label);
    }

    public Player getPlayer(String label) {
        return this.get(label, Player.class);
    }

    public World getWorld(String label) {
        return this.get(label, World.class);
    }

    public Object[] toArray() {
        return this.raw.clone();
    }

    public int size() {
        return this.raw.length;
    }

    private Number number(String label) {
        return (Number) this.require(label);
    }

    private Object require(String label) {
        Object value = this.values.get(label);
        if (value == null)
            throw new IllegalArgumentException("No value for argument '" + label + "'");
        return value;
    }
}
