package com.lilstiffy.mockgps.places.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.maps.model.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceGeocoder

class AndroidPlaceGeocoder(private val context: Context) : PlaceGeocoder {
    override fun search(term: String, result: (LatLng?) -> Unit) = geocoding(term, result)

    override fun addressLine(latLng: LatLng, result: (String?) -> Unit) {
        reverseGeocoding(latLng) { address -> result(address?.displayString()) }
    }

    private fun reverseGeocoding(latLng: LatLng, result: (Address?) -> Unit) {
        val geocoder = Geocoder(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1) { response ->
                val address = response.firstOrNull()
                result(address)
            }
        } else {
            val response = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            val address = response?.firstOrNull()
            result(address)
        }
    }

    /**
     * @param searchterm Search term the user wants to do a coordinate look up for
     * @param result lambda containing [LatLng] object if a result was found from the Geocoding lookup.
     */
    private fun geocoding(searchterm: String, result: (LatLng?) -> Unit) {
        val geocoder = Geocoder(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocationName(
                searchterm,
                1
            ) { response ->
                val address = response.firstOrNull()
                if (address == null) {
                    result(null)
                    return@getFromLocationName
                }

                result(LatLng(address.latitude, address.longitude))
            }
        } else {
            val response = geocoder.getFromLocationName(searchterm, 1)
            val address = response?.firstOrNull()

            if (address == null) {
                result(null)
                return
            }

            result(LatLng(address.latitude, address.longitude))
        }
    }
}
