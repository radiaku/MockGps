package com.lilstiffy.mockgps.mocking.data

import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.mocking.domain.LocationMocker
import com.lilstiffy.mockgps.mocking.domain.MockState

/**
 * [LocationMocker] backed by [MockLocationService]. Remembers the last target, so a service
 * attached later starts with it; the last attached service is kept. Follows the service's own
 * state changes (a notification Stop, a resume after a restart) and passes them on.
 */
class ServiceLocationMocker : LocationMocker {
    private var service: MockLocationService? = null
    private var target: LatLng? = null
    private val listeners = mutableListOf<(MockState) -> Unit>()

    override var state: MockState = MockState(isMocking = false, target = null)
        private set

    fun attach(service: MockLocationService) {
        this.service = service
        service.onStateChanged = ::onServiceState
        // A resumed or still running session wins over the point the screen opened on.
        if (!service.isMocking) target?.let { service.latLng = it }
        onServiceState(service.currentState())
    }

    override fun setTarget(latLng: LatLng) {
        target = latLng
        val service = service
        if (service == null) {
            if (!state.isMocking) state = state.copy(target = latLng)
        } else if (!service.isMocking) {
            service.latLng = latLng
            onServiceState(service.currentState())
        }
    }

    override fun toggle() {
        service?.toggleMocking()
    }

    override fun addListener(listener: (MockState) -> Unit) {
        listeners.add(listener)
    }

    override fun removeListener(listener: (MockState) -> Unit) {
        listeners.remove(listener)
    }

    private fun onServiceState(newState: MockState) {
        if (newState == state) return
        state = newState
        newState.target?.let { target = it }
        listeners.toList().forEach { it(newState) }
    }
}
