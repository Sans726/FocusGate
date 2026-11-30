package com.cherry.focusgate.scheduleprobe;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** Shell-only cleanup for the inert test package. */
public final class ProbeAdminRecoveryReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!"com.cherry.focusgate.scheduleprobe.RELEASE_ADMIN".equals(intent.getAction())) return;
        DevicePolicyManager manager = context.getSystemService(DevicePolicyManager.class);
        if (manager.isDeviceOwnerApp(context.getPackageName()) || manager.isProfileOwnerApp(context.getPackageName())) {
            setResult(Activity.RESULT_CANCELED, "Refusing to remove an owner", null);
            return;
        }
        manager.removeActiveAdmin(new ComponentName(context, ProbeAdminReceiver.class));
        setResult(Activity.RESULT_OK, "Administrator removal requested", null);
    }
}
