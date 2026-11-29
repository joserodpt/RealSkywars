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

import joserodpt.realskywars.api.RealSkywarsAPI;
import joserodpt.realskywars.api.config.RSWConfig;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.utils.CustomItems;
import joserodpt.realutils.item.ItemStackSpringer;
import joserodpt.realutils.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Turns configured blocks into lucky blocks. There is no hard dependency on any
 * LuckyBlock plugin: the trigger blocks can be vanilla materials, ItemsAdder
 * blocks ("ITEMSADDER:namespace:id"), or a mix of both.
 * <p>
 * Each reward is a section with a Weight and any of Item (serialized by
 * {@link ItemStackSpringer}, as kits and chests are), Command, Effect and
 * Explosion; a reward with several of them gives them all.
 */
public class LuckyBlockListener implements Listener {

    public static final String REWARDS_ROUTE = "Config.LuckyBlock.Rewards";
    private static final String ITEMSADDER_PREFIX = "ITEMSADDER:";

    private final RealSkywarsAPI rs;

    public LuckyBlockListener(RealSkywarsAPI rs) {
        this.rs = rs;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (!RSWConfig.file().getBoolean("Config.LuckyBlock.Enabled", false) || !isLuckyBlock(e.getBlock())) {
            return;
        }

        Player player = e.getPlayer();
        RSWPlayer gamePlayer = this.rs.getPlayerManagerAPI().getPlayer(player);
        if (RSWConfig.file().getBoolean("Config.LuckyBlock.Break-In-Match-Only", true)
                && (gamePlayer == null || !gamePlayer.isInMatch())) {
            return;
        }

        List<Reward> rewards = new ArrayList<>();
        for (Map<?, ?> entry : RSWConfig.file().getMapList(REWARDS_ROUTE)) {
            rewards.add(new Reward(entry));
        }
        if (rewards.isEmpty()) {
            return;
        }

        //the listener consumes the block, so another plugin cannot also drop it
        e.setDropItems(false);

        int amount = RSWConfig.file().getInt("Config.LuckyBlock.Rewards-Per-Break", 1);
        if (amount <= 0 || amount > rewards.size()) {
            amount = rewards.size();
        }

        Set<Integer> given = new HashSet<>();
        for (int i = 0; i < amount; i++) {
            int index = pickWeighted(rewards, given);
            if (index < 0) {
                break;
            }
            given.add(index);
            applyReward(player, rewards.get(index).entry);
        }

        String broadcast = RSWConfig.file().getString("Config.LuckyBlock.Broadcast", "");
        if (broadcast != null && !broadcast.isEmpty()) {
            Bukkit.broadcastMessage(Text.color(broadcast
                    .replace("%player%", player.getName())
                    .replace("%amount%", String.valueOf(given.size()))));
        }

        playFeedback(e.getBlock().getLocation());
    }

    /** Picks a reward by weight, never handing out the same one twice. */
    private int pickWeighted(List<Reward> rewards, Set<Integer> excluded) {
        double total = 0;
        for (int i = 0; i < rewards.size(); i++) {
            if (!excluded.contains(i)) {
                total += rewards.get(i).weight;
            }
        }
        if (total <= 0) {
            return -1;
        }

        double chosen = ThreadLocalRandom.current().nextDouble(total);
        for (int i = 0; i < rewards.size(); i++) {
            if (excluded.contains(i)) {
                continue;
            }
            chosen -= rewards.get(i).weight;
            if (chosen <= 0) {
                return i;
            }
        }
        return -1;
    }

    private boolean isLuckyBlock(Block block) {
        List<String> configured = RSWConfig.file().getStringList("Config.LuckyBlock.Blocks");
        if (configured.isEmpty()) {
            configured = List.of(RSWConfig.file().getString("Config.LuckyBlock.Material", "SPONGE"));
        }

        for (String raw : configured) {
            String type = raw.trim();
            if (type.equalsIgnoreCase(block.getType().name())) {
                return true;
            }
            if (type.regionMatches(true, 0, ITEMSADDER_PREFIX, 0, ITEMSADDER_PREFIX.length())
                    && isItemsAdderBlock(block, type.substring(ITEMSADDER_PREFIX.length()))) {
                return true;
            }
        }
        return false;
    }

    private boolean isItemsAdderBlock(Block block, String expected) {
        try {
            Class<?> customBlock = Class.forName("dev.lone.itemsadder.api.CustomBlock");
            Object placed = customBlock.getMethod("byAlreadyPlaced", Block.class).invoke(null, block);
            if (placed == null) {
                return false;
            }

            for (String methodName : new String[]{"getNamespacedID", "getNamespacedId", "getId"}) {
                try {
                    Method method = placed.getClass().getMethod(methodName);
                    Object id = method.invoke(placed);
                    if (id != null && expected.equalsIgnoreCase(String.valueOf(id))) {
                        return true;
                    }
                } catch (ReflectiveOperationException ignored) {
                    //try the next accessor: the name changed between ItemsAdder versions
                }
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            //ItemsAdder is not installed
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private void applyReward(Player player, Map<?, ?> reward) {
        boolean known = false;

        if (reward.get("Item") instanceof Map) {
            known = true;
            ItemStack item = CustomItems.deserialize((Map<String, Object>) reward.get("Item"));
            if (item != null) {
                //a full inventory still gets the reward, at the player's feet
                player.getInventory().addItem(item).values()
                        .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            }
        }

        if (reward.get("Command") != null) {
            known = true;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), String.valueOf(reward.get("Command")).replace("%player%", player.getName()));
        }

        if (reward.get("Effect") != null) {
            known = true;
            PotionEffectType type = PotionEffectType.getByName(String.valueOf(reward.get("Effect")).trim().toUpperCase());
            if (type == null) {
                this.rs.getLogger().warning(reward.get("Effect") + " isn't a valid PotionEffectType [LUCKYBLOCK]");
            } else {
                int duration = number(reward.get("Duration"), 100).intValue();
                int amplifier = Math.max(0, number(reward.get("Amplifier"), 1).intValue() - 1);
                player.addPotionEffect(new PotionEffect(type, duration, amplifier));
            }
        }

        if (reward.get("Explosion") != null) {
            known = true;
            player.getWorld().createExplosion(player.getLocation(), number(reward.get("Explosion"), 2.0).floatValue(), false, false);
        }

        if (!known) {
            this.rs.getLogger().warning("LuckyBlock reward with nothing to give (it needs an Item, Command, Effect or Explosion): " + reward);
        }
    }

    private void playFeedback(Location location) {
        String sound = RSWConfig.file().getString("Config.LuckyBlock.Sound", "ENTITY_PLAYER_LEVELUP");
        try {
            location.getWorld().playSound(location, Sound.valueOf(sound.toUpperCase()), 1f, 1.2f);
        } catch (IllegalArgumentException ignored) {
            //an unknown sound just means no sound
        }
        location.getWorld().spawnParticle(Particle.TOTEM, location.clone().add(.5, .5, .5), 18, .35, .35, .35, .1);
    }

    private static Number number(Object value, Number fallback) {
        if (value instanceof Number) {
            return (Number) value;
        }
        try {
            return value == null ? fallback : Double.parseDouble(value.toString().trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    /** Saves this item as a new reward, serialized the way kits and chests are. */
    public static void addItemReward(ItemStack item, double weight) {
        List<Object> rewards = new ArrayList<>(RSWConfig.file().getMapList(REWARDS_ROUTE));
        Map<String, Object> reward = new LinkedHashMap<>();
        reward.put("Weight", weight == Math.rint(weight) ? (Object) (long) weight : weight);
        reward.put("Item", ItemStackSpringer.getItemSerialized(item));
        rewards.add(reward);
        RSWConfig.file().set(REWARDS_ROUTE, rewards);
        RSWConfig.save();
    }

    /** One entry of the configured reward table. */
    private static final class Reward {
        private final double weight;
        private final Map<?, ?> entry;

        private Reward(Map<?, ?> entry) {
            //no Weight is a weight of 1
            this.weight = Math.max(0, number(entry.get("Weight"), 1).doubleValue());
            this.entry = entry;
        }
    }
}
