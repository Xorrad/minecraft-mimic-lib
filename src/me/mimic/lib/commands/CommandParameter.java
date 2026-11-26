package me.mimic.lib.commands;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Function;

public class CommandParameter {

    private final String label;
    private final ParameterType type;
    private final Object defaultValue;
    private boolean optional;
    private boolean greedy;

    public CommandParameter(String label, ParameterType type) {
        this(label, type, null);
    }

    public CommandParameter(String label, ParameterType type, Object defaultValue) {
        this.label = label;
        this.type = type;
        this.defaultValue = defaultValue;
        this.optional = false;
        this.greedy = false;
    }

    public static CommandParameter of(String label, ParameterType type) {
        return new CommandParameter(label, type);
    }

    public CommandParameter optional() {
        this.optional = true;
        return this;
    }

    public CommandParameter greedy() {
        this.greedy = true;
        return this;
    }

    public String getLabel() {
        return label;
    }

    public ParameterType getType() {
        return this.type;
    }

    public boolean hasDefault() {
        return this.defaultValue != null;
    }

    public Object getDefault() {
        return this.defaultValue;
    }

    public boolean isOptional() {
        return this.optional || this.hasDefault();
    }

    public boolean isGreedy() {
        return this.greedy;
    }

    public String getUsageLabel() {
        String text = this.greedy ? this.label + "..." : this.label;
        return this.isOptional() ? "[" + text + "]" : "<" + text + ">";
    }

    public enum Type implements ParameterType {

        STRING(str -> str, str -> true),
        INT(Integer::parseInt, str -> parses(Integer::parseInt, str)),
        LONG(Long::parseLong, str -> parses(Long::parseLong, str)),
        FLOAT(Float::parseFloat, str -> parses(Float::parseFloat, str) && Float.isFinite(Float.parseFloat(str))),
        DOUBLE(Double::parseDouble, str -> parses(Double::parseDouble, str) && Double.isFinite(Double.parseDouble(str))),
        BOOLEAN(Boolean::parseBoolean, str -> str.equalsIgnoreCase("true") || str.equalsIgnoreCase("false"),
                sender -> List.of("true", "false")),
        PLAYER(Bukkit::getPlayerExact, str -> Bukkit.getPlayerExact(str) != null, Type::visiblePlayers),
        WORLD(Bukkit::getWorld, str -> Bukkit.getWorld(str) != null,
                sender -> Bukkit.getWorlds().stream().map(World::getName).toList());

        public Function<String, Object> parse;
        public Function<String, Boolean> valid;
        public Function<CommandSender, List<String>> suggestions;

        Type(Function<String, Object> parse, Function<String, Boolean> valid) {
            this(parse, valid, sender -> List.of());
        }

        Type(Function<String, Object> parse, Function<String, Boolean> valid, Function<CommandSender, List<String>> suggestions) {
            this.parse = parse;
            this.valid = valid;
            this.suggestions = suggestions;
        }

        @Override
        public boolean isValid(String str) {
            return this.valid.apply(str);
        }

        @Override
        public Object parse(String str) {
            return this.parse.apply(str);
        }

        @Override
        public List<String> complete(CommandSender sender, String input) {
            return this.suggestions.apply(sender);
        }

        private static boolean parses(Function<String, ?> parser, String str) {
            try {
                parser.apply(str);
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        private static List<String> visiblePlayers(CommandSender sender) {
            return Bukkit.getOnlinePlayers().stream()
                    .filter(player -> !(sender instanceof Player viewer) || viewer.canSee(player))
                    .map(Player::getName)
                    .toList();
        }
    }
}
