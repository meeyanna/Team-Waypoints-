package name.teamwaypoints;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Opened with K. Every button steps to the next value. */
final class SettingsScreen extends Screen {
    private static final int W = 150, H = 20, GAP = 22;
    private final Config c = TeamWaypointsClient.config;

    SettingsScreen() {
        super(Component.literal("Team Waypoints"));
    }

    @Override
    protected void init() {
        int left = width / 2 - W - 3, right = width / 2 + 3, top = 26;

        option(left, top, () -> "Style: " + nice(c.style), () -> c.style = Config.Style.values()[(c.style.ordinal() + 1) % 3]);
        option(left, top + GAP, () -> "Shape: " + nice(c.shape), () -> c.shape = Config.Shape.values()[(c.shape.ordinal() + 1) % 3]);
        option(left, top + GAP * 2, () -> "Color: " + Config.COLOR_NAMES[c.color], () -> c.color = (c.color + 1) % Config.COLORS.length);
        option(left, top + GAP * 3, () -> "Color per teammate: " + onOff(c.colorPerTeammate), () -> c.colorPerTeammate = !c.colorPerTeammate);
        option(left, top + GAP * 4, () -> "Size: " + c.sizePercent + "%", () -> c.sizePercent = next(c.sizePercent, 50, 75, 100, 150, 200));
        option(left, top + GAP * 5, () -> "Opacity: " + c.opacityPercent + "%", () -> c.opacityPercent = next(c.opacityPercent, 30, 50, 70, 90, 100));

        option(right, top, () -> "Name: " + onOff(c.showName), () -> c.showName = !c.showName);
        option(right, top + GAP, () -> "Distance: " + onOff(c.showDistance), () -> c.showDistance = !c.showDistance);
        option(right, top + GAP * 2, () -> "Coordinates: " + onOff(c.showCoords), () -> c.showCoords = !c.showCoords);
        option(right, top + GAP * 3, () -> "Alert sound: " + (c.sound ? c.volumePercent + "%" : "Off"), this::nextVolume);
        option(right, top + GAP * 4, () -> "Remove after: " + (c.expireMinutes == 0 ? "Never" : c.expireMinutes + " min"),
                () -> c.expireMinutes = next(c.expireMinutes, 0, 1, 2, 5, 10, 30));
        option(right, top + GAP * 5, () -> "Remove within: " + (c.arriveBlocks == 0 ? "Off" : c.arriveBlocks + " blocks"),
                () -> c.arriveBlocks = next(c.arriveBlocks, 0, 3, 5, 10, 20));

        option(left, top + GAP * 6, () -> "Range: " + (c.rangeBlocks == 0 ? "No limit" : c.rangeBlocks + " blocks"),
                () -> c.rangeBlocks = next(c.rangeBlocks, 0, 100, 250, 500, 1000, 2000, 5000, 10000));

        EditBox team = new EditBox(font, right, top + GAP * 7 + 4, W, H, Component.literal("Team name"));
        team.setMaxLength(48);
        team.setValue(c.teamName);
        team.setResponder(v -> c.teamName = v);
        addRenderableWidget(team);

        addRenderableWidget(Button.builder(Component.literal("Test waypoint"), b -> {
            if (minecraft.player == null) return;
            var look = minecraft.player.getLookAngle();
            Waypoints.add("Test", (int) Math.floor(minecraft.player.getX() + look.x * 30),
                    (int) Math.floor(minecraft.player.getY()), (int) Math.floor(minecraft.player.getZ() + look.z * 30));
            onClose();
        }).bounds(left, top + GAP * 8 + 8, W, H).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(right, top + GAP * 8 + 8, W, H).build());
    }

    private void option(int x, int y, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            change.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(x, y, W, H).build());
    }

    private void nextVolume() {
        if (!c.sound) {
            c.sound = true;
            c.volumePercent = 30;
        } else if (c.volumePercent >= 100) {
            c.sound = false;
        } else {
            c.volumePercent = next(c.volumePercent, 30, 60, 100);
        }
    }

    /** The first step above the current value, wrapping to the first. */
    private static int next(int current, int... steps) {
        for (int s : steps) if (s > current) return s;
        return steps[0];
    }

    private static String onOff(boolean on) { return on ? "On" : "Off"; }

    private static String nice(Enum<?> e) {
        String s = e.name();
        return s.charAt(0) + s.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 10, 0xFFFFFFFF);
        // preview of the marker beside the title
        int argb = (Math.round(c.opacityPercent * 2.55f) << 24) | Config.COLORS[c.color];
        int size = Math.max(3, Math.round(5 * c.sizePercent / 100f));
        WaypointHud.icon(g, c.shape, width / 2 - font.width(title) / 2 - 16, 14, size, argb);
        g.drawString(font, "Only this team (optional):", width / 2 - W - 3, 26 + GAP * 7 + 10, 0xFFA0A0A0, true);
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
