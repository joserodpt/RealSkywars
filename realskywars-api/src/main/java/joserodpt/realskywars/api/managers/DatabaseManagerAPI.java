package joserodpt.realskywars.api.managers;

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

import com.j256.ormlite.dao.Dao;
import joserodpt.realskywars.api.database.PlayerBoughtItemsRow;
import joserodpt.realskywars.api.database.PlayerDataRow;
import joserodpt.realskywars.api.database.PlayerGameHistoryRow;
import joserodpt.realskywars.api.player.RSWGameHistoryStats;
import joserodpt.realskywars.api.player.RSWPlayer;
import joserodpt.realskywars.api.shop.RSWBuyableItem;
import joserodpt.realskywars.api.utils.Pair;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public abstract class DatabaseManagerAPI {
    @NotNull
    protected abstract String getDatabaseURL();

    public abstract Pair<Collection<PlayerGameHistoryRow>, RSWGameHistoryStats> getPlayerGameHistory(Player p);

    /**
     * The most recent winning game history row, or null if nobody has won yet.
     * Hits the database, so call it off the main thread.
     */
    public abstract PlayerGameHistoryRow getLastWin();

    public abstract List<PlayerBoughtItemsRow> getPlayerBoughtItems(Player p);

    public abstract List<PlayerBoughtItemsRow> getPlayerBoughtItemsCategory(Player p, RSWBuyableItem.ItemCategory cat);

    public abstract PlayerDataRow getPlayerData(OfflinePlayer p);

    public abstract void savePlayerData(PlayerDataRow playerDataRow, boolean async);

    public abstract void saveNewGameHistory(PlayerGameHistoryRow playerGameHistoryRow, boolean async);

    public abstract void saveNewBoughtItem(PlayerBoughtItemsRow playerBoughtItemsRow, boolean async);

    /**
     * Saves a purchase and reports back on the main thread. Once the row is written, onSaved runs:
     * it completes the purchase (charges the player) and returns false if it couldn't, which takes
     * the row back out. If the row can't be written, it is taken back out and onFailure runs.
     * Either callback may be null.
     */
    public void saveNewBoughtItem(PlayerBoughtItemsRow playerBoughtItemsRow, boolean async, BooleanSupplier onSaved, Runnable onFailure) {
        //for implementations from before this overload, which can't report back
        saveNewBoughtItem(playerBoughtItemsRow, async);
        if (onSaved != null) {
            onSaved.getAsBoolean();
        }
    }

    public abstract void deletePlayerData(UUID playerUUID, boolean async);

    public abstract void deletePlayerGameHistory(UUID playerUUID, boolean async);

    public abstract void deletePlayerBoughtItems(UUID playerUUID, boolean async);

    public abstract Dao<PlayerDataRow, UUID> getQueryDao();

    public abstract Pair<Boolean, String> didPlayerBoughtItem(RSWPlayer p, RSWBuyableItem item);

    /**
     * Loads a player's rows into the cache. Blocks until done, so call it off the main thread (the
     * async pre login does).
     */
    public abstract void preloadPlayer(UUID uuid, String name);

    /**
     * Drops a player who quit from the cache, once every write queued before this call is done.
     */
    public abstract void unloadPlayer(UUID uuid);

    /**
     * The top rows ordered by a playerdata column, queried off the main thread. The callback runs on
     * the main thread.
     */
    public abstract void getTopPlayers(String column, long limit, Consumer<List<PlayerDataRow>> callback);

    /**
     * Waits for the queued writes and closes the connection.
     */
    public abstract void close();
}
