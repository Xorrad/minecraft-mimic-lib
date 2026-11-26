package me.mimic.lib.ui;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

public class ConfirmMenu {

    private String title;
    private Item confirmItem;
    private Item cancelItem;
    private Item infoItem;
    private Consumer<Player> confirmCallback;
    private Consumer<Player> cancelCallback;

    public ConfirmMenu() {
        this.title = "Are you sure?";
        this.confirmItem = new Item(Material.LIME_WOOL).name("§aConfirm");
        this.cancelItem = new Item(Material.RED_WOOL).name("§cCancel");
        this.infoItem = null;
        this.confirmCallback = player -> {};
        this.cancelCallback = player -> {};
    }

    public ConfirmMenu title(String title) {
        this.title = title;
        return this;
    }

    public ConfirmMenu confirmItem(Item item) {
        this.confirmItem = item;
        return this;
    }

    public ConfirmMenu cancelItem(Item item) {
        this.cancelItem = item;
        return this;
    }

    public ConfirmMenu info(Item item) {
        this.infoItem = item;
        return this;
    }

    public ConfirmMenu onConfirm(Consumer<Player> function) {
        this.confirmCallback = function;
        return this;
    }

    public ConfirmMenu onCancel(Consumer<Player> function) {
        this.cancelCallback = function;
        return this;
    }

    public Menu open(Player player) {
        boolean[] answered = {false};
        Menu menu = new Menu().size(3).title(this.title);
        menu.set(11, this.confirmItem.clone().click((p, m) -> this.answer(answered, p, this.confirmCallback)));
        menu.set(15, this.cancelItem.clone().click((p, m) -> this.answer(answered, p, this.cancelCallback)));
        if(this.infoItem != null)
            menu.set(13, this.infoItem.clone());
        menu.onClose(p -> {
            if(answered[0])
                return;
            answered[0] = true;
            UIListener.runLater(() -> this.cancelCallback.accept(p));
        });
        menu.open(player);
        return menu;
    }

    private ItemClickResult answer(boolean[] answered, Player player, Consumer<Player> callback) {
        if(answered[0])
            return ItemClickResult.NO_RESULT;
        answered[0] = true;
        UIListener.runLater(() -> callback.accept(player));
        return ItemClickResult.CLOSE_INVENTORY;
    }
}
