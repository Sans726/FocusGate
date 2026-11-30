package com.cherry.focusgate.core.enforcement

object ProtectedApps {
    private val protectedPackages = setOf(
        // FocusGate itself
        "com.cherry.focusgate",

        // Banking / money / identity
        "com.nu.production",
        "com.bancomer.mbanking",
        "com.mercadopago.wallet",

        // Passwords / 2FA
        "com.x8bit.bitwarden",
        "com.beemdevelopment.aegis",
        "com.google.android.apps.authenticator2",
        "com.azure.authenticator",
        "com.authy.authy",
        "com.yubico.yubioath",

        // Network / access essentials
        "com.tailscale.ipn",

        // Communication you explicitly want safe
        "com.whatsapp",

        // Android core / safety
        "com.android.settings",
        "com.samsung.android.settings",
        "com.android.settings.intelligence",
        "com.samsung.accessibility",
        "com.miui.securitycenter",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.huawei.systemmanager",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.google.android.gms",
        "com.android.systemui",
        "com.android.providers.settings",

        // Phone / emergency / essentials
        "com.samsung.android.dialer",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.sec.phone",
        "com.android.phone",
        "com.samsung.android.messaging",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.contacts",
        "com.google.android.contacts",
        "com.android.contacts",
        "com.sec.android.app.clockpackage",
        "com.google.android.deskclock",
        "com.sec.android.app.camera",
        "com.google.android.GoogleCamera",

        // Input / launcher
        "com.sec.android.inputmethod",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.sec.android.app.launcher",
        "com.google.android.apps.nexuslauncher"
    )

    fun isProtected(packageName: String): Boolean {
        return protectedPackages.contains(packageName)
    }
}
