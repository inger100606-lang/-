package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

/** /인벤토리 <닉네임>: 접속 중인 플레이어의 인벤토리를 실시간으로 보여줍니다. 보기만 가능하고 꺼낼 수는 없습니다. */
public final class InventoryViewCommand implements CommandExecutor {

    /** 이 화면의 클릭을 GuiListener 가 막을 수 있도록 구분하는 표식 */
    public static final class ViewHolder implements InventoryHolder {
        private Inventory inventory;

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final JavaPlugin plugin;

    public InventoryViewCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player viewer)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }
        if (args.length < 1) {
            viewer.sendMessage(Component.text("사용법: /인벤토리 <플레이어 닉네임>", NamedTextColor.YELLOW));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            viewer.sendMessage(Component.text("접속 중인 플레이어만 볼 수 있습니다.", NamedTextColor.RED));
            return true;
        }

        ViewHolder holder = new ViewHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text(target.getName() + " 님의 인벤토리"));
        holder.setInventory(inv);
        fill(inv, target);
        viewer.openInventory(inv);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!viewer.isOnline() || !target.isOnline()
                        || viewer.getOpenInventory().getTopInventory().getHolder() != holder) {
                    cancel();
                    return;
                }
                fill(inv, target);
            }
        }.runTaskTimer(plugin, 10L, 10L);
        return true;
    }

    private static void fill(Inventory inv, Player target) {
        PlayerInventory pi = target.getInventory();
        inv.clear();
        for (int i = 9; i < 36; i++) {
            inv.setItem(i - 9, pi.getItem(i));      // 가방 (위 3줄)
        }
        for (int i = 0; i < 9; i++) {
            inv.setItem(27 + i, pi.getItem(i));     // 핫바 (4번째 줄)
        }
        for (int i = 36; i < 45; i++) {
            inv.setItem(i, pane(" "));
        }
        inv.setItem(45, orPane(pi.getHelmet(), "투구 없음"));
        inv.setItem(46, orPane(pi.getChestplate(), "갑옷 없음"));
        inv.setItem(47, orPane(pi.getLeggings(), "레깅스 없음"));
        inv.setItem(48, orPane(pi.getBoots(), "신발 없음"));
        inv.setItem(49, orPane(pi.getItemInOffHand(), "왼손 비어 있음"));
        for (int i = 50; i < 54; i++) {
            inv.setItem(i, pane(" "));
        }
    }

    private static ItemStack orPane(ItemStack item, String label) {
        if (item == null || item.getType().isAir()) {
            return pane(label);
        }
        return item;
    }

    private static ItemStack pane(String name) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        pane.setItemMeta(meta);
        return pane;
    }
}
