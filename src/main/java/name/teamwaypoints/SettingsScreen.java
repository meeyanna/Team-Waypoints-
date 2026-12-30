package name.teamwaypoints;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleFunction;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/** Opened with K. Settings on the left, live preview and color picker on the right. */
final class SettingsScreen extends Screen {
    private enum Tab { LOOK, TEXT, RULES }

    private static final int COL = 150, ROW = 22;
    private static final int PICK_W = 132, PICK_H = 62, HUE_W = 12;

    private final Config c = TeamWaypointsClient.config;
    private Tab tab = Tab.LOOK;
    private float hue, sat, val;
    private EditBox hex;
    private boolean updatingHex, dragSquare, dragHue;

    private int left, right, top;

    SettingsScreen() {
        super(Component.literal("Team Waypoints"));
        float[] hsv = ColorMath.rgbToHsv(c.colorRgb);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    @Override
    protected void init() {
        left = width / 2 - COL - 4;
        right = width / 2 + 4;
        top = Math.max(0, (height - 240) / 2);

        int tx = left;
        for (Tab t : Tab.values()) {
            Button b = Button.builder(Component.literal(nice(t)), press -> {
                tab = t;
                rebuildWidgets();
            }).bounds(tx, top + 32, 48, 20).build();
            b.active = t != tab;   // the open tab looks pressed, like vanilla
            addRenderableWidget(b);
            tx += 51;
        }

        int y = top + 58;
        switch (tab) {
            case LOOK -> {
                cycle(y, () -> "Style: " + nice(c.style), () -> c.style = Config.Style.values()[(c.style.ordinal() + 1) % 3]);
                cycle(y + ROW, () -> "Shape: " + nice(c.shape), () -> c.shape = Config.Shape.values()[(c.shape.ordinal() + 1) % 3]);
                slider(y + ROW * 2, (c.sizePercent - 50) / 150.0,
                        v -> "Size: " + (50 + (int) Math.round(v * 150)) + "%",
                        v -> c.sizePercent = 50 + (int) Math.round(v * 150));
                slider(y + ROW * 3, (c.opacityPercent - 20) / 80.0,
                        v -> "Opacity: " + (20 + (int) Math.round(v * 80)) + "%",
                        v -> c.opacityPercent = 20 + (int) Math.round(v * 80));
                toggle(y + ROW * 4, "Color per teammate", () -> c.colorPerTeammate, () -> c.colorPerTeammate = !c.colorPerTeammate);
            }
            case TEXT -> {
                toggle(y, "Name", () -> c.showName, () -> c.showName = !c.showName);
                toggle(y + ROW, "Distance", () -> c.showDistance, () -> c.showDistance = !c.showDistance);
                toggle(y + ROW * 2, "Y level", () -> c.showHeight, () -> c.showHeight = !c.showHeight);
                toggle(y + ROW * 3, "Full coordinates", () -> c.showCoords, () -> c.showCoords = !c.showCoords);
                slider(y + ROW * 4, c.sound ? c.volumePercent / 100.0 : 0,
                        v -> "Alert sound: " + (Math.round(v * 100) == 0 ? "Off" : Math.round(v * 100) + "%"),
                        v -> {
                            c.volumePercent = (int) Math.round(v * 100);
                            c.sound = c.volumePercent > 0;
                        });
            }
            case RULES -> {
                cycle(y, () -> "Range: " + (c.rangeBlocks == 0 ? "No limit" : c.rangeBlocks + " blocks"),
                        () -> c.rangeBlocks = next(c.rangeBlocks, 0, 100, 250, 500, 1000, 2000, 5000, 10000));
                cycle(y + ROW, () -> "Remove after: " + (c.expireMinutes == 0 ? "Never" : c.expireMinutes + " min"),
                        () -> c.expireMinutes = next(c.expireMinutes, 0, 1, 2, 5, 10, 30));
                cycle(y + ROW * 2, () -> "Remove within: " + (c.arriveBlocks == 0 ? "Off" : c.arriveBlocks + " blocks"),
                        () -> c.arriveBlocks = next(c.arriveBlocks, 0, 3, 5, 10, 20));
                EditBox team = new EditBox(font, left, y + ROW * 3 + 12, COL, 20, Component.literal("Team name"));
                team.setMaxLength(48);
                team.setValue(c.teamName);
                team.setResponder(v -> c.teamName = v);
                addRenderableWidget(team);
            }
        }

        hex = new EditBox(font, right, top + 176, COL, 18, Component.literal("Hex color"));
        hex.setMaxLength(7);
        hex.setValue(hexText());
        hex.setResponder(this::hexTyped);
        addRenderableWidget(hex);

        addRenderableWidget(Button.builder(Component.literal("Test waypoint"), b -> {
            if (minecraft.player == null) return;
            var look = minecraft.player.getLookAngle();
            Waypoints.add("Test", (int) Math.floor(minecraft.player.getX() + look.x * 30),
                    (int) Math.floor(minecraft.player.getY()), (int) Math.floor(minecraft.player.getZ() + look.z * 30));
            onClose();
        }).bounds(left, top + 218, COL, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(right, top + 218, COL, 20).build());
    }

    private void cycle(int y, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            change.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(left, y, COL, 20).build());
    }

    private void toggle(int y, String name, BooleanSupplier value, Runnable flip) {
        cycle(y, () -> name + ": " + (value.getAsBoolean() ? "ON" : "OFF"), flip);
    }

    private void slider(int y, double start, DoubleFunction<String> label, DoubleConsumer apply) {
        addRenderableWidget(new AbstractSliderButton(left, y, COL, 20, Component.literal(label.apply(start)), start) {
            @Override
            protected void updateMessage() {
                setMessage(Component.literal(label.apply(value)));
            }

            @Override
            protected void applyValue() {
                apply.accept(value);
            }
        });
    }

    // ---- color picker ----

    private String hexText() {
        return String.format(Locale.ROOT, "#%06X", c.colorRgb);
    }

    private void hexTyped(String text) {
        if (updatingHex) return;
        String t = text.startsWith("#") ? text.substring(1) : text;
        if (!t.matches("[0-9a-fA-F]{6}")) return;
        c.colorRgb = Integer.parseInt(t, 16);
        float[] hsv = ColorMath.rgbToHsv(c.colorRgb);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    private void refreshHex() {
        updatingHex = true;
        hex.setValue(hexText());
        updatingHex = false;
    }

    private void drag(double mouseX, double mouseY) {
        if (dragSquare) {
            sat = clamp((mouseX - right) / PICK_W);
            val = 1 - clamp((mouseY - (top + 108)) / PICK_H);
        } else if (dragHue) {
            hue = Math.min(0.999f, clamp((mouseY - (top + 108)) / PICK_H));
        }
        c.colorRgb = ColorMath.hsvToRgb(hue, sat, val);
        refreshHex();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            boolean inRows = my >= top + 108 && my < top + 108 + PICK_H;
            dragSquare = inRows && mx >= right && mx < right + PICK_W;
            dragHue = inRows && mx >= right + COL - HUE_W && mx < right + COL;
            if (dragSquare || dragHue) {
                drag(mx, my);
                return true;
            }
            // preset swatches
            if (my >= top + 199 && my < top + 213 && mx >= right && mx < right + Config.COLORS.length * 17) {
                c.colorRgb = Config.COLORS[(int) ((mx - right) / 17)];
                float[] hsv = ColorMath.rgbToHsv(c.colorRgb);
                hue = hsv[0];
                sat = hsv[1];
                val = hsv[2];
                refreshHex();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragSquare || dragHue) {
            drag(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragSquare = dragHue = false;
        return super.mouseReleased(event);
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.drawCenteredString(font, title, width / 2, top + 12, 0xFFFFFFFF);
        preview(g);
        picker(g);
        if (tab == Tab.RULES) {
            g.drawString(font, "Only this team (optional)", left, top + 58 + ROW * 3 + 1, 0xFFA0A0A0, true);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    /** A dark box with a slot-style border. */
    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFA0A0A0);
        g.fill(x, y, x + w, y + h, 0xFF000000);
    }

    private void preview(GuiGraphics g) {
        int y = top + 32, h = 68;
        panel(g, right, y, COL, h);
        g.fillGradient(right, y, right + COL, y + h - 12, 0xFF6C9BE0, 0xFFB5D1FF);   // sky
        g.fill(right, y + h - 12, right + COL, y + h - 9, 0xFF5D9B3C);                // grass
        g.fill(right, y + h - 9, right + COL, y + h, 0xFF79553A);                     // dirt

        int argb = WaypointHud.argb(c, c.colorFor("Steve"));
        int cx = right + COL / 2, cy = y + 16, size = WaypointHud.iconSize(c);
        g.enableScissor(right, y, right + COL, y + h);
        if (c.style != Config.Style.ICON) {
            int w = WaypointHud.beamWidth(c);
            g.fill(cx - w / 2, y, cx - w / 2 + w, y + h - 12, argb);
        }
        if (c.style != Config.Style.BEAM) WaypointHud.icon(g, c.shape, cx, cy, size, argb);
        WaypointHud.labels(g, font, c, new Waypoints.Waypoint("Steve", 120, 64, -340, 0), 128,
                cx, cy + size + 3, width, argb);
        g.disableScissor();
    }

    private void picker(GuiGraphics g) {
        int y = top + 108;
        panel(g, right, y, PICK_W, PICK_H);
        for (int i = 0; i < PICK_W; i += 2) {
            int full = 0xFF000000 | ColorMath.hsvToRgb(hue, (i + 1f) / PICK_W, 1);
            g.fillGradient(right + i, y, right + i + 2, y + PICK_H, full, 0xFF000000);
        }
        int hx = right + COL - HUE_W;
        panel(g, hx, y, HUE_W, PICK_H);
        for (int i = 0; i < PICK_H; i++) {
            g.fill(hx, y + i, hx + HUE_W, y + i + 1, 0xFF000000 | ColorMath.hsvToRgb((float) i / PICK_H, 1, 1));
        }
        // markers
        int mx = right + Math.round(sat * (PICK_W - 1)), my = y + Math.round((1 - val) * (PICK_H - 1));
        g.fill(mx - 3, my - 3, mx + 4, my + 4, 0xFF000000);
        g.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFFFFFFFF);
        g.fill(mx - 1, my - 1, mx + 2, my + 2, 0xFF000000 | c.colorRgb);
        int hy = y + Math.round(hue * (PICK_H - 1));
        g.fill(hx - 2, hy - 1, hx + HUE_W + 2, hy + 2, 0xFFFFFFFF);

        for (int i = 0; i < Config.COLORS.length; i++) {
            int sx = right + i * 17;
            panel(g, sx + 1, top + 200, 12, 12);
            g.fill(sx + 1, top + 200, sx + 13, top + 212, 0xFF000000 | Config.COLORS[i]);
        }
    }

    /** The first step above the current value, wrapping to the first. */
    private static int next(int current, int... steps) {
        for (int s : steps) if (s > current) return s;
        return steps[0];
    }

    private static String nice(Enum<?> e) {
        String s = e.name();
        return s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    private static float clamp(double v) {
        return (float) Math.max(0, Math.min(1, v));
    }

    @Override
    public void onClose() {
        c.save();
        super.onClose();
    }

    @Override
    public void removed() {
        c.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
