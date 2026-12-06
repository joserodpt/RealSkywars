package joserodpt.realskywars.plugin.managers;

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
import joserodpt.realskywars.api.config.RSWLanguage;
import joserodpt.realskywars.api.config.TranslatableLine;
import joserodpt.realskywars.api.database.PlayerBoughtItemsRow;
import joserodpt.realskywars.api.database.PlayerDataRow;
import joserodpt.realskywars.api.database.PlayerGameHistoryRow;
import joserodpt.realskywars.api.managers.MapManagerAPI;
import joserodpt.realskywars.api.managers.PlayerManagerAPI;
import joserodpt.realskywars.api.map.RSWMap;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.player.tab.RSWPlayerTabInterface;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.LANGUAGE;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.PLAYER;

public class PlayerManager extends PlayerManagerAPI {
    private final RealSkywarsAPI rs;

    public PlayerManager(RealSkywarsAPI rs) {
        this.rs = rs;
    }

    //written from the async pre login
    Map<UUID, RSWMap> fastJoin = new ConcurrentHashMap<>();
    public List<UUID> teleporting = new ArrayList<>();
    private final Map<UUID, UUID> trackingPlayers = new HashMap<>();
    private final Map<UUID, RSWPlayer> players = new HashMap<>();

    @Override
    public void loadPlayer(Player player) {
        try {
            PlayerDataRow playerDataRow = rs.getDatabaseManagerAPI().getPlayerData(player);

            RSWPlayer p = new RSWPlayer(player, RSWPlayer.PlayerState.LOBBY_OR_NOGAME, playerDataRow.getKills(), playerDataRow.getDeaths(), playerDataRow.getStats_wins_solo(), playerDataRow.getStats_wins_teams(), playerDataRow.getCoins(), playerDataRow.getLanguage(), playerDataRow.getLosses(), playerDataRow.getGames_played(), playerDataRow.getRanked_kills(), playerDataRow.getRanked_deaths(), playerDataRow.getStats_wins_ranked_solo(), playerDataRow.getStats_wins_ranked_teams(), playerDataRow.getLoses_ranked(), playerDataRow.getRanked_games_played());

            String lang = playerDataRow.getLanguage();
            if (lang == null || lang.isEmpty() || !rs.getLanguageManagerAPI().getLanguagesMap().containsKey(lang)) {
                rs.getLogger().info("Player " + player.getName() + " has an invalid language set. Setting default language.");
                p.setLanguage(rs.getLanguageManagerAPI().getDefaultLanguage());
            }

            String firstJoin = playerDataRow.getFirstJoin();
            if (firstJoin == null || firstJoin.isEmpty()) {
                p.saveData(RSWPlayer.PlayerData.FIRST_JOIN);
            }

            //convert legacy data to new format

            String oldGamesHistory = playerDataRow.getGamesListLegacy();
            if (oldGamesHistory != null && !oldGamesHistory.isEmpty()) {
                rs.getLogger().info("Converting legacy game history for " + player.getName());
                String[] split = oldGamesHistory.split("/");
                for (String s : split) {
                    String[] data = s.split(";");
                    if (data.length == 7) {
                        try {
                            Boolean ranked = Boolean.parseBoolean(data[2]);
                            int jogadores = Integer.parseInt(data[3]);
                            boolean win = Boolean.parseBoolean(data[4]);
                            int seconds = Integer.parseInt(data[5]);

                            rs.getDatabaseManagerAPI().saveNewGameHistory(new PlayerGameHistoryRow(player, data[0], data[1], ranked, jogadores, win, seconds, data[6]), true);
                        } catch (NumberFormatException e) {
                            //one bad entry used to throw here and kick the player on every join
                            rs.getLogger().warning("Skipping malformed legacy game history entry for " + player.getName() + ": " + s);
                        }
                    }
                }

                p.saveData(RSWPlayer.PlayerData.LEGACY_GAME_HISTORY_CLEAR);
                rs.getLogger().info("Legacy game history converted for " + player.getName() + "!");
            }

            Collection<String> boughtItemsLegacy = playerDataRow.getBoughtItemsLegacy();
            if (boughtItemsLegacy != null && !boughtItemsLegacy.isEmpty()) {
                rs.getLogger().info("Converting legacy bought items for " + player.getName());
                //a conversion that failed half way runs again on the next join, so what already made it is skipped
                Set<String> alreadyConverted = new HashSet<>();
                for (PlayerBoughtItemsRow row : rs.getDatabaseManagerAPI().getPlayerBoughtItems(player)) {
                    alreadyConverted.add(row.getItemID() + "|" + row.getCategory());
                }
                List<PlayerBoughtItemsRow> toConvert = new ArrayList<>();
                for (String s : boughtItemsLegacy) {
                    String[] data = s.split("\\|");
                    if (data.length == 2) {
                        PlayerBoughtItemsRow row = new PlayerBoughtItemsRow(p, data[0], data[1]);
                        if (alreadyConverted.add(row.getItemID() + "|" + row.getCategory())) {
                            toConvert.add(row);
                        }
                    }
                }

                //the legacy list is only cleared once every item is in the new table, or a failed write would lose it
                AtomicInteger pending = new AtomicInteger(toConvert.size());
                AtomicBoolean failed = new AtomicBoolean(false);
                Runnable finish = () -> {
                    if (pending.decrementAndGet() > 0) {
                        return;
                    }
                    if (failed.get()) {
                        rs.getLogger().warning("Some legacy bought items of " + player.getName() + " couldn't be converted. Trying again on their next join.");
                    } else if (player.isOnline()) {
                        //only while they're loaded: saving an unloaded player writes a blank row over theirs
                        p.saveData(RSWPlayer.PlayerData.LEGACY_BOUGHT_ITEMS_CLEAR);
                        rs.getLogger().info("Legacy bought items converted for " + player.getName() + "!");
                    }
                };

                if (toConvert.isEmpty()) {
                    pending.set(1);
                    finish.run();
                }
                for (PlayerBoughtItemsRow row : toConvert) {
                    rs.getDatabaseManagerAPI().saveNewBoughtItem(row, true, () -> {
                        finish.run();
                        return true;
                    }, () -> {
                        failed.set(true);
                        finish.run();
                    });
                }
            }

            //end legacy data conversion

            String mapv = playerDataRow.getMapViewerPref();
            if (mapv != null) {
                try {
                    p.setPlayerMapViewerPref(RSWPlayer.MapViewerPref.valueOf(mapv));
                } catch (Exception e) {
                    p.setPlayerMapViewerPref(RSWPlayer.MapViewerPref.MAPV_ALL);
                }
            }

            String cageBlock = playerDataRow.getCageMaterial();
            if (cageBlock != null) {
                try {
                    p.setCageBlock(Material.getMaterial(cageBlock));
                } catch (Exception e) {
                    p.setCageBlock(Material.GLASS);
                }
            }

            String choosenKit = playerDataRow.getChoosen_kit();
            if (choosenKit != null && !choosenKit.isEmpty()) {
                p.setKit(rs.getKitManagerAPI().getKit(choosenKit));
            }

            p.heal();

            rs.getPlayerManagerAPI().getPlayers().stream()
                    .filter(RSWPlayer::isInMatch)
                    .forEach(plr -> {
                        RSWPlayerTabInterface rt = plr.getTab();
                        rt.removePlayers(plr.getPlayer());
                        rt.updateRoomTAB();
                    });

            Bukkit.getOnlinePlayers().forEach(plr -> p.getTab().addPlayers(plr));
            p.getTab().updateRoomTAB();

            rs.getPlayerManagerAPI().addPlayer(p);

            RSWMap fastJoinMap = rs.getPlayerManagerAPI().getFastJoin().remove(player.getUniqueId());
            if (fastJoinMap != null) {
                //checked here rather than in the async pre login, which can't safely read the map's players
                if (fastJoinMap.isFull() && !fastJoinMap.isSpectatorEnabled()) {
                    player.kickPlayer(TranslatableLine.BUNGEECORD_FULL.getSingle());
                    return;
                }
                fastJoinMap.addPlayer(p);
            } else {
                if (rs.getLobbyManagerAPI().tpLobbyOnJoin()) {
                    rs.getLobbyManagerAPI().tpToLobby(p);
                }
            }

            p.saveData(RSWPlayer.PlayerData.LAST_JOIN);
            return;
        } catch (Exception e) {
            RealSkywarsAPI.getInstance().getLogger().severe("Error while loading player data for " + player.getName() + "!");
            e.printStackTrace();
        }
        player.kickPlayer("§cAn error occurred while loading your RealSkywars player data.\nPlease try again later and contact an admin.");
    }

    @Override
    public RSWPlayer getPlayer(Player p) {
        return this.players.get(p.getUniqueId());
    }

    @Override
    public void savePlayer(RSWPlayer p, RSWPlayer.PlayerData pd) {
        if (p.getPlayer() != null) {
            PlayerDataRow playerDataRow = rs.getDatabaseManagerAPI().getPlayerData(p.getPlayer());

            switch (pd) {
                case KIT:
                    playerDataRow.setChoosenKit(p.getPlayerKit().getName());
                    break;
                case CAGE_BLOCK:
                    playerDataRow.setCageBlock(p.getCageBlock().name());
                    break;
                case COINS:
                    playerDataRow.setCoins(rs.getCurrencyAdapterAPI().getCoins(p));
                    break;
                case GAME:
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.WINS_SOLO, false, p.getStatistics(RSWPlayer.PlayerStatistics.WINS_SOLO, false));
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.WINS_SOLO, true, p.getStatistics(RSWPlayer.PlayerStatistics.WINS_SOLO, true));

                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.WINS_TEAMS, false, p.getStatistics(RSWPlayer.PlayerStatistics.WINS_TEAMS, false));
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.WINS_TEAMS, true, p.getStatistics(RSWPlayer.PlayerStatistics.WINS_TEAMS, true));

                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.KILLS, false, p.getStatistics(RSWPlayer.PlayerStatistics.KILLS, false));
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.KILLS, true, p.getStatistics(RSWPlayer.PlayerStatistics.KILLS, true));

                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.DEATHS, false, p.getStatistics(RSWPlayer.PlayerStatistics.DEATHS, false));
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.DEATHS, true, p.getStatistics(RSWPlayer.PlayerStatistics.DEATHS, true));

                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.LOSES, false, p.getStatistics(RSWPlayer.PlayerStatistics.LOSES, false));
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.LOSES, true, p.getStatistics(RSWPlayer.PlayerStatistics.LOSES, true));

                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.GAMES_PLAYED, false, p.getStatistics(RSWPlayer.PlayerStatistics.GAMES_PLAYED, false));
                    playerDataRow.setStatistics(RSWPlayer.PlayerStatistics.GAMES_PLAYED, true, p.getStatistics(RSWPlayer.PlayerStatistics.GAMES_PLAYED, true));
                    break;
                case LANG:
                    playerDataRow.setLanguage(p.getLanguage());
                    break;
                case MAPVIEWER_PREF:
                    playerDataRow.setMapViewerPref(p.getPlayerMapViewerPref().name());
                    break;
                case FIRST_JOIN:
                    playerDataRow.setFirstJoin();
                    break;
                case LEGACY_GAME_HISTORY_CLEAR:
                    playerDataRow.setGamesListLegacy("");
                    break;
                case LEGACY_BOUGHT_ITEMS_CLEAR:
                    playerDataRow.setBoughtItemsLegacy("");
                    break;
                case LAST_JOIN:
                    playerDataRow.setLastJoin();
                    break;
            }

            rs.getDatabaseManagerAPI().savePlayerData(playerDataRow, true);
        }
    }

    @Override
    public void setLanguage(RSWPlayer player, RSWLanguage l) {
        player.setLanguage(l.getKey());
        player.sendMessage(TranslatableLine.LANGUAGE_SET.with(LANGUAGE, l.getDisplayName()).get(player, true));
        player.closeInventory();
    }

    @Override
    public void loadPlayers() {
        this.players.clear();
        Bukkit.getOnlinePlayers().forEach(this::loadPlayer);
    }

    public Map<UUID, RSWMap> getFastJoin() {
        return this.fastJoin;
    }

    @Override
    public int getPlayingPlayers(MapManagerAPI.MapGamemodes pt) {
        return this.rs.getMapManagerAPI().getMaps(pt).stream().mapToInt(RSWMap::getPlayerCount).sum();
    }

    @Override
    public void stopScoreboards() {
        this.players.values().forEach(gamePlayer -> gamePlayer.getScoreboard().stop());
    }

    @Override
    public Collection<RSWPlayer> getPlayers() {
        return this.players.values();
    }

    @Override
    public void addPlayer(RSWPlayer rswPlayer) {
        this.players.put(rswPlayer.getUUID(), rswPlayer);
    }

    @Override
    public void removePlayer(RSWPlayer rswPlayer) {
        this.players.remove(rswPlayer.getUUID());
    }

    @Override
    public void trackPlayer(RSWPlayer gp) {
        List<RSWPlayer> tmp = new ArrayList<>(gp.getMatch().getPlayers());
        tmp.remove(gp);

        Optional<RSWPlayer> search = tmp.stream().filter(c -> c.getState().equals(RSWPlayer.PlayerState.PLAYING)).findAny();
        if (search.isEmpty() || search.get().isBot()) {
            TranslatableLine.NO_TRACKER.send(gp, true);
            return;
        }

        Player player = gp.getPlayer();
        Player target = search.get().getPlayer();

        //Credit GITHUB PlayerCompass
        trackingPlayers.put(player.getUniqueId(), target.getUniqueId());
        gp.sendMessage(TranslatableLine.TRACK_FOUND.with(PLAYER, target.getDisplayName()).get(gp, true));

        RSWPlayer tracked = search.get();
        RSWMap match = gp.getMatch();
        //sync: setCompassTarget and getLocation aren't safe off the main thread
        new BukkitRunnable() {
            public void run() {
                //Cancel task if player is offline or is no longer tracking target
                if (!player.isOnline() || !target.getUniqueId().equals(trackingPlayers.get(player.getUniqueId()))) {
                    this.cancel();
                    return;
                }

                //Cancel task if target is offline, out of the match, or the tracker left it
                if (!target.isOnline() || tracked.getState() != RSWPlayer.PlayerState.PLAYING || gp.getMatch() != match) {
                    if (gp.isInMatch()) {
                        player.setCompassTarget(gp.getMatch().getSpectatorLocation());
                    }
                    trackingPlayers.remove(player.getUniqueId(), target.getUniqueId());
                    this.cancel();
                    return;
                }

                player.setCompassTarget(target.getLocation());
            }
        }.runTaskTimer(rs.getPlugin(), 5L, 30L);
    }

    @Override
    public void stopTracking(UUID uuid) {
        this.trackingPlayers.remove(uuid);
        //and anyone who was tracking them
        this.trackingPlayers.values().removeIf(uuid::equals);
    }

    @Override
    public List<UUID> getTeleporting() {
        return this.teleporting;
    }
}
