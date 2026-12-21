package com.lilstiffy.mockgps.places.data

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceMatch

/**
 * Reads the reply of the Google Maps website's search request by position. Google can reshape
 * the reply at any time, so every step tolerates missing or null values and nothing throws.
 * Positions are from Vela Maps (github.com/PimpinPumpkin/Vela, GPL-3.0, commit 8411f15).
 */
class GoogleMapsSearchParser {
    /**
     * Up to [MAX_MATCHES] places in Google's order; an empty list when the reply is readable but
     * has none; null when it can't be read.
     */
    fun parse(body: String): List<PlaceMatch>? {
        if (!body.startsWith(XSSI_GUARD)) return null
        val root = try {
            JsonParser.parseString(body.removePrefix(XSSI_GUARD)) as? JsonArray
        } catch (e: RuntimeException) {
            null
        } ?: return null

        val listed = root.at(RESULT_LIST).asArray()
        val nodes = if (listed != null) {
            // The first entry is metadata without a usable place node; it fails to parse and is skipped.
            listed.map { it.asArray().at(1) }
        } else {
            listOf(root.at(0).asArray().at(1).asArray().at(0).asArray().at(14))
        }
        return nodes.mapNotNull { toMatch(it) }.take(MAX_MATCHES)
    }

    private fun toMatch(node: JsonElement?): PlaceMatch? {
        val place = node.asArray() ?: return null
        val name = place.at(11).asString() ?: return null
        val coordinates = place.at(9).asArray()
        val latitude = coordinates.at(2).asNumber() ?: return null
        val longitude = coordinates.at(3).asNumber() ?: return null
        return PlaceMatch(name, place.at(39).asString(), LatLng(latitude, longitude))
    }

    private fun JsonElement?.asArray(): JsonArray? = this as? JsonArray

    private fun JsonArray?.at(index: Int): JsonElement? =
        if (this != null && index < size()) get(index).takeUnless { it.isJsonNull } else null

    private fun JsonElement?.asString(): String? {
        val primitive = this?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
        return primitive?.takeIf { it.isString }?.asString?.takeIf { it.isNotBlank() }
    }

    private fun JsonElement?.asNumber(): Double? {
        val primitive = this?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
        return primitive?.takeIf { it.isNumber }?.asDouble
    }

    private companion object {
        const val XSSI_GUARD = ")]}'"
        const val RESULT_LIST = 64
        const val MAX_MATCHES = 20
    }
}
