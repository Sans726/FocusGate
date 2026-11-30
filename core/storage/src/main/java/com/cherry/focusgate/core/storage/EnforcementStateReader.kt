package com.cherry.focusgate.core.storage

import android.content.Context

data class BlockedAppDescription(
    val appName: String,
    val categoryName: String,
    val packageName: String
)

interface EnforcementStateReader {
    fun shouldBlock(packageName: String): Boolean
    fun describeBlockedApp(packageName: String): BlockedAppDescription
}

class AndroidEnforcementStateReader(
    context: Context
) : EnforcementStateReader {
    private val appContext = context.applicationContext

    override fun shouldBlock(packageName: String): Boolean =
        GateStateStore.shouldBlockPackage(appContext, packageName)

    override fun describeBlockedApp(packageName: String): BlockedAppDescription {
        val scheduleClosed = GateStateStore.isBlockedBySchedule(appContext, packageName)
        return BlockedAppDescription(
            appName = GateStateStore.appNameForPackage(appContext, packageName),
            categoryName = if (scheduleClosed) {
                "Horario semanal"
            } else {
                GateStateStore.categoryForPackage(appContext, packageName)?.label
                    ?: "FocusGate"
            },
            packageName = packageName
        )
    }
}
