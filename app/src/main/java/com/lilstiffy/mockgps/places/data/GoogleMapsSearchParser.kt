package com.lilstiffy.mockgps.places.data

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceMatch

/**
 * Reads the reply of the Google Maps website's search request by position. Google can reshape
 * the reply at any time, so every step tolerates missing or null values and nothing throws.
 * Positions are from Vela Maps (github.com/PimpinPumpkin/Vela, GPL-3.0, commit 8411f15): name
 * `[11]`, address `[39]`, lat/lng `[9][2]`/`[9][3]`, rating and review count `[4][7]`/`[4][8]`,
 * category `[13][0]`, first photo `[72][0][0][6][0]`.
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
        val reviews = place.at(4).asArray()
        return PlaceMatch(
            name = name,
            address = place.at(39).asString(),
            latLng = LatLng(latitude, longitude),
            rating = reviews.at(7).asNumber()?.takeIf { it > 0 },
            reviewCount = reviews.at(8).asNumber()?.toInt()?.takeIf { it > 0 },
            category = place.at(13).asArray().at(0).asString(),
            photoUrl = photoUrl(place),
        )
    }

    /** The first photo, asked for at list size: the reply's own link is a ~86 px thumbnail. */
    private fun photoUrl(place: JsonArray): String? {
        val url = place.at(72).asArray().at(0).asArray().at(0).asArray()
            .at(6).asArray().at(0).asString()
            ?.takeIf { it.startsWith("https://") }
            ?: return null
        return url.replace(PHOTO_SIZE, PHOTO_LIST_SIZE)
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

        // Google's image links end in a size ("=w86-h114-k-no"); swapping it asks for another.
        val PHOTO_SIZE = Regex("=w\\d+-h\\d+.*$")
        const val PHOTO_LIST_SIZE = "=w800-h450"
    }
}
