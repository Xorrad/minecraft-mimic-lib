package me.mimic.lib.commands;

public class CommandError extends RuntimeException {

    public CommandError(String message) {
        super(message, null, false, false);
    }
}
