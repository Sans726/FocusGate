package com.cherry.focusgate

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.ComponentName

/** Local recovery through an authorized ADB shell, protected by DUMP in the manifest. */
class DeviceOwnerRecoveryReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_RELEASE_ADMIN || intent.action == ACTION_ADMIN_STATUS) {
            handleOrdinaryAdmin(context, intent.action == ACTION_RELEASE_ADMIN)
            return
        }
        if (intent.action != ACTION_RELEASE_OWNER) return
        val policies = context.getSystemService(DevicePolicyManager::class.java)
        if (policies == null || !policies.isDeviceOwnerApp(context.packageName)) {
            setResult(Activity.RESULT_CANCELED, "FocusGate is not device owner", null)
            return
        }
        try {
            // Android retains this deprecated testing API. This local provisioning
            // build uses it as recovery; it must be verified on the target OEM.
            policies.clearDeviceOwnerApp(context.packageName)
            val stillOwner = policies.isDeviceOwnerApp(context.packageName)
            setResult(
                if (stillOwner) Activity.RESULT_CANCELED else Activity.RESULT_OK,
                if (stillOwner) "Owner release was not confirmed" else "FocusGate device owner released",
                null
            )
        } catch (_: SecurityException) {
            setResult(Activity.RESULT_CANCELED, "Android denied owner release", null)
        } catch (_: IllegalStateException) {
            setResult(Activity.RESULT_CANCELED, "Android could not release device owner", null)
        }
    }

    private fun handleOrdinaryAdmin(context: Context, remove: Boolean) {
        val policies = context.getSystemService(DevicePolicyManager::class.java)
        if (policies == null) {
            setResult(Activity.RESULT_CANCELED, "Device policy service unavailable", null)
            return
        }
        val admin = ComponentName(context, FocusGateDeviceAdminReceiver::class.java)
        val owner = policies.isDeviceOwnerApp(context.packageName)
        val profileOwner = policies.isProfileOwnerApp(context.packageName)
        if (!remove) {
            setResult(Activity.RESULT_OK,
                "admin_active=${policies.isAdminActive(admin)} device_owner=$owner profile_owner=$profileOwner", null)
            return
        }
        if (owner || profileOwner) {
            setResult(Activity.RESULT_CANCELED, "Ordinary admin recovery cannot remove an owner", null)
            return
        }
        try {
            policies.removeActiveAdmin(admin)
            // Android performs removal asynchronously. Query STATUS_ADMIN after
            // this broadcast; a request is not proof that removal completed.
            setResult(Activity.RESULT_OK, "Ordinary admin removal requested", null)
        } catch (_: SecurityException) {
            setResult(Activity.RESULT_CANCELED, "Android denied ordinary admin removal", null)
        }
    }

    companion object {
        const val ACTION_RELEASE_OWNER = "com.cherry.focusgate.action.RELEASE_DEVICE_OWNER"
        const val ACTION_RELEASE_ADMIN = "com.cherry.focusgate.action.RELEASE_ADMIN"
        const val ACTION_ADMIN_STATUS = "com.cherry.focusgate.action.ADMIN_STATUS"
    }
}
