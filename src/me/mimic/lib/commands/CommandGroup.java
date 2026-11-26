package me.mimic.lib.commands;

import me.mimic.lib.LibMain;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.*;

public class CommandGroup {

    private String name;
    private HashMap<String, Command> commands;
    private final HashMap<String, Command> aliases = new HashMap<>();

    public CommandGroup(String name) {
        this.name = name;
        this.commands = new HashMap<>();
        newDefaultCommand();
    }

    public String getName() {
        return name;
    }

    public String getUsage() {
        List<String> names = getCommandNames();
        if(names.isEmpty())
            return getDefaultCommand().getUsage();
        return "/" + this.name + " <" + String.join(",", names) + ">";
    }

    public void sendUsage(CommandSender sender) {
        List<Command> usable = this.commands.values().stream()
                .filter(cmd -> cmd.canUse(sender))
                .filter(cmd -> !cmd.getName().isEmpty() || cmd.hasExecutor())
                .sorted(Comparator.comparing(Command::getName))
                .toList();
        if(usable.isEmpty()) {
            sender.sendMessage(CommandMessages.noPermission);
            return;
        }
        sender.sendMessage(CommandMessages.usageHeader);
        for(Command cmd : usable)
            sender.sendMessage(String.format(CommandMessages.usageLine, cmd.getUsage(), cmd.getDescription()));
    }

    public void addCommand(Command command) {
        commands.put(command.getName(), command);
    }

    public Command newSubCommand(String name) {
        Command subCommand = new Command(this, name);
        commands.put(name, subCommand);
        return subCommand;
    }

    public Command newDefaultCommand() {
        return newSubCommand("");
    }

    void registerAlias(String alias, Command command) {
        aliases.put(alias, command);
    }

    public boolean hasCommand(String command) {
        return commands.containsKey(command) || aliases.containsKey(command);
    }

    public Command getCommand(String command) {
        Command found = commands.get(command);
        return (found != null) ? found : aliases.get(command);
    }

    public boolean hasDefaultCommand() {
        return commands.containsKey("");
    }

    public Command getDefaultCommand() {
        return commands.get("");
    }

    private boolean isSubCommand(String name) {
        return !name.isEmpty() && hasCommand(name);
    }

    private boolean acceptsArguments(Command command) {
        return command != null && command.hasExecutor() && command.hasParameters();
    }

    public Command getTargetCommand(String[] strings) {
        Command defaultCommand = getDefaultCommand();
        if(strings.length == 0)
            return (defaultCommand != null && defaultCommand.hasExecutor()) ? defaultCommand : null;
        if(isSubCommand(strings[0]))
            return getCommand(strings[0]);
        return acceptsArguments(defaultCommand) ? defaultCommand : null;
    }

    public String[] getTargetCommandParameters(String[] strings) {
        if(strings.length > 0 && isSubCommand(strings[0]))
            return Arrays.stream(strings).skip(1).toArray(String[]::new);
        return strings;
    }

    public List<String> getCommandNames() {
        return this.commands.values().stream()
                .map(cmd -> cmd.getName())
                .filter(cmd -> !cmd.isEmpty())
                .sorted()
                .toList();
    }

    public List<String> getCommandNames(CommandSender sender) {
        return this.commands.values().stream()
                .filter(cmd -> !cmd.getName().isEmpty() && cmd.canUse(sender))
                .map(cmd -> cmd.getName())
                .sorted()
                .toList();
    }

    public String[] parseStrings(String[] strings) {
        ArrayList<String> parameters = new ArrayList<>();

        boolean inQuote = false;
        StringBuilder quote = new StringBuilder();

        for (String s : strings) {
            if (inQuote) {
                quote.append(" ");
                if (s.endsWith("\"")) {
                    quote.append(s, 0, s.length() - 1);
                    parameters.add(quote.toString());
                    quote.setLength(0);
                    inQuote = false;
                } else {
                    quote.append(s);
                }
                continue;
            }

            if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
                parameters.add(s.substring(1, s.length() - 1));
            } else if (s.startsWith("\"")) {
                inQuote = true;
                quote.setLength(0);
                quote.append(s.substring(1));
            } else {
                parameters.add(s);
            }
        }

        if (inQuote) {
            parameters.add(quote.toString());
        }

        return parameters.toArray(new String[0]);
    }

    public void register() {
        PluginCommand command = LibMain.getInstance().getCommand(name);
        if(command == null)
            throw new IllegalStateException("Command '" + name + "' is not declared in plugin.yml");
        command.setExecutor(new Executor());
        command.setTabCompleter(new Completer());
    }

    private class Executor implements CommandExecutor {
        @Override
        public boolean onCommand(CommandSender sender, org.bukkit.command.Command cmd, String alias, String[] strings) {
            strings = parseStrings(strings);

            Command command = getTargetCommand(strings);
            if(command == null) {
                sendUsage(sender);
                return true;
            }
            String[] parameters = getTargetCommandParameters(strings);
            command.execute(sender, parameters);
            return true;
        }
    }

    private class Completer implements TabCompleter {
        @Override
        public List<String> onTabComplete(CommandSender sender, org.bukkit.command.Command cmd, String alias, String[] strings) {
            strings = parseStrings(strings);
            String current = (strings.length == 0) ? "" : strings[strings.length - 1];
            Command defaultCommand = getDefaultCommand();

            List<String> suggestions = new ArrayList<>();
            if(strings.length <= 1) {
                suggestions.addAll(getCommandNames(sender));
                if(acceptsArguments(defaultCommand))
                    suggestions.addAll(defaultCommand.complete(sender, strings));
            } else if(isSubCommand(strings[0])) {
                suggestions.addAll(getCommand(strings[0]).complete(sender, getTargetCommandParameters(strings)));
            } else if(acceptsArguments(defaultCommand)) {
                suggestions.addAll(defaultCommand.complete(sender, strings));
            }
            return StringUtil.copyPartialMatches(current, suggestions, new ArrayList<>());
        }
    }
}
