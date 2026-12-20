package com.lilstiffy.mockgps.places.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.google.android.gms.maps.model.LatLng
import com.lilstiffy.mockgps.places.domain.GeoBounds
import com.lilstiffy.mockgps.places.domain.GeocodeResult
import com.lilstiffy.mockgps.places.domain.PlaceGeocoder
import java.io.IOException
import java.util.concurrent.Executors

/** Uses the platform [Geocoder]. Every callback is delivered on the main thread. */
class AndroidPlaceGeocoder(private val context: Context) : PlaceGeocoder {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    override fun find(term: String, area: GeoBounds?, result: (GeocodeResult) -> Unit) {
        val geocoder = Geocoder(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val listener = object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    postMain { result(addresses.toResult()) }
                }

                override fun onError(errorMessage: String?) {
                    postMain { result(GeocodeResult.Failed(errorMessage)) }
                }
            }
            if (area == null) {
                geocoder.getFromLocationName(term, 1, listener)
            } else {
                geocoder.getFromLocationName(
                    term, 1,
                    area.southWest.latitude, area.southWest.longitude,
                    area.northEast.latitude, area.northEast.longitude,
                    listener
                )
            }
        } else {
            executor.execute {
                val outcome = try {
                    blockingFind(geocoder, term, area).orEmpty().toResult()
                } catch (e: IOException) {
                    GeocodeResult.Failed(e.message)
                } catch (e: IllegalArgumentException) {
                    GeocodeResult.Failed(e.message)
                }
                postMain { result(outcome) }
            }
        }
    }

    override fun addressLine(latLng: LatLng, result: (String?) -> Unit) {
        val geocoder = Geocoder(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(
                latLng.latitude, latLng.longitude, 1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        postMain { result(addresses.firstOrNull()?.displayString()) }
                    }

                    override fun onError(errorMessage: String?) {
                        postMain { result(null) }
                    }
                }
            )
        } else {
            executor.execute {
                val line = try {
                    blockingReverse(geocoder, latLng)?.firstOrNull()?.displayString()
                } catch (e: IOException) {
                    null
                } catch (e: IllegalArgumentException) {
                    null
                }
                postMain { result(line) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun blockingFind(geocoder: Geocoder, term: String, area: GeoBounds?): List<Address>? =
        if (area == null) {
            geocoder.getFromLocationName(term, 1)
        } else {
            geocoder.getFromLocationName(
                term, 1,
                area.southWest.latitude, area.southWest.longitude,
                area.northEast.latitude, area.northEast.longitude
            )
        }

    @Suppress("DEPRECATION")
    private fun blockingReverse(geocoder: Geocoder, latLng: LatLng): List<Address>? =
        geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)

    private fun List<Address>.toResult(): GeocodeResult {
        val address = firstOrNull() ?: return GeocodeResult.NotFound
        return GeocodeResult.Found(LatLng(address.latitude, address.longitude))
    }

    private fun postMain(block: () -> Unit) {
        mainHandler.post(block)
    }
}
