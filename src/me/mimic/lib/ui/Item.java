package me.mimic.lib.ui;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

public class Item extends ItemStack {

    private BiFunction<Player, Menu, ItemClickResult> leftClickCallback;
    private BiFunction<Player, Menu, ItemClickResult> rightClickCallback;
    private List<Consumer<ItemMeta>> pendingMeta;

    public Item() {
        this(Material.AIR);
    }

    public Item(Material material) {
        this(material, 1);
    }

    public Item(Material material, int amount) {
        super(material, amount);
        this.leftClickCallback = (player, menu) -> { return ItemClickResult.NO_RESULT; };
        this.rightClickCallback = (player, menu) -> { return ItemClickResult.NO_RESULT; };
        this.pendingMeta = new ArrayList<>();
    }

    public static Item of(Material material) {
        return new Item(material);
    }

    @Override
    public void setType(Material type) {
        super.setType(type);
        this.applyPendingMeta();
    }

    public Item material(Material material) {
        this.setType(material);
        return this;
    }

    public Item amount(int amount) {
        this.setAmount(amount);
        return this;
    }

    public Item name(String name) {
        return this.editMeta(meta -> meta.setDisplayName(name));
    }

    public Item lore(List<String> lines) {
        return this.editMeta(meta -> meta.setLore(lines));
    }

    public Item lore(String... lines) {
        return this.lore(Arrays.stream(lines).toList());
    }

    public Item addLore(String... lines) {
        return this.editMeta(meta -> {
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.addAll(Arrays.asList(lines));
            meta.setLore(lore);
        });
    }

    public Item durability(int durability) {
        return this.editMeta(meta -> {
            if(meta instanceof Damageable damageable)
                damageable.setDamage(durability);
        });
    }

    public Item enchant(Enchantment enchantment, int level) {
        return this.editMeta(meta -> meta.addEnchant(enchantment, level, true));
    }

    public Item glow(boolean glow) {
        return this.editMeta(meta -> meta.setEnchantmentGlintOverride(glow));
    }

    public Item glow() {
        return this.glow(true);
    }

    public Item unbreakable(boolean unbreakable) {
        return this.editMeta(meta -> meta.setUnbreakable(unbreakable));
    }

    public Item flags(ItemFlag... flags) {
        return this.editMeta(meta -> meta.addItemFlags(flags));
    }

    public Item itemModel(NamespacedKey model) {
        return this.editMeta(meta -> meta.setItemModel(model));
    }

    public Item meta(Consumer<ItemMeta> edit) {
        return this.editMeta(edit);
    }

    public Item head(String playerName) {
        this.setType(Material.PLAYER_HEAD);
        return this.editMeta(meta -> ((SkullMeta) meta).setOwner(playerName));
    }

    public Item head(PlayerProfile profile) {
        this.setType(Material.PLAYER_HEAD);
        return this.editMeta(meta -> ((SkullMeta) meta).setOwnerProfile(profile));
    }

    public Item hideAttributes() {
        return this.editMeta(meta -> {
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        });
    }

    public Item leftClick(BiFunction<Player, Menu, ItemClickResult> function) {
        this.leftClickCallback = function;
        return this;
    }

    public Item rightClick(BiFunction<Player, Menu, ItemClickResult> function) {
        this.rightClickCallback = function;
        return this;
    }

    public Item click(BiFunction<Player, Menu, ItemClickResult> function) {
        this.leftClickCallback = function;
        this.rightClickCallback = function;
        return this;
    }

    public ItemClickResult applyClick(Player player, Menu menu, ClickType mouseButton) {
        ItemClickResult result = switch(mouseButton) {
            case LEFT, SHIFT_LEFT -> this.leftClickCallback.apply(player, menu);
            case RIGHT, SHIFT_RIGHT -> this.rightClickCallback.apply(player, menu);
            default -> ItemClickResult.NO_RESULT;
        };
        return (result == null) ? ItemClickResult.NO_RESULT : result;
    }

    @Override
    public Item clone() {
        // ItemStack.clone() returns a server item stack on Paper, not an Item, so the copy is built by hand.
        Item item = new Item(this.getType(), this.getAmount());
        if(this.hasItemMeta())
            item.setItemMeta(this.getItemMeta());
        item.leftClickCallback = this.leftClickCallback;
        item.rightClickCallback = this.rightClickCallback;
        item.pendingMeta = new ArrayList<>(this.pendingMeta);
        return item;
    }

    private Item editMeta(Consumer<ItemMeta> edit) {
        ItemMeta meta = this.getItemMeta();
        if(meta == null) {
            this.pendingMeta.add(edit);
            return this;
        }
        edit.accept(meta);
        this.setItemMeta(meta);
        return this;
    }

    private void applyPendingMeta() {
        if(this.pendingMeta == null || this.pendingMeta.isEmpty())
            return;
        ItemMeta meta = this.getItemMeta();
        if(meta == null)
            return;
        this.pendingMeta.forEach(edit -> edit.accept(meta));
        this.pendingMeta.clear();
        this.setItemMeta(meta);
    }

    public static Item fromItemStack(ItemStack itemStack) {
        Item item = new Item();
        item.setType(itemStack.getType());
        item.setAmount(itemStack.getAmount());
        if(itemStack.hasItemMeta())
            item.setItemMeta(itemStack.getItemMeta());
        return item;
    }

}
