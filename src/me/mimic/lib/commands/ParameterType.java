package me.mimic.lib.commands;

import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public interface ParameterType {

    boolean isValid(String input);

    Object parse(String input);

    default List<String> complete(CommandSender sender, String input) {
        return List.of();
    }

    static ParameterType of(Function<String, Object> parser) {
        return of(parser, sender -> List.of());
    }

    static ParameterType of(Function<String, Object> parser, Function<CommandSender, List<String>> suggestions) {
        return new ParameterType() {
            @Override
            public boolean isValid(String input) {
                try {
                    return parser.apply(input) != null;
                } catch (RuntimeException e) {
                    return false;
                }
            }

            @Override
            public Object parse(String input) {
                return parser.apply(input);
            }

            @Override
            public List<String> complete(CommandSender sender, String input) {
                return suggestions.apply(sender);
            }
        };
    }

    static ParameterType choice(String... options) {
        List<String> choices = List.of(options);
        return of(input -> choices.stream().filter(choice -> choice.equalsIgnoreCase(input)).findFirst().orElse(null),
                sender -> choices);
    }

    static <E extends Enum<E>> ParameterType enumeration(Class<E> type) {
        List<String> names = Arrays.stream(type.getEnumConstants())
                .map(constant -> constant.name().toLowerCase(Locale.ROOT))
                .toList();
        return of(input -> Enum.valueOf(type, input.toUpperCase(Locale.ROOT)), sender -> names);
    }
}
