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

/** Lines, refresh settings and placed locations for the lobby holograms. */
public class RSWHologramConfig {

    private static final String name = "holograms.yml";
    private static YamlConfig config;

    public static void setup(final JavaPlugin rm) {
        //Holograms holds the ones placed in game, never overwritten by an update
        config = RSWConfig.keepOnUpdate(rm, name, YamlConfig.of(rm, name).versioned("Version"), "Holograms").load();
    }

    public static YamlDocument file() {
        return config == null ? null : config.file();
    }

    public static void save() {
        if (config != null) {
            config.save();
        }
    }

    public static void reload() {
        if (config != null) {
            config.reload();
        }
    }
}
