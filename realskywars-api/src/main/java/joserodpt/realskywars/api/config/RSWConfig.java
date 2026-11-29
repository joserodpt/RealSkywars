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

import dev.dejvokep.boostedyaml.YamlDocument;
import joserodpt.realutils.config.YamlConfig;
import org.bukkit.plugin.java.JavaPlugin;

public class RSWConfig {

    private static final String name = "config.yml";
    private static YamlConfig config;

    public static void setup(final JavaPlugin rm) {
        //Lobby and Waiting-Lobby are the server's own locations, never overwritten by an update
        config = YamlConfig.of(rm, name).versioned("Version").keeping("Lobby", "Waiting-Lobby").load();
    }

    /** The config, or null until {@link #setup} has run: text is coloured before then. */
    public static YamlDocument file() {
        return config == null ? null : config.file();
    }

    public static void save() {
        config.save();
    }

    public static void reload() {
        config.reload();
    }
}
