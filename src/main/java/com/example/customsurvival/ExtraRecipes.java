package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

/** 네더라이트 강화 형판, 안장 제작법 */
public final class ExtraRecipes implements Listener {
    private final NamespacedKey templateKey;
    private final NamespacedKey saddleKey;

    public ExtraRecipes(JavaPlugin plugin) {
        this.templateKey = new NamespacedKey(plugin, "netherite_template");
        this.saddleKey = new NamespacedKey(plugin, "saddle");
    }

    public void register() {
        // 네더라이트 강화 형판
        //  다이아   다이아블록  다이아
        //  다이아블록  네더라이트 주괴  다이아블록
        //  다이아   다이아블록  다이아
        Bukkit.removeRecipe(templateKey);
        ShapedRecipe template = new ShapedRecipe(templateKey, new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        template.shape("ABA", "BCB", "ABA");
        template.setIngredient('A', Material.DIAMOND);
        template.setIngredient('B', Material.DIAMOND_BLOCK);
        template.setIngredient('C', Material.NETHERITE_INGOT);
        Bukkit.addRecipe(template);

        // 안장: 철 주괴를 가죽으로 위/왼쪽/오른쪽 3방향에서 감싼다
        Bukkit.removeRecipe(saddleKey);
        ShapedRecipe saddle = new ShapedRecipe(saddleKey, new ItemStack(Material.SADDLE));
        saddle.shape(" L ", "LIL");
        saddle.setIngredient('L', Material.LEATHER);
        saddle.setIngredient('I', Material.IRON_INGOT);
        Bukkit.addRecipe(saddle);

        Bukkit.getOnlinePlayers().forEach(p -> {
            p.discoverRecipe(templateKey);
            p.discoverRecipe(saddleKey);
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        e.getPlayer().discoverRecipe(templateKey);
        e.getPlayer().discoverRecipe(saddleKey);
    }
}
