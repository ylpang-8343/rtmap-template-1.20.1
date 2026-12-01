package com.cabbage.rtmap.client.map;

import com.cabbage.rtmap.client.config.ClientConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** The setting that switches between the player marker styles, showing the chosen one on the button. */
final class PlayerMarkerButton extends ButtonWidget {
	PlayerMarkerButton(int width, int height) {
		super(0, 0, width, height, label(), pressed -> {
			PlayerMarker.Style[] styles = PlayerMarker.Style.values();
			ClientConfig.setPlayerMarker(styles[(ClientConfig.playerMarker().ordinal() + 1) % styles.length]);
			pressed.setMessage(label());
		}, DEFAULT_NARRATION_SUPPLIER);
	}

	private static Text label() {
		return Text.translatable("option.rtmap.player_marker").append(": ")
			.append(Text.translatable("marker.rtmap." + ClientConfig.playerMarker().id()));
	}

	@Override
	public void renderButton(DrawContext context, int mouseX, int mouseY, float delta) {
		super.renderButton(context, mouseX, mouseY, delta);
		PlayerMarker.Style style = ClientConfig.playerMarker();
		// A little smaller than on the map where needed, so it stays inside the button.
		float scale = Math.min(1f, (float) (height - 2) / style.size());
		PlayerMarker.draw(context, getX() + 12, getY() + height / 2.0, 0f, scale, style, ClientConfig.playerMarkerColor());
	}
}
