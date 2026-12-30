package name.teamwaypoints;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The active waypoints, one per teammate. */
final class Waypoints {
    private Waypoints() {}

    record Waypoint(String player, int x, int y, int z, long created) {}

    /** A /tl from further away than this (on X and Z) is ignored. */
    private static final int MAX_RANGE = 1000;

    private static final Map<String, Waypoint> ACTIVE = new LinkedHashMap<>();
    private static ClientLevel level;

    static List<Waypoint> all() { return new ArrayList<>(ACTIVE.values()); }

    static int clear() {
        int n = ACTIVE.size();
        ACTIVE.clear();
        return n;
    }

    static void onChat(String line) {
        TlMessage tl = TlMessage.parse(line);
        Minecraft client = Minecraft.getInstance();
        if (tl == null || client.player == null) return;
        if (tl.player().equalsIgnoreCase(client.player.getScoreboardName())) return;   // not your own
        String team = TeamWaypointsClient.config.teamName.trim();
        if (!team.isEmpty() && !team.equalsIgnoreCase(tl.team())) return;
        double away = Math.hypot(tl.x() + 0.5 - client.player.getX(), tl.z() + 0.5 - client.player.getZ());
        if (away > MAX_RANGE) return;
        add(tl.player(), tl.x(), tl.y(), tl.z());
    }

    static void add(String player, int x, int y, int z) {
        Minecraft client = Minecraft.getInstance();
        checkLevel(client.level);
        ACTIVE.put(player.toLowerCase(Locale.ROOT), new Waypoint(player, x, y, z, System.currentTimeMillis()));
        Config c = TeamWaypointsClient.config;
        if (c.sound && c.volumePercent > 0) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, c.volumePercent / 100f));
        }
    }

    static void tick(Minecraft client) {
        if (client.level == null || client.player == null) return;
        checkLevel(client.level);
        Config c = TeamWaypointsClient.config;
        long now = System.currentTimeMillis();
        ACTIVE.values().removeIf(w ->
                (c.expireMinutes > 0 && now - w.created() > c.expireMinutes * 60_000L)
                        || (c.arriveBlocks > 0 && Math.hypot(w.x() + 0.5 - client.player.getX(),
                        w.z() + 0.5 - client.player.getZ()) <= c.arriveBlocks));
    }

    /** Coordinates from another world or dimension would be misleading, so drop them. */
    private static void checkLevel(ClientLevel current) {
        if (level != current) {
            ACTIVE.clear();
            level = current;
        }
    }
}
