package me.mimic.example.commands;

import me.mimic.example.menus.ExampleMenu;
import me.mimic.lib.commands.CommandError;
import me.mimic.lib.commands.CommandGroup;
import me.mimic.lib.commands.CommandParameter;
import me.mimic.lib.commands.ParameterType;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

public class ExampleCommand extends CommandGroup {

    public ExampleCommand() {
        super("example");

        newDefaultCommand().execute((sender, params) -> {
            sender.sendMessage("The default command for " + this.getName() + " has been executed.");
        });

        newSubCommand("test")
                .description("Prints a name and an amount")
                .playerOnly(true)
                .param(new CommandParameter("name", CommandParameter.Type.STRING))
                .param(new CommandParameter("amount", CommandParameter.Type.INT, 1))
                .handle((sender, args) -> {
                    sender.sendMessage("§aname: §f" + args.getString("name"));
                    sender.sendMessage("§aamount: §f" + args.getInt("amount"));
                });

        newSubCommand("msg")
                .description("Sends a private message")
                .aliases("tell", "whisper")
                .permission("example.msg")
                .param(CommandParameter.of("target", CommandParameter.Type.PLAYER))
                .param(CommandParameter.of("message", CommandParameter.Type.STRING).greedy())
                .handle((sender, args) -> {
                    Player target = args.getPlayer("target");
                    if(target == sender)
                        throw new CommandError("§cYou can't message yourself.");
                    target.sendMessage("§7[" + sender.getName() + " -> you] §f" + args.getString("message"));
                });

        newSubCommand("gamemode")
                .description("Changes your game mode")
                .playerOnly(true)
                .param(CommandParameter.of("mode", ParameterType.enumeration(GameMode.class)))
                .handle((sender, args) -> ((Player) sender).setGameMode(args.get("mode", GameMode.class)));

        newSubCommand("gui")
                .description("Opens the example menus")
                .playerOnly(true)
                .param(CommandParameter.of("menu", ParameterType.choice("simple", "pages", "rename", "confirm")).optional())
                .handle((sender, args) -> ExampleMenu.open((Player) sender, args.getOrDefault("menu", "simple")));
    }
}
