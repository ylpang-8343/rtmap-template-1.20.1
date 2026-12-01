package com.cabbage.rtmap.client.map;

import java.util.Locale;

import com.cabbage.rtmap.RTMap;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * The picture that shows where the player is and which way they face, in the style and colour the player chose.
 * Each style is two textures, a white edge drawn as it is and a white shape that takes the colour. They are made by
 * tools/generate_player_markers.py; the arrow shapes are third-party icons (see THIRD_PARTY_NOTICES.md).
 */
public final class PlayerMarker {
	private static final int TEXTURE_SIZE = 64;

	/** The shapes to choose from. {@code size} is the width the whole texture is drawn at, in GUI pixels. */
	public enum Style {
		/** A sharp arrow (Material Icons). */
		SOLID(16),
		/** A rounded arrow (Tabler Icons). */
		ROUNDED(16),
		/** A hollow arrow (Lucide). */
		OUTLINE(16),
		/** A dot with a cone showing the heading. */
		DOT(22);

		private final int size;
		private final Identifier base;
		private final Identifier tint;

		Style(int size) {
			this.size = size;
			this.base = RTMap.id("textures/marker/" + id() + "_base.png");
			this.tint = RTMap.id("textures/marker/" + id() + "_tint.png");
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public int size() {
			return size;
		}
	}

	/** The colours to choose from; {@link #AUTO} is red for the arrows and blue for the dot. */
	public enum Tint {
		AUTO(0),
		RED(0xE03030),
		ORANGE(0xFF8C1A),
		YELLOW(0xFFD21A),
		GREEN(0x2FBF4A),
		CYAN(0x1FC8DB),
		BLUE(0x2F80ED),
		PURPLE(0x9B4DE0);

		private final int rgb;

		Tint(int rgb) {
			this.rgb = rgb;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		int rgbFor(Style style) {
			return this != AUTO ? rgb : style == Style.DOT ? BLUE.rgb : RED.rgb;
		}
	}

	private PlayerMarker() {
	}

	/**
	 * Draws the marker centred on (x, y).
	 *
	 * @param degrees how far to turn it clockwise from pointing up
	 * @param scale   1 for the normal size
	 */
	public static void draw(DrawContext context, double x, double y, float degrees, float scale, Style style, Tint tint) {
		MatrixStack matrices = context.getMatrices();
		matrices.push();
		matrices.translate(x, y, 0);
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
		float factor = scale * style.size / TEXTURE_SIZE;
		matrices.scale(factor, factor, 1f);

		RenderSystem.enableBlend();
		int corner = -TEXTURE_SIZE / 2;
		context.drawTexture(style.base, corner, corner, 0f, 0f, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
		int rgb = tint.rgbFor(style);
		context.setShaderColor((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
		context.drawTexture(style.tint, corner, corner, 0f, 0f, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
		context.setShaderColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();

		matrices.pop();
	}
}
