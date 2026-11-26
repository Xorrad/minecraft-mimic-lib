package me.mimic.lib.ui;

import me.mimic.lib.util.TriFunction;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public class Menu implements InventoryHolder {

    private int size;
    private String title;
    private final HashMap<Integer, Item> items;
    private Consumer<Player> openCallback;
    private Consumer<Player> closeCallback;
    private TriFunction<Player, Item, InventoryClickEvent, Boolean> clickCallback;
    private boolean isClosed;
    private final Set<UUID> silentlyClosing;
    private final Set<UUID> reopening;

    private Inventory inventory;
    private String inventoryTitle;

    public Menu() {
        this.size = 9*5;
        this.title = "";
        this.items = new HashMap<>();
        this.openCallback = (player) -> {};
        this.closeCallback = (player) -> {};
        this.clickCallback = (player, item, event) -> true;
        this.isClosed = false;
        this.silentlyClosing = new HashSet<>();
        this.reopening = new HashSet<>();
    }

    public static int slot(int row, int column) {
        return row * 9 + column;
    }

    public Menu size(int rows) {
        if(rows < 1 || rows > 6)
            throw new IllegalArgumentException("A menu must have between 1 and 6 rows, got " + rows);
        this.size = rows * 9;
        if(this.inventory != null && this.inventory.getSize() != this.size)
            this.create();
        return this;
    }

    public Menu title(String title) {
        this.title = title;
        if(this.inventory != null) {
            for(HumanEntity viewer : this.inventory.getViewers())
                viewer.getOpenInventory().setTitle(title);
        }
        return this;
    }

    public int getSize() {
        return this.size;
    }

    public int getRows() {
        return this.size / 9;
    }

    public String getTitle() {
        return this.title;
    }

    public Menu set(int index, Item item) {
        this.items.put(index, item);
        if(this.inventory != null && index >= 0 && index < this.inventory.getSize())
            this.inventory.setItem(index, item);
        return this;
    }

    public Menu set(int row, int column, Item item) {
        return this.set(slot(row, column), item);
    }

    public Menu remove(int index) {
        this.items.remove(index);
        if(this.inventory != null && index >= 0 && index < this.inventory.getSize())
            this.inventory.setItem(index, null);
        return this;
    }

    public Menu clear() {
        this.items.clear();
        if(this.inventory != null)
            this.inventory.clear();
        return this;
    }

    public Menu add(Item item) {
        int remaining = item.getAmount();
        for(int i = 0; i < this.size && remaining > 0; i++) {
            if(this.items.containsKey(i) && this.items.get(i).isSimilar(item))
                remaining = this.stack(i, remaining);
        }
        for(int i = 0; i < this.size && remaining > 0; i++) {
            if(this.items.containsKey(i))
                continue;
            int amount = Math.min(remaining, Math.max(1, item.getMaxStackSize()));
            Item copy = item.clone();
            copy.setAmount(amount);
            this.set(i, copy);
            remaining -= amount;
        }
        return this;
    }

    public Menu fill(Item item) {
        for(int i = 0; i < this.size; i++) {
            if(!this.items.containsKey(i))
                this.set(i, item.clone());
        }
        return this;
    }

    public Menu border(Item item) {
        int rows = this.getRows();
        for(int i = 0; i < this.size; i++) {
            int row = i / 9;
            int column = i % 9;
            if(row == 0 || row == rows - 1 || column == 0 || column == 8)
                this.set(i, item.clone());
        }
        return this;
    }

    public Item get(int index) {
        return this.items.getOrDefault(index, new Item().material(Material.AIR));
    }

    Item itemAt(int index) {
        return this.items.get(index);
    }

    public void setClosed(boolean closed) {
        isClosed = closed;
    }

    public Menu onOpen(Consumer<Player> function) {
        this.openCallback = function;
        return this;
    }

    public Menu onClose(Consumer<Player> function) {
        this.closeCallback = function;
        return this;
    }

    public Menu onClick(TriFunction<Player, Item, InventoryClickEvent, Boolean> function) {
        this.clickCallback = function;
        return this;
    }

    public Menu create() {
        UIListener.ensureRegistered();
        Inventory previous = this.inventory;
        this.inventory = Bukkit.createInventory(this, this.size, this.title);
        this.inventoryTitle = this.title;
        this.items.forEach((index, item) -> {
            if(index >= 0 && index < this.size)
                this.inventory.setItem(index, item);
        });
        if(previous != null) {
            for(HumanEntity viewer : new ArrayList<>(previous.getViewers())) {
                this.reopening.add(viewer.getUniqueId());
                viewer.openInventory(this.inventory);
            }
        }
        return this;
    }

    public void refresh() {
        if(this.inventory == null)
            return;
        this.inventory.clear();
        this.items.forEach((index, item) -> {
            if(index >= 0 && index < this.inventory.getSize())
                this.inventory.setItem(index, item);
        });
    }

    public void open(Player player) {
        if(UIListener.isShuttingDown())
            return;
        if(this.inventory == null) this.create();
        if(this.isViewing(player))
            this.reopening.add(player.getUniqueId());
        InventoryView view = player.openInventory(this.inventory);
        if(view != null && view.getTopInventory().equals(this.inventory) && !this.title.equals(this.inventoryTitle))
            view.setTitle(this.title);
    }

    public void close() {
        if(this.inventory == null)
            return;
        for(HumanEntity viewer : new ArrayList<>(this.inventory.getViewers()))
            viewer.closeInventory();
    }

    public void destroy() {
        if(this.inventory != null) {
            for(HumanEntity viewer : new ArrayList<>(this.inventory.getViewers())) {
                this.silentlyClosing.add(viewer.getUniqueId());
                viewer.closeInventory();
            }
        }
        this.release();
    }

    public List<Player> getViewers() {
        if(this.inventory == null)
            return List.of();
        return this.inventory.getViewers().stream()
                .filter(viewer -> viewer instanceof Player)
                .map(viewer -> (Player) viewer)
                .toList();
    }

    @Override
    public Inventory getInventory() {
        if(this.inventory == null)
            this.create();
        return this.inventory;
    }

    public int stack(int index, Item item) {
        return this.stack(index, item.getAmount());
    }

    private int stack(int index, int amount) {
        Item existing = this.items.get(index);
        int added = Math.min(amount, Math.max(0, existing.getMaxStackSize() - existing.getAmount()));
        existing.setAmount(existing.getAmount() + added);
        if(this.inventory != null)
            this.inventory.setItem(index, existing);
        return amount - added;
    }

    public boolean isViewing(Player player) {
        return this.inventory != null && player.getOpenInventory().getTopInventory().equals(this.inventory);
    }

    private void release() {
        this.inventory = null;
        this.silentlyClosing.clear();
        this.reopening.clear();
    }

    void handleOpen(InventoryOpenEvent event) {
        if(event.getPlayer() instanceof Player player)
            this.openCallback.accept(player);
    }

    void handleClose(InventoryCloseEvent event) {
        if(!(event.getPlayer() instanceof Player player))
            return;
        UUID uuid = player.getUniqueId();
        if(this.reopening.remove(uuid))
            return;

        boolean silent = this.silentlyClosing.remove(uuid) || this.isClosed;
        this.isClosed = false;
        if(!silent)
            this.closeCallback.accept(player);

        if(!event.getInventory().equals(this.inventory))
            return;
        boolean othersViewing = event.getInventory().getViewers().stream()
                .anyMatch(viewer -> !viewer.getUniqueId().equals(uuid));
        if(!othersViewing)
            this.release();
    }

    void handleDrag(InventoryDragEvent event) {
        int topSize = event.getView().getTopInventory().getSize();
        if(event.getRawSlots().stream().anyMatch(slot -> slot < topSize))
            event.setCancelled(true);
    }

    void handleClick(InventoryClickEvent event) {
        if(event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
            InventoryAction action = event.getAction();
            if(action == InventoryAction.MOVE_TO_OTHER_INVENTORY || action == InventoryAction.COLLECT_TO_CURSOR)
                event.setCancelled(true);
            return;
        }
        if(!(event.getWhoClicked() instanceof Player player))
            return;

        Item item = null;
        if(event.getCurrentItem() == null) item = new Item();
        else if(this.items.containsKey(event.getSlot())) item = this.items.get(event.getSlot());
        else item = Item.fromItemStack(event.getCurrentItem());

        boolean cancelled = this.clickCallback.apply(player, item, event) || event.isCancelled();

        if(cancelled) {
            event.setCancelled(true);
            player.updateInventory();
        }

        ItemClickResult result = item.applyClick(player, this, event.getClick());
        if(result == ItemClickResult.CLOSE_INVENTORY) {
            UUID uuid = player.getUniqueId();
            this.silentlyClosing.add(uuid);
            UIListener.runLater(() -> {
                if(this.isViewing(player))
                    player.closeInventory();
                else
                    this.silentlyClosing.remove(uuid);
            });
        } else if(result == ItemClickResult.OPEN_INVENTORY) {
            UIListener.runLater(() -> {
                if(player.isOnline())
                    this.open(player);
            });
        }
    }
}
