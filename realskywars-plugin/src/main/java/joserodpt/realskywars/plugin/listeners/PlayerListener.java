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

import joserodpt.realskywars.api.Debugger;
import joserodpt.realskywars.api.RealSkywarsAPI;
import joserodpt.realskywars.api.chests.RSWChest;
import joserodpt.realskywars.api.config.RSWConfig;
import joserodpt.realskywars.api.config.TranslatableLine;
import joserodpt.realskywars.api.effects.RSWBowTrail;
import joserodpt.realskywars.api.managers.MapManagerAPI;
import joserodpt.realskywars.api.map.RSWMap;
import joserodpt.realskywars.api.map.modes.teams.TeamSelectorGUI;
import joserodpt.realskywars.api.map.modes.teams.TeamsMode;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.player.RSWPlayerItems;
import joserodpt.realskywars.api.shop.RSWBuyableItem;
import joserodpt.realskywars.api.utils.PlayerHeads;
import joserodpt.realskywars.api.utils.bedrock.BedrockForms;
import joserodpt.realskywars.plugin.gui.GUIManager;
import joserodpt.realskywars.plugin.gui.bedrock.BedrockMenus;
import joserodpt.realskywars.plugin.gui.guis.MapSettingsGUI;
import joserodpt.realskywars.plugin.gui.guis.MapsListGUI;
import joserodpt.realskywars.plugin.gui.guis.PlayerGUI;
import joserodpt.realskywars.plugin.gui.guis.PlayerItemsGUI;
import joserodpt.realskywars.plugin.gui.guis.ShopGUI;
import joserodpt.realskywars.plugin.gui.guis.VoteGUI;
import joserodpt.realutils.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.block.Sign;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class PlayerListener implements Listener {
    private final RealSkywarsAPI rs;

    //Geyser fires several interact events for one Bedrock tap, which would open a form more than once
    private final Map<UUID, Long> bedrockMenuCooldown = new HashMap<>();

    public PlayerListener(RealSkywarsAPI rs) {
        this.rs = rs;
    }

    //true if this Bedrock player opened a menu in the last 600ms; Java players are never held back
    private boolean bedrockTapRepeated(RSWPlayer p) {
        if (!BedrockForms.isBedrock(p)) {
            return false;
        }
        long now = System.currentTimeMillis();
        Long last = bedrockMenuCooldown.put(p.getUUID(), now);
        return last != null && now - last < 600;
    }

    //the bow in the cage: owned kits, or the kit shop when kits are bought per match
    private void openKitMenu(RSWPlayer p) {
        if (BedrockForms.isBedrock(p)) {
            boolean sent = RSWConfig.file().getBoolean("Config.Shops.Only-Buy-Kits-Per-Match") ? BedrockMenus.openKitShop(p) : BedrockMenus.openKits(p);
            if (sent) {
                return;
            }
        }
        //opens the kit shop itself when kits are bought per match
        PlayerItemsGUI v = new PlayerItemsGUI(p, RSWBuyableItem.ItemCategory.KIT);
        v.openInventory(p);
    }

    //block commands
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        RSWPlayer rsw = rs.getPlayerManagerAPI().getPlayer(player);
        if (rsw != null && rsw.getPlayer() != null && rsw.isInMatch() && !player.isOp()) {
            String command = event.getMessage();
            boolean block = true;
            for (String s : RSWConfig.file().getStringList("Config.Allowed-Commands")) {
                if (command.startsWith("/" + s)) {
                    block = false;
                    break;
                }
            }
            if (block) {
                TranslatableLine.BLOCKED_COMMAND.send(rsw, true);
                Debugger.print(PlayerListener.class, "blocked " + command + " for " + event.getPlayer());
                event.setCancelled(true);
            }
        }
    }

    //special items handling
    @EventHandler
    public void onItemPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player) {
            RSWPlayer gp = rs.getPlayerManagerAPI().getPlayer((Player) e.getEntity());
            if (gp == null) {
                return;
            }
            switch (gp.getState()) {
                case SPECTATOR:
                case EXTERNAL_SPECTATOR:
                    e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onArrowPickup(PlayerPickupArrowEvent e) {
        RSWPlayer gp = rs.getPlayerManagerAPI().getPlayer(e.getPlayer());
        if (gp == null) {
            return;
        }
        switch (gp.getState()) {
            case SPECTATOR:
            case EXTERNAL_SPECTATOR:
                e.setCancelled(true);
        }
    }

    @EventHandler
    public void onClickItems(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer((Player) e.getWhoClicked());
            if (p != null) {
                switch (p.getState()) {
                    case SPECTATOR:
                    case EXTERNAL_SPECTATOR:
                    case CAGE:
                        e.setCancelled(true);
                        break;
                }
            }
        }
    }

    @EventHandler
    public void items(PlayerInteractEvent e) {
        RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(e.getPlayer());
        if (p == null) {
            return;
        }
        switch (e.getAction()) {
            case PHYSICAL:
                if (e.getClickedBlock() == null) {
                    break;
                }
                //spectators trample farmland and trigger pressure plates and tripwires like anyone else
                if (p.getState() == RSWPlayer.PlayerState.SPECTATOR || p.getState() == RSWPlayer.PlayerState.EXTERNAL_SPECTATOR) {
                    e.setCancelled(true);
                    break;
                }
                if (RSWConfig.file().getBoolean("Config.Pressure-Plate-Join-Game") && rs.getLobbyManagerAPI().getLobbyLocation() != null && e.getPlayer().getWorld().equals(rs.getLobbyManagerAPI().getLobbyLocation().getWorld())) {
                    switch (e.getClickedBlock().getType()) {
                        case STONE_PRESSURE_PLATE:
                            e.getPlayer().performCommand("rsw play SOLO");
                            break;
                        case HEAVY_WEIGHTED_PRESSURE_PLATE:
                            e.getPlayer().performCommand("rsw play TEAMS");
                            break;
                    }
                }
                break;
            case RIGHT_CLICK_BLOCK:
            case RIGHT_CLICK_AIR:
                if (p != null) {
                    ItemStack hand = e.getPlayer().getInventory().getItemInMainHand();
                    if (p.getPlayer() != null && p.getPlayer().isOp()) {
                        if (RSWPlayerItems.ITEM_SETINGS.matches(p, hand)) {
                            RSWMap map = rs.getMapManagerAPI().getMap(p.getPlayer().getWorld());
                            if (map != null && map.isUnregistered()) {
                                MapSettingsGUI m = new MapSettingsGUI(p, map);
                                m.openInventory(p);
                                return;
                            }
                        } else if (RSWPlayerItems.ITEM_SAVE.matches(p, hand)) {
                            p.getPlayer().performCommand("rsw finish");
                            return;
                        }
                    }
                    if (p.isInMatch()) {
                        //the leave item is shared by both states and can be reconfigured
                        if ((p.getState() == RSWPlayer.PlayerState.CAGE
                                || p.getState() == RSWPlayer.PlayerState.SPECTATOR
                                || p.getState() == RSWPlayer.PlayerState.EXTERNAL_SPECTATOR)
                                && RSWPlayerItems.ITEM_LEAVE.matches(p, hand)) {
                            e.setCancelled(true);
                            p.getMatch().removePlayer(p);
                            return;
                        }

                        //checked before the material switch below, so a reconfigured item can't fall through it
                        if (p.getState() == RSWPlayer.PlayerState.CAGE
                                && p.getMatch() instanceof TeamsMode
                                && p.getMatch().isManualTeamSelection()
                                && RSWPlayerItems.ITEM_TEAMSELECT.matches(p, hand)) {
                            e.setCancelled(true);
                            if (bedrockTapRepeated(p)) {
                                return;
                            }
                            TeamSelectorGUI.open(p, (TeamsMode) p.getMatch());
                            e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                            return;
                        }

                        switch (p.getState()) {
                            case PLAYING:
                                //fill chests, unless another plugin (a region, a lock) stopped the open
                                if (e.getClickedBlock() != null && e.useInteractedBlock() != Event.Result.DENY && e.getClickedBlock().getState() instanceof Chest) {
                                    RSWChest chest = p.getMatch().getChest(e.getClickedBlock().getLocation());
                                    if (chest != null) {
                                        chest.populate();
                                        if (chest.isOpened()) {
                                            Bukkit.getScheduler().scheduleSyncDelayedTask(rs.getPlugin(), () -> chest.startTasks(p.getMatch()), 1);
                                        }
                                    }
                                }
                                if (e.getPlayer().getInventory().getItemInMainHand() != null && e.getPlayer().getInventory().getItemInMainHand().getType() == Material.COMPASS) {
                                    e.setCancelled(true);
                                    rs.getPlayerManagerAPI().trackPlayer(p);
                                }
                                break;
                            case CAGE:
                                switch (e.getPlayer().getInventory().getItemInMainHand().getType()) {
                                    case BOW:
                                        e.setCancelled(true);
                                        if (bedrockTapRepeated(p)) {
                                            break;
                                        }
                                        openKitMenu(p);
                                        e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                                        break;
                                    case MINECART:
                                        e.setCancelled(true);
                                        p.getMatch().removePlayer(p);
                                        break;
                                    case HOPPER:
                                        e.setCancelled(true);
                                        if (bedrockTapRepeated(p) || !VoteGUI.canVoteNow(p)) {
                                            break;
                                        }
                                        if (!BedrockForms.isBedrock(p) || !BedrockMenus.openVote(p)) {
                                            new VoteGUI(p).openInventory(p.getPlayer());
                                        }
                                        break;
                                }
                                break;
                            case SPECTATOR:
                            case EXTERNAL_SPECTATOR:
                                switch (e.getPlayer().getInventory().getItemInMainHand().getType()) {
                                    case TOTEM_OF_UNDYING:
                                        e.setCancelled(true);
                                        e.getPlayer().performCommand("rsw play " + p.getMatch().getGameMode().name());
                                        break;
                                    case MAP:
                                        e.setCancelled(true);
                                        e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                                        GUIManager.openSpectate(p);
                                        break;
                                    case MINECART:
                                        e.setCancelled(true);
                                        p.getMatch().removePlayer(p);
                                        break;
                                    case EMERALD:
                                        e.setCancelled(true);
                                        if (RSWConfig.file().getBoolean("Config.Shops.Enable-Spectator-Shop")) {
                                            ShopGUI ss = new ShopGUI(p, RSWBuyableItem.ItemCategory.SPEC_SHOP);
                                            ss.openInventory(p);
                                            e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                                        }
                                        break;
                                    default:
                                        e.setCancelled(true);
                                        break;
                                }
                                break;
                        }
                    }
                }

                //sign join
                if (e.getClickedBlock() != null) {
                    if (e.getClickedBlock().getState() instanceof Sign) {
                        Sign sign = (Sign) e.getClickedBlock().getState();
                        if (Text.strip(sign.getLine(0)).equals(Text.strip(rs.getLanguageManagerAPI().getPrefix()))) {
                            String mapName = Text.strip(sign.getLine(1));
                            RSWMap game = rs.getMapManagerAPI().getMap(mapName);

                            if (game != null) {
                                if (e.getPlayer().isSneaking() && (e.getPlayer().isOp() || e.getPlayer().hasPermission("rs.admin"))) {
                                    //remove sign
                                    game.removeSign(e.getClickedBlock());
                                } else {
                                    game.addPlayer(p);
                                }
                            } else {
                                TranslatableLine.CMD_NO_MAP_FOUND.send(p, true);
                            }
                        }
                    }
                }


                if (rs.getLobbyManagerAPI().isInLobby(p.getLocation().getWorld())) {
                    if (e.getPlayer().getInventory().getItemInMainHand() != null && e.getPlayer().getInventory().getItemInMainHand().hasItemMeta()) {
                        switch (e.getPlayer().getInventory().getItemInMainHand().getType()) {
                            case BOOK:
                            case PLAYER_HEAD:
                                e.setCancelled(true);
                                GUIManager.openPlayerProfile(p);
                                e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                                break;
                            case NETHER_STAR:
                                e.setCancelled(true);
                                MapsListGUI.open(p);
                                e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                                break;
                            case EMERALD:
                                e.setCancelled(true);
                                if (RSWConfig.file().getBoolean("Config.Shops.Enable-Shop")) {
                                    ShopGUI ss = new ShopGUI(p, RSWBuyableItem.ItemCategory.CAGE_BLOCK);
                                    ss.openInventory(p);
                                    e.getPlayer().playSound(e.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 50, 50);
                                }

                                break;
                        }
                    }
                }
                break;
        }
    }

    //player block interactions

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(event.getPlayer());

        if (event.getPlayer().isOp()) {
            if (event.getBlock().getType() == Material.BEACON) {
                Location loc = event.getBlock().getLocation();

                RSWMap mp = rs.getMapManagerAPI().getMap(event.getBlock().getLocation().getWorld());
                if (mp != null && mp.isUnregistered()) {
                    mp.removeCage(loc);
                    Text.send(event.getPlayer(), rs.getLanguageManagerAPI().getPrefix() + "&cYou removed this cage.");
                    return;
                }
            }

            if (event.getBlock().getType() == Material.CHEST) {
                Location loc = event.getBlock().getLocation();

                RSWMap mp = rs.getMapManagerAPI().getMap(event.getBlock().getLocation().getWorld());
                if (mp != null && mp.isUnregistered()) {
                    mp.removeChest(loc);
                    Text.send(event.getPlayer(), rs.getLanguageManagerAPI().getPrefix() + "&cYou removed this chest.");
                    return;
                }
            }
        }

        if (p != null) {
            switch (p.getState()) {
                case PLAYING:
                    if (event.getBlock().getType() == Material.CHEST) {
                        RSWChest chest = p.getMatch().getChest(event.getBlock().getLocation());
                        if (chest != null) {
                            if (chest.isOpened()) {
                                chest.clearHologram();
                                chest.cancelTasks();
                            } else {
                                chest.populate();
                            }
                        }
                    }
                    break;
                case SPECTATOR:
                case EXTERNAL_SPECTATOR:
                case CAGE:
                    event.setCancelled(true);
                case LOBBY_OR_NOGAME:
                    if (rs.getLobbyManagerAPI().isInLobby(p.getLocation().getWorld()) && !p.getPlayer().isOp()) {
                        event.setCancelled(true);
                    }
                    break;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void place(BlockPlaceEvent event) {
        RSWPlayer pg = rs.getPlayerManagerAPI().getPlayer(event.getPlayer());
        //an NPC, or a player whose data failed to load
        if (pg == null) {
            return;
        }

        if (event.getPlayer().isOp()) {
            if (event.getBlock().getType().equals(Material.BEACON)) {
                RSWMap mp = rs.getMapManagerAPI().getMap(event.getBlock().getLocation().getWorld());
                if (mp != null && mp.isUnregistered()) {

                    switch (mp.getGameMode()) {
                        case SOLO:
                            if ((mp.getCages().size() + 1) > mp.getMaxPlayers()) {
                                pg.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "&cYou can't place more cages than the max players.");
                                return;
                            }
                            break;
                        case TEAMS:
                            if ((mp.getCages().size() + 1) > mp.getMaxTeamsNumber()) {
                                pg.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "&cYou can't place more cages than the max teams.");
                                return;
                            }
                            break;
                    }

                    mp.addCage(event.getBlock().getLocation());
                    pg.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "&aYou placed a new cage.");
                    return;
                }
            }

            RSWMap mp2 = rs.getMapManagerAPI().getMap(event.getBlock().getLocation().getWorld());
            if (mp2 != null && mp2.isUnregistered()) {
                int heldSlot = event.getPlayer().getInventory().getHeldItemSlot();
                Material placed = event.getBlock().getType();

                //Match the block against whatever the setup item is actually configured to be
                //(Config.Items.Chest1/Chest2), not a hardcoded CHEST: the shipped default makes
                //the mid one a TRAPPED_CHEST, so a hardcoded check dropped every mid chest on the
                //floor without a word. RSWChest#setChest normalises the block to CHEST later.
                if (heldSlot == RSWConfig.file().getInt("Config.Item-Slots.Setup.Chest1")
                        && placed == RSWPlayerItems.ITEM_CHEST1.get(pg).getType()) {
                    mp2.addChest(event.getBlock(), RSWChest.Type.NORMAL);
                    pg.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "Added Normal Chest.");
                    return;
                }

                if (heldSlot == RSWConfig.file().getInt("Config.Item-Slots.Setup.Chest2")
                        && placed == RSWPlayerItems.ITEM_CHEST2.get(pg).getType()) {
                    mp2.addChest(event.getBlock(), RSWChest.Type.MID);
                    pg.sendMessage(rs.getLanguageManagerAPI().getPrefix() + "Added Mid Chest.");
                    return;
                }
            }
        }

        switch (pg.getState()) {
            case SPECTATOR:
            case EXTERNAL_SPECTATOR:
            case CAGE:
                event.setCancelled(true);
                break;
        }
    }

    //player join, leave, drop item, player damage, on kill, on hit, on shoot

    //whether this world is the lobby or the waiting lobby, the only places RealSkywars owns outside a match
    private boolean isLobbyWorld(World w) {
        return rs.getLobbyManagerAPI().isInLobby(w) || rs.getLobbyManagerAPI().isInWaitingLobby(w);
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        RSWPlayer rswPlayer = rs.getPlayerManagerAPI().getPlayer(event.getPlayer());
        if (rswPlayer == null) {
            return;
        }

        //in a match, only players who are actually playing may drop; outside one, only the lobby
        //worlds are ours, so a survival world on the same server is left alone (#55)
        boolean blocked = rswPlayer.isInMatch()
                ? rswPlayer.getState() != RSWPlayer.PlayerState.PLAYING
                : isLobbyWorld(event.getPlayer().getWorld());
        if (blocked) {
            event.setCancelled(true);
        }
    }

    //the lobby items follow the lobby world: taken away when a player leaves it for a world that
    //isn't ours, and given back when they come in, so they don't linger in other game modes (#55)
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(e.getPlayer());
        if (p == null || p.isInMatch()) {
            return;
        }

        World to = e.getPlayer().getWorld();
        if (rs.getLobbyManagerAPI().isInLobby(to)) {
            RSWPlayerItems.LOBBY.giveSet(p);
        } else if (!isLobbyWorld(to) && rs.getMapManagerAPI().getMap(to) == null) {
            RSWPlayerItems.LOBBY.removeSet(p);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            RSWPlayer damaged = rs.getPlayerManagerAPI().getPlayer(p);
            if (damaged == null) {
                return;
            }

            if (e.getCause() == EntityDamageEvent.DamageCause.VOID) {
                if (damaged.isInMatch()) {
                    e.setDamage(0);
                    if (checkSpectate(damaged)) return;

                    RSWMap match = damaged.getMatch();
                    if (match == null) {
                        return;
                    }

                    if (match.getState() == RSWMap.MapState.PLAYING) {
                        damaged.addStatistic(RSWPlayer.Statistic.DEATH, 1, match.isRanked());

                        Bukkit.getScheduler().scheduleSyncDelayedTask(rs.getPlugin(), () -> {
                            if (match != damaged.getMatch() || damaged.getPlayer() == null) {
                                return;
                            }

                            damaged.getPlayer().spigot().respawn();
                            match.spectate(damaged, RSWMap.SpectateType.INSIDE_GAME, match.getSpectatorLocation());
                        }, 1);
                    } else if (rs.getLobbyManagerAPI().isInWaitingLobby(damaged.getLocation().getWorld())) {
                        //still picking a team - send them back to the waiting lobby, not into the map
                        e.setCancelled(true);
                        damaged.heal();
                        rs.getLobbyManagerAPI().tpToWaitingLobby(damaged);
                    } else {
                        damaged.teleport(match.getSpectatorLocation());
                    }
                } else {
                    if (!RSWConfig.file().getBoolean("Config.Disable-Lobby-Void-Teleport", false)) {
                        if (rs.getLobbyManagerAPI().isInLobby(damaged.getLocation().getWorld())) {
                            e.setCancelled(true);
                            damaged.heal();
                            rs.getLobbyManagerAPI().tpToLobby(damaged);
                        }
                    }
                }
            } else {
                if (damaged.isInvencible()
                        || rs.getLobbyManagerAPI().isInLobby(damaged.getLocation().getWorld())
                        || rs.getLobbyManagerAPI().isInWaitingLobby(damaged.getLocation().getWorld())) {
                    e.setCancelled(true);
                }
            }
        }

    }

    @EventHandler
    public void onKill(PlayerDeathEvent e) {
        Player pkilled = e.getEntity();
        Player pkiller = e.getEntity().getKiller();

        RSWPlayer killed = rs.getPlayerManagerAPI().getPlayer(pkilled);
        //an NPC, or a player whose data failed to load: not ours to handle
        if (killed == null) {
            return;
        }

        Location deathLoc = null;
        if (pkiller != null) {
            RSWPlayer killer = rs.getPlayerManagerAPI().getPlayer(pkiller);
            if (killer != null && killer.isInMatch()) {
                killer.addStatistic(RSWPlayer.Statistic.KILL, 1, killer.getMatch().isRanked());
            }
            deathLoc = pkiller.getLocation();
        }

        //only a match's own deaths are kept inside it, everywhere else the server's message stands
        if (killed.isInMatch()) {
            String msg = e.getDeathMessage();
            e.setDeathMessage(null);
            if (msg != null) {
                killed.getMatch().getPlayers().forEach(rswPlayer -> rswPlayer.sendMessage(msg));
            }
        }

        if (checkSpectate(killed)) return;

        if (killed.isInMatch() && killed.getMatch().getState().equals(RSWMap.MapState.PLAYING)) {
            killed.addStatistic(RSWPlayer.Statistic.DEATH, 1, killed.getMatch().isRanked());

            Location finalDeathLoc = deathLoc;
            Bukkit.getScheduler().scheduleSyncDelayedTask(rs.getPlugin(), () -> {
                if (killed.getPlayer() == null) {
                    return;
                }
                killed.getPlayer().spigot().respawn();

                //they may have left, or the match ended, during that tick
                RSWMap match = killed.getMatch();
                if (match == null) {
                    return;
                }
                match.spectate(killed, RSWMap.SpectateType.INSIDE_GAME,
                        finalDeathLoc == null ? match.getSpectatorLocation() : finalDeathLoc);
            }, 1);
        }
    }

    private boolean checkSpectate(RSWPlayer killed) {
        if (killed.getState() == RSWPlayer.PlayerState.SPECTATOR || killed.getState() == RSWPlayer.PlayerState.EXTERNAL_SPECTATOR) {
            Bukkit.getScheduler().scheduleSyncDelayedTask(rs.getPlugin(), () -> {
                if (killed.getPlayer() == null) {
                    return;
                }
                killed.getPlayer().spigot().respawn();
                if (killed.getMatch() != null) {
                    killed.teleport(killed.getMatch().getSpectatorLocation());
                }
            }, 1);
            return true;
        }
        return false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player) {
            RSWPlayer hitter = rs.getPlayerManagerAPI().getPlayer((Player) e.getDamager());
            if (hitter == null) {
                return;
            }

            if (hitter.getState() == RSWPlayer.PlayerState.SPECTATOR
                    || hitter.getState() == RSWPlayer.PlayerState.EXTERNAL_SPECTATOR) {
                e.setCancelled(true);
            }

            if (e.getEntity() instanceof Player) {
                Player whoWasHit = (Player) e.getEntity();

                RSWPlayer hurt = rs.getPlayerManagerAPI().getPlayer(whoWasHit);

                if (hurt != null && hitter.getTeam() != null && hitter.getTeam().getMembers().contains(hurt)) {
                    TranslatableLine.TEAMMATE_DAMAGE_CANCEL.send(hitter, true);
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onPlayerInteractAtEntity(PlayerInteractEntityEvent event) {
        if (event.getRightClicked() instanceof Player) {
            if (RSWConfig.file().getBoolean("Config.Right-Click-Player-Info")) {
                RSWPlayer click = rs.getPlayerManagerAPI().getPlayer(event.getPlayer());
                RSWPlayer clicked = rs.getPlayerManagerAPI().getPlayer((Player) event.getRightClicked());
                if (click != null && clicked != null && !clicked.isInMatch()) {
                    PlayerGUI playg = new PlayerGUI(click, click.getUUID(), clicked);
                    playg.openInventory(click);
                }
            }
        }
    }

    @EventHandler
    public void onAsyncPlayerJoin(AsyncPlayerPreLoginEvent e) {
        // auto join random match
        if (RSWConfig.file().getBoolean("Config.Bungeecord.Enabled")) {
            //this is an async thread: only the map's state (a plain field read) is checked here, the
            //actual join and its checks run on the main thread in loadPlayer
            Collection<RSWMap> maps = new ArrayList<>(rs.getMapManagerAPI().getMaps(MapManagerAPI.MapGamemodes.ALL));
            Optional<RSWMap> map = maps.stream().findFirst();
            if (map.isPresent()) {
                RSWMap game = map.get();
                if (game.getState() == RSWMap.MapState.RESETTING) {
                    e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, TranslatableLine.BUNGEECORD_RESETTING_MESSAGE.getSingle());
                    return;
                }

                rs.getPlayerManagerAPI().getFastJoin().put(e.getUniqueId(), game);
            } else {
                e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, TranslatableLine.BUNGEECORD_NO_AVAILABLE_MAPS.getSingle());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAsyncPreLoginLoad(AsyncPlayerPreLoginEvent e) {
        //fresh from the database on every join, so a Bungee network sharing one MySQL never sees a
        //row another server has since changed. Done here, off the main thread, and only for logins
        //that are actually going ahead
        if (e.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            rs.getDatabaseManagerAPI().preloadPlayer(e.getUniqueId(), e.getName());
        } else {
            rs.getPlayerManagerAPI().getFastJoin().remove(e.getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onAsyncChat(AsyncPlayerChatEvent e) {
        if (RSWConfig.file().getBoolean("Config.Enable-Chat-Per-Map", false)) {
            RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(e.getPlayer());
            if (p != null) {
                //the match's lists are changed on the main thread while this async one reads them, so work
                //on copies, retrying the rare copy that races a change
                RSWMap match = p.getMatch();
                List<RSWPlayer> inMatch = snapshot(match == null ? rs.getPlayerManagerAPI().getPlayers() : match.getAllPlayers());
                e.getRecipients().clear();
                if (match != null) {
                    for (RSWPlayer gp : inMatch) {
                        if (gp.getPlayer() != null) {
                            e.getRecipients().add(gp.getPlayer());
                        }
                    }
                } else {
                    e.getRecipients().addAll(Bukkit.getOnlinePlayers());
                    for (RSWPlayer player : inMatch) {
                        if (player.isInMatch()) {
                            e.getRecipients().remove(player.getPlayer());
                        }
                    }
                }
            }
        }
    }

    private static List<RSWPlayer> snapshot(Collection<RSWPlayer> players) {
        for (int i = 0; i < 3; ++i) {
            try {
                return new ArrayList<>(players);
            } catch (ConcurrentModificationException ignored) {
            }
        }
        return Collections.emptyList();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        if (e.getPlayer().isOp() && rs.hasNewUpdate()) {
            Text.send(e.getPlayer(), "&6&LWARNING! &r&fThere is a new update available for Real&bSkywars&f! https://www.spigotmc.org/resources/105115/");
        }

        rs.getPlayerManagerAPI().loadPlayer(e.getPlayer());

        //warm the skin cache so the profile item shows the real head
        PlayerHeads.cachePlayerTexture(e.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        RSWPlayer p = rs.getPlayerManagerAPI().getPlayer(e.getPlayer());
        if (p != null) {
            p.leave();
        }
        bedrockMenuCooldown.remove(e.getPlayer().getUniqueId());
        rs.getPlayerManagerAPI().stopTracking(e.getPlayer().getUniqueId());
        rs.getPlayerManagerAPI().getFastJoin().remove(e.getPlayer().getUniqueId());
        //after leave(), whose final save is queued first
        rs.getDatabaseManagerAPI().unloadPlayer(e.getPlayer().getUniqueId());

        //re-fetched on the next join, so a skin change is picked up
        PlayerHeads.forgetPlayerTexture(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerShootArrow(ProjectileLaunchEvent e) {
        if (e.getEntity().getShooter() != null && e.getEntity().getShooter() instanceof Player && e.getEntity() instanceof Arrow) {
            Player p = (Player) e.getEntity().getShooter();
            RSWPlayer gp = rs.getPlayerManagerAPI().getPlayer(p);
            if (gp != null && gp.getBowParticle() != null && gp.isInMatch()) {
                gp.addTrail(new RSWBowTrail(gp.getBowParticle(), e.getEntity(), gp));
            }
        }
    }

    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            RSWPlayer gp = rs.getPlayerManagerAPI().getPlayer(p);
            if (gp != null && gp.isInMatch() && gp.getState() == RSWPlayer.PlayerState.CAGE) {
                e.setFoodLevel(20);
                e.setCancelled(true);
            }
        }
    }
}