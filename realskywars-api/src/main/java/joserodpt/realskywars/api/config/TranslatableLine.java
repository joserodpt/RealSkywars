package joserodpt.realskywars.api.config;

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
import joserodpt.realskywars.api.managers.LanguageManagerAPI;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realutils.text.Text;
import org.bukkit.command.CommandSender;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every line the plugin says, as a constant pointing at its route in the language files.
 *
 * <p>Placeholders are filled with {@link #with(TranslatableLinePlaceholder, Object)}, which hands
 * back a new {@link Message} with the same ways of reading the line as the constant has:</p>
 *
 * <pre>{@code
 * TranslatableLine.PARTY_JOIN.with(PLAYER, p.getDisplayName()).get(owner);
 * }</pre>
 *
 * <p>Placeholders are replaced before the line is coloured, so a value can carry colour codes of
 * its own. Callers used to {@code .replace} them into the already coloured string.</p>
 */
public enum TranslatableLine {

    SOLO_MODE(".Modes.Solo"),
    SOLO_RANKED_MODE(".Modes.Solo-Ranked"),
    TEAMS_MODE(".Modes.Teams"),
    TEAMS_RANKED_MODE(".Modes.Teams-Ranked"),

    ACHIEVEMENT_GET(".Messages.Achievements.Get"),
    ACHIEVEMENT_REWARD(".Messages.Achievements.Reward"),
    ACHIEVEMENT_NAME_COINS(".Messages.Achievements.Names.Coins"),
    ACHIEVEMENT_GOAL(".Messages.Achievements.Goal"),

    ARENA_CANCEL(".Messages.Map.Match-Cancelled"),
    ARENA_START_COUNTDOWN(".Messages.Map.Start-Countdown"),
    LOBBY_TELEPORT(".Messages.Lobby-Teleport"),
    WAITING_LOBBY_TELEPORT(".Messages.Waiting-Lobby-Teleport"),
    MATCH_END(".Messages.Map.Match-End"),
    INVINCIBILITY_END(".Messages.Map.Invincibility-End"),
    MATCH_LEAVE(".Messages.Map.Leave"),
    MATCH_SPECTATE(".Messages.Map.Player-Spectate"),
    PLAYER_JOIN_ARENA(".Messages.Map.Player-Join"),
    PLAYER_LEAVE_ARENA(".Messages.Map.Player-Leave"),
    TITLE_DEATHMATCH(".Messages.Map.Title.DeathMatch"),
    TITLE_WIN(".Messages.Map.Title.Win"),

    SCOREBOARD_SPECTATOR_TITLE(".Scoreboards.Spectate.Title"),
    SCOREBOARD_PLAYING_TITLE(".Scoreboards.Game.Title"),
    SCOREBOARD_LOBBY_TITLE(".Scoreboards.Lobby.Title"),
    SCOREBOARD_CAGE_TITLE(".Scoreboards.Cage.Title"),

    CMD_CANT_FORCESTART(".Messages.Commands.Match-Force-Start-Denial"),
    CMD_CONFIG_RELOAD(".Messages.Commands.Config-Reload"),
    CMD_ALREADY_IN_MATCH(".Messages.Map.Already-In-Match"),
    CMD_CNO_MATCH(".Messages.Commands.No-Match"),
    CMD_CLOBBY_SET(".Messages.Commands.Lobby-Set"),
    CMD_WAITING_LOBBY_SET(".Messages.Commands.Waiting-Lobby-Set"),
    CMD_WAITING_LOBBY_CREATED(".Messages.Commands.Waiting-Lobby-Created"),
    CMD_WAITING_LOBBY_CREATE_FAIL(".Messages.Commands.Waiting-Lobby-Create-Failed"),
    CMD_MATCH_CANCEL(".Messages.Map.Suggest-Match-Cancel"),
    CMD_COINS(".Messages.Commands.Coins"),
    CMD_NO_PERM(".Messages.Commands.No-Permission"),
    CMD_MATCH_FORCESTART(".Messages.Commands.Match-Force-Start"),
    CMD_MAPS(".Messages.Commands.Maps"),
    CMD_PLAYERS(".Messages.Commands.Players"),
    CMD_INCORRECT_NUMBER_OF_CAGES_SOLO(".Messages.Commands.Map-Incorrect-Number-Of-Cages-Solo"),
    CMD_INCORRECT_NUMBER_OF_CAGES_TEAMS(".Messages.Commands.Map-Incorrect-Number-Of-Cages-Teams"),
    CMD_SPEC_SET(".Messages.Commands.Map-Spectator-Location-Set"),
    CMD_SPEC_LOCATION_NOT_SET(".Messages.Commands.Map-Spectator-Location-Not-Set"),
    CMD_NO_CAGES_SET(".Messages.Commands.Map-No-Cages-Set"),
    CMD_NO_MAP_FOUND(".Messages.Commands.No-Map-Found"),
    CMD_MAP_FOUND(".Messages.Commands.Map-Found"),
    CMD_NO_TIER_FOUND(".Messages.Commands.No-Tier-Found"),
    NO_PLAYER_FOUND(".Messages.Commands.No-Player-Found"),
    MAP_COMMAND_REGISTERED(".Messages.Commands.Map-Registered"),
    MAP_IS_UNREGISTERED(".Messages.Commands.Map-Is-Unregistered"),
    MAP_UNREGISTERED(".Messages.Commands.Map-Unregistered"),
    MAP_DELETED(".Messages.Commands.Map-Deleted"),
    MAP_UNREGISTER_TO_EDIT(".Messages.Commands.Map-Unregister-To-Edit"),
    MAP_ALREADY_REGISTERED(".Messages.Commands.Map-Already-Registered"),
    MAP_ALREADY_UNREGISTERED(".Messages.Commands.Map-Already-Unregistered"),
    MAP_RENAMED(".Messages.Commands.Map-Renamed"),
    MAP_EXISTS(".Messages.Commands.Map-Exists"),
    LOBBY_NOT_SET(".Messages.Commands.Lobby-Loc-Not-Set"),
    INSUFICIENT_COINS(".Messages.Commands.Insuficient-Coins"),
    CMD_NOT_FOUND(".Messages.Commands.Command-Not-Found"),
    MAP_RESET_DONE(".Messages.Commands.Reset-Done"),
    ADD_TIER(".Messages.Commands.Add-Tier"),
    SET_TIER(".Messages.Commands.Set-Tier"),
    KIT_EXISTS(".Messages.Commands.Kit-Exists"),

    CANT_VOTE(".Vote.Cant-Vote"),
    VOTE_TIME_DAY(".Vote.Time.Day"),
    VOTE_TIME_NIGHT(".Vote.Time.Night"),
    VOTE_TIME_RAIN(".Vote.Time.Rain"),
    VOTE_TIME_SUNSET(".Vote.Time.Sunset"),
    VOTE_PROJECTILE_BREAK(".Vote.Projectiles.Break"),
    VOTE_PROJECTILE_NORMAL(".Vote.Projectiles.Normal"),
    VOTE_CHEST_BASIC(".Vote.Chests.Basic"),
    VOTE_CHEST_NORMAL(".Vote.Chests.Normal"),
    VOTE_CHEST_EPIC(".Vote.Chests.Epic"),
    CAST_VOTE(".Vote.Vote"),
    ALREADY_VOTED(".Vote.Already-Voted"),

    ITEM_STATS_NAME(".Itens.Statistics.Name"),
    ITEM_MAP_NAME(".Itens.Map.Title"),
    ITEM_MAP_NOTFOUND_NAME(".Itens.Map.Not-Found"),
    ITEM_KIT_NAME(".Itens.Kit.Name"),
    ITEM_MAPS_NAME(".Itens.Maps.Name"),
    ITEM_CAGESET_NAME(".Itens.CageSet.Name"),
    ITEM_CHEST1_NAME(".Itens.Chest1.Name"),
    ITEM_CHEST2_NAME(".Itens.Chest2.Name"),
    ITEM_LEAVE_NAME(".Itens.Leave.Name"),
    ITEM_PLAYAGAIN_NAME(".Itens.PlayAgain.Name"),
    ITEM_PROFILE_NAME(".Itens.Profile.Name"),
    ITEM_SHOP_NAME(".Itens.Shop.Name"),
    ITEM_SPECTATE_NAME(".Itens.Spectate.Name"),
    ITEM_VOTE_NAME(".Itens.Vote.Name"),
    ITEM_SETTINGS_NAME(".Itens.Settings.Name"),
    ITEM_SAVE_NAME(".Itens.Save.Name"),
    ITEM_TEAMSELECT_NAME(".Itens.Team-Select.Name"),

    MENU_PLAYER_RESET_ALERT(".Menus.Player-Profile.Reset-Data.Alert"),
    //dialogs, on servers that have them (1.21.6 and up)
    DIALOG_INPUT_TITLE(".Dialogs.Input.Title"),
    DIALOG_INPUT_DESCRIPTION(".Dialogs.Input.Description"),
    DIALOG_INPUT_CANCELLED(".Dialogs.Input.Cancelled"),
    DIALOG_RESET_DATA_QUESTION(".Dialogs.Reset-Data.Question"),
    DIALOG_RESET_DATA_BUTTON(".Dialogs.Reset-Data.Button"),
    DIALOG_CANCEL(".Dialogs.Cancel"),
    MENU_PLAYERP_VIEWITEM(".Menus.Player-Profile.View-Item"),
    MENU_PLAYER_RESET_TITLE(".Menus.Player-Profile.Reset-Data.Title"),
    MENU_VOTE_TITLE(".Menus.Vote-Title"),
    MENU_TEAMSELECT_TITLE(".Menus.Team-Select.Title"),
    MENU_TEAMSELECT_CLICK(".Menus.Team-Select.Click-To-Join"),
    MENU_TEAMSELECT_YOURS(".Menus.Team-Select.Your-Team"),
    MENU_TEAMSELECT_EMPTY(".Menus.Team-Select.Empty"),
    MENU_CHESTS_TITLE(".Menus.Chests-Vote-Title"),
    MENU_PROJECTILES_TITLE(".Menus.Projectiles-Vote-Title"),
    MENU_TIME_TITLE(".Menus.Time-Vote-Title"),
    MENU_LANG_TITLE(".Menus.Language.Title"),
    MENU_PLAYERP_TITLE(".Menus.Player-Profile.Title"),
    MENU_SPECTATE_TITLE(".Menus.Spectate-Title"),
    MENU_SHOP_TILE(".Menus.Shop-Menu-Title"),
    MENU_SPECTATOR_SHOP_TITLE(".Menus.Spectator-Shop-Menu-Title"),
    MENU_MAPS_TITLE(".Menus.Maps-Title"),

    MAP_ALL(".States.All"),
    MAP_STATE_WAITING(".States.Waiting"),
    MAP_SPECTATE(".States.Spectating"),
    MAP_STATE_STARTING(".States.Starting"),
    MAP_STATE_AVAILABLE(".States.Available"),
    MAP_STATE_PLAYING(".States.Playing"),
    MAP_STATE_FINISHING(".States.Finishing"),
    MAP_STATE_RESETTING(".States.Resetting"),

    KITS(".Shop-Categories.Kits"),
    CAGEBLOCK(".Shop-Categories.Cage-Blocks"),
    BOWPARTICLE(".Shop-Categories.Bow-Particles"),
    WINBLOCK(".Shop-Categories.Win-Blocks"),

    KIT_PRICE(".Kits.Price"),
    KIT_CONTAINS(".Kits.Contains"),
    KIT_ITEM(".Kits.Item"),
    KIT_BUY(".Kits.Buy"),
    KIT_SELECT(".Kits.Select"),
    KIT_NOT_FOUND(".Kits.Not-Found"),
    KIT_DELETE(".Kits.Delete"),
    KIT_CREATED(".Kits.Created"),

    CANT_JOIN(".Messages.Map.Cant-Join"),
    WAITING_LOBBY_NOT_SET(".Messages.Map.Waiting-Lobby-Not-Set"),
    ROOM_FULL(".Messages.Map.Room-Full"),
    SPECTATING_DISABLED(".Messages.Map.Spectating-Disabled"),
    BLOCKED_COMMAND(".Messages.Map.Blocked-Command"),
    PLAY_AGAIN(".Messages.Map.Play-Again"),
    PARTY_NOTINPARTY(".Messages.Party.Not-In-Party"),
    PARTY_KICK(".Messages.Party.Kick"),
    PARTY_NOT_OWNER(".Messages.Party.Not-Owner"),
    PARTY_DISBAND(".Messages.Party.Disband"),
    PARTY_CANTINVITEYOURSELF(".Messages.Party.Invite.Cant-Invite-Yourself"),
    PARTY_JOIN(".Messages.Party.Join"),
    PARTY_LEAVE(".Messages.Party.Leave"),
    PARTY_ALREADYCREATED(".Messages.Party.Already-Created"),
    PARTY_ACCEPTEDINVITE(".Messages.Party.Invite.Accepted"),
    PARTY_ALREADYIN(".Messages.Party.Already-In"),
    PARTY_CREATED(".Messages.Party.Created"),
    PARTY_INVITE_RECIEVED(".Messages.Party.Invite.Recieved"),
    PARTY_INVITE_SENT(".Messages.Party.Invite.Sent"),
    PARTY_INVITENOTFOUND(".Messages.Party.Invite.Not-Found"),
    PARTY_INSUFICIENT_ROOMSPACE(".Messages.Party.Insufficient-Room-Space"),
    ACHIEVEMENTS(".Menus.Achievements-Title"),
    MENU_PLAYER_GAME_HISTORY(".Menus.Game-History-Title"),
    TIER_SET(".Messages.Tier-Set"),
    CAGES_SET(".Messages.Cages-Done"),
    ADDED_COINS(".Messages.Coins.Add"),
    REMOVED_COINS(".Messages.Coins.Remove"),
    SET_COINS(".Messages.Coins.Set"),
    SENDER_COINS(".Messages.Coins.Sender"),
    RECIEVER_COINS(".Messages.Coins.Reciever"),
    LANGUAGE_SET(".Messages.Language-Set"),
    GENERATING_WORLD(".Messages.Generating-World"),
    NO_ARENA_BOUNDARIES(".Messages.Map.No-Boundaries"),
    SAVING_MAP(".Messages.Map.Saving"),
    MAP_REGISTERED(".Messages.Map.Registered"),
    GAME_STATUS_SET(".Messages.Game-Status-Set"),
    ARENA_RESET(".Messages.Map.Reset"),
    SHOP_BUY_MESSAGE(".Messages.Shop.Buy"),
    SHOP_BUY_FAILED(".Messages.Shop.Buy-Failed"),
    SHOP_ALREADY_BOUGHT(".Messages.Shop.Already-Bought"),
    SHOP_CLICK_2_BUY(".Messages.Shop.Click-To-Buy"),
    SHOP_CLICK_2_SELECT(".Messages.Shop.Click-To-Select"),
    SHOP_NO_PERM(".Messages.Shop.No-Permission"),
    SHOP_BOUGHT_ON(".Messages.Shop.Bought-On"),
    NOT_BUYABLE(".Messages.Shop.Not-Buyable"),
    PROFILE_SELECTED(".Messages.Selection-Made"),
    DEL_PURCHASES(".Messages.Shop.No-Permission"),
    COMPASS_TELEPORT(".Messages.Compass-Teleport"),
    TEAM_LEAVE(".Messages.Team.Leave"),
    TEAM_JOIN(".Messages.Team.Join"),
    WINNER_BROADCAST(".Messages.Map.Winner-Broadcast"),
    TEAMMATE_DAMAGE_CANCEL(".Messages.Team.TeamMate-Damage-Cancel"),
    TEAM_BROADCAST_JOIN(".Messages.Team.Broadcast-Join"),
    TEAM_BROADCAST_LEAVE(".Messages.Team.Broadcast-Leave"),
    TEAM_SELECT_FULL(".Messages.Team.Full"),
    TEAM_SELECT_ALREADY(".Messages.Team.Already-In"),
    TEAM_SELECT_LOCKED(".Messages.Team.Selection-Locked"),
    TEAM_AUTO_ASSIGNED(".Messages.Team.Auto-Assigned"),
    TEAM_SELECT_REMINDER(".Messages.Team.Select-Reminder"),
    ALREADY_STARTED(".Messages.Map.Already-Started"),
    NO_TRACKER(".Messages.Map.No-Tracker-Found"),
    TRACK_FOUND(".Messages.Map.Tracker-Found"),

    STATISTIC_NAME(".Statistics.Name"),
    STATISTIC_WINS_SOLO(".Statistics.Wins.Solo"),
    STATISTIC_WINS_TEAMS(".Statistics.Wins.Teams"),
    STATISTIC_KILLS(".Statistics.Kills"),
    STATISTIC_DEATHS(".Statistics.Deaths"),
    STATISTIC_LOSES(".Statistics.Loses"),
    STATISTIC_GAMES_PLAYED(".Statistics.Games.Played"),
    STATISTIC_GAMES_BALANCE(".Statistics.Games.Balance"),
    STATISTIC_GAMES_KILLS(".Statistics.Games.Kills"),

    //singles
    BOSSBAR_ARENA_RUNTIME("Strings.Boss-Bar.Run-Time"),
    BOSSBAR_ARENA_STARTING("Strings.Boss-Bar.Starting"),
    BOSSBAR_ARENA_END("Strings.Boss-Bar.End"),
    BOSSBAR_ARENA_WAIT("Strings.Boss-Bar.Wait"),
    SEARCH_NOTFOUND_NAME("Strings.Search.Not-Found"),
    ADMIN_SHUTDOWN("Strings.Admin-Shutdown"),

    BUNGEECORD_FULL("Strings.BungeeCord.Full"),
    BUNGEECORD_NO_AVAILABLE_MAPS("Strings.BungeeCord.No-Available-Maps"),
    BUNGEECORD_KICK_MESSAGE("Strings.BungeeCord.Kick-Message"),
    BUNGEECORD_RESETTING_MESSAGE("Strings.BungeeCord.Resetting"),

    BUTTONS_NEXT_TITLE("Strings.Menus.Next-Button.Title"),
    BUTTONS_NEXT_DESC("Strings.Menus.Next-Button.Description"),
    BUTTONS_BACK_TITLE("Strings.Menus.Back-Button.Title"),
    BUTTONS_BACK_DESC("Strings.Menus.Back-Button.Description"),
    BUTTONS_FILTER_TITLE("Strings.Menus.Filter-Button.Title"),
    BUTTONS_FILTER_DESC("Strings.Menus.Filter-Button.Description"),
    BUTTONS_MENU_TITLE("Strings.Menus.Main-Menu-Button.Title"),
    BUTTONS_MENU_DESC("Strings.Menus.Main-Menu-Button.Description"),
    BOSSBAR_ARENA_DEATHMATCH("Strings.Boss-Bar.DeathMatch");

    private final String configPath;

    TranslatableLine(String configPath) {
        this.configPath = configPath;
    }

    /** Starts a message from this line with one placeholder filled; chain more with {@link Message#with}. */
    public Message with(TranslatableLinePlaceholder placeholder, Object value) {
        return new Message(this).with(placeholder, value);
    }

    public String getSingle() {
        return new Message(this).getSingle();
    }

    public String getInLanguage(String l) {
        return new Message(this).getInLanguage(l);
    }

    public String get(RSWPlayer player) {
        return new Message(this).get(player);
    }

    public String get(RSWPlayer player, boolean prefix) {
        return new Message(this).get(player, prefix);
    }

    public String getDefault() {
        return new Message(this).getDefault();
    }

    public void sendDefault(CommandSender p, boolean prefix) {
        new Message(this).sendDefault(p, prefix);
    }

    public void sendSingle(RSWPlayer p) {
        new Message(this).sendSingle(p);
    }

    public void send(RSWPlayer p, boolean prefix) {
        new Message(this).send(p, prefix);
    }

    public String getPath() {
        return this.configPath;
    }

    /** The line as written in config.yml's language section, for lines that are not translated. */
    private String rawSingle() {
        String value = RSWConfig.file().getString("Config.Languages." + this.configPath);
        return value == null ? this.configPath : value;
    }

    /**
     * Resolves this line in the given language, falling back to the default language and finally to
     * the route itself. LanguageManager repairs missing keys on startup, but a message must never
     * be able to blow up with an NPE inside {@link Text#color(String)} because of one.
     */
    private String resolve(String language) {
        LanguageManagerAPI lm = RealSkywarsAPI.getInstance().getLanguageManagerAPI();

        RSWLanguage lang = language == null ? null : lm.getLanguage(language);
        String value = lang == null ? null : lang.getString(this.configPath);

        if ((value == null || value.isEmpty()) && !lm.areLanguagesEmpty()) {
            RSWLanguage def = lm.getLanguage(lm.getDefaultLanguage());
            if (def != null && def != lang) {
                value = def.getString(this.configPath);
            }
        }

        return value == null ? this.configPath : value;
    }

    private static String defaultLanguage() {
        String configuredLanguage = RSWConfig.file().getString("Config.Languages.Default-Language");
        if (configuredLanguage == null) {
            configuredLanguage = RSWConfig.file().getString("Config.Default-Language");
        }

        return configuredLanguage != null ? configuredLanguage : RealSkywarsAPI.getInstance().getLanguageManagerAPI().getDefaultLanguage();
    }

    private static String prefix() {
        return RealSkywarsAPI.getInstance().getLanguageManagerAPI().getPrefix();
    }

    /** The tokens a line may contain. {@code MAXPLAYERS} is written {@code %maxplayers%}. */
    public enum TranslatableLinePlaceholder {
        ACHIEVEMENT, AMOUNT, COINS, DISPLAYNAME, GOAL, ITEM, LANGUAGE, MAP, MAXPLAYERS, MODE, NAME,
        PLAYER, PLAYERS, PRICE, REWARD, ROOMS, STATUS, TEAM, THING, TIME, TYPE, WINNER;

        private final String token = "%" + this.name().toLowerCase() + "%";

        public String getToken() {
            return this.token;
        }
    }

    /**
     * One line with its placeholders filled in. A new one per message and never shared, so nothing
     * set here can leak into the next.
     */
    public static final class Message {
        private final TranslatableLine line;
        private final Map<TranslatableLinePlaceholder, String> values = new LinkedHashMap<>();

        private Message(TranslatableLine line) {
            this.line = line;
        }

        /** Fills a placeholder. Setting the same one again replaces its value. */
        public Message with(TranslatableLinePlaceholder placeholder, Object value) {
            this.values.put(placeholder, String.valueOf(value));
            return this;
        }

        private String fill(String raw) {
            for (final Map.Entry<TranslatableLinePlaceholder, String> entry : this.values.entrySet()) {
                raw = raw.replace(entry.getKey().getToken(), entry.getValue());
            }
            return Text.color(raw);
        }

        public String getSingle() {
            return this.fill(this.line.rawSingle());
        }

        public String getInLanguage(String l) {
            return this.fill(this.line.resolve(l));
        }

        public String get(RSWPlayer player) {
            return this.get(player, false);
        }

        public String get(RSWPlayer player, boolean prefix) {
            return this.fill((prefix ? prefix() : "") + this.line.resolve(player.getLanguage()));
        }

        public String getDefault() {
            return this.getInLanguage(defaultLanguage());
        }

        public void sendDefault(CommandSender p, boolean prefix) {
            p.sendMessage(prefix ? prefix() + this.getDefault() : this.getDefault());
        }

        public void sendSingle(RSWPlayer p) {
            if (p.getPlayer() != null) {
                p.sendMessage(this.getSingle());
            }
        }

        public void send(RSWPlayer p, boolean prefix) {
            if (p.getPlayer() != null) {
                p.sendMessage(this.get(p, prefix));
            }
        }
    }
}
