package com.cherry.focusgate

import android.content.Context
import com.cherry.focusgate.core.data.AuthRepository
import com.cherry.focusgate.core.data.AccountSecurityRepository
import com.cherry.focusgate.core.data.DefaultAccountSecurityRepository
import com.cherry.focusgate.core.data.DefaultAuthRepository
import com.cherry.focusgate.core.data.DefaultGateRepository
import com.cherry.focusgate.core.data.GateRepository
import com.cherry.focusgate.core.data.DefaultProfileRepository
import com.cherry.focusgate.core.data.ProfileRepository
import com.cherry.focusgate.core.data.AppRulesRepository
import com.cherry.focusgate.core.data.DefaultAppRulesRepository
import com.cherry.focusgate.core.data.DefaultScheduleRepository
import com.cherry.focusgate.core.data.ScheduleRepository
import com.cherry.focusgate.core.network.FocusGateApiClient
import com.cherry.focusgate.core.storage.SharedPreferencesGateStatePersistence
import com.cherry.focusgate.core.storage.GateStateStore
import com.cherry.focusgate.core.storage.SharedPreferencesSessionPersistence
import com.cherry.focusgate.core.storage.AndroidAppRulesStorage
import com.cherry.focusgate.core.storage.AndroidEnforcementStateReader
import com.cherry.focusgate.core.storage.AndroidScheduleStorage
import com.cherry.focusgate.core.storage.EnforcementStateReader

class FocusGateContainer(context: Context) {
    val enforcementStateReader: EnforcementStateReader =
        AndroidEnforcementStateReader(context)

    val appRulesRepository: AppRulesRepository = DefaultAppRulesRepository(
        storage = AndroidAppRulesStorage(context)
    )

    val scheduleRepository: ScheduleRepository = DefaultScheduleRepository(
        storage = AndroidScheduleStorage(context),
        remote = FocusGateApiClient,
        onRemoteSaved = { GateStateStore.saveRemoteState(context, it) },
        onSaved = {
            ScheduleBoundaryScheduler.scheduleNext(context)
            FocusGateAccessibilityService.enforceForegroundNow()
        }
    )

    val profileRepository: ProfileRepository = DefaultProfileRepository(
        remote = FocusGateApiClient,
        cache = LegacyProfileCache(context)
    )

    val accountSecurityRepository: AccountSecurityRepository =
        DefaultAccountSecurityRepository(
            remote = FocusGateApiClient,
            session = SharedPreferencesSessionPersistence(context)
        )

    val authRepository: AuthRepository = DefaultAuthRepository(
        remote = FocusGateApiClient,
        session = SharedPreferencesSessionPersistence(context)
    )

    val gateRepository: GateRepository = DefaultGateRepository(
        remote = FocusGateApiClient,
        persistence = SharedPreferencesGateStatePersistence(context) { state ->
            ScheduleBoundaryScheduler.scheduleNext(context)
            ScheduleNetworkBootstrapper.synchronizeIfMissing(context, state)
        }
    )
}

val Context.focusGateContainer: FocusGateContainer
    get() = (applicationContext as FocusGateApplication).container
