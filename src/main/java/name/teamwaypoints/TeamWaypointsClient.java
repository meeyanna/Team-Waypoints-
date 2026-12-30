package name.teamwaypoints;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TeamWaypointsClient implements ClientModInitializer {
    static Config config = new Config();

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("teamwaypoints", "main"));
        KeyMapping clearKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.teamwaypoints.clear", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, category));
        KeyMapping settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.teamwaypoints.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        // server messages and player chat arrive through different events
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Waypoints.onChat(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) ->
                Waypoints.onChat(params.decorate(message).getString()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Waypoints.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (clearKey.consumeClick()) {
                if (client.player != null && Waypoints.clear() > 0) {
                    client.player.displayClientMessage(Component.literal("Waypoints cleared."), true);
                }
            }
            while (settingsKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new SettingsScreen());
            }
            Waypoints.tick(client);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("teamwaypoints", "waypoints"), WaypointHud::render);
    }
}
