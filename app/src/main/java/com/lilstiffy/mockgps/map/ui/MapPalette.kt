package com.lilstiffy.mockgps.map.ui

import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.backgroundColor
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionColor
import org.maplibre.android.style.layers.PropertyFactory.fillOutlineColor
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.visibility
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.maps.Style

/**
 * Colours laid over OpenFreeMap's Liberty style, for a calm, Google-like map. The values follow
 * the "Modern" palette of Vela Maps (github.com/PimpinPumpkin/Vela, GPL-3.0), which recolours
 * the same Liberty style. A null colour keeps Liberty's own.
 */
class MapPalette(
    val land: Int,
    val water: Int,
    val park: Int,
    val pitch: Int,
    val plaza: Int,
    val commercial: Int,
    val building: Int,
    val buildingOutline: Int,
    val minorRoad: Int,
    val majorRoad: Int,
    val motorway: Int,
    val serviceRoad: Int,
    val path: Int,
    val roadCasing: Int,
    val motorwayCasing: Int,
    val serviceCasing: Int,
    val border: Int,
    val rail: Int? = null,
    val labelText: Int? = null,
    val labelHalo: Int? = null,
    val waterLabel: Int? = null,
    /** Natural Earth relief, drawn at low zoom; too bright for a dark map. */
    val showRelief: Boolean = true,
) {
    companion object {
        val Light = MapPalette(
            land = 0xFFF8F7F7.toInt(),
            water = 0xFF90DAEE.toInt(),
            park = 0xFFD3F8E1.toInt(),
            pitch = 0xFFA9EAC2.toInt(),
            plaza = 0xFFDBE0E8.toInt(),
            commercial = 0xFFFDF9EF.toInt(),
            building = 0xFFE8E9ED.toInt(),
            buildingOutline = 0xFFD6D9E6.toInt(),
            minorRoad = 0xFFAAB9C9.toInt(),
            majorRoad = 0xFFAAB9C9.toInt(),
            motorway = 0xFF8AA4C0.toInt(),
            serviceRoad = 0xFF9BACBC.toInt(),
            path = 0xFF7FCDB0.toInt(),
            roadCasing = 0xFF94A1AF.toInt(),
            motorwayCasing = 0xFF5E75A0.toInt(),
            serviceCasing = 0xFF8593A2.toInt(),
            border = 0xFF9AA0A6.toInt(),
        )

        val Dark = MapPalette(
            land = 0xFF162640.toInt(),
            water = 0xFF000D2A.toInt(),
            park = 0xFF0D3847.toInt(),
            pitch = 0xFF0D4956.toInt(),
            plaza = 0xFF2A3546.toInt(),
            commercial = 0xFF1C2638.toInt(),
            building = 0xFF1C3B69.toInt(),
            buildingOutline = 0xFF2E3D6D.toInt(),
            minorRoad = 0xFF3D5A77.toInt(),
            majorRoad = 0xFF476789.toInt(),
            motorway = 0xFF476789.toInt(),
            serviceRoad = 0xFF2A4056.toInt(),
            path = 0xFF167055.toInt(),
            roadCasing = 0xFF07090E.toInt(),
            motorwayCasing = 0xFF07090E.toInt(),
            serviceCasing = 0xFF07090E.toInt(),
            border = 0xFF4A5A72.toInt(),
            rail = 0xFF34465F.toInt(),
            labelText = 0xFFC3CAD6.toInt(),
            labelHalo = 0xFF1A2230.toInt(),
            waterLabel = 0xFF7AA7D9.toInt(),
            showRelief = false,
        )
    }
}

/** Recolours a loaded Liberty style. Layers it doesn't know keep their colours. */
fun Style.applyPalette(palette: MapPalette) {
    for (layer in layers) palette.paint(layer)
}

private fun MapPalette.paint(layer: Layer) {
    val id = layer.id
    if (id in HIDDEN) {
        layer.setProperties(visibility(Property.NONE))
        return
    }
    when (layer) {
        is BackgroundLayer -> colorFor(id)?.let { layer.setProperties(backgroundColor(it)) }
        is FillLayer -> colorFor(id)?.let { color ->
            val outline = if (id == "building") buildingOutline else color
            layer.setProperties(fillColor(color), fillOutlineColor(outline))
        }
        is LineLayer -> colorFor(id)?.let { layer.setProperties(lineColor(it)) }
        is FillExtrusionLayer -> colorFor(id)?.let { layer.setProperties(fillExtrusionColor(it)) }
        is RasterLayer -> if (!showRelief) layer.setProperties(visibility(Property.NONE))
        is SymbolLayer -> paintLabel(layer)
    }
}

private fun MapPalette.paintLabel(layer: SymbolLayer) {
    // Shield text sits on its own badge image, so it keeps Liberty's colours.
    if ("shield" in layer.id) return
    val isWater = layer.id.startsWith("water")
    val text = if (isWater) waterLabel else labelText
    text?.let { layer.setProperties(textColor(it)) }
    labelHalo?.let { layer.setProperties(textHaloColor(it)) }
}

/** The colour for a Liberty fill, line or background layer, by its id; null keeps Liberty's. */
internal fun MapPalette.colorFor(id: String): Int? = when {
    id == "background" -> land
    id in GREEN_AREAS -> park
    id == "landuse_pitch" || id == "landuse_track" -> pitch
    id == "landuse_hospital" || id == "landuse_school" -> commercial
    id == "landcover_ice" || id == "landcover_sand" || id == "aeroway_fill" -> plaza
    id == "water" || id.startsWith("waterway_") -> water
    id == "building" || id == "building-3d" -> building
    id.startsWith("boundary_") -> border
    id == "road_area_pattern" -> null
    id.endsWith("_casing") -> when {
        "motorway" in id -> motorwayCasing
        "service_track" in id -> serviceCasing
        else -> roadCasing
    }
    "rail" in id -> rail
    "motorway" in id -> motorway
    "trunk_primary" in id -> majorRoad
    "service_track" in id -> serviceRoad
    "path_pedestrian" in id -> path
    id.startsWith("aeroway_") -> serviceRoad
    // What's left of the road, tunnel and bridge lines: minor streets, links, secondary, tertiary.
    id.startsWith("road_") || id.startsWith("tunnel_") || id.startsWith("bridge_") -> minorRoad
    else -> null
}

private val GREEN_AREAS = setOf("park", "park_outline", "landcover_grass", "landcover_wood", "landuse_cemetery")

/** Residential areas get no tint, as on Google's map; Liberty's would wash over the parks. */
private val HIDDEN = setOf("landuse_residential")
