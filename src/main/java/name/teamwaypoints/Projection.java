package name.teamwaypoints;

/**
 * Turns camera-space points into screen positions. Camera space: x is right, y is up and
 * forward is -z. No Minecraft types.
 */
final class Projection {
    private Projection() {}

    private static final double NEAR = 0.1;

    record Point(double x, double y, boolean onScreen) {}

    /** Screen position of a point. Points off screen or behind you are pinned to the screen edge. */
    static Point project(double cx, double cy, double cz, int width, int height, double fovDegrees, int margin) {
        double focal = height / 2.0 / Math.tan(Math.toRadians(fovDegrees) / 2.0);
        double halfW = width / 2.0, halfH = height / 2.0;
        double depth = -cz;
        if (depth > NEAR) {
            double sx = halfW + cx / depth * focal, sy = halfH - cy / depth * focal;
            if (sx >= margin && sx <= width - margin && sy >= margin && sy <= height - margin) {
                return new Point(sx, sy, true);
            }
        }
        double dx = cx, dy = -cy;
        if (Math.abs(dx) < 1e-6 && Math.abs(dy) < 1e-6) dy = 1;   // straight behind: show at the bottom
        double scale = Math.min((halfW - margin) / Math.max(1e-9, Math.abs(dx)),
                (halfH - margin) / Math.max(1e-9, Math.abs(dy)));
        return new Point(halfW + dx * scale, halfH + dy * scale, false);
    }

    /** Screen ends {x1, y1, x2, y2} of a 3D line, cut where it passes behind you. Null if all behind. */
    static double[] line(double[] a, double[] b, int width, int height, double fovDegrees) {
        double da = -a[2], db = -b[2];
        if (da <= NEAR && db <= NEAR) return null;
        double[] p = a, q = b;
        if (da <= NEAR) p = between(a, b, (NEAR - da) / (db - da));
        if (db <= NEAR) q = between(b, a, (NEAR - db) / (da - db));
        double focal = height / 2.0 / Math.tan(Math.toRadians(fovDegrees) / 2.0);
        return new double[]{
                width / 2.0 + p[0] / -p[2] * focal, height / 2.0 - p[1] / -p[2] * focal,
                width / 2.0 + q[0] / -q[2] * focal, height / 2.0 - q[1] / -q[2] * focal};
    }

    /** The part of a 2D line inside a rectangle, or null if it misses it. */
    static double[] clip(double[] l, double minX, double minY, double maxX, double maxY) {
        double dx = l[2] - l[0], dy = l[3] - l[1], from = 0, to = 1;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {l[0] - minX, maxX - l[0], l[1] - minY, maxY - l[1]};
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0) {
                if (q[i] < 0) return null;
                continue;
            }
            double t = q[i] / p[i];
            if (p[i] < 0) from = Math.max(from, t);
            else to = Math.min(to, t);
        }
        if (from > to) return null;
        return new double[]{l[0] + from * dx, l[1] + from * dy, l[0] + to * dx, l[1] + to * dy};
    }

    private static double[] between(double[] from, double[] to, double t) {
        return new double[]{from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t,
                from[2] + (to[2] - from[2]) * t};
    }
}
