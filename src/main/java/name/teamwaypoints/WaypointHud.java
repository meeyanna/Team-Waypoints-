package name.teamwaypoints;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Draws the waypoints over the game, so they stay visible at any distance and through walls. */
final class WaypointHud {
    private WaypointHud() {}

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui) return;
        List<Waypoints.Waypoint> list = Waypoints.all();
        if (list.isEmpty()) return;

        Config c = TeamWaypointsClient.config;
        Camera camera = client.gameRenderer.getMainCamera();
        Vec3 eye = camera.position();
        Quaternionf inverse = new Quaternionf(camera.rotation()).conjugate();
        double fov = client.options.fov().get()
                * client.player.getFieldOfViewModifier(true, client.options.fovEffectScale().get().floatValue());
        int width = g.guiWidth(), height = g.guiHeight();

        for (Waypoints.Waypoint w : list) {
            double dx = w.x() + 0.5 - eye.x, dy = w.y() + 1.0 - eye.y, dz = w.z() + 0.5 - eye.z;
            int rgb = c.colorFor(w.player());
            int argb = argb(c, rgb);

            if (c.style != Config.Style.ICON) {
                double[] line = Projection.line(toCamera(inverse, dx, dy - 1.0, dz), toCamera(inverse, dx, dy + 256, dz),
                        width, height, fov);
                if (line != null) beam(g, line, beamWidth(c), argb);
            }

            double[] p = toCamera(inverse, dx, dy, dz);
            int size = iconSize(c);
            Projection.Point at = Projection.project(p[0], p[1], p[2], width, height, fov, size + 14);
            int x = (int) Math.round(at.x()), y = (int) Math.round(at.y());
            // the beam alone would vanish when off screen, so the icon still points the way
            if (c.style != Config.Style.BEAM || !at.onScreen()) icon(g, c.shape, x, y, size, argb);
            int distance = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
            labels(g, client.font, c, w, distance, x, y + size + 3, width, argb);
        }
    }

    static int iconSize(Config c) { return Math.max(3, Math.round(5 * c.sizePercent / 100f)); }

    static int beamWidth(Config c) { return Math.max(1, Math.round(3 * c.sizePercent / 100f)); }

    static int argb(Config c, int rgb) { return (Math.round(c.opacityPercent * 2.55f) << 24) | rgb; }

    private static double[] toCamera(Quaternionf inverse, double x, double y, double z) {
        Vector3f v = inverse.transform(new Vector3f((float) x, (float) y, (float) z));
        return new double[]{v.x, v.y, v.z};
    }

    static void icon(GuiGraphics g, Config.Shape shape, int x, int y, int r, int argb) {
        for (int row = -r; row <= r; row++) {
            int half = switch (shape) {
                case SQUARE -> r;
                case DIAMOND -> r - Math.abs(row);
                case CIRCLE -> (int) Math.round(Math.sqrt(r * r - row * row));
            };
            g.fill(x - half, y + row, x + half + 1, y + row + 1, argb);
        }
    }

    /** A thick line, drawn as a rotated rectangle. */
    private static void beam(GuiGraphics g, double[] line, int thickness, int argb) {
        line = Projection.clip(line, -20, -20, g.guiWidth() + 20, g.guiHeight() + 20);
        if (line == null) return;
        double dx = line[2] - line[0], dy = line[3] - line[1];
        int length = (int) Math.round(Math.hypot(dx, dy));
        if (length < 1) return;
        g.pose().pushMatrix();
        g.pose().translate((float) line[0], (float) line[1]);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.fill(0, -thickness / 2, length, -thickness / 2 + thickness, argb);
        g.pose().popMatrix();
    }

    static void labels(GuiGraphics g, Font font, Config c, Waypoints.Waypoint w, int distance,
                               int x, int y, int width, int argb) {
        List<String> lines = new ArrayList<>();
        if (c.showName) lines.add(w.player());
        String where = c.showDistance ? distance + "m" : "";
        if (c.showHeight) where += (where.isEmpty() ? "" : "  ") + "Y " + w.y();
        if (!where.isEmpty()) lines.add(where);
        if (c.showCoords) lines.add(w.x() + ", " + w.y() + ", " + w.z());
        if (lines.isEmpty()) return;
        // keep text inside the screen when the marker is at an edge
        int top = Math.min(y, g.guiHeight() - lines.size() * 10 - 2);
        for (int i = 0; i < lines.size(); i++) {
            int w2 = font.width(lines.get(i));
            int left = Math.max(2, Math.min(width - w2 - 2, x - w2 / 2));
            g.fill(left - 2, top + i * 10 - 1, left + w2 + 2, top + i * 10 + 9, 0x90101010);
            g.drawString(font, lines.get(i), left, top + i * 10, i == 0 && c.showName ? argb | 0xFF000000 : 0xFFFFFFFF, true);
        }
    }
}
