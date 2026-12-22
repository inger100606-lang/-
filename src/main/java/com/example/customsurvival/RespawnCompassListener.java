package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** 리스폰하면 만회의 나침반(회복 나침반)을 주고, 5분 뒤 인벤토리에서 사라지게 합니다. */
public final class RespawnCompassListener implements Listener {
    private static final long LIFETIME_MILLIS = 5L * 60L * 1000L;

    private final JavaPlugin plugin;
    private final NamespacedKey key;

    public RespawnCompassListener(JavaPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "respawn_compass");
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::sweep, 20L, 20L);
    }

    private Long expiry(ItemStack item) {
        if (item == null || item.getType() != Material.RECOVERY_COMPASS || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.LONG);
    }

    private boolean isCompass(ItemStack item) {
        return expiry(item) != null;
    }

    private void give(Player player) {
        ItemStack item = new ItemStack(Material.RECOVERY_COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(key, PersistentDataType.LONG, System.currentTimeMillis() + LIFETIME_MILLIS);
        List<Component> lore = List.of(
                Component.text("5분 뒤에 사라집니다.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        player.getInventory().addItem(item);
    }

    private void sweep() {
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerInventory inv = player.getInventory();
            for (int i = 0; i < inv.getSize(); i++) {
                Long until = expiry(inv.getItem(i));
                if (until != null && until <= now) {
                    inv.setItem(i, null);
                    player.sendMessage(Component.text("만회의 나침반이 사라졌습니다.", NamedTextColor.GRAY));
                }
            }
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player player = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> give(player));
    }

    /** 죽을 때 남은 나침반은 떨어뜨리지 않고 없앤다. */
    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        e.getDrops().removeIf(this::isCompass);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (isCompass(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
        }
    }

    /** 상자 등에 넣어 두고 사라지는 것을 피하지 못하게 막는다. */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (top.getType() == InventoryType.CRAFTING) return;
        boolean clickedTop = e.getClickedInventory() == top;
        if (clickedTop && isCompass(e.getCursor())) {
            e.setCancelled(true);
            return;
        }
        if (!clickedTop && e.isShiftClick() && isCompass(e.getCurrentItem())) {
            e.setCancelled(true);
            return;
        }
        if (clickedTop && e.getClick() == ClickType.NUMBER_KEY) {
            ItemStack hotbar = e.getWhoClicked().getInventory().getItem(e.getHotbarButton());
            if (isCompass(hotbar)) {
                e.setCancelled(true);
            }
        }
    }
}
