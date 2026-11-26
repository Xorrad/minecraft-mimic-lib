package me.mimic.lib.ui;

import me.mimic.lib.util.TriFunction;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.IntStream;

public class PaginatedMenu extends Menu {

    private final List<Item> content;
    private final Map<Integer, Item> rendered;
    private final Map<Integer, Item> covered;
    private int[] contentSlots;
    private Item previousButton;
    private Item nextButton;
    private int previousSlot;
    private int nextSlot;
    private int page;

    public PaginatedMenu() {
        super();
        this.content = new ArrayList<>();
        this.rendered = new HashMap<>();
        this.covered = new HashMap<>();
        this.contentSlots = null;
        this.previousSlot = -1;
        this.nextSlot = -1;
        this.page = 0;
        this.previousButton(new Item(Material.ARROW).name("§ePrevious page"));
        this.nextButton(new Item(Material.ARROW).name("§eNext page"));
    }

    @Override
    public PaginatedMenu size(int rows) {
        super.size(rows);
        return this;
    }

    @Override
    public PaginatedMenu title(String title) {
        super.title(title);
        return this;
    }

    @Override
    public PaginatedMenu onOpen(Consumer<Player> function) {
        super.onOpen(function);
        return this;
    }

    @Override
    public PaginatedMenu onClose(Consumer<Player> function) {
        super.onClose(function);
        return this;
    }

    @Override
    public PaginatedMenu onClick(TriFunction<Player, Item, InventoryClickEvent, Boolean> function) {
        super.onClick(function);
        return this;
    }

    public PaginatedMenu content(Collection<? extends Item> items) {
        this.content.clear();
        this.content.addAll(items);
        this.render();
        return this;
    }

    public PaginatedMenu addContent(Item... items) {
        this.content.addAll(Arrays.asList(items));
        this.render();
        return this;
    }

    public PaginatedMenu contentSlots(int... slots) {
        this.contentSlots = slots.clone();
        this.render();
        return this;
    }

    public PaginatedMenu previousButton(Item item) {
        return this.previousButton(this.previousSlot, item);
    }

    public PaginatedMenu previousButton(int slot, Item item) {
        this.previousSlot = slot;
        this.previousButton = item.clone().click((player, menu) -> {
            this.previousPage();
            return ItemClickResult.NO_RESULT;
        });
        this.render();
        return this;
    }

    public PaginatedMenu nextButton(Item item) {
        return this.nextButton(this.nextSlot, item);
    }

    public PaginatedMenu nextButton(int slot, Item item) {
        this.nextSlot = slot;
        this.nextButton = item.clone().click((player, menu) -> {
            this.nextPage();
            return ItemClickResult.NO_RESULT;
        });
        this.render();
        return this;
    }

    public int getPage() {
        return this.page;
    }

    public int getPageCount() {
        int perPage = this.resolveContentSlots().length;
        if(perPage == 0)
            return 1;
        return Math.max(1, (this.content.size() + perPage - 1) / perPage);
    }

    public List<Item> getContent() {
        return List.copyOf(this.content);
    }

    public PaginatedMenu page(int page) {
        this.page = page;
        this.render();
        return this;
    }

    public void nextPage() {
        this.page(this.page + 1);
    }

    public void previousPage() {
        this.page(this.page - 1);
    }

    @Override
    public Menu create() {
        this.render();
        return super.create();
    }

    private int[] resolveContentSlots() {
        if(this.contentSlots != null)
            return this.contentSlots;
        int size = this.getSize();
        if(size == 9)
            return IntStream.rangeClosed(1, 7).toArray();
        return IntStream.range(0, size - 9).toArray();
    }

    private int resolvePreviousSlot() {
        return (this.previousSlot >= 0) ? this.previousSlot : this.getSize() - 9;
    }

    private int resolveNextSlot() {
        return (this.nextSlot >= 0) ? this.nextSlot : this.getSize() - 1;
    }

    private void place(int slot, Item item) {
        if(!this.rendered.containsKey(slot)) {
            Item underneath = this.itemAt(slot);
            if(underneath != null)
                this.covered.put(slot, underneath);
        }
        this.rendered.put(slot, item);
        this.set(slot, item);
    }

    private void render() {
        if(this.content == null || this.rendered == null)
            return;
        this.rendered.forEach((slot, placed) -> {
            if(this.itemAt(slot) != placed)
                return;
            Item underneath = this.covered.get(slot);
            if(underneath != null)
                this.set(slot, underneath);
            else
                this.remove(slot);
        });
        this.rendered.clear();
        this.covered.clear();

        int[] slots = this.resolveContentSlots();
        this.page = Math.max(0, Math.min(this.page, this.getPageCount() - 1));

        for(int i = 0; i < slots.length; i++) {
            int index = this.page * slots.length + i;
            if(index < this.content.size())
                this.place(slots[i], this.content.get(index));
        }

        if(this.page > 0 && this.previousButton != null)
            this.place(this.resolvePreviousSlot(), this.previousButton);
        if(this.page < this.getPageCount() - 1 && this.nextButton != null)
            this.place(this.resolveNextSlot(), this.nextButton);
    }
}
