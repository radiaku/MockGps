package com.lilstiffy.mockgps.map.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** OpenMapTiles POI classes against the icon each should get. */
class PoiIconsTest {
    @Test
    fun classesMapToTheirCategoryIcon() {
        assertEquals("poi-food", poiIconIdFor("restaurant"))
        assertEquals("poi-cafe", poiIconIdFor("bakery"))
        assertEquals("poi-shopping", poiIconIdFor("florist"))
        assertEquals("poi-grocery", poiIconIdFor("supermarket"))
        assertEquals("poi-bus", poiIconIdFor("bus"))
        assertEquals("poi-pharmacy", poiIconIdFor("chemist"))
        assertEquals("poi-fuel", poiIconIdFor("charging_station"))
    }

    @Test
    fun placeOfWorshipGetsThePlainIconUntilTheNameDecides() {
        assertEquals(POI_WORSHIP, poiIconIdFor("place_of_worship"))
    }

    @Test
    fun unknownOrMissingClassFallsBackToTheGenericIcon() {
        assertEquals(POI_GENERIC, poiIconIdFor("something_new"))
        assertEquals(POI_GENERIC, poiIconIdFor(null))
    }

    @Test
    fun everyMappedClassHasAnIconInTheTable() {
        val ids = POI_ICONS.map { it.id }.toSet()
        assertTrue(listOf("restaurant", "mosque", "airport", "toilets", "nope").all { poiIconIdFor(it) in ids })
    }
}
