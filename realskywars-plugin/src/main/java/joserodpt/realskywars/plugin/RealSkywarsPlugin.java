package joserodpt.realskywars.plugin;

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

import dev.triumphteam.cmd.bukkit.BukkitCommandManager;
import dev.triumphteam.cmd.core.message.MessageKey;
import dev.triumphteam.cmd.core.suggestion.SuggestionKey;
import joserodpt.realpermissions.api.RealPermissionsAPI;
import joserodpt.realpermissions.api.pluginhook.ExternalPlugin;
import joserodpt.realpermissions.api.pluginhook.ExternalPluginPermission;
import joserodpt.realscoreboard.api.RealScoreboardAPI;
import joserodpt.realskywars.api.Debugger;
import joserodpt.realskywars.api.RealSkywarsAPI;
import joserodpt.realskywars.api.managers.holograms.HologramType;
import joserodpt.realskywars.api.managers.holograms.RSWLobbyHologram;
import joserodpt.realskywars.api.chests.RSWChest;
import joserodpt.realskywars.api.chests.TierViewer;
import joserodpt.realskywars.api.config.RSWAchievementsConfig;
import joserodpt.realskywars.api.config.RSWConfig;
import joserodpt.realskywars.api.config.RSWHologramConfig;
import joserodpt.realskywars.api.config.RSWKitsConfig;
import joserodpt.realskywars.api.config.RSWLanguagesOldConfig;
import joserodpt.realskywars.api.config.RSWMapsConfig;
import joserodpt.realskywars.api.config.RSWSQLConfig;
import joserodpt.realskywars.api.config.RSWShopsConfig;
import joserodpt.realskywars.api.config.TranslatableLine;
import joserodpt.realskywars.api.config.chests.BasicChestConfig;
import joserodpt.realskywars.api.config.chests.EPICChestConfig;
import joserodpt.realskywars.api.config.chests.NormalChestConfig;
import joserodpt.realskywars.api.managers.MapManagerAPI;
import joserodpt.realskywars.api.managers.TransactionManager;
import joserodpt.realskywars.api.managers.world.RSWWorld;
import joserodpt.realskywars.api.map.RSWMap;
import joserodpt.realskywars.api.nms.NMS114R1tov116R3;
import joserodpt.realskywars.api.nms.NMS117R1;
import joserodpt.realskywars.api.nms.NMS118R2andUP;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.player.RSWPlayerScoreboard;
import joserodpt.realskywars.api.utils.Format;
import joserodpt.realskywars.api.utils.ServerVersionUtil;
import joserodpt.realskywars.plugin.commands.BaseCommandWA;
import joserodpt.realskywars.plugin.commands.PartyCMD;
import joserodpt.realskywars.plugin.commands.RealSkywarsCMD;
import joserodpt.realskywars.plugin.commands.SairCMD;
import joserodpt.realskywars.plugin.currency.LocalCurrencyAdapter;
import joserodpt.realskywars.plugin.currency.VaultCurrencyAdapter;
import joserodpt.realskywars.plugin.gui.guis.AchievementViewerGUI;
import joserodpt.realskywars.plugin.gui.guis.GameHistoryGUI;
import joserodpt.realskywars.plugin.gui.guis.KitSettingsGUI;
import joserodpt.realskywars.plugin.gui.guis.MapDashboardGUI;
import joserodpt.realskywars.plugin.gui.guis.MapEventEditorGUI;
import joserodpt.realskywars.plugin.gui.guis.MapSettingsGUI;
import joserodpt.realskywars.plugin.gui.guis.MapsListGUI;
import joserodpt.realskywars.plugin.gui.guis.PlayerGUI;
import joserodpt.realskywars.plugin.gui.guis.PlayerItemsGUI;
import joserodpt.realskywars.plugin.gui.guis.SettingsGUI;
import joserodpt.realskywars.plugin.gui.guis.ShopGUI;
import joserodpt.realskywars.plugin.gui.guis.VoteGUI;
import joserodpt.realskywars.plugin.hooks.RealScoreboardRenderer;
import joserodpt.realskywars.plugin.listeners.EventListener;
import joserodpt.realskywars.plugin.listeners.HologramWinListener;
import joserodpt.realskywars.plugin.listeners.LuckyBlockListener;
import joserodpt.realskywars.plugin.listeners.PlayerListener;
import joserodpt.realskywars.plugin.listeners.ProtectionListener;
import joserodpt.realskywars.plugin.managers.DatabaseManager;
import joserodpt.realutils.RealUtils;
import joserodpt.realutils.dialog.Dialogs;
import joserodpt.realutils.input.PlayerInput;
import joserodpt.realutils.item.ItemsAdder;
import joserodpt.realutils.text.Text;
import joserodpt.realutils.update.UpdateChecker;
import net.milkbowl.vault.economy.Economy;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class RealSkywarsPlugin extends JavaPlugin {
    private static RealSkywarsPlugin pl;

    public static RealSkywarsPlugin getPlugin() {
        return pl;
    }

    private RealSkywars realSkywars;

    private boolean newUpdate;
    private final PluginManager pm = Bukkit.getPluginManager();

    public void onEnable() {
        printASCII();

        final long start = System.currentTimeMillis();
        pl = this;
        //the GUIs' listeners, and hex colours everywhere RealUtils shows text
        RealUtils.setup(this);
        Text.colorizer(Format::colorize);
        realSkywars = new RealSkywars(this);
        RealSkywarsAPI.setInstance(realSkywars);
        //setup metrics
        new Metrics(this, 16365);

        //verify nms version
        if (!setupNMS()) {
            getLogger().severe("Your server version is not currently supported by RealSkywars.");
            getLogger().severe("If you think this is a bug, contact JoseGamer_PT.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        RSWConfig.setup(this);
        RSWLanguagesOldConfig.setup(this);

        realSkywars.getLanguageManagerAPI().loadLanguages();
        if (realSkywars.getLanguageManagerAPI().areLanguagesEmpty()) {
            getLogger().severe("[ERROR] No Languages have been detected. Stopped loading.");
            HandlerList.unregisterAll(this);
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        Debugger.debug = RSWConfig.file().getBoolean("Debug-Mode");
        Debugger.print(RealSkywars.class, "DEBUG MODE ENABLED");
        Debugger.execute();
        realSkywars.getLobbyManagerAPI().loadLobby();

        //config
        RSWAchievementsConfig.setup(this);
        RSWMapsConfig.setup(this);
        RSWSQLConfig.setup(this);
        RSWShopsConfig.setup(this);
        RSWKitsConfig.setup(this);
        RSWHologramConfig.setup(this);

        //chests
        BasicChestConfig.setup(this);
        NormalChestConfig.setup(this);
        EPICChestConfig.setup(this);

        try {
            realSkywars.setDatabaseManager(new DatabaseManager(realSkywars));
        } catch (SQLException a) {
            //every player load and save goes through it, so there is nothing useful left to run
            getLogger().severe("Error while creating Database Manager for RealSkywars: " + a.getMessage());
            getLogger().severe("Check sql.yml. RealSkywars will now disable itself.");
            HandlerList.unregisterAll(this);
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        pm.registerEvents(new PlayerListener(realSkywars), this);
        pm.registerEvents(new EventListener(realSkywars), this);
        pm.registerEvents(new ProtectionListener(realSkywars), this);
        pm.registerEvents(new LuckyBlockListener(realSkywars), this);
        pm.registerEvents(new HologramWinListener(realSkywars), this);
        pm.registerEvents(PlayerInput.getListener(), this);
        //the settings, typed input and map editing are asked for in dialogs on servers that have them
        Dialogs.setup(this, () -> RSWConfig.file().getBoolean("Config.Use-Dialogs", true));
        //the prompt's words, in each player's own language
        PlayerInput.setup(this,
                p -> Arrays.asList("&l&9Type in chat your input", "&fType &4cancel &fto cancel"),
                p -> Arrays.asList(line(p, TranslatableLine.DIALOG_INPUT_TITLE), line(p, TranslatableLine.DIALOG_INPUT_DESCRIPTION)),
                p -> p.sendMessage(Text.color(line(p, TranslatableLine.DIALOG_INPUT_CANCELLED))),
                p -> p.sendMessage(Text.color("&cAn error occurred.")));
        pm.registerEvents(GameHistoryGUI.getListener(), this);
        pm.registerEvents(MapSettingsGUI.getListener(), this);
        pm.registerEvents(MapDashboardGUI.getListener(), this);
        pm.registerEvents(MapEventEditorGUI.getListener(), this);
        pm.registerEvents(PlayerGUI.getListener(), this);
        pm.registerEvents(ShopGUI.getListener(), this);
        pm.registerEvents(PlayerItemsGUI.getListener(), this);
        pm.registerEvents(MapsListGUI.getListener(), this);
        pm.registerEvents(TierViewer.getListener(), this);
        pm.registerEvents(AchievementViewerGUI.getListener(), this);
        pm.registerEvents(KitSettingsGUI.getListener(), this);
        pm.registerEvents(VoteGUI.getListener(), this);
        pm.registerEvents(SettingsGUI.getListener(), this);

        realSkywars.getShopManagerAPI().loadShopItems();
        realSkywars.getKitManagerAPI().loadKits();
        getLogger().info("Loaded " + realSkywars.getKitManagerAPI().getKits().size() + " kits.");

        //ItemsAdder loads its items after the server starts: what was read before then holds placeholders
        ItemsAdder.afterLoad(this, () -> {
            realSkywars.getLanguageManagerAPI().loadLanguages();
            realSkywars.getShopManagerAPI().loadShopItems();
            realSkywars.getKitManagerAPI().loadKits();
            getLogger().info("ItemsAdder has loaded its items: read the kits, shop and language icons again.");
        });

        realSkywars.getMapManagerAPI().loadMaps();
        getLogger().info("Loaded " + realSkywars.getMapManagerAPI().getMaps(MapManagerAPI.MapGamemodes.ALL).size() + " maps.");
        //hook into realscoreboard, before any player scoreboard is created
        setupRealScoreboard();

        realSkywars.getPlayerManagerAPI().loadPlayers();

        if (RSWConfig.file().getBoolean("Config.Bungeecord.Enabled")) {
            this.getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
            getLogger().info("BungeeCord mode is enabled.");
        }

        //load achievements
        realSkywars.getAchievementsManagerAPI().loadAchievements();

        //load leaderboard
        realSkywars.getLeaderboardManagerAPI().refreshLeaderboards();

        //load lobby holograms
        realSkywars.getLobbyHologramManagerAPI().loadHolograms();
        getLogger().info("Loaded " + realSkywars.getLobbyHologramManagerAPI().getHolograms().size() + " lobby holograms.");

        BukkitCommandManager<CommandSender> commandManager = BukkitCommandManager.create(this);

        //command suggestions
        commandManager.registerSuggestion(SuggestionKey.of("#createsuggestions"), (sender, context) -> IntStream.range(0, 200)
                .mapToObj(i -> "Map" + i)
                .collect(Collectors.toCollection(ArrayList::new)));

        commandManager.registerSuggestion(SuggestionKey.of("#maps"), (sender, context) -> new ArrayList<>(realSkywars.getMapManagerAPI().getMapNames()));
        commandManager.registerSuggestion(SuggestionKey.of("#boolean"), (sender, context) -> Arrays.asList("false", "true"));
        commandManager.registerSuggestion(SuggestionKey.of("#worldtype"), (sender, context) -> Arrays.asList("default", "schematic"));
        commandManager.registerSuggestion(SuggestionKey.of("#kits"), (sender, context) -> realSkywars.getKitManagerAPI().getKits().stream()
                .map(kit -> Text.strip(kit.getName()))
                .collect(Collectors.toList()));

        commandManager.registerSuggestion(SuggestionKey.of("#hologramactions"), (sender, context) -> Arrays.asList("create", "delete", "list"));
        commandManager.registerSuggestion(SuggestionKey.of("#hologramtypes"), (sender, context) -> Arrays.stream(HologramType.values())
                .map(Enum::name)
                .collect(Collectors.toList()));
        commandManager.registerSuggestion(SuggestionKey.of("#holograms"), (sender, context) -> realSkywars.getLobbyHologramManagerAPI().getHolograms().stream()
                .map(RSWLobbyHologram::getId)
                .collect(Collectors.toList()));

        commandManager.registerArgument(RSWChest.Tier.class, (sender, argument) -> {
            try {
                return RSWChest.Tier.valueOf(argument.toString().toUpperCase());
            } catch (Exception e) {
                return null;
            }
        });
        commandManager.registerArgument(RSWChest.Type.class, (sender, argument) -> {
            try {
                return RSWChest.Type.valueOf(argument.toUpperCase());
            } catch (Exception e) {
                return null;
            }
        });
        commandManager.registerArgument(RSWMap.GameMode.class, (sender, argument) -> {
            try {
                return RSWMap.GameMode.valueOf(argument.toUpperCase());
            } catch (Exception e) {
                return null;
            }
        });
        commandManager.registerArgument(RSWWorld.WorldType.class, (sender, argument) -> {
            try {
                return RSWWorld.WorldType.valueOf(argument.toUpperCase());
            } catch (Exception e) {
                return null;
            }
        });
        commandManager.registerArgument(TransactionManager.Operations.class, (sender, argument) -> {
            try {
                return TransactionManager.Operations.valueOf(argument.toUpperCase());
            } catch (Exception e) {
                return null;
            }
        });
        commandManager.registerArgument(RealSkywarsCMD.KIT_OPERATION.class, (sender, argument) -> {
            try {
                return RealSkywarsCMD.KIT_OPERATION.valueOf(argument.toUpperCase());
            } catch (Exception e) {
                return null;
            }
        });

        //registo de comandos #portugal
        Map<String, BaseCommandWA> commands = new HashMap<>();
        registerCommand("realskywars", new RealSkywarsCMD(realSkywars), commands, commandManager);
        registerCommand("leave", new SairCMD(realSkywars), commands, commandManager);
        registerCommand("party", new PartyCMD(realSkywars), commands, commandManager);

        commandManager.registerMessage(MessageKey.UNKNOWN_COMMAND, (sender, context) -> sender.sendMessage(realSkywars.getLanguageManagerAPI().getPrefix() + TranslatableLine.CMD_NOT_FOUND.getDefault()));
        commandManager.registerMessage(MessageKey.NOT_ENOUGH_ARGUMENTS, (sender, context) -> sender.sendMessage());
        commandManager.registerMessage(MessageKey.NOT_ENOUGH_ARGUMENTS, (sender, context) -> {
            Text.send(sender, realSkywars.getLanguageManagerAPI().getPrefix() + commands.get(context.getCommand()).getWrongUsage(context.getSubCommand()));
        });

        //placeholderAPI support
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            getLogger().info("Hooked on PlaceholderAPI!");
            new RealSkywarsPlaceholderAPI(realSkywars).register();
        }

        //hook into vault
        if (setupEconomy()) {
            getLogger().info("Vault found and Hooked into!");
            if (RSWConfig.file().getBoolean("Config.Use-Vault-As-Currency")) {
                realSkywars.setCurrencyAdapter(new VaultCurrencyAdapter());
                getLogger().info("Currency via Vault has been enabled.");
            } else {
                realSkywars.setCurrencyAdapter(new LocalCurrencyAdapter());
                getLogger().info("Local currency has been enabled, as specified in the config file.");
            }
        } else {
            realSkywars.setCurrencyAdapter(new LocalCurrencyAdapter());
            getLogger().info("Vault not found. Local currency will be used.");
        }

        //refresh leaderboards
        Bukkit.getScheduler().scheduleSyncRepeatingTask(this, realSkywars.getLeaderboardManagerAPI()::refreshLeaderboards, RSWConfig.file().getInt("Config.Refresh-Leaderboards"), RSWConfig.file().getInt("Config.Refresh-Leaderboards"));

        new UpdateChecker(this, 105115).getVersion(version -> {
            //a dev build is ahead of Spigot, and an unreadable reply isn't an update either
            if (UpdateChecker.isNewer(version, this.getDescription().getVersion())) {
                this.newUpdate = true;
                this.getLogger().warning("There is a new update available! Version: " + version + " https://www.spigotmc.org/resources/105115/");
            }
        });

        if (getServer().getPluginManager().getPlugin("RealPermissions") != null) {
            //register RealMines permissions onto RealPermissions
            try {
                RealPermissionsAPI.getInstance().getHooksAPI().addHook(new ExternalPlugin(this.getDescription().getName(), "&fReal&bSkywars", this.getDescription().getDescription(), Material.BOW, Arrays.asList(
                        new ExternalPluginPermission("rsw.basic", "Permission for voting on the Basic Chest Tier."),
                        new ExternalPluginPermission("rsw.normal", "Permission for voting on the Normal Chest Tier."),
                        new ExternalPluginPermission("rsw.epic", "Permission for voting on the Epic Chest Tier."),
                        new ExternalPluginPermission("rsw.day", "Permission for voting on the Game Time Day."),
                        new ExternalPluginPermission("rsw.sunset", "Permission for voting on the Game Time Sunset."),
                        new ExternalPluginPermission("rsw.night", "Permission for voting on the Game Time Night."),
                        new ExternalPluginPermission("rsw.normal-projectile", "Permission for voting on the Game Normal Projectiles."),
                        new ExternalPluginPermission("rsw.break-projectile", "Permission for voting the on Game Break Projectiles."),
                        new ExternalPluginPermission("rsw.join", "Allow access to the maps menu.", List.of("rsw list")),
                        new ExternalPluginPermission("rsw.kits", "Allow access to the kits menu.", List.of("rsw kits")),
                        new ExternalPluginPermission("rsw.shop", "Allow access to the shop menu.", List.of("rsw shop")),
                        new ExternalPluginPermission("rsw.coins", "Allow checking the player's current balance.", List.of("rsw coins")),
                        new ExternalPluginPermission("rsw.lobby", "Allow teleportation to the lobby.", List.of("rsw lobby")),
                        new ExternalPluginPermission("rsw.forcestart", "Allow force starting the current match.", List.of("rsw forcestart")),
                        new ExternalPluginPermission("rsw.leave", "Allow leaving the current match.", List.of("rsw leave")),
                        new ExternalPluginPermission("rsw.party.owner", "Allow party owner commands.", Arrays.asList("party create", "party disband", "party kick")),
                        new ExternalPluginPermission("rsw.party.invite", "Allow party invite commands.", List.of("party invite")),
                        new ExternalPluginPermission("rsw.party.accept", "Allow accepting a party invite.", List.of("party accept")),
                        new ExternalPluginPermission("rsw.party.leave", "Allow leaving a party.", List.of("party leave"))
                ), this.getDescription().getVersion()));
            } catch (Exception e) {
                getLogger().warning("Error while trying to register RealSkywars permissions onto RealPermissions.");
                e.printStackTrace();
            }
        }

        getLogger().info("Finished loading in " + ((System.currentTimeMillis() - start) / 1000F) + " seconds.");
        getLogger().info("<------------- RealSkywars vPT ------------->".replace("PT", this.getDescription().getVersion()));
    }

    /**
     * Hands our scoreboards over to RealScoreboard when it is installed, so the
     * two plugins stop fighting over the sidebar. It then decides what each
     * player sees, showing our board even to players who turned theirs off
     * while they are in a match.
     */
    private void setupRealScoreboard() {
        if (getServer().getPluginManager().getPlugin("RealScoreboard") == null) {
            return;
        }

        try {
            //this also fails on an older RealScoreboard, before we commit to it
            RealScoreboardAPI.getInstance().getExternalScoreboardManagerAPI().registerHook(this);

            RSWPlayerScoreboard.setRenderer(new RealScoreboardRenderer(this));
            getLogger().info("Hooked into RealScoreboard!");
        } catch (Throwable t) {
            //keep drawing our own boards
            RSWPlayerScoreboard.setRenderer(null);
            getLogger().warning("RealScoreboard was found but could not be hooked into, is it up to date? " + t);
        }
    }

    private void printASCII() {
        logWithColor("&b   _____            _  _____ _ ");
        logWithColor("&b  |  __ \\          | |/ ____| |");
        logWithColor("&b  | |__) |___  __ _| | (___ | | ___   ___      ____ _ _ __ ___");
        logWithColor("&b  |  _  // _ \\/ _` | |\\___ \\| |/ / | | \\ \\ /\\ / / _` | '__/ __|");
        logWithColor("&b  | | \\ \\  __/ (_| | |____) |   <| |_| |\\ V  V / (_| | |  \\__ \\");
        logWithColor("&b  |_|  \\_\\___|\\__,_|_|_____/|_|\\_\\\\__, | \\_/\\_/ \\__,_|_|  |___/");
        logWithColor("&b   &8Made by: &9JoseGamer_PT           &b__/ |      &8Version: &9" + this.getDescription().getVersion());
        logWithColor("&b                                  |___/");
    }

    private void registerCommand(String realmines, BaseCommandWA mineCMD, Map<String, BaseCommandWA> commands, BukkitCommandManager<CommandSender> commandManager) {
        commands.put(realmines, mineCMD);
        commandManager.registerCommand(mineCMD);
    }

    public void logWithColor(String s) {
        getServer().getConsoleSender().sendMessage("[" + this.getDescription().getName() + "] " + Text.color(s));
    }

    public void onDisable() {
        Dialogs.shutdown();
        //onEnable can bail out before the configs and managers exist, and an
        //NPE in here would hide whatever actually stopped the plugin loading
        if (realSkywars != null) {
            realSkywars.getLobbyHologramManagerAPI().stopRefreshTask();
            realSkywars.getLobbyHologramManagerAPI().clear();
            realSkywars.getMapManagerAPI().endMaps(true);

            //after endMaps, whose kicks queue the final saves, so those are written before the connection goes
            if (realSkywars.getDatabaseManagerAPI() != null) {
                realSkywars.getDatabaseManagerAPI().close();
            }
        }

        if (RSWConfig.file() != null && RSWConfig.file().getBoolean("Config.Bungeecord.Enabled")) {
            this.getServer().getMessenger().unregisterOutgoingPluginChannel(this, "BungeeCord");
        }

        if (RSWPlayerScoreboard.isRenderedExternally()) {
            try {
                RealScoreboardAPI.getInstance().getExternalScoreboardManagerAPI().clearAll(this);
            } catch (Throwable ignored) {
                //RealScoreboard may already be gone, and it drops our boards on its own anyway
            }
        }

        HandlerList.unregisterAll(this);
        Bukkit.getPluginManager().disablePlugin(this);
    }

    /** A line in the player's language, or the default one for a player RealSkywars doesn't know yet. */
    private static String line(final Player p, final TranslatableLine line) {
        final RSWPlayer player = RealSkywarsAPI.getInstance().getPlayerManagerAPI().getPlayer(p);
        return player == null ? line.getDefault() : line.get(player);
    }

    private boolean setupNMS() {
        String version = ServerVersionUtil.getSimpleServerVersion();
        getLogger().info("Server version: " + version);

        switch (version) {
            case "1.17.1":
            case "1.17":
                getLogger().info("Using the 1.17.1 NMS adapter.");
                realSkywars.setNMS(new NMS117R1());
                break;
            case "1.16.5":
            case "1.16.4":
            case "1.16.3":
            case "1.16.2":
            case "1.16.1":
            case "1.16":
            case "1.15.2":
            case "1.15.1":
            case "1.15":
            case "1.14.4":
            case "1.14.3":
            case "1.14.2":
            case "1.14.1":
            case "1.14":
                getLogger().info("Using the 1.14-1.16.5 NMS adapter.");
                realSkywars.setNMS(new NMS114R1tov116R3());
                break;
            default:
                getLogger().info("Using the default 1.18.2+ NMS adapter.");
                realSkywars.setNMS(new NMS118R2andUP());
                break;
        }
        return realSkywars.getNMS() != null;
    }

    private static Economy vaultEconomy = null;

    public Economy getEconomy() {
        return vaultEconomy;
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        vaultEconomy = rsp.getProvider();
        return vaultEconomy != null;
    }

    public boolean hasNewUpdate() {
        return this.newUpdate;
    }
}