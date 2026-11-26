package me.mimic.example.menus;

import me.mimic.lib.ui.ConfirmMenu;
import me.mimic.lib.ui.Item;
import me.mimic.lib.ui.ItemClickResult;
import me.mimic.lib.ui.Menu;
import me.mimic.lib.ui.PaginatedMenu;
import me.mimic.lib.ui.TextMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ExampleMenu {

    public static void open(Player player, String menu) {
        switch(menu) {
            case "pages" -> openPages(player);
            case "rename" -> openRename(player);
            case "confirm" -> openConfirm(player);
            default -> openSimple(player);
        }
    }

    private static void openSimple(Player player) {
        new Menu()
                .title("Test")
                .size(3)
                .border(new Item(Material.GRAY_STAINED_GLASS_PANE).name(" "))
                .set(1, 2, new Item(Material.IRON_SWORD).glow())
                .set(1, 4, new Item(Material.BOOK)
                        .amount(10)
                        .name("§aAccounts")
                        .lore("§eHello world")
                        .leftClick((p, menu) -> {
                            p.sendMessage("hello world");
                            return ItemClickResult.NO_RESULT;
                        })
                )
                .set(1, 6, new Item(Material.BARRIER)
                        .name("§cClose")
                        .click((p, menu) -> ItemClickResult.CLOSE_INVENTORY))
                .onClose(p -> p.sendMessage("§7Menu closed."))
                .open(player);
    }

    private static void openPages(Player player) {
        List<Item> blocks = new ArrayList<>();
        for(Material material : Material.values()) {
            if(material.name().startsWith("LEGACY_"))
                continue;
            if(material.isBlock() && material.isItem() && !material.isAir())
                blocks.add(new Item(material).click((p, menu) -> {
                    p.sendMessage("§aYou picked §f" + material.name());
                    return ItemClickResult.NO_RESULT;
                }));
        }

        new PaginatedMenu()
                .title("Blocks")
                .size(6)
                .content(blocks)
                .open(player);
    }

    private static void openRename(Player player) {
        new TextMenu()
                .title("Choose a nickname")
                .text(player.getName())
                .validate(text -> text.length() >= 3 && text.length() <= 16, "§c3 to 16 characters")
                .onComplete((p, text) -> p.sendMessage("§aNickname set to §f" + text))
                .onCancel(p -> p.sendMessage("§7Nickname unchanged."))
                .open(player);
    }

    private static void openConfirm(Player player) {
        new ConfirmMenu()
                .title("Clear your inventory?")
                .info(new Item(Material.CHEST).name("§eThis can't be undone"))
                .onConfirm(p -> {
                    p.getInventory().clear();
                    p.sendMessage("§aInventory cleared.");
                })
                .onCancel(p -> p.sendMessage("§7Cancelled."))
                .open(player);
    }
}
