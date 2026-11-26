# minecraft-mimiclib
A library to create minecraft plugins faster.

Built against the Spigot API 26.3 (Java 21). See [examples/](examples) for a full plugin.

## Setup

Call `LibMain.init` once, at the start of `onEnable()`:

```java
@Override
public void onEnable() {
    LibMain.init(this);
    new ExampleCommand().register();
}
```

If you shade the library into several plugins, relocate `me.mimic.lib` so each plugin gets its own copy.

## Commands

A `CommandGroup` is one command from `plugin.yml`. Its subcommands are routed, validated, tab-completed and documented for you.

```java
public class ShopCommand extends CommandGroup {
    public ShopCommand() {
        super("shop");

        newSubCommand("give")
                .description("Give coins to a player")
                .permission("shop.give")
                .aliases("pay")
                .param(CommandParameter.of("target", CommandParameter.Type.PLAYER))
                .param(new CommandParameter("amount", CommandParameter.Type.INT, 1))
                .handle((sender, args) -> {
                    int amount = args.getInt("amount");
                    if (amount <= 0)
                        throw new CommandError("§cThe amount must be positive.");
                    args.getPlayer("target").sendMessage("§aYou received " + amount + " coins.");
                });
    }
}
```

- **Types:** `STRING`, `INT`, `LONG`, `FLOAT`, `DOUBLE`, `BOOLEAN`, `PLAYER`, `WORLD`, plus `ParameterType.choice(...)`, `ParameterType.enumeration(SomeEnum.class)` and `ParameterType.of(parser)` for your own types.
- **Optional parameters:** give a default value (`new CommandParameter("amount", INT, 1)`) or call `.optional()`, which leaves the value `null`.
- **Greedy parameters:** `.greedy()` on the last parameter collects the rest of the line, for example a chat message.
- **Quoted strings:** `"two words"` counts as a single argument.
- **Tab completion:** completes subcommand names (hiding the ones the sender lacks permission for) and parameter values based on their type. To supply your own completions, use `.complete(...)`.
- **Errors:** throw `CommandError` inside a handler to send its message to the sender.
- **Messages:** every built-in message is a field of `CommandMessages`, so you can translate them.

## Menus

```java
new Menu()
        .title("Shop")
        .size(3)
        .border(new Item(Material.GRAY_STAINED_GLASS_PANE).name(" "))
        .set(1, 4, new Item(Material.EMERALD)
                .name("§aBuy")
                .glow()
                .click((player, menu) -> ItemClickResult.CLOSE_INVENTORY))
        .open(player);
```

Players can't take, drop, drag or shift-click items in or out of a menu. To allow it for a slot, return `false` from `onClick`. `ItemClickResult.CLOSE_INVENTORY` closes the menu on the next tick and `OPEN_INVENTORY` reopens it. A menu can be open for several players at once.

### Paginated menu

```java
new PaginatedMenu()
        .title("Players")
        .size(6)
        .content(heads)
        .open(player);
```

By default, content fills every row except the last, and the previous and next buttons sit in the bottom corners. To change this, use `contentSlots(...)`, `previousButton(slot, item)` and `nextButton(slot, item)`.

### Confirmation dialog

```java
new ConfirmMenu()
        .title("Delete your home?")
        .onConfirm(p -> deleteHome(p))
        .onCancel(p -> p.sendMessage("Cancelled"))
        .open(player);
```

### Text input (anvil)

```java
new TextMenu()
        .title("Name your pet")
        .text("Rex")
        .validate(text -> text.length() <= 16, "§cToo long")
        .onComplete((p, text) -> p.sendMessage("Your pet is now called " + text))
        .onCancel(p -> p.sendMessage("Cancelled"))
        .open(player);
```

The player types in the rename field and clicks the result item to confirm. While the text fails validation, the result slot shows the error message. Both callbacks run on the tick after the anvil closes, so you can safely open another menu from them.

## Configs

```java
public class MainConfig extends Config {
    public MainConfig() { super("config.yml"); }

    @Override
    public void initDefault() {
        set("max-homes", 3);
    }
}
```

`load()` creates the file the first time, adds any default keys missing from an existing file, and keeps your comments. If the file contains invalid YAML, `load()` logs the error, uses the defaults and leaves the file as it is.

## Text

`Text.color("&aHello")` translates `&` color codes.
