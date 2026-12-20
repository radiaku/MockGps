package com.lilstiffy.mockgps.mocking.data

import com.google.android.gms.maps.model.LatLng
import com.lilstiffy.mockgps.mocking.domain.LocationMocker

/**
 * [LocationMocker] backed by [MockLocationService]. Calls are dropped until a bound
 * service is attached; the last attached service is kept.
 */
class ServiceLocationMocker : LocationMocker {
    private var service: MockLocationService? = null

    fun attach(service: MockLocationService) {
        this.service = service
    }

    override val isMocking: Boolean
        get() = service?.isMocking == true

    override fun setTarget(latLng: LatLng) {
        service?.latLng = latLng
    }

    override fun toggle() {
        service?.toggleMocking()
    }
}
