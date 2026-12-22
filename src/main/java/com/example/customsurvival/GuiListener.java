package com.example.customsurvival;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

public final class GuiListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        InventoryHolder holder = e.getView().getTopInventory().getHolder();
        if (holder instanceof ChunkGui gui) {
            e.setCancelled(true);
            if (e.getClickedInventory() != e.getView().getTopInventory()) return;
            if (e.getWhoClicked() instanceof Player player) {
                gui.click(player, e.getSlot());
            }
        } else if (holder instanceof InventoryViewCommand.ViewHolder) {
            e.setCancelled(true); // /인벤토리 화면은 보기 전용
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        InventoryHolder holder = e.getView().getTopInventory().getHolder();
        if (holder instanceof ChunkGui || holder instanceof InventoryViewCommand.ViewHolder) {
            e.setCancelled(true);
        }
    }
}
