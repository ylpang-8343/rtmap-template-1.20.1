package com.cabbage.rtmap.client.map.layer;

import com.cabbage.rtmap.client.config.ClientConfig;
import com.cabbage.rtmap.client.map.MapRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Outlines the chunk under the cursor on the full-screen map. The screen says which chunk that is while it draws.
 * Nothing is filled in, so the chunk's edges are easy to see. The line is measured in real screen pixels and stays
 * the same width at every zoom: white along the inside of the edge, with a dark line on both sides so that it shows
 * on snow, sand and deep water alike.
 */
public final class HoverChunkLayer implements MapLayer {
	/** Below this many screen pixels per chunk the outline would cover what it points at. */
	private static final double MIN_CHUNK_PIXELS = 6;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int DARK = 0x99000000;

	/** The chunk to outline as {x, z}, or null for none. */
	private static int[] hovered;

	public static void setHovered(int[] chunk) {
		hovered = chunk;
	}

	@Override
	public String id() {
		return "hover_chunk";
	}

	/** Switched in the settings only; it has no button on the map's toolbar. */
	@Override
	public boolean toggleable() {
		return false;
	}

	@Override
	public void render(DrawContext context, LayerView view) {
		if (view.minimap() || hovered == null || !ClientConfig.highlightHoveredChunk()) {
			return;
		}
		double guiScale = MapRenderer.guiScale();
		double pixelsPerBlock = view.zoom() * guiScale;
		if (pixelsPerBlock * 16 < MIN_CHUNK_PIXELS) {
			return;
		}

		// The tiles are drawn with the camera on a whole screen pixel; do the same, so the line sits on the chunk edge.
		double centerX = Math.round(view.centerX() * pixelsPerBlock) / pixelsPerBlock;
		double centerZ = Math.round(view.centerZ() * pixelsPerBlock) / pixelsPerBlock;
		int left = (int) Math.round((hovered[0] * 16.0 - centerX) * pixelsPerBlock);
		int right = (int) Math.round((hovered[0] * 16.0 + 16 - centerX) * pixelsPerBlock);
		int top = (int) Math.round((hovered[1] * 16.0 - centerZ) * pixelsPerBlock);
		int bottom = (int) Math.round((hovered[1] * 16.0 + 16 - centerZ) * pixelsPerBlock);

		MatrixStack matrices = context.getMatrices();
		matrices.push();
		matrices.scale((float) (1 / guiScale), (float) (1 / guiScale), 1f);
		frame(context, left - 2, top - 2, right + 2, bottom + 2, 2, DARK);
		frame(context, left, top, right, bottom, 2, WHITE);
		if (right - left > 10) {
			frame(context, left + 2, top + 2, right - 2, bottom - 2, 1, DARK);
		}
		matrices.pop();
	}

	/** The four sides of a rectangle, {@code thickness} wide, inside the given edges. */
	private static void frame(DrawContext context, int x1, int y1, int x2, int y2, int thickness, int color) {
		context.fill(x1, y1, x2, y1 + thickness, color);
		context.fill(x1, y2 - thickness, x2, y2, color);
		context.fill(x1, y1 + thickness, x1 + thickness, y2 - thickness, color);
		context.fill(x2 - thickness, y1 + thickness, x2, y2 - thickness, color);
	}
}
