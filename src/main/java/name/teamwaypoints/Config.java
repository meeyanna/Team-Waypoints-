package name.teamwaypoints;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved settings, in config/teamwaypoints.json. */
final class Config {
    enum Style { BOTH, ICON, BEAM }
    enum Shape { DIAMOND, SQUARE, CIRCLE }

    /** Quick picks in settings, also used for "color per teammate". */
    static final int[] COLORS = {0x3FBF6F, 0x3FD0D0, 0x4A8CF0, 0x9B6BF2, 0xF27BC0, 0xE8504A, 0xF29A38, 0xF2D33C, 0xF0F0F0};

    Style style = Style.BOTH;
    Shape shape = Shape.DIAMOND;
    int colorRgb = 0x3FBF6F;
    boolean colorPerTeammate = false;
    int sizePercent = 100;
    int opacityPercent = 90;
    boolean showName = true;
    boolean showDistance = true;
    boolean showHeight = true;   // the Y level
    boolean showCoords = false;
    boolean sound = true;
    int volumePercent = 60;
    int expireMinutes = 5;   // 0 = never
    int arriveBlocks = 5;    // 0 = never
    int rangeBlocks = 1000;  // ignore a /tl further away than this; 0 = no limit
    String teamName = "";    // empty = accept any team

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("teamwaypoints.json");
    }

    static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) return c.fix();
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Team Waypoints] Could not read settings: " + e.getMessage());
        }
        return new Config();
    }

    private Config fix() {
        if (style == null) style = Style.BOTH;
        if (shape == null) shape = Shape.DIAMOND;
        if (teamName == null) teamName = "";
        colorRgb &= 0xFFFFFF;
        return this;
    }

    void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Team Waypoints] Could not save settings: " + e.getMessage());
        }
    }

    int colorFor(String player) {
        if (!colorPerTeammate) return colorRgb;
        return COLORS[Math.floorMod(player.toLowerCase(java.util.Locale.ROOT).hashCode(), COLORS.length)];
    }
}
