package com.lilstiffy.mockgps.places.data

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonPrimitive
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleMapsSearchParserTest {
    private val parser = GoogleMapsSearchParser()

    private fun array(size: Int, vararg values: Pair<Int, JsonElement>): JsonArray {
        val out = JsonArray()
        repeat(size) { out.add(JsonNull.INSTANCE) }
        values.forEach { (index, value) -> out.set(index, value) }
        return out
    }

    private fun text(value: String) = JsonPrimitive(value)

    private fun place(name: String?, address: String?, lat: Double?, lng: Double?): JsonArray {
        val coordinates = if (lat == null || lng == null) {
            array(4)
        } else {
            array(4, 2 to JsonPrimitive(lat), 3 to JsonPrimitive(lng))
        }
        return array(
            40,
            11 to (name?.let { text(it) } ?: JsonNull.INSTANCE),
            39 to (address?.let { text(it) } ?: JsonNull.INSTANCE),
            9 to coordinates,
        )
    }

    private fun entry(node: JsonElement) = array(2, 1 to node)

    private fun reply(root: JsonElement) = ")]}'\n$root"

    private fun listReply(vararg entries: JsonElement): String =
        reply(array(65, 64 to JsonArray().apply { entries.forEach { add(it) } }))

    @Test
    fun readsTheListAndSkipsTheMetadataEntry() {
        val body = listReply(
            array(2, 0 to text("metadata")),
            entry(place("Cafe One", "Jl. A 1", -6.4, 106.8)),
            entry(place("Cafe Two", "Jl. B 2", -6.5, 106.9)),
        )

        assertEquals(
            listOf(
                PlaceMatch("Cafe One", "Jl. A 1", LatLng(-6.4, 106.8)),
                PlaceMatch("Cafe Two", "Jl. B 2", LatLng(-6.5, 106.9)),
            ),
            parser.parse(body)
        )
    }

    /** [place] plus rating, review count, category and a photo link at their positions. */
    private fun detailedPlace(photo: String): JsonArray {
        val node = array(73)
        place("Spa One", "Jl. D 4", -6.4, 106.8).forEachIndexed { i, value -> node.set(i, value) }
        node.set(4, array(9, 7 to JsonPrimitive(4.5), 8 to JsonPrimitive(120)))
        node.set(13, array(1, 0 to text("Spa")))
        val photoEntry = array(7, 6 to array(1, 0 to text(photo)))
        node.set(72, array(1, 0 to array(1, 0 to photoEntry)))
        return node
    }

    @Test
    fun readsRatingCategoryAndALargerPhoto() {
        val body = listReply(entry(detailedPlace("https://lh3.googleusercontent.com/p/abc=w86-h114-k-no")))

        val match = parser.parse(body)!!.single()
        assertEquals(4.5, match.rating!!, 0.0)
        assertEquals(120, match.reviewCount)
        assertEquals("Spa", match.category)
        assertEquals("https://lh3.googleusercontent.com/p/abc=w800-h450", match.photoUrl)
    }

    @Test
    fun aPhotoLinkThatIsNotHttpsIsDropped() {
        val body = listReply(entry(detailedPlace("javascript:alert(1)")))

        assertNull(parser.parse(body)!!.single().photoUrl)
    }

    @Test
    fun skipsAnEntryWithoutCoordinates() {
        val body = listReply(
            entry(place("No Point", "Jl. A", null, null)),
            entry(place("Cafe Two", "Jl. B", -6.5, 106.9)),
        )

        assertEquals(listOf("Cafe Two"), parser.parse(body)!!.map { it.name })
    }

    @Test
    fun anAbsentAddressIsNull() {
        val body = listReply(entry(place("Cafe One", null, -6.4, 106.8)))

        assertNull(parser.parse(body)!!.single().address)
    }

    @Test
    fun readsTheSingleNodeShape() {
        val node = place("Only Place", "Jl. C", 1.5, 2.5)
        val inner = array(15, 14 to node)
        val root = array(1, 0 to array(2, 1 to array(1, 0 to inner)))

        assertEquals(
            listOf(PlaceMatch("Only Place", "Jl. C", LatLng(1.5, 2.5))),
            parser.parse(reply(root))
        )
    }

    @Test
    fun keepsAtMostTwentyMatches() {
        val body = listReply(*Array(25) { entry(place("Place $it", null, 1.0, 2.0)) })

        val matches = parser.parse(body)!!
        assertEquals(20, matches.size)
        assertEquals("Place 0", matches.first().name)
    }

    @Test
    fun readableButEmptyGivesAnEmptyList() {
        assertTrue(parser.parse(reply(JsonArray()))!!.isEmpty())
        assertTrue(parser.parse(listReply())!!.isEmpty())
    }

    @Test
    fun garbageGivesNull() {
        assertNull(parser.parse(""))
        assertNull(parser.parse("<html>sorry</html>"))
        assertNull(parser.parse(")]}'\nnot json {"))
        assertNull(parser.parse(reply(JsonPrimitive("text"))))
        assertNull(parser.parse(")]}'\n{\"a\":1}"))
    }

    @Test
    fun aWrongShapeNeverThrows() {
        val weird = reply(array(65, 0 to text("x"), 64 to array(3, 1 to text("y"), 2 to JsonPrimitive(5))))

        assertTrue(parser.parse(weird)!!.isEmpty())
    }
}
