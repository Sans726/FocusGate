package com.cherry.focusgate.core.storage

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.enforcement.ProtectedApps
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

data class AppCatalogEntry(
    val label: String,
    val packageName: String,
    val isSystem: Boolean,
    val isProtected: Boolean
)

object AppCatalogStore {
    private const val PREFS = "focusgate_app_catalog"
    private const val KEY_APPS = "apps_json"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val CACHE_MAX_AGE_MS = 6L * 60L * 60L * 1000L

    fun load(context: Context): List<AppCatalogEntry> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        val raw = prefs.getString(KEY_APPS, null)

        if (raw != null && updatedAt > 0 && System.currentTimeMillis() - updatedAt < CACHE_MAX_AGE_MS) {
            runCatching {
                return AppCatalogCodec.decode(raw)
            }
        }

        return refresh(context)
    }

    fun refresh(context: Context): List<AppCatalogEntry> {
        val pm = context.packageManager

        val selectedPackages = FocusCategory.entries
            .flatMap { category -> GateStateStore.getPackages(context, category) }
            .toSet()

        val curatedSystemPackages = setOf(
            "com.android.vending",
            "com.google.android.youtube",
            "com.google.android.googlequicksearchbox",
            "com.android.settings",
            "com.samsung.android.settings",
            "com.nu.production",
            "com.bancomer.mbanking",
            "com.mercadopago.wallet",
            "com.x8bit.bitwarden",
            "com.beemdevelopment.aegis",
            "com.google.android.apps.authenticator2",
            "com.azure.authenticator",
            "com.whatsapp",
            "com.tailscale.ipn"
        )

        val candidatePackages = (
            launchablePackages(pm) +
                selectedPackages +
                curatedSystemPackages
            )
            .filter { it != "com.cherry.focusgate" }
            .distinct()

        val apps = candidatePackages.mapNotNull { packageName ->
            val appInfo = runCatching {
                pm.getApplicationInfo(packageName, 0)
            }.getOrNull() ?: return@mapNotNull null

            val label = runCatching {
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(packageName)

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            AppCatalogEntry(
                label = label,
                packageName = packageName,
                isSystem = isSystem,
                isProtected = ProtectedApps.isProtected(packageName)
            )
        }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<AppCatalogEntry> { it.label.lowercase() }
            )

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APPS, AppCatalogCodec.encode(apps))
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()

        return apps
    }

    private fun launchablePackages(pm: PackageManager): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        return activities
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }

}

/** Stable JSON boundary for the on-device app catalog cache. */
internal object AppCatalogCodec {
    fun encode(apps: List<AppCatalogEntry>): String {
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(
                JSONObject()
                    .put("label", app.label)
                    .put("packageName", app.packageName)
                    .put("isSystem", app.isSystem)
                    .put("isProtected", app.isProtected)
            )
        }
        return arr.toString()
    }

    fun decode(raw: String): List<AppCatalogEntry> {
        val arr = JSONArray(raw)
        val out = mutableListOf<AppCatalogEntry>()

        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                AppCatalogEntry(
                    label = o.getString("label"),
                    packageName = o.getString("packageName"),
                    isSystem = o.optBoolean("isSystem", false),
                    isProtected = o.optBoolean("isProtected", false)
                )
            )
        }

        return out
    }
}
