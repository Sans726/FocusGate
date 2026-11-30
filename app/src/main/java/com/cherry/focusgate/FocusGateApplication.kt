package com.cherry.focusgate

import android.app.Application
import com.cherry.focusgate.core.network.ApiClientConfig
import com.cherry.focusgate.core.network.FocusGateApiClient
import com.cherry.focusgate.core.storage.AuthStore

class FocusGateApplication : Application() {
    lateinit var container: FocusGateContainer
        private set

    override fun onCreate() {
        super.onCreate()

        AuthStore.init(this)
        FocusGateApiClient.install(
            ApiClientConfig(
                apiBaseUrl = FocusGateConfig.API_BASE,
                mobileKey = FocusGateConfig.MOBILE_KEY,
                accessToken = AuthStore::tokenOrNull
            )
        )
        container = FocusGateContainer(this)
        NightModeController.refresh(this)
        NightModeController.scheduleNextBoundary(this)
        ScheduleBoundaryScheduler.scheduleNext(this)
    }
}
