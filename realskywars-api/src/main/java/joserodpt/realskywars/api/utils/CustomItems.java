package joserodpt.realskywars.api.utils;

/*
 *   _____            _  _____ _
 *  |  __ \          | |/ ____| |
 *  | |__) |___  __ _| | (___ | | ___   ___      ____ _ _ __ ___
 *  |  _  // _ \/ _` | |\___ \| |/ / | | \ \ /\ / / _` | '__/ __|
 *  | | \ \  __/ (_| | |____) |   <| |_| |\ V  V / (_| | |  \__ \
 *  |_|  \_\___|\__,_|_|_____/|_|\_\\__, | \_/\_/ \__,_|_|  |___/
 *                                   __/ |
 *                                  |___/
 *
 * Licensed under the MIT License
 * @author José Rodrigues © 2019-2026
 * @link https://github.com/joserodpt/RealSkywars
 */

import joserodpt.realskywars.api.RealSkywarsAPI;
import joserodpt.realutils.item.ItemStackSpringer;
import joserodpt.realutils.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;

/**
 * Item configs that may name an ItemsAdder item ("ITEMSADDER:namespace:id")
 * where a Material is expected. Everything else goes to RealUtils.
 */
public final class CustomItems {

    public static final String ITEMSADDER_PREFIX = "ITEMSADDER:";

    private CustomItems() {
    }

    public static boolean isItemsAdderId(String material) {
        return material != null && material.regionMatches(true, 0, ITEMSADDER_PREFIX, 0, ITEMSADDER_PREFIX.length());
    }

    /**
     * Like {@link ItemStackSpringer#getItemDeSerialized(Map)}, but an ItemsAdder
     * id resolves to that item, keeping its own model and data; only the amount,
     * name and lore from the config are applied on top.
     */
    public static ItemStack deserialize(Map<String, Object> data) {
        Object material = data.get(ItemStackSpringer.ItemCategories.MATERIAL.name());
        if (material == null || !isItemsAdderId(material.toString())) {
            return ItemStackSpringer.getItemDeSerialized(data);
        }

        int amount = data.get(ItemStackSpringer.ItemCategories.AMOUNT.name()) instanceof Number
                ? ((Number) data.get(ItemStackSpringer.ItemCategories.AMOUNT.name())).intValue() : 1;
        ItemStack item = itemsAdder(material.toString().substring(ITEMSADDER_PREFIX.length()), amount);
        if (item == null) {
            RealSkywarsAPI.getInstance().getPlugin().getLogger().warning("Could not resolve ItemsAdder item " + material + ". Is ItemsAdder installed and the id correct?");
            return null;
        }

        Object name = data.get(ItemStackSpringer.ItemCategories.NAME.name());
        Object lore = data.get(ItemStackSpringer.ItemCategories.LORE.name());
        ItemMeta meta = item.getItemMeta();
        if (meta != null && (name != null || lore instanceof List)) {
            //only what the config sets: the item keeps its own name and lore otherwise
            if (name != null) {
                meta.setDisplayName(Text.color(name.toString()));
            }
            if (lore instanceof List) {
                meta.setLore(Text.color((List<?>) lore));
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /** Resolves an ItemsAdder item without a hard dependency on its API. */
    public static ItemStack itemsAdder(String id, int amount) {
        if (id == null || !Bukkit.getPluginManager().isPluginEnabled("ItemsAdder")) {
            return null;
        }

        try {
            Class<?> customStack = Class.forName("dev.lone.itemsadder.api.CustomStack");
            Object stack = customStack.getMethod("getInstance", String.class).invoke(null, id);
            if (stack == null) {
                return null;
            }

            ItemStack result = ((ItemStack) customStack.getMethod("getItemStack").invoke(stack)).clone();
            result.setAmount(Math.max(1, Math.min(result.getMaxStackSize(), amount)));
            return result;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            return null;
        }
    }
}
