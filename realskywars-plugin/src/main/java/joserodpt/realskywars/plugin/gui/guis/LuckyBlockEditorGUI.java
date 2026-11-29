package joserodpt.realskywars.plugin.gui.guis;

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
import joserodpt.realskywars.api.utils.Format;
import joserodpt.realskywars.plugin.listeners.LuckyBlockRewards;
import joserodpt.realutils.gui.GUIBuilder;
import joserodpt.realutils.gui.MaterialPickerGUI;
import joserodpt.realutils.gui.Pagination;
import joserodpt.realutils.input.PlayerInput;
import joserodpt.realutils.item.ItemStackSpringer;
import joserodpt.realutils.item.Items;
import joserodpt.realutils.sound.Sfx;
import joserodpt.realutils.text.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Edits the lucky block reward table: click an item in your inventory to add it, or search a
 * material and type how many; change weights and remove rewards in place.
 */
public final class LuckyBlockEditorGUI {

    private static final int[] REWARD_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};
    private static final int TOGGLE = 4, SEARCH = 2, FROM_INVENTORY = 6, PREVIOUS = 45, CLOSE = 49, NEXT = 53;

    private final Player player;
    private int page;

    public LuckyBlockEditorGUI(Player player) {
        this(player, 0);
    }

    private LuckyBlockEditorGUI(Player player, int page) {
        this.player = player;
        this.page = page;
    }

    public void open() {
        List<Map<String, Object>> rewards = LuckyBlockRewards.list();
        double total = rewards.stream().mapToDouble(LuckyBlockRewards::weight).sum();
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < rewards.size(); i++) {
            indexes.add(i);
        }
        Pagination<Integer> pages = new Pagination<>(REWARD_SLOTS.length, indexes);
        this.page = Math.max(0, Math.min(this.page, pages.totalPages() - 1));

        GUIBuilder gui = new GUIBuilder("&9Lucky Blocks &8| &fRewards (" + rewards.size() + ")", 54, this.player.getUniqueId(),
                Items.createItem(Material.BLACK_STAINED_GLASS_PANE, 1, ""));

        boolean enabled = RSWConfig.file().getBoolean("Config.LuckyBlock.Enabled", false);
        gui.setItem(event -> {
            RSWConfig.file().set("Config.LuckyBlock.Enabled", !enabled);
            RSWConfig.save();
            this.reopen();
        }, Items.createItem(enabled ? Material.LIME_DYE : Material.GRAY_DYE, 1, enabled ? "&a&lLucky blocks are on" : "&7&lLucky blocks are off",
                Arrays.asList("&7Lucky blocks: " + String.join(", ", RSWConfig.file().getStringList("Config.LuckyBlock.Blocks")),
                        "", "&fClick to turn them " + (enabled ? "&coff" : "&aon") + "&f.")), TOGGLE);

        gui.setItem(event -> this.searchMaterial(), Items.createItem(Material.COMPASS, 1, "&e&lSearch a material",
                Arrays.asList("&7Pick any item, then type", "&7how many to give.")), SEARCH);

        gui.setItem(Items.createItem(Material.CHEST, 1, "&b&lAdd from your inventory",
                Arrays.asList("&7Click any item in your inventory", "&7to add it as a reward, exactly as it is:",
                        "&7name, lore, enchantments and amount.")), FROM_INVENTORY);

        if (pages.totalPages() > 0) {
            List<Integer> shown = pages.getPage(this.page);
            for (int i = 0; i < shown.size(); i++) {
                int index = shown.get(i);
                Map<String, Object> drawn = rewards.get(index);
                gui.setItem(event -> this.clickReward(index, drawn, event.getClick()), this.icon(drawn, total), REWARD_SLOTS[i]);
            }
        }

        if (this.page > 0) {
            gui.setItem(event -> new LuckyBlockEditorGUI(this.player, this.page - 1).open(),
                    Items.createItem(Material.YELLOW_STAINED_GLASS, 1, "&e&lPrevious page"), PREVIOUS);
        }
        if (this.page < pages.totalPages() - 1) {
            gui.setItem(event -> new LuckyBlockEditorGUI(this.player, this.page + 1).open(),
                    Items.createItem(Material.GREEN_STAINED_GLASS, 1, "&a&lNext page"), NEXT);
        }
        gui.setItem(event -> this.player.closeInventory(), Items.createItem(Material.OAK_DOOR, 1, "&c&lClose"), CLOSE);

        gui.setPlayerInventoryClickAction(event -> {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) {
                return;
            }
            LuckyBlockRewards.addItem(clicked.clone(), 1);
            Sfx.ADD.play(this.player);
            this.say("&aAdded &f" + clicked.getAmount() + "x " + displayName(clicked) + " &aas a reward.");
            //the new reward lands on the last page
            new LuckyBlockEditorGUI(this.player, Integer.MAX_VALUE).open();
        });

        gui.openInventory(this.player);
    }

    private void say(String message) {
        Text.send(this.player, RealSkywarsAPI.getInstance().getLanguageManagerAPI().getPrefix() + message);
    }

    private void reopen() {
        new LuckyBlockEditorGUI(this.player, this.page).open();
    }

    private void clickReward(int index, Map<String, Object> drawn, ClickType click) {
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            if (this.edit(index, drawn, rewards -> rewards.remove(index))) {
                Sfx.REMOVE.play(this.player);
            }
            return;
        }
        if (click.isShiftClick()) {
            this.askWeight(index, drawn);
            return;
        }
        double change = click.isRightClick() ? -1 : 1;
        this.edit(index, drawn, rewards -> LuckyBlockRewards.setWeight(rewards.get(index), LuckyBlockRewards.weight(rewards.get(index)) + change));
    }

    /**
     * Changes the reward at this index and redraws - only if it is still the reward that was drawn
     * there. Another editor or a reload may have changed the table since, and an index alone would
     * then point at a different reward.
     *
     * @return whether the change was made
     */
    private boolean edit(int index, Map<String, Object> drawn, java.util.function.Consumer<List<Map<String, Object>>> change) {
        List<Map<String, Object>> rewards = LuckyBlockRewards.list();
        boolean same = index < rewards.size() && rewards.get(index).equals(drawn);
        if (same) {
            change.accept(rewards);
            LuckyBlockRewards.save(rewards);
        } else {
            Sfx.ERROR.play(this.player);
            this.say("&cThe rewards changed since this page was drawn. Here they are as they are now.");
        }
        this.reopen();
        return same;
    }

    private void askWeight(int index, Map<String, Object> drawn) {
        new PlayerInput(this.player, true,
                Arrays.asList("&eWeight", "&fType the reward's weight"),
                Arrays.asList("&9Lucky Blocks &8| &fWeight", "&7How often this reward is picked, next to the others. 0 never gives it."),
                input -> {
                    double weight;
                    try {
                        weight = Double.parseDouble(input.trim().replace(',', '.'));
                    } catch (NumberFormatException e) {
                        weight = -1;
                    }
                    if (weight < 0) {
                        Sfx.ERROR.play(this.player);
                        this.say("&c" + input + " isn't a weight: type 0 or more.");
                        this.reopen();
                        return;
                    }
                    double chosen = weight;
                    this.edit(index, drawn, rewards -> LuckyBlockRewards.setWeight(rewards.get(index), chosen));
                }, input -> this.reopen());
    }

    private void searchMaterial() {
        new MaterialPickerGUI(this.player, "&9Lucky Blocks &8| &fPick an item", MaterialPickerGUI.MaterialLists.ONLY_ITEMS, material -> {
            if (material == null) {
                this.reopen();
                return;
            }
            new PlayerInput(this.player, true,
                    Arrays.asList("&eAmount", "&fHow many " + Text.beautifyMaterialName(material) + "?"),
                    Arrays.asList("&9Lucky Blocks &8| &fAmount", "&7How many " + Text.beautifyMaterialName(material)
                            + " this reward gives, 1 to " + material.getMaxStackSize() + "."),
                    input -> {
                        int amount;
                        try {
                            amount = Integer.parseInt(input.trim());
                        } catch (NumberFormatException e) {
                            amount = 0;
                        }
                        if (amount < 1 || amount > material.getMaxStackSize()) {
                            Sfx.ERROR.play(this.player);
                            this.say("&c" + input + " isn't an amount: type 1 to " + material.getMaxStackSize() + ".");
                            this.reopen();
                            return;
                        }
                        LuckyBlockRewards.addItem(new ItemStack(material, amount), 1);
                        Sfx.ADD.play(this.player);
                        this.say("&aAdded &f" + amount + "x " + Text.beautifyMaterialName(material) + " &aas a reward.");
                        new LuckyBlockEditorGUI(this.player, Integer.MAX_VALUE).open();
                    }, input -> this.reopen());
        }).openInventory(this.player);
    }

    /** The reward as it is given, with its weight and chance, and what clicking does. */
    @SuppressWarnings("unchecked")
    private ItemStack icon(Map<String, Object> reward, double total) {
        ItemStack icon = null;
        List<String> lore = new ArrayList<>();

        if (reward.get("Item") instanceof Map) {
            icon = ItemStackSpringer.getItemDeSerialized((Map<String, Object>) reward.get("Item"));
            if (icon == null) {
                icon = Items.createItem(Material.BARRIER, 1, "&cItem that can't be loaded", Collections.singletonList("&7" + reward.get("Item")));
            }
        }
        if (reward.get("Command") != null) {
            lore.add("&7Runs: &f/" + reward.get("Command"));
            icon = icon == null ? Items.createItem(Material.COMMAND_BLOCK, 1, "&6&lCommand") : icon;
        }
        if (reward.get("Effect") != null) {
            int seconds = LuckyBlockRewards.number(reward.get("Duration"), 100).intValue() / 20;
            lore.add("&7Effect: &f" + Text.beautifyEnumName(String.valueOf(reward.get("Effect"))) + " "
                    + LuckyBlockRewards.number(reward.get("Amplifier"), 1).intValue() + " &7for &f" + seconds + "s");
            icon = icon == null ? Items.createItem(Material.POTION, 1, "&d&lEffect") : icon;
        }
        if (reward.get("Explosion") != null) {
            lore.add("&7Explosion of power &f" + reward.get("Explosion"));
            icon = icon == null ? Items.createItem(Material.TNT, 1, "&c&lExplosion") : icon;
        }
        if (icon == null) {
            icon = Items.createItem(Material.BARRIER, 1, "&cGives nothing", Collections.singletonList("&7It needs an Item, Command, Effect or Explosion."));
        }

        double weight = LuckyBlockRewards.weight(reward);
        lore.add("");
        lore.add("&fWeight: &b" + Format.formatDouble(weight) + " &7(" + (total <= 0 ? 0 : Math.round(weight * 1000 / total) / 10.0) + "% chance)");
        lore.add("&aLeft-click &f+1 weight &8| &cRight-click &f-1");
        lore.add("&eShift-click &fto type the weight");
        lore.add("&cQ &fto remove");
        return withLore(icon.clone(), lore);
    }

    private static ItemStack withLore(ItemStack item, List<String> extra) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        if (!lore.isEmpty()) {
            lore.add("");
        }
        lore.addAll(Text.color(extra));
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static String displayName(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName() ? meta.getDisplayName() : Text.beautifyMaterialName(item.getType());
    }
}
