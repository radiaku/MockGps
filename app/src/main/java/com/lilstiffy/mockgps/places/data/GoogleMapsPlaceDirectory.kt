package com.lilstiffy.mockgps.places.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceDirectory
import com.lilstiffy.mockgps.places.domain.PlaceSearchResult
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Finds businesses and landmarks the way the Google Maps website does, with its keyless search
 * request. That endpoint is unofficial: Google can change or refuse it, and then the result is
 * [PlaceSearchResult.Failed] and the app falls back to address search. Every callback is
 * delivered on the main thread.
 *
 * The request template and the reply positions come from Vela Maps
 * (github.com/PimpinPumpkin/Vela, GPL-3.0, commit 8411f15).
 */
class GoogleMapsPlaceDirectory(
    private val context: Context,
    private val parser: GoogleMapsSearchParser = GoogleMapsSearchParser(),
) : PlaceDirectory {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    /** Cookies from the warm-up; touched only on [executor]. Null until the warm-up has run. */
    private var cookieHeader: String? = null

    override fun find(term: String, near: LatLng, result: (PlaceSearchResult) -> Unit) {
        val country = country()
        executor.execute {
            val outcome = try {
                val cookies = cookieHeader ?: warmUp(country).also { cookieHeader = it }
                search(term, near, country, cookies)
            } catch (e: IOException) {
                PlaceSearchResult.Failed(e.message)
            } catch (e: RuntimeException) {
                // Anything unexpected must still answer, or the address-search fallback never runs.
                PlaceSearchResult.Failed(e.message)
            }
            mainHandler.post { result(outcome) }
        }
    }

    /** Visits the Maps page once to collect the session cookies, on top of the consent ones. */
    private fun warmUp(country: String): String {
        val cookies = linkedMapOf<String, String>()
        try {
            val connection = open("https://www.google.com/maps?hl=en&gl=$country", PRESET_COOKIES)
            try {
                connection.responseCode
                connection.headerFields["Set-Cookie"].orEmpty().forEach { cookie ->
                    val pair = cookie.substringBefore(';')
                    cookies[pair.substringBefore('=').trim()] = pair.trim()
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            // Search anyway, with the consent cookies only.
        }
        return (listOf(PRESET_COOKIES) + cookies.values).joinToString("; ")
    }

    private fun search(term: String, near: LatLng, country: String, cookies: String): PlaceSearchResult {
        val pb = PB_TEMPLATE
            .replace("{QUERY}", term.replace('!', ' ').trim())
            .replace("{LNG}", near.longitude.toString())
            .replace("{LAT}", near.latitude.toString())
        val url = "https://www.google.com/search?tbm=map&authuser=0&hl=en&gl=$country" +
            "&q=${URLEncoder.encode(term, "UTF-8")}&pb=${encodePb(pb)}"

        val connection = open(url, cookies)
        try {
            val status = connection.responseCode
            // Read after the response: only then does it hold where the redirects ended.
            val finalUrl = connection.url
            if (status != HttpURLConnection.HTTP_OK ||
                finalUrl.host == "consent.google.com" || finalUrl.path.startsWith("/sorry")
            ) {
                return PlaceSearchResult.Failed("Google refused the search ($status)")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val matches = parser.parse(body) ?: return PlaceSearchResult.Failed("Unreadable reply")
            return if (matches.isEmpty()) PlaceSearchResult.NotFound else PlaceSearchResult.Found(matches)
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String, cookies: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Referer", "https://www.google.com/maps")
            setRequestProperty("Accept-Language", "en")
            setRequestProperty("Cookie", cookies)
        }

    /** Percent-encodes [pb] but keeps its `!` separators as they are. */
    private fun encodePb(pb: String): String =
        URLEncoder.encode(pb, "UTF-8").replace("%21", "!").replace("+", "%20")

    /** Lowercase country code of the network, else the locale, else "us". */
    private fun country(): String {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return listOf(telephony?.networkCountryIso, Locale.getDefault().country)
            .firstOrNull { !it.isNullOrBlank() }
            ?.lowercase(Locale.ROOT)
            ?: "us"
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
        const val PRESET_COOKIES = "SOCS=CAESHAgBEhIaAB; CONSENT=YES+"
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36"

        // Vela's SearchPb.DEFAULT_TEMPLATE. The 1d25229 part is a window of about 25 km.
        const val PB_TEMPLATE =
            "!1s{QUERY}!4m8!1m3!1d25229.167291701906!2d{LNG}!3d{LAT}!3m2!1i1024!2i768!4f13.1!7i20" +
            "!10b1!12m52!1m5!18b1!30b1!31m1!1b1!34e1!2m4!5m1!6e2!20e3!39b1!6m25!32i1!49b1!63m0!66b1" +
            "!85b1!114b1!149b1!206b1!209b1!212b1!216b1!222b1!223b1!232b1!234b1!235b1!244b1!246b1" +
            "!250b1!253b1!260b1!266b1!273b1!281b1!291m0!10b1!12b1!13b1!14b1!16b1!17m1!3e1!20m3!5e2" +
            "!6b1!14b1!46m1!1b0!96b1!99b1!19m4!2m3!1i360!2i120!4i8!20m57!2m2!1i203!2i100!3m2!2i4!5b1" +
            "!6m6!1m2!1i86!2i86!1m2!1i408!2i240!7m33!1m3!1e1!2b0!3e3!1m3!1e2!2b1!3e2!1m3!1e2!2b0!3e3" +
            "!1m3!1e8!2b0!3e3!1m3!1e10!2b0!3e3!1m3!1e10!2b1!3e2!1m3!1e10!2b0!3e4!1m3!1e9!2b1!3e2!2b1" +
            "!9b0!15m8!1m7!1m2!1m1!1e2!2m2!1i195!2i195!3i20!15i9937!24m107!1m25!13m9!2b1!3b1!4b1!6i1" +
            "!8b1!9b1!14b1!20b1!25b1!18m14!3b1!4b1!5b1!6b1!13b1!14b1!17b1!21b1!22b1!32b1!33m1!1b1" +
            "!34b1!36e2!10m1!8e3!11m1!3e1!17b1!20m2!1e3!1e6!24b1!25b1!26b1!27b1!29b1!30m1!2b1!36b1" +
            "!37b1!39m3!2m2!2i1!3i1!43b1!52b1!54m1!1b1!55b1!56m1!1b1!61m2!1m1!1e1!65m5!3m4!1m3!1m2" +
            "!1i224!2i298!72m22!1m8!2b1!5b1!7b1!12m4!1b1!2b1!4m1!1e1!4b1!8m10!1m6!4m1!1e1!4m1!1e3" +
            "!4m1!1e4!3sother_user_google_review_posts__and__hotel_and_vr_partner_review_posts!6m1" +
            "!1e1!9b1!89b1!90m2!1m1!1e2!98m3!1b1!2b1!3b1!103b1!113b1!114m3!1b1!2m1!1b1!117b1!122m1" +
            "!1b1!126b1!127b1!128m1!1b0!26m4!2m3!1i80!2i92!4i8!30m28!1m6!1m2!1i0!2i0!2m2!1i530!2i768" +
            "!1m6!1m2!1i974!2i0!2m2!1i1024!2i768!1m6!1m2!1i0!2i0!2m2!1i1024!2i20!1m6!1m2!1i0!2i748" +
            "!2m2!1i1024!2i768!34m19!2b1!3b1!4b1!6b1!8m6!1b1!3b1!4b1!5b1!6b1!7b1!9b1!12b1!14b1!20b1" +
            "!23b1!25b1!26b1!31b1!37m1!1e81!42b1!49m10!3b1!6m2!1b1!2b1!7m2!1e3!2b1!8b1!9b1!10e2!50m3" +
            "!2e2!3m1!3b1!61b1!67m5!7b1!10b1!14b1!15m1!1b0!69i782!77b1"
    }
}
