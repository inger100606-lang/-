package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * - 주민이 좀비에게 죽으면 난이도와 상관없이 항상 좀비 주민이 된다.
 * - 좀비 주민 치료(나약함 + 황금 사과) 시간을 CURE_TICKS 로 줄인다. (바닐라 3~5분)
 */
public final class VillagerListener implements Listener {
    /** 치료 시간 (틱). 1200틱 = 1분 */
    private static final int CURE_TICKS = 1200;

    private final JavaPlugin plugin;
    private final Set<UUID> alreadyInfected = new HashSet<>();

    public VillagerListener(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** 바닐라가 이미 감염시킨 주민은 건너뛰기 위해 기록한다. */
    @EventHandler
    public void onTransform(EntityTransformEvent e) {
        if (e.getTransformReason() == EntityTransformEvent.TransformReason.INFECTION
                && e.getEntity() instanceof Villager) {
            UUID id = e.getEntity().getUniqueId();
            alreadyInfected.add(id);
            Bukkit.getScheduler().runTaskLater(plugin, () -> alreadyInfected.remove(id), 5L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        if (!(e.getEntity() instanceof Villager villager)) return;
        if (alreadyInfected.remove(villager.getUniqueId())) return;

        EntityDamageEvent last = villager.getLastDamageCause();
        if (!(last instanceof EntityDamageByEntityEvent byEntity) || !(byEntity.getDamager() instanceof Zombie)) return;

        Location loc = villager.getLocation();
        loc.getWorld().spawn(loc, ZombieVillager.class, zombie -> {
            zombie.setVillagerProfession(villager.getProfession());
            zombie.setVillagerType(villager.getVillagerType());
            zombie.setBaby(!villager.isAdult());
            if (villager.customName() != null) {
                zombie.customName(villager.customName());
            }
            zombie.setRemoveWhenFarAway(false);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onCure(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof ZombieVillager zombie)) return;
        Player player = e.getPlayer();
        ItemStack inHand = player.getInventory().getItem(e.getHand());
        if (inHand == null || inHand.getType() != Material.GOLDEN_APPLE) return;
        if (!zombie.hasPotionEffect(PotionEffectType.WEAKNESS) || zombie.isConverting()) return;

        // 바닐라가 치료를 시작한 다음 틱에 남은 시간을 줄인다.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (zombie.isValid() && zombie.isConverting()) {
                zombie.setConversionTime(CURE_TICKS);
            }
        });
    }
}
