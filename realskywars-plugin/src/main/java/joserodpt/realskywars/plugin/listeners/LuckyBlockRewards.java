package joserodpt.realskywars.plugin.listeners;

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

import joserodpt.realskywars.api.config.RSWConfig;
import joserodpt.realutils.item.ItemStackSpringer;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The lucky block reward table in config.yml (Config.LuckyBlock.Rewards): each reward a section
 * with a Weight and any of Item, Command, Effect and Explosion.
 */
public final class LuckyBlockRewards {

    public static final String ROUTE = "Config.LuckyBlock.Rewards";

    private LuckyBlockRewards() {
    }

    /** A copy of every reward, in order, that can be changed and handed to {@link #save}. */
    public static List<Map<String, Object>> list() {
        List<Map<String, Object>> rewards = new ArrayList<>();
        for (Map<?, ?> entry : RSWConfig.file().getMapList(ROUTE)) {
            Map<String, Object> copy = new LinkedHashMap<>();
            entry.forEach((key, value) -> copy.put(String.valueOf(key), value));
            rewards.add(copy);
        }
        return rewards;
    }

    public static void save(List<Map<String, Object>> rewards) {
        RSWConfig.file().set(ROUTE, new ArrayList<Object>(rewards));
        RSWConfig.save();
    }

    /** Saves this item as a new reward, serialized the way kits and chests are. */
    public static void addItem(ItemStack item, double weight) {
        List<Map<String, Object>> rewards = list();
        Map<String, Object> reward = new LinkedHashMap<>();
        reward.put("Weight", weightValue(weight));
        reward.put("Item", ItemStackSpringer.getItemSerialized(item));
        rewards.add(reward);
        save(rewards);
    }

    public static double weight(Map<?, ?> reward) {
        //no Weight is a weight of 1
        return Math.max(0, number(reward.get("Weight"), 1).doubleValue());
    }

    public static void setWeight(Map<String, Object> reward, double weight) {
        reward.put("Weight", weightValue(Math.max(0, weight)));
    }

    /** A whole weight is written as 4, not 4.0. */
    private static Object weightValue(double weight) {
        return weight == Math.rint(weight) ? (Object) (long) weight : weight;
    }

    public static Number number(Object value, Number fallback) {
        if (value instanceof Number) {
            return (Number) value;
        }
        try {
            return value == null ? fallback : Double.parseDouble(value.toString().trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
