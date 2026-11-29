package joserodpt.realskywars.api.map.modes.teams;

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
import joserodpt.realskywars.api.cages.RSWCage;
import joserodpt.realskywars.api.chests.RSWChest;
import joserodpt.realskywars.api.config.RSWConfig;
import joserodpt.realskywars.api.config.TranslatableLine;
import joserodpt.realskywars.api.events.RSWPlayerWinEvent;
import joserodpt.realskywars.api.config.TranslatableList;
import joserodpt.realskywars.api.config.TranslatableList.TranslatableListPlaceholder;
import joserodpt.realskywars.api.managers.world.RSWWorld;
import joserodpt.realskywars.api.map.RSWMap;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.player.RSWPlayerItems;
import joserodpt.realskywars.api.player.tab.RSWPlayerTabInterface;
import joserodpt.realskywars.api.utils.CountdownTimer;
import joserodpt.realskywars.api.utils.Format;
import joserodpt.realutils.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.DISPLAYNAME;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.MAP;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.MAXPLAYERS;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.PLAYER;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.PLAYERS;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.TEAM;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.TIME;
import static joserodpt.realskywars.api.config.TranslatableLine.TranslatableLinePlaceholder.WINNER;

public class TeamsMode extends RSWMap {

    private int maxMembersTeam = 0;
    private int maxTeamsNumber = 0;
    private final Map<Location, RSWTeam> teams;
    /** Manual team selection: whether the transfer from the waiting lobby into the cages already ran. */
    private boolean teamsCommitted = false;

    //setup
    public TeamsMode(String nome, String displayName, World w, String schematicName, RSWWorld.WorldType wt, int teamsNumber, int playersPerTeam) {
        super(nome, displayName, w, schematicName, wt, MapState.RESETTING, teamsNumber * playersPerTeam, null, true, false, true, null, null, new HashMap<>(), false, true);

        this.teams = new HashMap<>();
        this.maxMembersTeam = playersPerTeam;
        this.maxTeamsNumber = teamsNumber;
    }

    public TeamsMode(String nome, String displayName, World w, String schematicName, RSWWorld.WorldType wt, MapState estado, Map<Location, RSWTeam> teams, int maxPlayers, Location spectatorLocation, Boolean specEnabled, Boolean instantEnding, Boolean border, Location pos1, Location pos2, Map<Location, RSWChest> chests, Boolean rankd, Boolean unregistered) {
        super(nome, displayName, w, schematicName, wt, estado, maxPlayers, spectatorLocation, specEnabled, instantEnding, border, pos1, pos2, chests, rankd, unregistered);

        this.teams = teams;
        this.teams.values().forEach(rswTeam -> rswTeam.getTeamCage().setMap(this));

        for (Location location : this.teams.keySet()) { // extract first team to get max members
            this.maxMembersTeam = teams.get(location).getMaxMembers();
            break;
        }

        this.teams.forEach((loc, team) -> team.getTeamCage().setMap(this));
    }

    /**
     * Moves a player to the given team. Used by the team picker on maps with manual team selection.
     * The player is not caged here - they keep waiting in the waiting lobby until
     * {@link #commitTeams()} runs shortly before the match starts.
     *
     * @return true if the player is now on that team.
     */
    public boolean selectTeam(RSWPlayer p, RSWTeam team) {
        if (p == null || team == null || p.getMatch() != this) {
            return false;
        }

        if (this.getState() != MapState.AVAILABLE && this.getState() != MapState.WAITING && this.getState() != MapState.STARTING) {
            TranslatableLine.TEAM_SELECT_LOCKED.send(p, true);
            return false;
        }

        if (this.teamsCommitted) {
            //the transfer into the cages already happened, switching now would leave a player behind
            TranslatableLine.TEAM_SELECT_LOCKED.send(p, true);
            return false;
        }

        if (p.getTeam() == team) {
            TranslatableLine.TEAM_SELECT_ALREADY.send(p, true);
            return false;
        }

        if (team.isTeamFull()) {
            TranslatableLine.TEAM_SELECT_FULL.send(p, true);
            return false;
        }

        if (p.hasTeam()) {
            p.getTeam().removeMember(p);
        }

        team.addMember(p, false);
        return true;
    }

    /**
     * Puts everyone into their team's cage, auto assigning anyone who never picked one to the
     * emptiest team. Idempotent, so both the countdown and a force start can call it.
     */
    private void commitTeams() {
        if (this.teamsCommitted) {
            return;
        }
        this.teamsCommitted = true;

        for (RSWPlayer p : new ArrayList<>(super.getAllPlayers())) {
            if (p.getState() != RSWPlayer.PlayerState.CAGE || p.hasTeam()) {
                continue;
            }

            RSWTeam target = this.getTeams().stream()
                    .filter(t -> !t.isTeamFull())
                    .min(Comparator.comparingInt(RSWTeam::getMemberCount))
                    .orElse(null);

            if (target == null) {
                //reachable on a misconfigured map: MapManager derives the team size with an integer
                //division, so number-of-players can exceed teams * members. Better to send them back
                //to the lobby than to start the match with a player stuck in the waiting lobby.
                TranslatableLine.ROOM_FULL.send(p, true);
                this.removePlayer(p);
                continue;
            }

            target.addMember(p, false);
            p.sendMessage(TranslatableLine.TEAM_AUTO_ASSIGNED.with(TEAM, target.getName()).get(p, true));
        }

        this.getTeams().forEach(RSWTeam::commitToCage);
    }

    @Override
    protected void onStartCountdownTick(CountdownTimer t) {
        if (!this.isManualTeamSelection() || this.teamsCommitted) {
            return;
        }

        if (t.getSecondsLeft() <= RSWConfig.file().getInt("Config.Teams.Cage-Transfer-Seconds", 3)) {
            this.commitTeams();
        } else {
            super.getAllPlayers().stream()
                    .filter(p -> p.getState() == RSWPlayer.PlayerState.CAGE && !p.hasTeam())
                    .forEach(p -> p.sendActionbar(TranslatableLine.TEAM_SELECT_REMINDER.get(p)));
        }
    }

    @Override
    public void forceStartMap() {
        if (super.getPlayerCount() < this.maxMembersTeam + 1) {
            super.cancelMapStart();
        } else {
            //covers /rsw forcestart and a Cage-Transfer-Seconds of 0, where the countdown never got there
            if (this.isManualTeamSelection()) {
                this.commitTeams();
            }

            this.setState(MapState.PLAYING);
            super.setStartingPlayers(super.getPlayerCount());

            super.getStartMapTimer().killTask();

            super.calculateVotes();

            for (RSWTeam t : this.getTeams()) {
                for (RSWPlayer p : t.getMembers()) {
                    if (p.getPlayer() != null) {
                        p.setBarNumber(0);
                        p.getInventory().clear();

                        super.getBossBar().addPlayer(p.getPlayer());

                        //start msg
                        TranslatableList.MAP_START
                                .with(TranslatableListPlaceholder.CHESTS, super.getChestTier().getDisplayName(p))
                                .with(TranslatableListPlaceholder.KIT, p.getPlayerKit().getDisplayName())
                                .with(TranslatableListPlaceholder.PROJECT, super.getProjectileTier().getDisplayName(p))
                                .with(TranslatableListPlaceholder.TIME, super.getTimeType().getDisplayName(p))
                                .get(p).forEach(p::sendCenterMessage);

                        p.getPlayerKit().give(p);
                        p.setState(RSWPlayer.PlayerState.PLAYING);
                    }
                }
                t.openCage();
            }

            super.startTimers();
        }
    }

    @Override
    public boolean canStartMap() {
        return super.getPlayerCount() < (this.getMaxTeamsMembers() + 1);
    }

    @Override
    public void removePlayer(RSWPlayer p) {
        if (p.hasTeam()) {
            p.getTeam().removeMember(p);
        }

        super.commonRemovePlayer(p);
    }

    @Override
    public void addPlayer(RSWPlayer p) {
        if (p.getMatch() == this) {
            return;
        }

        if (this.isUnregistered()) {
            TranslatableLine.MAP_IS_UNREGISTERED.send(p, true);
            return;
        }

        if (super.getRealSkywarsAPI().getPartiesManagerAPI().checkForParties(p, this)) {
            switch (this.getState()) {
                case RESETTING:
                    TranslatableLine.CANT_JOIN.send(p, true);
                    return;
                case FINISHING:
                case PLAYING:
                    if (this.isSpectatorEnabled()) {
                        spectate(p, SpectateType.EXTERNAL, null);
                    } else {
                        TranslatableLine.SPECTATING_DISABLED.send(p, true);
                        return;
                    }
                    break;
                default:
                    //Manual team selection parks joining players in the waiting lobby until they
                    //pick a team. With no waiting lobby world there is nowhere to park them, so
                    //keep the room shut rather than let them in and strand them somewhere else.
                    if (this.isManualTeamSelection() && !super.getRealSkywarsAPI().getLobbyManagerAPI().isWaitingLobbyReady()) {
                        TranslatableLine.WAITING_LOBBY_NOT_SET.send(p, true);
                        return;
                    }

                    if (this.isFull()) {
                        if (RSWConfig.file().getBoolean("Config.Bungeecord.Enabled")) {
                            spectate(p, SpectateType.EXTERNAL, null);
                            return;
                        } else {
                            TranslatableLine.ROOM_FULL.send(p, true);
                            return;
                        }
                    }

                    //cage
                    boolean manual = this.isManualTeamSelection() && !p.isBot() && p.getPlayer() != null;
                    if (manual) {
                        //hold the player in the waiting lobby until they pick a team - no cage yet,
                        //otherwise startRoom's per second re-teleport would drag them into it
                        if (!super.getRealSkywarsAPI().getLobbyManagerAPI().tpToWaitingLobby(p)) {
                            p.teleport(this.getSpectatorLocation());
                        }
                        p.setInvincible(true);
                    } else {
                        for (RSWTeam c : this.getTeams()) {
                            if (!c.isTeamFull()) {
                                c.addPlayer(p);
                                break;
                            }
                        }
                    }

                    p.setPlayerMap(this);
                    p.setState(RSWPlayer.PlayerState.CAGE);

                    for (RSWPlayer ws : super.getAllPlayers()) {
                        if (p.getPlayer() != null) {
                            ws.sendMessage(TranslatableLine.PLAYER_JOIN_ARENA.with(PLAYER, p.getDisplayName()).with(PLAYERS, this.getPlayerCount() + "").with(MAXPLAYERS, getMaxPlayers() + "").get(ws, true));
                        }
                    }

                    super.getAllPlayers().add(p);
                    p.heal();

                    if (p.getPlayer() != null) {
                        super.getBossBar().addPlayer(p.getPlayer());
                        List<String> up = TranslatableList.TITLE_ROOMJOIN.get(p);
                        p.getPlayer().sendTitle(up.get(0), up.get(1), 10, 120, 10);
                    }

                    if (p.getInventory() != null) {
                        p.getInventory().clear();
                    }
                    RSWPlayerItems.CAGE.giveSet(p);

                    //update tab
                    if (!p.isBot()) {
                        for (RSWPlayer player : this.getPlayers()) {
                            if (!player.isBot()) {
                                RSWPlayerTabInterface rt = player.getTab();
                                List<Player> players = this.getPlayers().stream().map(RSWPlayer::getPlayer).collect(Collectors.toList());
                                rt.clear();
                                rt.addPlayers(players);
                                rt.updateRoomTAB();
                            }
                        }
                    }

                    if (manual) {
                        //a tick later, so it survives the inventory clear and the join title
                        Bukkit.getScheduler().scheduleSyncDelayedTask(super.getRealSkywarsAPI().getPlugin(),
                                () -> TeamSelectorGUI.open(p, this), 2);
                    }

                    if (this.getPlayerCount() == this.maxMembersTeam + 1) {
                        super.startRoom();
                    }
                    break;
            }

            //call api
            super.getRealSkywarsAPI().getEventsAPI().callRoomStateChange(this);

            //signal that is ranked
            if (this.isRanked()) p.sendActionbar("&b&lRANKED");
        }
    }

    @Override
    public void resetArena(OperationReason rr) {
        this.teamsCommitted = false;
        this.getTeams().forEach(RSWTeam::reset);
        super.commonResetArena(rr);
    }

    private int getAliveTeams() {
        return (int) this.getTeams().stream()
                .filter(t -> !t.isEliminated() && t.getMemberCount() > 0)
                .count();
    }

    @Override
    public void checkWin() {
        if (this.getState() != MapState.PLAYING || this.getAliveTeams() > 1) {
            return;
        }

        RSWTeam winRSWTeam = this.getTeams().stream()
                .filter(t -> !t.isEliminated() && t.getMemberCount() > 0)
                .findFirst()
                .orElse(null);

        //the last teams died together or left: nobody to crown, but the match still has to end
        if (winRSWTeam == null) {
            super.endWithoutWinner();
            return;
        }

        this.setState(MapState.FINISHING);

        //after FINISHING, as in SoloMode: a listener that removes a winner can't re-enter checkWin
        if (!winRSWTeam.getMembers().isEmpty()) {
            Bukkit.getPluginManager().callEvent(new RSWPlayerWinEvent(winRSWTeam.getMembers().get(0), winRSWTeam.getMembers(), this));
        }

        super.stopMatchTimers();

        super.getRealSkywarsAPI().getPlayerManagerAPI().getPlayers().forEach(gamePlayer -> gamePlayer.sendMessage(TranslatableLine.WINNER_BROADCAST.with(WINNER, winRSWTeam.getNames()).with(MAP, super.getName()).with(DISPLAYNAME, super.getDisplayName()).get(gamePlayer, true)));

        //counted here so an instant end still gives the win, its coins and stats
        for (RSWPlayer p : winRSWTeam.getMembers()) {
            if (p.getPlayer() != null) {
                p.setInvincible(true);
                p.addStatistic(RSWPlayer.Statistic.TEAM_WIN, 1, this.isRanked());
            }
        }

        if (this.isInstantEndEnabled()) {
            winRSWTeam.getMembers().forEach(rswPlayer -> this.sendLog(rswPlayer, true));
            this.kickPlayers(null);
            this.resetArena(OperationReason.RESET);
        } else {
            super.setFinishingTimer(new CountdownTimer(super.getRealSkywarsAPI().getPlugin(), this.getTimeEndGame(), () -> {
                for (RSWPlayer p : winRSWTeam.getMembers()) {
                    if (p.getPlayer() != null) {
                        p.executeWinBlock(this.getTimeEndGame() - 2);
                    }
                }

                for (RSWPlayer g : super.getAllPlayers()) {
                    if (g.getPlayer() != null) {
                        g.sendMessage(TranslatableLine.MATCH_END.with(TIME, Format.formatSeconds(this.getTimeEndGame())).get(g, true));
                        g.getPlayer().sendTitle("", Text.color(TranslatableLine.TITLE_WIN.with(PLAYER, winRSWTeam.getNames()).get(g)), 10, 40, 10);
                    }
                }
            }, () -> {
                winRSWTeam.getMembers().forEach(rswPlayer -> this.sendLog(rswPlayer, true));
                this.kickPlayers(null);
                this.resetArena(OperationReason.RESET);
            }, (t) -> {
                // if (Players.get(0).p != null) {
                //     firework(Players.get(0));
                // }

                super.getAllPlayers().forEach(rswPlayer -> rswPlayer.setBarNumber(t.getSecondsLeft(), this.getTimeEndGame()));
            }));

            super.getFinishingTimer().scheduleTimer();
        }

        super.getChests().forEach(RSWChest::cancelTasks);
        super.getChests().forEach(RSWChest::clearHologram);
    }

    @Override
    public GameMode getGameMode() {
        return GameMode.TEAMS;
    }

    @Override
    public Collection<RSWCage> getCages() {
        return this.getTeams().stream().map(RSWTeam::getTeamCage).collect(Collectors.toList());
    }

    @Override
    public Collection<RSWTeam> getTeams() {
        return this.teams.values();
    }

    @Override
    public int getMaxTeamsNumber() {
        return this.maxTeamsNumber;
    }

    @Override
    public int getMaxTeamsMembers() {
        return this.maxMembersTeam;
    }

    @Override
    public int minimumPlayersToStartMap() {
        return getMaxTeamsMembers() + 1;
    }

    @Override
    public void removeCage(Location loc) {
        for (Location location : this.teams.keySet()) {
            if (location.getBlockX() == loc.getX() && location.getBlockY() == loc.getY() && location.getBlockZ() == loc.getZ()) {
                this.teams.remove(location);
                this.save(Data.CAGES, true);
                break;
            }
        }
    }

    @Override
    public void addCage(Location location) {
        RSWTeam t = new RSWTeam(this.getTeams().size() + 1, this.getMaxTeamsMembers(), location);
        t.getTeamCage().setMap(this);
        this.teams.put(location, t);
        this.save(Data.CAGES, true);
    }

    @Override
    public RSWMap duplicate(String newName) {
        World w = RealSkywarsAPI.getInstance().getWorldManagerAPI().duplicateWorld(this.getRSWWorld(), newName);
        if (w == null) return null;
        TeamsMode copy = new TeamsMode(newName,
                newName,
                w,
                this.getShematicName(),
                this.getRSWWorld().getType(),
                MapState.AVAILABLE,
                teams,
                this.getMaxPlayers(),
                this.getSpectatorLocation(),
                this.isSpectatorEnabled(),
                this.isInstantEndEnabled(),
                this.isBorderEnabled(),
                this.getPOS1(),
                this.getPOS2(),
                this.getChestsMap(),
                this.isRanked(),
                true);
        copy.setManualTeamSelection(this.isManualTeamSelection());
        return copy;
    }
}
