package me.mimic.lib.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

public class Command {

    private CommandGroup group;
    private String name;
    private String description;
    private String permission;
    private boolean playerOnly;
    private final List<String> aliases;
    private ArrayList<CommandParameter> parameters;
    private BiConsumer<CommandSender, Object[]> function;
    private BiFunction<CommandSender, String[], List<String>> completionFunction;
    private boolean hasExecutor;
    private boolean hasCompleter;

    public Command(CommandGroup group, String name) {
        this.group = group;
        this.name = name;
        this.description = "";
        this.permission = null;
        this.aliases = new ArrayList<>();
        this.parameters = new ArrayList<>();
        this.playerOnly = false;
        this.function = (sender, objects) -> {};
        this.completionFunction = (sender, strings) -> { return Collections.<String>emptyList(); };
        this.hasExecutor = false;
        this.hasCompleter = false;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPermission() {
        return permission;
    }

    public List<String> getAliases() {
        return Collections.unmodifiableList(this.aliases);
    }

    public List<CommandParameter> getParameters() {
        return Collections.unmodifiableList(this.parameters);
    }

    public boolean isPlayerOnly() {
        return playerOnly;
    }

    public String getUsage() {
        StringBuilder usage = new StringBuilder("/").append(group.getName());
        if(!this.name.isEmpty())
            usage.append(' ').append(this.name);
        for(CommandParameter param : this.parameters)
            usage.append(' ').append(param.getUsageLabel());
        return usage.toString();
    }

    public boolean hasExecutor() {
        return this.hasExecutor;
    }

    public boolean hasParameters() {
        return !this.parameters.isEmpty();
    }

    public boolean canUse(CommandSender sender) {
        return this.permission == null || sender.hasPermission(this.permission);
    }

    private boolean hasGreedyTail() {
        return !this.parameters.isEmpty() && this.parameters.get(this.parameters.size() - 1).isGreedy();
    }

    public boolean execute(CommandSender sender, String[] strings) {
        if(!this.canUse(sender)) {
            sender.sendMessage(CommandMessages.noPermission);
            return false;
        }
        if(!(sender instanceof Player) && this.playerOnly) {
            sender.sendMessage(CommandMessages.playerOnly);
            return false;
        }
        if(strings.length > this.parameters.size() && !this.hasGreedyTail()) {
            sender.sendMessage(String.format(CommandMessages.invalidSyntax, getUsage()));
            return false;
        }

        Object[] objects = new Object[this.parameters.size()];
        for(int i = 0; i < this.parameters.size(); i++) {
            CommandParameter param = this.parameters.get(i);
            if(i >= strings.length) {
                if(!param.isOptional()) {
                    sender.sendMessage(String.format(CommandMessages.invalidSyntax, getUsage()));
                    return false;
                }
                objects[i] = param.getDefault();
                continue;
            }
            String input = param.isGreedy() ? String.join(" ", Arrays.copyOfRange(strings, i, strings.length)) : strings[i];
            if(!param.getType().isValid(input)) {
                sender.sendMessage(String.format(CommandMessages.invalidParameter, param.getLabel()));
                return false;
            }
            objects[i] = param.getType().parse(input);
        }

        try {
            this.function.accept(sender, objects);
        } catch (CommandError error) {
            sender.sendMessage(error.getMessage());
            return false;
        }
        return true;
    }

    public List<String> complete(CommandSender sender, String[] strings) {
        if(!this.canUse(sender))
            return Collections.<String>emptyList();
        if(this.hasCompleter) {
            List<String> completions = this.completionFunction.apply(sender, strings);
            return (completions == null) ? Collections.<String>emptyList() : completions;
        }
        if(strings.length == 0 || this.parameters.isEmpty())
            return Collections.<String>emptyList();

        int index = strings.length - 1;
        CommandParameter param = null;
        if(index < this.parameters.size())
            param = this.parameters.get(index);
        else if(this.hasGreedyTail())
            param = this.parameters.get(this.parameters.size() - 1);
        if(param == null)
            return Collections.<String>emptyList();

        List<String> completions = param.getType().complete(sender, strings[index]);
        return (completions == null) ? Collections.<String>emptyList() : completions;
    }

    public Command description(String description) {
        this.description = description;
        return this;
    }

    public Command permission(String permission) {
        this.permission = permission;
        return this;
    }

    public Command aliases(String... aliases) {
        for(String alias : aliases) {
            this.aliases.add(alias);
            this.group.registerAlias(alias, this);
        }
        return this;
    }

    public Command playerOnly(boolean playerOnly) {
        this.playerOnly = playerOnly;
        return this;
    }

    public Command param(CommandParameter parameter) {
        if(this.hasGreedyTail())
            throw new IllegalStateException("A greedy parameter must be the last parameter of " + getUsage());
        this.parameters.add(parameter);
        return this;
    }

    public Command execute(BiConsumer<CommandSender, Object[]> function) {
        this.function = function;
        this.hasExecutor = true;
        return this;
    }

    public Command handle(BiConsumer<CommandSender, Arguments> handler) {
        return this.execute((sender, objects) -> handler.accept(sender, new Arguments(this.parameters, objects)));
    }

    public Command complete(BiFunction<CommandSender, String[], List<String>> function) {
        this.completionFunction = function;
        this.hasCompleter = true;
        return this;
    }
}
