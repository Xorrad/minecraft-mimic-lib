package me.mimic.lib.ui;

import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.view.AnvilView;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class TextMenu {

    private static final int INPUT_SLOT = 0;
    private static final int RESULT_SLOT = 2;
    private static final Map<UUID, Session> sessions = new HashMap<>();

    private String title;
    private String text;
    private Item item;
    private Predicate<String> validator;
    private String invalidMessage;
    private BiConsumer<Player, String> completeCallback;
    private Consumer<Player> cancelCallback;

    public TextMenu() {
        this.title = "Enter text";
        this.text = "";
        this.item = new Item(Material.PAPER);
        this.validator = text -> true;
        this.invalidMessage = "§cInvalid input";
        this.completeCallback = (player, text) -> {};
        this.cancelCallback = player -> {};
    }

    public TextMenu title(String title) {
        this.title = title;
        return this;
    }

    public TextMenu text(String text) {
        this.text = (text == null) ? "" : text;
        return this;
    }

    public TextMenu item(Item item) {
        this.item = item;
        return this;
    }

    public TextMenu validate(Predicate<String> validator, String invalidMessage) {
        this.validator = validator;
        this.invalidMessage = invalidMessage;
        return this;
    }

    public TextMenu onComplete(BiConsumer<Player, String> function) {
        this.completeCallback = function;
        return this;
    }

    public TextMenu onCancel(Consumer<Player> function) {
        this.cancelCallback = function;
        return this;
    }

    public void open(Player player) {
        if(UIListener.isShuttingDown())
            return;
        UIListener.ensureRegistered();
        // create(player, String) exists on both Spigot and Paper. The builder's title(...) doesn't:
        // Paper's only takes a text Component, so it fails on Paper servers with NoSuchMethodError.
        // An anvil made this way isn't tied to a block, so it doesn't close when the player walks away.
        AnvilView view = MenuType.ANVIL.create(player, this.title);
        player.openInventory(view);
        if(player.getOpenInventory() != view && !player.getOpenInventory().getTopInventory().equals(view.getTopInventory()))
            return;

        Item input = this.item.clone().name(this.text);
        Session session = new Session(this, view, input);
        sessions.put(player.getUniqueId(), session);
        view.getTopInventory().setItem(INPUT_SLOT, input);
    }

    static Session sessionOf(InventoryView view) {
        HumanEntity viewer = view.getPlayer();
        Session session = sessions.get(viewer.getUniqueId());
        if(session == null)
            return null;
        if(session.view == view || session.top.equals(view.getTopInventory()))
            return session;
        return null;
    }

    static final class Session {
        private final TextMenu input;
        private final AnvilView view;
        private final Inventory top;
        private final Item item;
        private boolean completed;

        private Session(TextMenu input, AnvilView view, Item item) {
            this.input = input;
            this.view = view;
            this.top = view.getTopInventory();
            this.item = item;
            this.completed = false;
        }

        private String currentText(InventoryView view) {
            String text = (view instanceof AnvilView anvil) ? anvil.getRenameText() : null;
            return (text == null) ? this.input.text : text;
        }

        private Item resultFor(String text) {
            if(this.input.validator.test(text))
                return this.item.clone().name(text);
            return this.item.clone().material(Material.BARRIER).name(this.input.invalidMessage);
        }

        void handlePrepare(PrepareAnvilEvent event) {
            AnvilView anvil = event.getView();
            anvil.setRepairCost(0);
            event.setResult(this.resultFor(this.currentText(anvil)));
        }

        void handleClick(InventoryClickEvent event) {
            event.setCancelled(true);
            if(!(event.getWhoClicked() instanceof Player player))
                return;
            player.updateInventory();
            if(this.completed || event.getRawSlot() != RESULT_SLOT)
                return;

            String text = this.currentText(event.getView());
            if(!this.input.validator.test(text))
                return;

            this.completed = true;
            UIListener.runLater(() -> {
                if(player.getOpenInventory().getTopInventory().equals(this.top))
                    player.closeInventory();
                this.input.completeCallback.accept(player, text);
            });
        }

        void handleClose(InventoryCloseEvent event) {
            event.getInventory().clear();
            HumanEntity viewer = event.getPlayer();
            sessions.remove(viewer.getUniqueId(), this);
            if(this.completed || !(viewer instanceof Player player))
                return;
            this.completed = true;
            UIListener.runLater(() -> {
                if(player.isOnline())
                    this.input.cancelCallback.accept(player);
            });
        }
    }
}
