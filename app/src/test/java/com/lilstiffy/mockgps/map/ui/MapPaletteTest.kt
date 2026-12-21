package com.lilstiffy.mockgps.map.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Liberty layer ids against the palette colour each should get. */
class MapPaletteTest {
    private val palette = MapPalette.Dark

    @Test
    fun casingsTakeTheCasingColourBeforeTheRoadKind() {
        assertEquals(palette.motorwayCasing, palette.colorFor("road_motorway_casing"))
        assertEquals(palette.serviceCasing, palette.colorFor("bridge_service_track_casing"))
        assertEquals(palette.roadCasing, palette.colorFor("tunnel_street_casing"))
        assertEquals(palette.roadCasing, palette.colorFor("road_trunk_primary_casing"))
    }

    @Test
    fun roadFillsFollowTheRoadKind() {
        assertEquals(palette.motorway, palette.colorFor("road_motorway"))
        assertEquals(palette.motorway, palette.colorFor("bridge_motorway_link"))
        assertEquals(palette.majorRoad, palette.colorFor("tunnel_trunk_primary"))
        assertEquals(palette.serviceRoad, palette.colorFor("road_service_track"))
        assertEquals(palette.path, palette.colorFor("bridge_path_pedestrian"))
        assertEquals(palette.minorRoad, palette.colorFor("road_minor"))
        assertEquals(palette.minorRoad, palette.colorFor("bridge_street"))
        assertEquals(palette.minorRoad, palette.colorFor("road_secondary_tertiary"))
        assertEquals(palette.rail, palette.colorFor("road_major_rail_hatching"))
    }

    @Test
    fun areasAndWater() {
        assertEquals(palette.land, palette.colorFor("background"))
        assertEquals(palette.park, palette.colorFor("landcover_wood"))
        assertEquals(palette.water, palette.colorFor("waterway_river"))
        assertEquals(palette.building, palette.colorFor("building-3d"))
    }

    @Test
    fun unknownAndPatternLayersKeepLibertyColours() {
        assertNull(palette.colorFor("road_area_pattern"))
        assertNull(palette.colorFor("landcover_wetland"))
        assertNull(MapPalette.Light.colorFor("road_transit_rail"))
    }
}
