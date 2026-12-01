package com.cabbage.rtmap.client.map.layer;

import java.util.List;

import com.cabbage.rtmap.client.config.ClientConfig;
import net.minecraft.client.gui.DrawContext;

/** All map layers, in drawing order (later ones are drawn on top). */
public final class MapLayers {
	private static final List<MapLayer> LAYERS = List.of(
		new ChunkTimingLayer(),
		new ChunkLoadLayer(),
		new ChunkStateLayer(),
		new SlimeChunkLayer(),
		new SpawnRangeLayer(),
		new HoverChunkLayer(),
		new PortalLayer(),
		new WaypointLayer(),
		new MeasureLayer(),
		new PlayerLayer()
	);

	private MapLayers() {
	}

	/** The layers the player can switch on and off, in drawing order. */
	public static List<MapLayer> toggleable() {
		return LAYERS.stream().filter(MapLayer::toggleable).filter(MapLayer::available).toList();
	}

	public static boolean isEnabled(MapLayer layer) {
		return !layer.toggleable() || ClientConfig.isLayerEnabled(layer.id(), layer.defaultEnabled());
	}

	/** Whether the layer with this id exists and is switched on. */
	public static boolean isEnabled(String id) {
		for (MapLayer layer : LAYERS) {
			if (layer.id().equals(id)) {
				return isEnabled(layer);
			}
		}
		return false;
	}

	public static void setEnabled(MapLayer layer, boolean enabled) {
		ClientConfig.setLayerEnabled(layer.id(), enabled);
	}

	public static void setEnabled(String id, boolean enabled) {
		ClientConfig.setLayerEnabled(id, enabled);
	}

	public static void renderAll(DrawContext context, LayerView view) {
		for (MapLayer layer : LAYERS) {
			if (isEnabled(layer) && layer.available()) {
				layer.render(context, view);
			}
		}
	}
}
