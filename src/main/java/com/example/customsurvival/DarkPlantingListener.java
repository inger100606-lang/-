package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/**
 * 바닐라는 어두운 곳에는 씨앗/당근/감자를 심을 수 없다.
 * 밭 위의 빛이 부족하면 대신 직접 작물을 심어준다. (이후 빛은 CropGrowthManager 가 보충)
 */
public final class DarkPlantingListener implements Listener {
    private static final Map<Material, Material> CROP_OF = Map.of(
            Material.WHEAT_SEEDS, Material.WHEAT,
            Material.CARROT, Material.CARROTS,
            Material.POTATO, Material.POTATOES,
            Material.BEETROOT_SEEDS, Material.BEETROOTS,
            Material.MELON_SEEDS, Material.MELON_STEM,
            Material.PUMPKIN_SEEDS, Material.PUMPKIN_STEM,
            Material.TORCHFLOWER_SEEDS, Material.TORCHFLOWER_CROP);

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() == null) return;
        ItemStack item = e.getItem();
        if (item == null) return;
        Material crop = CROP_OF.get(item.getType());
        if (crop == null) return;

        Block ground = e.getClickedBlock();
        if (ground == null || e.getBlockFace() != BlockFace.UP || ground.getType() != Material.FARMLAND) return;
        Block target = ground.getRelative(BlockFace.UP);
        if (!target.getType().isAir()) return;
        if (target.getLightLevel() >= 9) return; // 밝은 곳은 바닐라가 처리

        e.setCancelled(true);
        Player player = e.getPlayer();

        BlockState replaced = target.getState();
        target.setType(crop, false);
        BlockPlaceEvent place = new BlockPlaceEvent(target, replaced, ground, item, player, true, e.getHand());
        Bukkit.getPluginManager().callEvent(place);
        if (place.isCancelled() || !place.canBuild()) {
            replaced.update(true, false);
            return;
        }

        if (player.getGameMode() != GameMode.CREATIVE) {
            ItemStack inHand = player.getInventory().getItem(e.getHand());
            if (inHand != null) {
                inHand.setAmount(inHand.getAmount() - 1);
                player.getInventory().setItem(e.getHand(), inHand.getAmount() <= 0 ? null : inHand);
            }
        }
        player.swingHand(e.getHand());
        target.getWorld().playSound(target.getLocation(), Sound.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 1.0f, 1.0f);
    }
}
