package com.cherry.focusgate

import android.app.admin.DeviceAdminReceiver

/**
 * Stable component for ordinary administration and local ADB provisioning.
 * An empty legacy policy set is enough for Settings to protect an active admin
 * against Force stop; no device ownership or destructive policies are requested.
 * Becoming owner must not silently enable network or device restrictions.
 */
class FocusGateDeviceAdminReceiver : DeviceAdminReceiver()
