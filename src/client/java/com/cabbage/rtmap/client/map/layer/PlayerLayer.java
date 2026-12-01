package com.cabbage.rtmap.client.map.layer;

import com.cabbage.rtmap.client.config.ClientConfig;
import com.cabbage.rtmap.client.map.PlayerMarker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** The player's marker, turned the way they face. Always drawn, on top of everything else. */
public final class PlayerLayer implements MapLayer {
	@Override
	public String id() {
		return "player";
	}

	@Override
	public boolean toggleable() {
		return false;
	}

	@Override
	public void render(DrawContext context, LayerView view) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}

		Vec3d position = player.getLerpedPos(client.getTickDelta());
		// Yaw 0 looks south, which is down on a north-up map, and the marker textures point up. A rotated minimap has
		// already turned the view, so this stays correct there.
		float degrees = player.getYaw(client.getTickDelta()) + 180f;
		PlayerMarker.draw(context, view.x(position.x), view.y(position.z), degrees, 1f,
			ClientConfig.playerMarker(), ClientConfig.playerMarkerColor());
	}
}
