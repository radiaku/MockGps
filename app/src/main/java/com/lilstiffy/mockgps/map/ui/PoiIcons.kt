package com.lilstiffy.mockgps.map.ui

import android.content.Context
import androidx.annotation.DrawableRes
import com.lilstiffy.mockgps.R
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.SymbolLayer

/**
 * One place icon: a filled circle in [color] with a white ring and a white [glyph] in the middle.
 * A null [glyph] draws a small white centre dot instead.
 */
internal class PoiIcon(
    val id: String,
    val color: Int,
    @param:DrawableRes val glyph: Int?,
    val diameterDp: Float = 18f,
)

private const val FOOD = 0xFFE8710A.toInt()
private const val SHOPPING = 0xFF1A73E8.toInt()
private const val WORSHIP = 0xFF5F6368.toInt()
private const val HEALTH = 0xFFD93025.toInt()
private const val EDUCATION = 0xFF8E5BB5.toInt()
private const val TRANSIT = 0xFF1967D2.toInt()
private const val OUTDOORS = 0xFF188038.toInt()
private const val LODGING = 0xFFD01884.toInt()
private const val MONEY = 0xFF3F51B5.toInt()
private const val CAR = 0xFF546E7A.toInt()
private const val CULTURE = 0xFF129EAF.toInt()
private const val CIVIC = 0xFF5F6368.toInt()
private const val GENERIC = 0xFF9AA0A6.toInt()

internal const val POI_GENERIC = "poi-generic"
internal const val POI_WORSHIP = "poi-worship"
private const val POI_FLIGHT = "poi-flight"

/** Every icon the map can show. Adding a category is adding an entry here and its classes below. */
internal val POI_ICONS: List<PoiIcon> = listOf(
    PoiIcon("poi-food", FOOD, R.drawable.ic_poi_restaurant),
    PoiIcon("poi-cafe", FOOD, R.drawable.ic_poi_local_cafe),
    PoiIcon("poi-bar", FOOD, R.drawable.ic_poi_local_bar),
    PoiIcon("poi-shopping", SHOPPING, R.drawable.ic_poi_shopping_bag),
    PoiIcon("poi-grocery", SHOPPING, R.drawable.ic_poi_grocery),
    PoiIcon(POI_WORSHIP, WORSHIP, null),
    PoiIcon("poi-mosque", WORSHIP, R.drawable.ic_poi_mosque),
    PoiIcon("poi-church", WORSHIP, R.drawable.ic_poi_church),
    PoiIcon("poi-temple-hindu", WORSHIP, R.drawable.ic_poi_temple_hindu),
    PoiIcon("poi-temple-buddhist", WORSHIP, R.drawable.ic_poi_temple_buddhist),
    PoiIcon("poi-synagogue", WORSHIP, R.drawable.ic_poi_synagogue),
    PoiIcon("poi-health", HEALTH, R.drawable.ic_poi_local_hospital),
    PoiIcon("poi-pharmacy", HEALTH, R.drawable.ic_poi_local_pharmacy),
    PoiIcon("poi-education", EDUCATION, R.drawable.ic_poi_school),
    PoiIcon("poi-bus", TRANSIT, R.drawable.ic_poi_directions_bus),
    PoiIcon("poi-train", TRANSIT, R.drawable.ic_poi_train),
    PoiIcon(POI_FLIGHT, TRANSIT, R.drawable.ic_poi_flight),
    PoiIcon("poi-boat", TRANSIT, R.drawable.ic_poi_directions_boat),
    PoiIcon("poi-outdoors", OUTDOORS, R.drawable.ic_poi_park),
    PoiIcon("poi-sports", OUTDOORS, R.drawable.ic_poi_sports_soccer),
    PoiIcon("poi-lodging", LODGING, R.drawable.ic_poi_hotel),
    PoiIcon("poi-money", MONEY, R.drawable.ic_poi_account_balance),
    PoiIcon("poi-atm", MONEY, R.drawable.ic_poi_local_atm),
    PoiIcon("poi-fuel", CAR, R.drawable.ic_poi_local_gas_station),
    PoiIcon("poi-parking", CAR, R.drawable.ic_poi_local_parking),
    PoiIcon("poi-car", CAR, R.drawable.ic_poi_directions_car),
    PoiIcon("poi-culture", CULTURE, R.drawable.ic_poi_museum),
    PoiIcon("poi-theatre", CULTURE, R.drawable.ic_poi_theater_comedy),
    PoiIcon("poi-police", CIVIC, R.drawable.ic_poi_local_police),
    PoiIcon("poi-post", CIVIC, R.drawable.ic_poi_local_post_office),
    PoiIcon("poi-toilets", CIVIC, R.drawable.ic_poi_wc),
    PoiIcon(POI_GENERIC, GENERIC, null, diameterDp = 12f),
)

private fun classes(iconId: String, vararg poiClasses: String) = poiClasses.map { it to iconId }

/** OpenMapTiles POI `class` -> icon id. Classes not listed get [POI_GENERIC]. */
private val CLASS_ICONS: Map<String, String> = listOf(
    classes("poi-food", "restaurant", "fast_food"),
    classes("poi-cafe", "cafe", "ice_cream", "bakery"),
    classes("poi-bar", "bar", "beer", "pub"),
    classes(
        "poi-shopping", "shop", "clothing_store", "jewelry", "furniture", "shoe", "florist",
        "mobile_phone", "gift", "books", "hardware", "garden_centre", "alcohol_shop", "butcher",
        "optician", "convenience",
    ),
    classes("poi-grocery", "grocery", "supermarket"),
    classes(POI_WORSHIP, "place_of_worship"),
    classes("poi-health", "hospital", "doctor", "doctors", "clinic", "dentist", "veterinary"),
    classes("poi-pharmacy", "pharmacy", "chemist"),
    classes("poi-education", "school", "college", "university", "kindergarten", "library"),
    classes("poi-bus", "bus"),
    classes("poi-train", "railway", "rail"),
    classes(POI_FLIGHT, "airport", "aerialway"),
    classes("poi-boat", "harbor", "ferry_terminal"),
    classes("poi-outdoors", "park", "garden", "playground", "dog_park", "picnic_site", "zoo", "campsite"),
    classes("poi-sports", "stadium", "sports", "swimming", "golf", "pitch", "sports_centre"),
    classes("poi-lodging", "lodging", "hotel", "hostel", "motel"),
    classes("poi-money", "bank"),
    classes("poi-atm", "atm"),
    classes("poi-fuel", "fuel", "charging_station"),
    classes("poi-parking", "parking"),
    classes("poi-car", "car", "bicycle", "car_repair"),
    classes("poi-culture", "museum", "art_gallery", "attraction", "castle", "monument"),
    classes("poi-theatre", "theatre", "cinema", "music"),
    classes("poi-police", "town_hall", "police", "fire_station"),
    classes("poi-post", "post"),
    classes("poi-toilets", "toilets"),
).flatten().toMap()

/** The icon id for an OpenMapTiles POI `class`. A place of worship gets the plain [POI_WORSHIP] here. */
internal fun poiIconIdFor(poiClass: String?): String = CLASS_ICONS[poiClass] ?: POI_GENERIC

/** Name keywords (lower case) that pick the worship glyph, first match wins; the data has no religion field. */
private val WORSHIP_BY_NAME: List<Pair<String, List<String>>> = listOf(
    "poi-mosque" to listOf("masjid", "mesjid", "mushol", "musal", "mosque", "surau", "langgar"),
    "poi-church" to listOf("gereja", "church", "chapel", "kapel", "cathedral", "katedral"),
    "poi-temple-hindu" to listOf("pura ", "mandir", "hindu"),
    "poi-temple-buddhist" to listOf("vihara", "wihara", "klenteng", "kelenteng", "buddh", "temple"),
    "poi-synagogue" to listOf("synagog"),
)

private val POI_LAYER_IDS = listOf("poi_r1", "poi_r7", "poi_r20", "poi_transit")
private const val AIRPORT_LAYER_ID = "airport"

/** Replaces Liberty's sprite icons on its POI layers with our own circle icons. */
fun Style.applyPoiIcons(context: Context, dark: Boolean) {
    for (icon in POI_ICONS) addImage(icon.id, icon.toBitmap(context))

    val iconByClass = match(
        fallback = Expression.literal(POI_GENERIC),
        output = { id -> if (id == POI_WORSHIP) worshipByName() else Expression.literal(id) },
    )
    val colorByClass = match(
        // Not the generic icon's light grey: as text on the light map it would be hard to read.
        fallback = Expression.color(CIVIC),
        output = { id -> Expression.color(POI_ICONS.first { it.id == id }.color) },
    )

    for (id in POI_LAYER_IDS) {
        val layer = getLayerAs<SymbolLayer>(id) ?: continue
        layer.setProperties(
            iconImage(iconByClass),
            iconSize(1f),
            textFont(arrayOf("Noto Sans Regular")),
        )
        if (!dark) layer.setProperties(textColor(colorByClass))
    }
    getLayerAs<SymbolLayer>(AIRPORT_LAYER_ID)?.setProperties(
        iconImage(Expression.literal(POI_FLIGHT)),
        iconSize(1f),
        textFont(arrayOf("Noto Sans Regular")),
    )
}

private fun match(fallback: Expression, output: (iconId: String) -> Expression): Expression =
    Expression.match(
        Expression.get("class"),
        fallback,
        *CLASS_ICONS.map { (poiClass, id) -> Expression.stop(poiClass, output(id)) }.toTypedArray(),
    )

/** The worship icon picked by keywords in the lower-cased place name. */
private fun worshipByName(): Expression {
    val name = Expression.downcase(Expression.coalesce(Expression.get("name"), Expression.literal("")))
    val branches = WORSHIP_BY_NAME.flatMap { (id, keywords) ->
        listOf(
            Expression.any(*keywords.map { Expression.`in`(Expression.literal(it), name) }.toTypedArray()),
            Expression.literal(id),
        )
    }
    return Expression.switchCase(*branches.toTypedArray(), Expression.literal(POI_WORSHIP))
}
