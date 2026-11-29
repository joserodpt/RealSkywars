package joserodpt.realskywars.plugin.commands;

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

import dev.triumphteam.cmd.bukkit.annotation.Permission;
import dev.triumphteam.cmd.core.annotation.Command;
import dev.triumphteam.cmd.core.annotation.Default;
import dev.triumphteam.cmd.core.annotation.Optional;
import dev.triumphteam.cmd.core.annotation.SubCommand;
import dev.triumphteam.cmd.core.annotation.Suggestion;
import joserodpt.realskywars.api.RealSkywarsAPI;
import joserodpt.realskywars.api.chests.RSWChest;
import joserodpt.realskywars.api.chests.TierViewer;
import joserodpt.realskywars.api.config.RSWConfig;
import joserodpt.realskywars.api.config.RSWHologramConfig;
import joserodpt.realskywars.api.config.RSWLanguage;
import joserodpt.realskywars.api.config.TranslatableLine;
import joserodpt.realskywars.api.config.TranslatableList;
import joserodpt.realskywars.api.kits.KitInventory;
import joserodpt.realskywars.api.kits.RSWKit;
import joserodpt.realskywars.api.managers.MapManagerAPI;
import joserodpt.realskywars.api.managers.holograms.HologramType;
import joserodpt.realskywars.api.managers.holograms.RSWLobbyHologram;
import joserodpt.realskywars.api.managers.TransactionManager;
import joserodpt.realskywars.api.managers.world.RSWWorld;
import joserodpt.realskywars.api.map.RSWMap;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.shop.RSWBuyableItem;
import joserodpt.realskywars.api.utils.Format;
import joserodpt.realskywars.api.utils.WorldEditUtils;
import joserodpt.realskywars.plugin.gui.GUIManager;
import joserodpt.realskywars.plugin.gui.guis.KitSettingsGUI;
import joserodpt.realskywars.plugin.gui.guis.MapDashboardGUI;
import joserodpt.realskywars.plugin.gui.guis.MapsListGUI;
import joserodpt.realskywars.plugin.gui.guis.PlayerGUI;
import joserodpt.realskywars.plugin.gui.guis.PlayerItemsGUI;
import joserodpt.realskywars.plugin.gui.guis.SettingsGUI;
import joserodpt.realskywars.plugin.gui.guis.ShopGUI;
import joserodpt.realskywars.plugin.gui.guis.LuckyBlockEditorGUI;
import joserodpt.realskywars.plugin.listeners.LuckyBlockRewards;
import joserodpt.realutils.dialog.Dialogs;
import joserodpt.realutils.item.ItemStackSpringer;
import joserodpt.realutils.BuildInfo;
import joserodpt.realutils.sound.Sfx;
import joserodpt.realutils.text.Text;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.COINS;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.PLAYERS;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.ROOMS;

@Command(value = "realskywars", alias = {"sw", "rsw"})
public class RealSkywarsCMD extends BaseCommandWA {

    private final String onlyPlayer = "[RealSkywars] Only players can run this command.";
    private static final String INVALID_NAME = "&cNames can only use letters, digits, _ and -.";

    /**
     * Map and kit names end up as world folder names, YAML keys and file names, where a dot, a slash or
     * a space breaks things (a dot is a YAML path separator), so only allow the safe characters.
     */
    private static boolean isValidName(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]+");
    }
    public RealSkywarsAPI rs;

    public RealSkywarsCMD(RealSkywarsAPI rs) {
        this.rs = rs;
    }

    @Default
    @SuppressWarnings("unused")
    public void defaultCommand(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            if (p.getPlayer().isOp() || p.getPlayer().hasPermission("rsw.admin")) {
                GUIManager.openPluginMenu(p, rs);
            } else {
                MapsListGUI.open(p);
            }
        } else {
            BuildInfo.sendAbout(commandSender, rs.getPlugin(), "&f&lReal&b&lSkywars&r");
        }
    }

    @SubCommand(value = "reload", alias = "rl")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void reloadcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            this.rs.reload();
            TranslatableLine.CMD_CONFIG_RELOAD.send(p, true);
        } else {
            this.rs.reload();
            commandSender.sendMessage("Reloaded RealSkywars configuration - version: " + rs.getPlugin().getDescription().getVersion());
            TranslatableLine.CMD_CONFIG_RELOAD.sendDefault(commandSender, true);
        }
    }

    @SubCommand("list")
    @Permission("rsw.list")
    @SuppressWarnings("unused")
    public void listcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            Collection<RSWMap> tmp = rs.getMapManagerAPI().getMaps(MapManagerAPI.MapGamemodes.ALL);
            p.sendMessage(TranslatableLine.CMD_MAPS.with(ROOMS, "" + tmp.size()).get(p));
            for (RSWMap s : tmp) {
                TextComponent a = new TextComponent(Text.color("&7- &f" + s.getDisplayName()));
                a.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/rsw map " + s.getName()));
                a.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(Text.color("&fClick to open &b" + s.getDisplayName() + "&f settings!")).create()));
                p.getPlayer().spigot().sendMessage(a);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("kits")
    @Permission("rsw.kits")
    @SuppressWarnings("unused")
    public void kitscmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            PlayerItemsGUI ds = new PlayerItemsGUI(p, RSWBuyableItem.ItemCategory.KIT);
            ds.openInventory(p);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "duplicate", alias = {"dup", "copy"})
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw duplicate <map> <new_name>")
    @SuppressWarnings("unused")
    public void duplicatecmd(final CommandSender commandSender, @Suggestion("#maps") String originalName, String newName) {
        RSWMap original = rs.getMapManagerAPI().getMap(originalName);
        if (original == null) {
            TranslatableLine.CMD_NO_MAP_FOUND.sendDefault(commandSender, true);
            return;
        }
        if (!isValidName(newName)) {
            Text.send(commandSender, rs.getLanguageManagerAPI().getPrefix() + INVALID_NAME);
            return;
        }
        if (rs.getMapManagerAPI().getMap(newName) != null) {
            Text.send(commandSender, TranslatableLine.MAP_EXISTS.getDefault());
            return;
        }
        try {
            rs.getMapManagerAPI().duplicateMap(original, newName);
            Text.send(commandSender, "&aMap duplicated with success!");
        } catch (Exception e) {
            Text.send(commandSender, "&cError duplicating map: " + e.getMessage());
        }
    }

    @SubCommand("kit")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void kitcmd(final CommandSender commandSender, KIT_OPERATION action, @Suggestion("#kits") String name, @Optional Double cost) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);

            if (action == null) {
                p.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "Unknown kit command syntax.");
                return;
            }
            switch (action) {
                case CREATE:
                    if (cost == null) {
                        p.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "Cost value not accepted.");
                        return;
                    }

                    if (!isValidName(Text.strip(Text.color(name)))) {
                        Text.send(commandSender, rs.getLanguageManagerAPI().getPrefix() + INVALID_NAME);
                        return;
                    }

                    if (rs.getKitManagerAPI().getKit(name) == null) {
                        RSWKit k = new RSWKit(Text.strip(Text.color(name)), name, cost, new KitInventory(p.getPlayer().getInventory().getContents()));
                        KitSettingsGUI m = new KitSettingsGUI(k, p.getUUID());
                        m.openInventory(p);
                    } else {
                        TranslatableLine.KIT_EXISTS.send(p, true);
                    }
                    break;
                case DELETE:
                    RSWKit k2 = rs.getKitManagerAPI().getKit(name);
                    if (k2 != null) {
                        final Runnable unregister = () -> {
                            rs.getKitManagerAPI().unregisterKit(k2);
                            TranslatableLine.KIT_DELETE.send(p, true);
                        };
                        if (!Dialogs.confirm(p.getPlayer(), "&9Kit &8| &fDelete",
                                "&fDelete the &b" + name + " &fkit? Players who bought it lose it.", "&cDelete", null, unregister, null)) {
                            unregister.run();
                        }
                    } else {
                        TranslatableLine.KIT_NOT_FOUND.send(p, true);
                    }
                    break;
                case GIVE:
                    RSWKit k3 = rs.getKitManagerAPI().getKit(name);
                    if (k3 != null) {
                        k3.give(p);
                        p.playSound(Sound.ENTITY_VILLAGER_YES, 50, 50);
                    } else {
                        TranslatableLine.KIT_NOT_FOUND.send(p, true);
                    }
                    break;
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("shop")
    @Permission("rsw.shop")
    @SuppressWarnings("unused")
    public void shopcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            if (!RSWConfig.file().getBoolean("Config.Shops.Enable-Shop")) {
                return;
            }
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            ShopGUI ss = new ShopGUI(p, RSWBuyableItem.ItemCategory.CAGE_BLOCK);
            ss.openInventory(p);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "spectatorshop", alias = "specshop")
    @Permission("rsw.spectatorshop")
    @SuppressWarnings("unused")
    public void spectatorshopcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            if (!RSWConfig.file().getBoolean("Config.Shops.Enable-Spectator-Shop")) {
                return;
            }

            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            ShopGUI ss = new ShopGUI(p, RSWBuyableItem.ItemCategory.SPEC_SHOP);
            ss.openInventory(p);
            Sfx.NAVIGATE.play(p.getPlayer());
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("play")
    @SuppressWarnings("unused")
    public void playcmd(final CommandSender commandSender, RSWMap.GameMode type) {
        if (commandSender instanceof Player) {
            Player pobj = (Player) commandSender;
            if (RSWConfig.file().getBoolean("Config.Bungeecord.Enabled")) {
                pobj.kickPlayer(TranslatableLine.BUNGEECORD_KICK_MESSAGE.getSingle());
                return;
            }

            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(pobj);
            if (type != null && p != null && p.getPlayer() != null) {
                if (!(p.getState() == RSWPlayer.PlayerState.CAGE)) {
                    rs.getMapManagerAPI().findNextMap(p, type);
                } else {
                    TranslatableLine.CMD_ALREADY_IN_MATCH.send(p, true);
                }
            } else {
                TranslatableLine.CMD_NO_MAP_FOUND.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "balance", alias = "bal")
    @Permission("rsw.coins")
    @WrongUsage("&c/rsw bal")
    @SuppressWarnings("unused")
    public void balancecmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            Text.send(p.getPlayer(), TranslatableLine.CMD_COINS.with(COINS, rs.getCurrencyAdapterAPI().getCoinsFormatted(p)).get(p));
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("coins")
    @Permission("rsw.coins")
    @WrongUsage("&c/rsw coins <send;add;set;remove> <name> <coins>")
    @SuppressWarnings("unused")
    public void coinscmd(final CommandSender commandSender, TransactionManager.Operations o, Player target, Double coins) {
        if (o == null) {
            Text.send(commandSender, RealSkywarsAPI.getInstance().getLanguageManagerAPI().getPrefix() + "Invalid operation type.");
            return;
        }

        RSWPlayer search = rs.getPlayerManagerAPI().getPlayer(target);

        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);

            if (search == null) {
                TranslatableLine.NO_PLAYER_FOUND.send(p, true);
                return;
            }

            new TransactionManager(search, p, coins, o, true);
        } else {
            if (search == null) {
                TranslatableLine.NO_PLAYER_FOUND.sendDefault(commandSender, true);
                return;
            }

            new TransactionManager(search, coins, o, true);
        }
    }

    @SubCommand("verifylang")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void verifylangcmd(final CommandSender commandSender) {
        Text.send(commandSender, "&aLanguage Verification Started.");

        for (RSWLanguage langObj : rs.getLanguageManagerAPI().getLanguages()) {
            String languageName = langObj.getKey();
            Text.send(commandSender, "&6Checking language &b" + languageName + "&6...");
            Text.send(commandSender, "&6Checking for missing translations in strings...");
            for (TranslatableLine value : TranslatableLine.values()) {
                if (value.getPath().startsWith(".")) {
                    String val = value.getInLanguage(languageName);
                    if (val.isEmpty()) {
                        Text.send(commandSender, "&cMissing translation for &9" + value.name() + " &cin language &b" + languageName);
                    }
                }
            }

            Text.send(commandSender, "&6Checking for missing translations in lists...");
            for (TranslatableList value : TranslatableList.values()) {
                List<String> tmp = value.getInLanguage(languageName);
                if (tmp == null || tmp.isEmpty()) {
                    Text.send(commandSender, "&cMissing translation for &9" + value.name() + " &cin language &b" + languageName);
                }
            }
        }

        Text.send(commandSender, "&fLanguage Verification Finished.");
    }

    @SubCommand("setspectator")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void setspectator(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            RSWMap sw = rs.getMapManagerAPI().getMap(p.getWorld());
            if (sw != null) {
                if (sw.isUnregistered()) {
                    sw.setSpectatorLocation(p.getLocation());
                    TranslatableLine.CMD_SPEC_SET.send(p, true);
                } else {
                    TranslatableLine.MAP_UNREGISTER_TO_EDIT.send(p, true);
                }
            } else {
                TranslatableLine.CMD_NO_MAP_FOUND.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "settings", alias = "s")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void settings(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            SettingsGUI.open(p, rs);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    //only the trailing argument may be optional, so listing lives in its own subcommand
    @SubCommand(value = "hologram", alias = {"holo"})
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw hologram create <name> <type>, /rsw hologram delete <name>, or /rsw holograms to list them")
    @SuppressWarnings("unused")
    public void hologram(final CommandSender commandSender, @Suggestion("#hologramactions") String action,
                         @Suggestion("#holograms") String name, @Optional @Suggestion("#hologramtypes") String type) {
        String prefix = rs.getLanguageManagerAPI().getPrefix();

        switch (action.toLowerCase()) {
            case "create":
                hologramCreate(commandSender, prefix, name, type);
                break;
            case "delete":
            case "remove":
                hologramDelete(commandSender, prefix, name);
                break;
            case "list":
                hologramList(commandSender, prefix);
                break;
            default:
                Text.send(commandSender, prefix + "&cUnknown action &f" + action + "&c. Use create or delete, or /rsw holograms to list them.");
        }
    }

    @SubCommand(value = "luckyblock", alias = {"lb", "luckyblocks"})
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void luckyblock(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            new LuckyBlockEditorGUI((Player) commandSender).open();
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "luckyblockadd", alias = {"lbadd"})
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw lbadd [weight] - saves the item in your hand as a lucky block reward")
    @SuppressWarnings("unused")
    public void luckyblockadd(final CommandSender commandSender, @Optional Double weight) {
        String prefix = rs.getLanguageManagerAPI().getPrefix();
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage(onlyPlayer);
            return;
        }

        ItemStack hand = ((Player) commandSender).getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            Text.send(commandSender, prefix + "&cHold the item to add as a reward.");
            return;
        }

        double w = weight == null || weight < 0 ? 1 : weight;
        LuckyBlockRewards.addItem(hand, w);
        Text.send(commandSender, prefix + "&aAdded &f" + hand.getAmount() + "x " + Text.beautifyMaterialName(hand.getType())
                + " &aas a lucky block reward with weight &f" + Format.formatDouble(w) + "&a.");
    }

    @SubCommand(value = "holograms", alias = {"hololist"})
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void holograms(final CommandSender commandSender) {
        hologramList(commandSender, rs.getLanguageManagerAPI().getPrefix());
    }

    private void hologramCreate(final CommandSender commandSender, String prefix, String name, String type) {
        if (!(commandSender instanceof Player)) {
            //the hologram is placed where the sender stands
            commandSender.sendMessage(onlyPlayer);
            return;
        }

        if (name == null || type == null) {
            Text.send(commandSender, prefix + "&cUsage: /rsw hologram create <name> <type>");
            return;
        }

        HologramType hologramType = HologramType.getByName(type);
        if (hologramType == null) {
            Text.send(commandSender, prefix + "&cUnknown hologram type &f" + type + "&c. Available: &f" + hologramTypeNames());
            return;
        }

        if (!rs.getLobbyHologramManagerAPI().isValidNewId(name)) {
            Text.send(commandSender, prefix + "&c&f" + name + "&c is already taken or contains characters other than letters, digits, - and _.");
            return;
        }

        Player player = (Player) commandSender;
        RSWLobbyHologram created = rs.getLobbyHologramManagerAPI().createHologram(name, hologramType, player.getLocation());
        if (created == null) {
            Text.send(commandSender, prefix + "&cCould not create the hologram. See the console for details.");
            return;
        }

        Sfx.NAVIGATE.play(player);
        Text.send(commandSender, prefix + "&fPlaced hologram &b" + created.getId() + " &7(" + hologramType.name() + ")&f here.");
        if (!created.isActive()) {
            Text.send(commandSender, prefix + "&cNo hologram plugin is installed, so it will not be visible. Install HolographicDisplays or DecentHolograms.");
        }
    }

    private void hologramDelete(final CommandSender commandSender, String prefix, String name) {
        if (name == null) {
            Text.send(commandSender, prefix + "&cUsage: /rsw hologram delete <name>");
            return;
        }

        //one placed in a world that isn't loaded is only in holograms.yml, and is deleted from there
        boolean inConfig = RSWHologramConfig.file() != null && RSWHologramConfig.file().contains("Holograms." + name);
        if (rs.getLobbyHologramManagerAPI().getHologram(name) == null && !inConfig) {
            Text.send(commandSender, prefix + "&cThere is no hologram named &f" + name + "&c.");
            return;
        }

        rs.getLobbyHologramManagerAPI().removeHologram(name);
        if (commandSender instanceof Player) {
            Player player = (Player) commandSender;
            Sfx.REMOVE.play(player);
        }
        Text.send(commandSender, prefix + "&fRemoved hologram &b" + name + "&f.");
    }

    private void hologramList(final CommandSender commandSender, String prefix) {
        Collection<RSWLobbyHologram> holograms = rs.getLobbyHologramManagerAPI().getHolograms();
        if (holograms.isEmpty()) {
            Text.send(commandSender, prefix + "&fThere are no holograms. Place one with &b/rsw hologram create <name> <type>&f.");
            return;
        }

        Text.send(commandSender, prefix + "&fHolograms &7(" + holograms.size() + ")&f:");
        for (RSWLobbyHologram holo : holograms) {
            String where = holo.getLocation() == null ? "&cunknown location"
                    : "&7" + holo.getLocation().getWorld().getName() + " " + holo.getLocation().getBlockX() + ", "
                    + holo.getLocation().getBlockY() + ", " + holo.getLocation().getBlockZ();
            String line = "&7- &b" + holo.getId() + " &7(" + holo.getType().name() + ") " + where
                    + (holo.isActive() ? "" : " &cnot rendered");

            if (commandSender instanceof Player && holo.getLocation() != null) {
                TextComponent a = new TextComponent(Text.color(line));
                a.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/rsw hologramtp " + holo.getId()));
                a.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(Text.color("&fClick to teleport to &b" + holo.getId())).create()));
                ((Player) commandSender).spigot().sendMessage(a);
            } else {
                Text.send(commandSender, line);
            }
        }
    }

    @SubCommand("hologramtp")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw hologramtp <name>")
    @SuppressWarnings("unused")
    public void hologramtp(final CommandSender commandSender, @Suggestion("#holograms") String name) {
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage(onlyPlayer);
            return;
        }

        RSWLobbyHologram holo = rs.getLobbyHologramManagerAPI().getHologram(name);
        if (holo == null || holo.getLocation() == null) {
            Text.send(commandSender, rs.getLanguageManagerAPI().getPrefix() + "&cThere is no hologram named &f" + name + "&c.");
            return;
        }

        ((Player) commandSender).teleport(holo.getLocation());
    }

    private static String hologramTypeNames() {
        return Arrays.stream(HologramType.values()).map(Enum::name).collect(Collectors.joining(", "));
    }

    @SubCommand("lobby")
    @Permission("rsw.lobby")
    @SuppressWarnings("unused")
    public void lobbycmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            if (p.getMatch() == null) {
                rs.getLobbyManagerAPI().tpToLobby(p);
            } else {
                TranslatableLine.CMD_MATCH_CANCEL.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("forcestart")
    @Permission("rsw.forcestart")
    @SuppressWarnings("unused")
    public void forcestartcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(Bukkit.getPlayer(commandSender.getName()));
            if (p.isInMatch()) {
                p.sendMessage(p.getMatch().forceStart(p));
            } else {
                TranslatableLine.CMD_CNO_MATCH.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("addsharik")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void addsharik(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            if (p.isInMatch()) {
                p.getMatch().addPlayer(new RSWPlayer(true));
                p.sendMessage(Text.color("&6&lEXPERIMENTAL FEATURE. &eCAN RESULT IN SERVER & CLIENT CRASHES. &fAdded Null Player"));
            } else {
                TranslatableLine.CMD_CNO_MATCH.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("leave")
    @Permission("rsw.leave")
    @SuppressWarnings("unused")
    public void leavecmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            if (p.isInMatch()) {
                p.getMatch().removePlayer(p);
            } else {
                TranslatableLine.CMD_CNO_MATCH.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("setlobby")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void setlobby(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            RSWConfig.file().set("Lobby.World", p.getLocation().getWorld().getName());
            RSWConfig.file().set("Lobby.X", p.getLocation().getX());
            RSWConfig.file().set("Lobby.Y", p.getLocation().getY());
            RSWConfig.file().set("Lobby.Z", p.getLocation().getZ());
            RSWConfig.file().set("Lobby.Yaw", p.getLocation().getYaw());
            RSWConfig.file().set("Lobby.Pitch", p.getLocation().getPitch());
            RSWConfig.save();
            rs.getLobbyManagerAPI().setLobbyLoc(p.getLocation());
            TranslatableLine.CMD_CLOBBY_SET.send(p, true);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("setwaitinglobby")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void setwaitinglobby(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            saveWaitingLobby(p.getLocation());
            TranslatableLine.CMD_WAITING_LOBBY_SET.send(p, true);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("createwaitinglobby")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void createwaitinglobby(final CommandSender commandSender, final String worldName) {
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage(onlyPlayer);
            return;
        }

        RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
        TranslatableLine.GENERATING_WORLD.send(p, true);

        World w = rs.getWorldManagerAPI().createEmptyWorld(worldName, World.Environment.NORMAL);
        if (w == null) {
            TranslatableLine.CMD_WAITING_LOBBY_CREATE_FAIL.send(p, true);
            return;
        }

        //something to stand on in an otherwise empty void world, same as a new map gets
        w.getBlockAt(0, 64, 0).setType(Material.BEDROCK);
        w.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        w.setGameRule(GameRule.DO_INSOMNIA, false);
        w.setGameRule(GameRule.DO_PATROL_SPAWNING, false);
        //WorldManager#loadWorld is tuned for map worlds, which are restored from a template on reset.
        //A hand built lobby has to keep what the admin builds, and shouldn't be a pvp world.
        w.setPVP(false);
        w.setAutoSave(true);

        Location loc = new Location(w, 0.5, 66, 0.5);
        saveWaitingLobby(loc);

        p.teleport(loc);
        if (p.getPlayer() != null) {
            p.getPlayer().setGameMode(org.bukkit.GameMode.CREATIVE);
        }

        TranslatableLine.CMD_WAITING_LOBBY_CREATED.send(p, true);
    }

    private void saveWaitingLobby(Location loc) {
        RSWConfig.file().set("Waiting-Lobby.World", loc.getWorld().getName());
        RSWConfig.file().set("Waiting-Lobby.X", loc.getX());
        RSWConfig.file().set("Waiting-Lobby.Y", loc.getY());
        RSWConfig.file().set("Waiting-Lobby.Z", loc.getZ());
        RSWConfig.file().set("Waiting-Lobby.Yaw", loc.getYaw());
        RSWConfig.file().set("Waiting-Lobby.Pitch", loc.getPitch());
        RSWConfig.save();
        rs.getLobbyManagerAPI().setWaitingLobbyLoc(loc);
    }

    @SubCommand("finish")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void finishcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            rs.getMapManagerAPI().finishMap(p);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("maps")
    @SuppressWarnings("unused")
    public void mapscmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            if (p.getMatch() == null) {
                MapsListGUI.open(p);
            } else {
                TranslatableLine.CMD_ALREADY_IN_MATCH.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("players")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void playerscmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            p.sendMessage(TranslatableLine.CMD_PLAYERS.with(PLAYERS, rs.getPlayerManagerAPI().getPlayers().size() + "").get(p, true));
            for (RSWPlayer pair : rs.getPlayerManagerAPI().getPlayers()) {
                if (pair.getPlayer() != null) {
                    TextComponent a = new TextComponent(Text.color("&7- &f" + pair.getName()));
                    a.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/rsw player " + pair.getName()));
                    a.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(Text.color("&fClick here to inspect &b" + pair.getName())).create()));
                    p.getPlayer().spigot().sendMessage(a);
                }
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("map")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void mapcmd(final CommandSender commandSender, @Suggestion("#maps") String name) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            RSWMap sw = rs.getMapManagerAPI().getMap(name);
            if (sw != null) {
                MapDashboardGUI r = new MapDashboardGUI(sw, p.getUUID());
                r.openInventory(p);
            } else {
                TranslatableLine.CMD_NO_MAP_FOUND.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("tp")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void tpcmd(final CommandSender commandSender, @Suggestion("#maps") String name) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            if (p != null) {
                p.getPlayer().setGameMode(org.bukkit.GameMode.CREATIVE);
                p.teleport(rs.getMapManagerAPI().getMap(name).getRSWWorld().getWorld().getSpawnLocation());
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("set2chest")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void setchestcmd(final CommandSender commandSender, RSWChest.Tier tt, RSWChest.Type t) throws IOException {
        if (commandSender instanceof Player) {
            final Player p = (Player) commandSender;
            if (tt != null && t != null) {
                tt.set2Chest(t, Arrays.asList(IntStream.range(9, 35).boxed().map(p.getInventory()::getItem).filter(Objects::nonNull).toArray(ItemStack[]::new)));
                Text.send(commandSender, "Itens set for " + tt.name() + " (middle: " + t.name() + ")");
            } else {
                Text.send(commandSender, "Invalid chest tier and/or type.");
            }

            Text.send(commandSender, "Itens set for " + tt.name() + " (middle: " + t.name() + ")");
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("seetier")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void seetiercmd(final CommandSender commandSender, RSWChest.Tier tt, RSWChest.Type t) {
        if (commandSender instanceof Player) {
            Player p = (Player) commandSender;
            TierViewer tv = new TierViewer(rs.getPlayerManagerAPI().getPlayer(p), tt, t);
            tv.openInventory(p);
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("player")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void playercmd(final CommandSender commandSender, Player get) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            RSWPlayer search = rs.getPlayerManagerAPI().getPlayer(get);
            if (search != null) {
                PlayerGUI playg = new PlayerGUI(rs.getPlayerManagerAPI().getPlayer(get), p.getUUID(), search);
                playg.openInventory(p);
            } else {
                TranslatableLine.NO_PLAYER_FOUND.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand("create")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw create <name> <type> <players> or /rsw create <name> <type> <number of teams> <players per team>")
    @SuppressWarnings("unused")
    public void createcmd(final CommandSender commandSender, @Suggestion("#createsuggestions") String mapname, @Suggestion("#worldtype") RSWWorld.WorldType wt, Integer maxPlayersandTeams, @Optional Integer teamPlayers) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);

            if (wt == null) {
                Text.send(commandSender, rs.getLanguageManagerAPI().getPrefix() + "&cInvalid game generation type.");
                return;
            }

            //the schematic's extension is dropped from the map name, so it's the rest that has to be safe
            if (!isValidName(Text.strip(mapname).replace(".schematic", "").replace(".schem", ""))) {
                Text.send(commandSender, rs.getLanguageManagerAPI().getPrefix() + INVALID_NAME);
                return;
            }

            if (wt.equals(RSWWorld.WorldType.SCHEMATIC) && !WorldEditUtils.schemFileExists(mapname)) {
                Text.send(commandSender, rs.getLanguageManagerAPI().getPrefix() + "&cNo " + mapname + "&c found in RealSkywars/maps. Did you forget to add .schem?");
                return;
            }

            if (RSWConfig.file().isSection("Lobby")) {
                RSWMap map = rs.getMapManagerAPI().getMap(mapname);
                if (map == null) {
                    if (teamPlayers == null) {
                        rs.getMapManagerAPI().setupSolo(p, Text.strip(mapname), mapname, wt, maxPlayersandTeams);
                    } else {
                        rs.getMapManagerAPI().setupTeams(p, Text.strip(mapname), mapname, wt, maxPlayersandTeams, teamPlayers);
                    }
                } else {
                    TranslatableLine.MAP_EXISTS.send(p, true);
                }
            } else {
                TranslatableLine.LOBBY_NOT_SET.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "unregister", alias = "unreg")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw unregister <map>")
    @SuppressWarnings("unused")
    public void unregistercmd(final CommandSender commandSender, @Suggestion("#maps") String mapName) {
        RSWMap map = rs.getMapManagerAPI().getMap(mapName);
        if (map != null) {
            if (map.isUnregistered()) {
                TranslatableLine.MAP_ALREADY_UNREGISTERED.sendDefault(commandSender, true);
                return;
            }

            map.setUnregistered(true);
            TranslatableLine.MAP_UNREGISTERED.sendDefault(commandSender, true);
        } else {
            TranslatableLine.CMD_NO_MAP_FOUND.sendDefault(commandSender, true);
        }
    }

    @SubCommand(value = "register", alias = "ref")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw register <map>")
    @SuppressWarnings("unused")
    public void registercmd(final CommandSender commandSender, @Suggestion("#maps") String mapName) {
        RSWMap map = rs.getMapManagerAPI().getMap(mapName);
        if (map != null) {
            if (!map.isUnregistered()) {
                TranslatableLine.MAP_ALREADY_REGISTERED.sendDefault(commandSender, true);
                return;
            }

            map.setUnregistered(false);
            TranslatableLine.MAP_COMMAND_REGISTERED.sendDefault(commandSender, true);
        } else {
            TranslatableLine.CMD_NO_MAP_FOUND.sendDefault(commandSender, true);
        }
    }

    @SubCommand(value = "editmap", alias = "edit")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw edit <map>")
    @SuppressWarnings("unused")
    public void editmapcmd(final CommandSender commandSender, @Suggestion("#maps") String mapName) {
        if (commandSender instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) commandSender);
            RSWMap sw = rs.getMapManagerAPI().getMap(mapName);
            if (sw != null) {
                rs.getMapManagerAPI().editMap(p, sw);
            } else {
                TranslatableLine.CMD_NO_MAP_FOUND.send(p, true);
            }
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    @SubCommand(value = "delete", alias = {"del", "cancel"})
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw delete <map>")
    @SuppressWarnings("unused")
    public void deletecmd(final CommandSender commandSender, @Suggestion("#maps") String mapName) {
        RSWMap map = rs.getMapManagerAPI().getMap(mapName);
        if (map != null) {
            final Runnable delete = () -> {
                rs.getMapManagerAPI().deleteMap(map);
                TranslatableLine.MAP_DELETED.sendDefault(commandSender, true);
            };
            //asked first where the server has dialogs; the console, and servers without, delete straight away
            if (!(commandSender instanceof Player) || !Dialogs.confirm((Player) commandSender, "&9" + map.getName() + " &8| &fDelete",
                    "&fDelete &b" + map.getName() + "&f? Its world and settings are removed for good.", "&cDelete", null, delete, null)) {
                delete.run();
            }
        } else {
            TranslatableLine.CMD_NO_MAP_FOUND.sendDefault(commandSender, true);
        }
    }

    @SubCommand(value = "rename", alias = "ren")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw rename <map>")
    @SuppressWarnings("unused")
    public void renamecmd(final CommandSender commandSender, @Suggestion("#maps") final String mapName, final String displayName) {
        RSWMap map = rs.getMapManagerAPI().getMap(mapName);
        if (map != null) {
            map.setDisplayName(displayName);
            map.save(RSWMap.Data.SETTINGS, true);
            TranslatableLine.MAP_RENAMED.sendDefault(commandSender, true);
        } else {
            TranslatableLine.CMD_NO_MAP_FOUND.sendDefault(commandSender, true);
        }
    }

    @SubCommand("reset")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw reset <map>")
    @SuppressWarnings("unused")
    public void resetcmd(final CommandSender commandSender, @Suggestion("#maps") String mapSTR) {
        //the console gets the default language, like the other admin commands
        RSWPlayer p = commandSender instanceof Player ? rs.getPlayerManagerAPI().getPlayer((Player) commandSender) : null;
        RSWMap map = rs.getMapManagerAPI().getMap(mapSTR);
        if (map != null) {
            final Runnable reset = () -> {
                send(commandSender, p, TranslatableLine.ARENA_RESET);
                map.reset();
                send(commandSender, p, TranslatableLine.MAP_RESET_DONE);
            };
            if (!(commandSender instanceof Player) || !Dialogs.confirm((Player) commandSender, "&9" + map.getName() + " &8| &fReset",
                    "&fReset &b" + map.getName() + "&f? Every player in it is sent out.", "&cReset", null, reset, null)) {
                reset.run();
            }
        } else {
            send(commandSender, p, TranslatableLine.CMD_NO_MAP_FOUND);
        }
    }

    private static void send(CommandSender sender, RSWPlayer p, TranslatableLine line) {
        if (p != null) {
            line.send(p, true);
        } else {
            line.sendDefault(sender, true);
        }
    }

    @SubCommand("refreshLeaderboards")
    @Permission("rsw.admin")
    @SuppressWarnings("unused")
    public void refreshLeaderboardscmd(final CommandSender commandSender) {
        rs.getLeaderboardManagerAPI().refreshLeaderboards();
        Text.send(commandSender, "Leaderboards Refreshed.");
    }

    @SubCommand("item2config")
    @Permission("rsw.admin")
    @WrongUsage("&c/rsw item2config")
    @SuppressWarnings("unused")
    public void item2configcmd(final CommandSender commandSender) {
        if (commandSender instanceof Player) {
            Player p = (Player) commandSender;
            RSWConfig.file().set("Config.Item", ItemStackSpringer.getItemSerialized(p.getInventory().getItemInMainHand()));
            RSWConfig.save();
        } else {
            commandSender.sendMessage(onlyPlayer);
        }
    }

    public enum KIT_OPERATION {CREATE, DELETE, GIVE}
}