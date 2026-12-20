package com.lilstiffy.mockgps.mocking.data

import com.google.android.gms.maps.model.LatLng
import com.lilstiffy.mockgps.mocking.domain.LocationMocker

/**
 * [LocationMocker] backed by [MockLocationService]. Remembers the last target, so a service
 * attached later starts with it; the last attached service is kept.
 */
class ServiceLocationMocker : LocationMocker {
    private var service: MockLocationService? = null
    private var target: LatLng? = null

    fun attach(service: MockLocationService) {
        this.service = service
        target?.let { service.latLng = it }
    }

    override val isMocking: Boolean
        get() = service?.isMocking == true

    override fun setTarget(latLng: LatLng) {
        target = latLng
        service?.latLng = latLng
    }

    override fun toggle() {
        service?.toggleMocking()
    }
}
