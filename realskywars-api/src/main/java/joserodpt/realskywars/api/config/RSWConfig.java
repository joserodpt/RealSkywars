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
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class RSWConfig {

    private static final String name = "config.yml";
    private static YamlConfig config;

    public static void setup(final JavaPlugin rm) {
        //Lobby and Waiting-Lobby are the server's own locations, never overwritten by an update
        config = keepOnUpdate(rm, name, YamlConfig.of(rm, name).versioned("Version"), "Lobby", "Waiting-Lobby").load();
    }

    /**
     * Keeps these routes as the server owner wrote them on every update. BoostedYAML picks ignored
     * routes by the bundled file's version, not the saved one's, and drops everything the bundled
     * file lacks: a route listed under "1" alone stops being protected, and is wiped, as soon as the
     * bundled version goes up. Listing it under each version up to the bundled one covers them all.
     */
    static YamlConfig.Builder keepOnUpdate(final JavaPlugin plugin, final String resource, final YamlConfig.Builder builder, final String... routes) {
        for (int version = 1; version <= bundledVersion(plugin, resource); version++) {
            builder.ignoring(String.valueOf(version), routes);
        }
        return builder;
    }

    private static int bundledVersion(final JavaPlugin plugin, final String resource) {
        try (InputStream in = plugin.getResource(resource)) {
            return in == null ? 1 : YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)).getInt("Version", 1);
        } catch (final Exception e) {
            return 1;
        }
    }

    public static YamlDocument file() {
        return config.file();
    }

    public static void save() {
        config.save();
    }

    public static void reload() {
        config.reload();
    }
}
