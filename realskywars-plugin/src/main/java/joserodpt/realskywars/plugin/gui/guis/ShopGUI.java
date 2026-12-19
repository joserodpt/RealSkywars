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
import joserodpt.realskywars.api.config.TranslatableLine;
import joserodpt.realskywars.api.database.PlayerBoughtItemsRow;
import joserodpt.realskywars.api.kits.RSWKit;
import joserodpt.realskywars.api.managers.TransactionManager;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.shop.RSWBuyableItem;
import joserodpt.realskywars.api.utils.Format;
import joserodpt.realskywars.plugin.gui.GUIManager;
import joserodpt.realutils.gui.Pagination;
import joserodpt.realutils.item.Items;
import joserodpt.realutils.sound.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.COINS;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.NAME;

public class ShopGUI {

    private final ItemStack placeholder = Items.createItem(Material.BLACK_STAINED_GLASS_PANE, 1, "&6");
    private static final Map<UUID, ShopGUI> inventories = new HashMap<>();
    private int pageNumber = 0;
    private Pagination<RSWBuyableItem> p;
    private final Inventory inv;
    private final RSWPlayer rswp;
    private final Map<Integer, RSWBuyableItem> display = new HashMap<>();
    private final RSWBuyableItem.ItemCategory cat;
    //spectator shop amounts chosen by this player, keyed by item config key; the item objects are shared by everyone
    private final Map<String, Integer> specAmounts = new HashMap<>();

    public ShopGUI(RSWPlayer rswp, RSWBuyableItem.ItemCategory t) {
        this.rswp = rswp;
        this.cat = t;
        this.inv = Bukkit.getServer().createInventory(null, 54, this.cat.getCategoryTitle(rswp));

        List<RSWBuyableItem> items = new ArrayList<>(RealSkywarsAPI.getInstance().getShopManagerAPI().getCategoryContents(this.cat));

        if (!items.isEmpty()) {
            p = new Pagination<>(28, items);
            fillChest(p.getPage(pageNumber));
        } else {
            fillChest(Collections.singletonList(new RSWBuyableItem()));
        }

        register();
    }


    private void fillChest(List<RSWBuyableItem> items) {
        inv.clear();
        display.clear();

        for (int slot : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 17, 26, 35, 45, 53, 52, 51, 50, 49, 48, 47, 46, 45, 36, 27, 18, 9, 44}) {
            inv.setItem(slot, placeholder);
        }

        if (!firstPage()) {
            inv.setItem(18, Items.createItem(Material.YELLOW_STAINED_GLASS, 1, TranslatableLine.BUTTONS_BACK_TITLE.getSingle(), Collections.singletonList(TranslatableLine.BUTTONS_BACK_DESC.getSingle())));
            inv.setItem(27, Items.createItem(Material.YELLOW_STAINED_GLASS, 1, TranslatableLine.BUTTONS_BACK_TITLE.getSingle(), Collections.singletonList(TranslatableLine.BUTTONS_BACK_DESC.getSingle())));
        }

        if (!lastPage()) {
            inv.setItem(26, Items.createItem(Material.GREEN_STAINED_GLASS, 1, TranslatableLine.BUTTONS_NEXT_TITLE.getSingle(), Collections.singletonList(TranslatableLine.BUTTONS_NEXT_DESC.getSingle())));
            inv.setItem(35, Items.createItem(Material.GREEN_STAINED_GLASS, 1, TranslatableLine.BUTTONS_NEXT_TITLE.getSingle(), Collections.singletonList(TranslatableLine.BUTTONS_NEXT_DESC.getSingle())));
        }

        if (RSWConfig.file().getBoolean("Config.Shops.Enable-Cage-Block-Shop") && cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {
            inv.setItem(47, Items.createItem(Material.SPAWNER, 1, TranslatableLine.CAGEBLOCK.get(rswp)));
        } else {
            inv.setItem(47, placeholder);
        }

        if (cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {
            inv.setItem(48, Items.createItem(Material.LEATHER_CHESTPLATE, 1, TranslatableLine.KITS.get(rswp)));
        } else {
            inv.setItem(48, placeholder);
        }

        if (RSWConfig.file().getBoolean("Config.Shops.Enable-Bow-Particles-Shop") && cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {
            inv.setItem(50, Items.createItem(Material.BOW, 1, TranslatableLine.BOWPARTICLE.get(rswp)));
        } else {
            inv.setItem(50, placeholder);
        }

        if (RSWConfig.file().getBoolean("Config.Shops.Enable-Win-Block-Shop") && cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {
            inv.setItem(51, Items.createItem(Material.FIREWORK_ROCKET, 1, TranslatableLine.WINBLOCK.get(rswp)));
        } else {
            inv.setItem(51, placeholder);
        }

        int pointer = 0;
        int[] slots = new int[]{10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43};
        for (RSWBuyableItem item : items) {
            inv.setItem(slots[pointer], cat == RSWBuyableItem.ItemCategory.SPEC_SHOP && !item.isDummy() ? specShopIcon(item, getSpecAmount(item), this.rswp) : item.getIcon(this.rswp));
            display.put(slots[pointer], item);
            ++pointer;
        }
    }

    private int getSpecAmount(RSWBuyableItem item) {
        return specAmounts.getOrDefault(item.getConfigKey(), 1);
    }

    private void addSpecAmount(RSWBuyableItem item, int i) {
        specAmounts.put(item.getConfigKey(), Math.max(1, Math.min(item.getMaterial().getMaxStackSize(), getSpecAmount(item) + i)));
    }

    //getPrice() is the unit price as long as nobody mutates the shared item's amount
    static double specShopPrice(RSWBuyableItem item, int amount) {
        return item.getPrice() * amount;
    }

    //same layout as RSWBuyableItem#getIcon for the spectator shop, but with this player's amount
    static ItemStack specShopIcon(RSWBuyableItem item, int amount, RSWPlayer p) {
        return Items.createItemLoreEnchanted(item.getMaterial(), amount, "&b" + item.getDisplayName() + " &fx" + amount, Arrays.asList("&a&nF (Swap hand)&r&f to increase the item amount.", "&c&nQ (Drop)&r&f to decrease the item amount.", TranslatableLine.SHOP_CLICK_2_BUY.with(COINS, Format.formatDouble(specShopPrice(item, amount))).get(p)));
    }

    //with Only-Buy-Kits-Per-Match a kit is paid for every match it is used in, and never kept
    public static void buyKitForMatch(RSWPlayer p, RSWKit kit) {
        TransactionManager cm = new TransactionManager(p, kit.getPrice(), TransactionManager.Operations.REMOVE, false);
        if (cm.removeCoins()) {
            p.setKit(kit);
            p.sendMessage(TranslatableLine.SHOP_BUY_MESSAGE.with(NAME, kit.getDisplayName()).with(COINS, kit.getPriceFormatted()).get(p, true));
        } else {
            p.sendMessage(TranslatableLine.INSUFICIENT_COINS.with(COINS, RealSkywarsAPI.getInstance().getCurrencyAdapterAPI().getCoinsFormatted(p)).get(p, true));
        }
    }

    //a null or empty permission means the item needs no permission
    public static boolean canBuy(RSWPlayer p, RSWBuyableItem item) {
        final String perm = item.getPermission();
        return perm == null || perm.isEmpty() || p.getPlayer().hasPermission(perm);
    }

    //the RSWPlayer loaded for this UUID right now, or null if they're offline (a rejoin loads a new one)
    private static RSWPlayer onlinePlayer(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        return player == null ? null : RealSkywarsAPI.getInstance().getPlayerManagerAPI().getPlayer(player);
    }

    //used on reload so nobody keeps clicking a GUI built from the old config
    public static void closeAll() {
        for (final ShopGUI current : new ArrayList<>(inventories.values())) {
            final Player p = Bukkit.getPlayer(current.rswp.getUUID());
            if (p != null && p.getOpenInventory().getTopInventory().equals(current.getInventory())) {
                p.closeInventory();
            }
        }
        inventories.clear();
    }

    public static Listener getListener() {
        return new Listener() {
            @EventHandler
            public void onClick(InventoryClickEvent e) {
                HumanEntity clicker = e.getWhoClicked();
                if (clicker instanceof Player) {
                    UUID uuid = clicker.getUniqueId();
                    if (inventories.containsKey(uuid)) {
                        ShopGUI current = inventories.get(uuid);
                        if (!current.getInventory().equals(e.getInventory())) {
                            return;
                        }

                        e.setCancelled(true);
                        if (e.getCurrentItem() == null) {
                            return;
                        }
                        RSWPlayer p = RealSkywarsAPI.getInstance().getPlayerManagerAPI().getPlayer((Player) clicker);

                        switch (e.getRawSlot()) {
                            case 47:
                                p.closeInventory();
                                if (RSWConfig.file().getBoolean("Config.Shops.Enable-Cage-Block-Shop") && current.cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {

                                    if (RSWConfig.file().getBoolean("Config.Shops.Only-Buy-Kits-Per-Match")) {
                                        PlayerItemsGUI kitShop = new PlayerItemsGUI(p, RSWBuyableItem.ItemCategory.CAGE_BLOCK);
                                        kitShop.openInventory(p);
                                    } else {
                                        ShopGUI kitShop = new ShopGUI(p, RSWBuyableItem.ItemCategory.CAGE_BLOCK);
                                        kitShop.openInventory(p);
                                    }

                                    return;
                                }
                                break;
                            case 48:
                                p.closeInventory();
                                if (RSWConfig.file().getBoolean("Config.Shops.Enable-Kit-Shop") && current.cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {
                                    ShopGUI kitShop = new ShopGUI(p, RSWBuyableItem.ItemCategory.KIT);
                                    kitShop.openInventory(p);
                                    return;
                                }
                                break;
                            case 50:
                                p.closeInventory();
                                if (RSWConfig.file().getBoolean("Config.Shops.Enable-Bow-Particles-Shop") && current.cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {

                                    if (RSWConfig.file().getBoolean("Config.Shops.Only-Buy-Kits-Per-Match")) {
                                        PlayerItemsGUI kitShop = new PlayerItemsGUI(p, RSWBuyableItem.ItemCategory.BOW_PARTICLE);
                                        kitShop.openInventory(p);
                                    } else {
                                        ShopGUI kitShop = new ShopGUI(p, RSWBuyableItem.ItemCategory.BOW_PARTICLE);
                                        kitShop.openInventory(p);
                                    }

                                    return;
                                }
                                break;
                            case 51:
                                p.closeInventory();
                                if (RSWConfig.file().getBoolean("Config.Shops.Enable-Win-Block-Shop") && current.cat != RSWBuyableItem.ItemCategory.SPEC_SHOP) {

                                    if (RSWConfig.file().getBoolean("Config.Shops.Only-Buy-Kits-Per-Match")) {
                                        PlayerItemsGUI kitShop = new PlayerItemsGUI(p, RSWBuyableItem.ItemCategory.WIN_BLOCK);
                                        kitShop.openInventory(p);
                                    } else {
                                        ShopGUI kitShop = new ShopGUI(p, RSWBuyableItem.ItemCategory.WIN_BLOCK);
                                        kitShop.openInventory(p);
                                    }

                                    return;
                                }
                                break;
                            case 18:
                            case 27:
                                if (!current.firstPage()) {
                                    backPage(current);
                                    Sfx.NAVIGATE.play(p.getPlayer());
                                    return;
                                }
                                break;
                            case 26:
                            case 35:
                                if (!current.lastPage()) {
                                    nextPage(current);
                                    Sfx.NAVIGATE.play(p.getPlayer());
                                    return;
                                }
                                break;
                        }


                        if (current.display.containsKey(e.getRawSlot())) {
                            RSWBuyableItem a = current.display.get(e.getRawSlot());

                            if (a.isDummy()) {
                                TranslatableLine.NOT_BUYABLE.send(p, true);
                                return;
                            }

                            if (current.cat == RSWBuyableItem.ItemCategory.SPEC_SHOP) {
                                switch (e.getClick()) {
                                    case SWAP_OFFHAND:
                                        current.addSpecAmount(a, 1);
                                        current.inv.setItem(e.getRawSlot(), specShopIcon(a, current.getSpecAmount(a), current.rswp));
                                        break;
                                    case DROP:
                                        current.addSpecAmount(a, -1);
                                        current.inv.setItem(e.getRawSlot(), specShopIcon(a, current.getSpecAmount(a), current.rswp));
                                        break;
                                    default:
                                        if (canBuy(p, a)) {
                                            final int amount = current.getSpecAmount(a);
                                            final double price = specShopPrice(a, amount);
                                            TransactionManager cm = new TransactionManager(p, price, TransactionManager.Operations.REMOVE, false);
                                            p.closeInventory();

                                            if (cm.removeCoins()) {
                                                p.getWorld().dropItem(p.getLocation(), new ItemStack(a.getMaterial(), amount));
                                                p.sendMessage(TranslatableLine.SHOP_BUY_MESSAGE.with(NAME, a.getDisplayName()).with(COINS, Format.formatDouble(price)).get(p, true));
                                            } else {
                                                p.sendMessage(TranslatableLine.INSUFICIENT_COINS.with(COINS, RealSkywarsAPI.getInstance().getCurrencyAdapterAPI().getCoinsFormatted(p)).get(p, true));
                                            }
                                        } else {
                                            TranslatableLine.SHOP_NO_PERM.send(p, true);
                                        }
                                        break;
                                }
                                Sfx.NAVIGATE.play(p.getPlayer());
                            } else {
                                if (e.getCurrentItem().hasItemMeta()) {
                                    if (e.getCurrentItem().getItemMeta().hasEnchants()) {
                                        p.sendMessage(TranslatableLine.SHOP_ALREADY_BOUGHT.with(NAME, a.getDisplayName()).get(p, true));
                                        return;
                                    }
                                }

                                if (e.getClick() == ClickType.RIGHT && a instanceof RSWKit) {
                                    GUIManager.openKitPreview(p, (RSWKit) a, 1);
                                    return;
                                }

                                if (canBuy(p, a)) {
                                    p.closeInventory();

                                    //if the item is a kit and buy kit per match is enabled
                                    if (a instanceof RSWKit && RSWConfig.file().getBoolean("Config.Shops.Only-Buy-Kits-Per-Match")) {
                                        buyKitForMatch(p, (RSWKit) a);
                                        return;
                                    }

                                    if (a.isBought(p).getKey()) {
                                        p.sendMessage(TranslatableLine.SHOP_ALREADY_BOUGHT.with(NAME, a.getDisplayName()).get(p, true));
                                    } else {
                                        if (RealSkywarsAPI.getInstance().getCurrencyAdapterAPI().getCoins(p) >= a.getPrice()) {
                                            //charged only once the purchase is in the database, so a failed write costs nothing
                                            RealSkywarsAPI.getInstance().getDatabaseManagerAPI().saveNewBoughtItem(new PlayerBoughtItemsRow(p, a.getName(), current.cat.name()), true, () -> {
                                                RSWPlayer buyer = onlinePlayer(uuid);
                                                if (buyer == null) {
                                                    //left before the write landed: charging a player who isn't loaded would save a blank row over theirs
                                                    return false;
                                                }
                                                if (!new TransactionManager(buyer, a.getPrice(), TransactionManager.Operations.REMOVE, false).removeCoins()) {
                                                    //spent in the meantime (another purchase)
                                                    buyer.sendMessage(TranslatableLine.INSUFICIENT_COINS.with(COINS, RealSkywarsAPI.getInstance().getCurrencyAdapterAPI().getCoinsFormatted(buyer)).get(buyer, true));
                                                    return false;
                                                }
                                                buyer.sendMessage(TranslatableLine.SHOP_BUY_MESSAGE.with(NAME, a.getDisplayName()).with(COINS, a.getPriceFormatted()).get(buyer, true));
                                                return true;
                                            }, () -> {
                                                RSWPlayer buyer = onlinePlayer(uuid);
                                                if (buyer != null) {
                                                    buyer.sendMessage(TranslatableLine.SHOP_BUY_FAILED.with(NAME, a.getDisplayName()).get(buyer, true));
                                                }
                                            });
                                        } else {
                                            p.sendMessage(TranslatableLine.INSUFICIENT_COINS.with(COINS, RealSkywarsAPI.getInstance().getCurrencyAdapterAPI().getCoinsFormatted(p)).get(p, true));
                                        }
                                    }
                                } else {
                                    TranslatableLine.SHOP_NO_PERM.send(p, true);
                                }
                            }
                        }
                    }
                }
            }

            private void backPage(ShopGUI current) {
                if (current.p.exists(current.pageNumber - 1)) {
                    --current.pageNumber;
                }

                current.fillChest(current.p.getPage(current.pageNumber));
            }

            private void nextPage(ShopGUI current) {
                if (current.p.exists(current.pageNumber + 1)) {
                    ++current.pageNumber;
                }

                current.fillChest(current.p.getPage(current.pageNumber));
            }

            @EventHandler
            public void onDrag(final InventoryDragEvent e) {
                final ShopGUI current = inventories.get(e.getWhoClicked().getUniqueId());
                //dragging over this GUI's slots would drop the dragged items into it
                if (current != null && current.getInventory().equals(e.getInventory())) {
                    e.setCancelled(true);
                }
            }

            @EventHandler
            public void onClose(InventoryCloseEvent e) {
                if (e.getPlayer() instanceof Player) {
                    if (e.getInventory() == null) {
                        return;
                    }
                    Player p = (Player) e.getPlayer();
                    UUID uuid = p.getUniqueId();
                    final ShopGUI current = inventories.get(uuid);
                    if (current != null && e.getInventory().equals(current.getInventory())) {
                        current.unregister();
                    }
                }
            }
        };
    }

    private boolean lastPage() {
        return p == null || pageNumber == (p.totalPages() - 1);
    }

    private boolean firstPage() {
        return pageNumber == 0;
    }

    public void openInventory(RSWPlayer player) {
        Inventory inv = getInventory();
        InventoryView openInv = player.getPlayer().getOpenInventory();
        if (openInv != null) {
            Inventory openTop = player.getPlayer().getOpenInventory().getTopInventory();
            if (!inv.equals(openTop)) {
                player.getPlayer().openInventory(inv);
            }
            register();
            Sfx.NAVIGATE.play(player.getPlayer());
        }
    }

    private Inventory getInventory() {
        return inv;
    }

    private void register() {
        inventories.put(this.rswp.getUUID(), this);
    }

    private void unregister() {
        inventories.remove(this.rswp.getUUID());
    }
}
