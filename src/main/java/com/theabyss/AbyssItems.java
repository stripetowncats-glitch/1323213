package com.theabyss;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/** Crafting and identification for the four-piece Deep Diver suit. */
public final class AbyssItems {
    private final TheAbyssPlugin plugin;
    private final NamespacedKey gearKey;

    public AbyssItems(TheAbyssPlugin plugin) {
        this.plugin = plugin;
        this.gearKey = new NamespacedKey(plugin, "deep_diver_piece");
    }

    public void registerRecipes() {
        addRecipe("deep_diver_helmet", createPiece(Material.LEATHER_HELMET, "helmet", "Deep Diver Helmet"),
            new String[]{"LCL", "LGL", "C C"});
        addRecipe("deep_diver_chestplate", createPiece(Material.LEATHER_CHESTPLATE, "chestplate", "Deep Diver Chestplate"),
            new String[]{"LCL", "CLC", "LLL"});
        addRecipe("deep_diver_leggings", createPiece(Material.LEATHER_LEGGINGS, "leggings", "Deep Diver Leggings"),
            new String[]{"LLL", "L L", "L L"});
        addRecipe("deep_diver_boots", createPiece(Material.LEATHER_BOOTS, "boots", "Deep Diver Boots"),
            new String[]{"L L", "C C"});
    }

    private void addRecipe(String id, ItemStack result, String[] shape) {
        NamespacedKey key = new NamespacedKey(plugin, id);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        recipe.setIngredient('L', Material.LEATHER);
        recipe.setIngredient('C', Material.COPPER_INGOT);
        recipe.setIngredient('G', Material.GLASS_PANE);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack createPiece(Material material, String id, String displayName) {
        ItemStack item = new ItemStack(material);
        ItemMeta rawMeta = item.getItemMeta();
        if (!(rawMeta instanceof LeatherArmorMeta meta)) {
            throw new IllegalStateException("Expected leather armor meta for " + material);
        }

        meta.setColor(Color.fromRGB(20, 72, 92));
        meta.displayName(Component.text(displayName, NamedTextColor.AQUA));
        meta.lore(List.of(
            Component.text("Pressure-sealed abyssal diving gear", NamedTextColor.GRAY),
            Component.text("Part of the Deep Diver set", NamedTextColor.DARK_AQUA),
            Component.text("Full set: water breathing + faster swimming", NamedTextColor.BLUE)
        ));
        meta.getPersistentDataContainer().set(gearKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public boolean hasFullSet(Player player) {
        return hasPiece(player.getInventory().getHelmet(), "helmet")
            && hasPiece(player.getInventory().getChestplate(), "chestplate")
            && hasPiece(player.getInventory().getLeggings(), "leggings")
            && hasPiece(player.getInventory().getBoots(), "boots");
    }

    private boolean hasPiece(ItemStack item, String id) {
        if (item == null || item.getType().isAir()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && id.equals(meta.getPersistentDataContainer().get(gearKey, PersistentDataType.STRING));
    }
}
