package me.mimic.lib.ui;

import me.mimic.lib.LibMain;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.Plugin;

public final class UIListener implements Listener {

    private static Plugin registeredFor;
    private static boolean shuttingDown;

    private UIListener() {}

    public static void register(Plugin plugin) {
        if (registeredFor == plugin)
            return;
        registeredFor = plugin;
        shuttingDown = false;
        Bukkit.getPluginManager().registerEvents(new UIListener(), plugin);
    }

    static void ensureRegistered() {
        if (shuttingDown)
            return;
        register(LibMain.getInstance());
    }

    static boolean isShuttingDown() {
        return shuttingDown;
    }

    static void runLater(Runnable task) {
        Plugin plugin = LibMain.getInstance();
        if (shuttingDown || !plugin.isEnabled())
            return;
        Bukkit.getScheduler().runTask(plugin, task);
    }

    private static Menu menuOf(Inventory inventory) {
        return (inventory != null && inventory.getHolder() instanceof Menu menu) ? menu : null;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        TextMenu.Session session = TextMenu.sessionOf(event.getView());
        if (session != null) {
            session.handleClick(event);
            return;
        }
        Menu menu = menuOf(event.getView().getTopInventory());
        if (menu != null)
            menu.handleClick(event);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (TextMenu.sessionOf(event.getView()) != null) {
            event.setCancelled(true);
            return;
        }
        Menu menu = menuOf(event.getView().getTopInventory());
        if (menu != null)
            menu.handleDrag(event);
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        Menu menu = menuOf(event.getView().getTopInventory());
        if (menu != null)
            menu.handleOpen(event);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        TextMenu.Session session = TextMenu.sessionOf(event.getView());
        if (session != null) {
            session.handleClose(event);
            return;
        }
        Menu menu = menuOf(event.getView().getTopInventory());
        if (menu != null)
            menu.handleClose(event);
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        TextMenu.Session session = TextMenu.sessionOf(event.getView());
        if (session != null)
            session.handlePrepare(event);
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin() != registeredFor)
            return;
        shuttingDown = true;
        for (Player player : Bukkit.getOnlinePlayers()) {
            InventoryView view = player.getOpenInventory();
            if (menuOf(view.getTopInventory()) != null || TextMenu.sessionOf(view) != null)
                player.closeInventory();
        }
        registeredFor = null;
    }
}
