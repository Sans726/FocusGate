package com.cherry.focusgate

import android.content.Context
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.model.PassBudget
import com.cherry.focusgate.core.data.ProfileCache
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

object ProfileCacheStore {
    private const val PREFS = "focusgate_profile_cache"
    private const val KEY_USER_JSON = "user_json"
    private const val KEY_STATE_JSON = "state_json"
    private const val KEY_LAST_SYNC = "last_sync_ms"

    fun cachedUser(context: Context): JSONObject? {
        val raw = context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_USER_JSON, null)

        return try {
            raw?.let { JSONObject(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun saveUser(context: Context, user: JSONObject) {
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_JSON, user.toString())
            .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            .apply()
    }

    fun cachedRemoteState(context: Context): RemoteFocusState? {
        val raw = context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STATE_JSON, null)

        return try {
            val j = raw?.let { JSONObject(it) } ?: return null

            RemoteFocusState(
                ok = j.optBoolean("ok", false),
                mode = j.optString("mode", "offline"),
                categories = jsonArrayToStringList(j.optJSONArray("categories")),
                remainingSeconds = j.optInt("remainingSeconds", 0),
                opensInSeconds = j.optInt("opensInSeconds", 0),
                serverNowEpochSeconds = j.optLong("serverNowEpochSeconds", 0L),
                passOpensAtEpochSeconds = j.optLong("passOpensAtEpochSeconds", 0L),
                passExpiresAtEpochSeconds = j.optLong("passExpiresAtEpochSeconds", 0L),
                score = j.optInt("score", 0),
                title = j.optString("title", "FocusGate"),
                profile = j.optString("profile", "—"),
                devEnabled = j.optBoolean("devEnabled", false),
                devDelaySeconds = j.optInt("devDelaySeconds", 0),
                devDurationMinutes = j.optInt("devDurationMinutes", 0),
                passBudget = j.optJSONObject("passBudget")?.let { budget ->
                    PassBudget(
                        serverNow = budget.optLong("serverNow", 0L),
                        creditsTotal = budget.takeUnless { it.isNull("creditsTotal") }
                            ?.optInt("creditsTotal", 0),
                        creditsRemaining = budget.takeUnless { it.isNull("creditsRemaining") }
                            ?.optInt("creditsRemaining", 0),
                        rolloverCredit = budget.optBoolean("rolloverCredit", false),
                        earnedMaxMinutes = budget.optInt("earnedMaxMinutes", 0),
                        minimumMinutes = budget.optInt("minimumMinutes", 5),
                        stepMinutes = budget.optInt("stepMinutes", 5),
                        cutoffAt = budget.optLong("cutoffAt", 0L),
                        requestAllowedUntil = budget.optLong("requestAllowedUntil", 0L),
                        openingDelaySeconds = budget.optInt("openingDelaySeconds", 0),
                        cutoffKind = budget.optString("cutoffKind", "night"),
                        unlimited = budget.optBoolean("unlimited", false),
                        untilCutoffAllowed = budget.optBoolean("untilCutoffAllowed", false),
                        normalMaxMinutes = budget.optInt("normalMaxMinutes", 0),
                        available = budget.optBoolean("available", false),
                        unavailableReason = budget.optString("unavailableReason", "")
                    )
                } ?: PassBudget(),
                currentPassGrantedMinutes = j.optInt("currentPassGrantedMinutes", 0),
                error = j.optString("error", "").takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveRemoteState(context: Context, state: RemoteFocusState) {
        val categories = org.json.JSONArray()
        state.categories.forEach { categories.put(it) }

        val budget = JSONObject()
            .put("serverNow", state.passBudget.serverNow)
            .put("creditsTotal", state.passBudget.creditsTotal ?: JSONObject.NULL)
            .put("creditsRemaining", state.passBudget.creditsRemaining ?: JSONObject.NULL)
            .put("rolloverCredit", state.passBudget.rolloverCredit)
            .put("earnedMaxMinutes", state.passBudget.earnedMaxMinutes)
            .put("minimumMinutes", state.passBudget.minimumMinutes)
            .put("stepMinutes", state.passBudget.stepMinutes)
            .put("cutoffAt", state.passBudget.cutoffAt)
            .put("requestAllowedUntil", state.passBudget.requestAllowedUntil)
            .put("openingDelaySeconds", state.passBudget.openingDelaySeconds)
            .put("cutoffKind", state.passBudget.cutoffKind)
            .put("unlimited", state.passBudget.unlimited)
            .put("untilCutoffAllowed", state.passBudget.untilCutoffAllowed)
            .put("normalMaxMinutes", state.passBudget.normalMaxMinutes)
            .put("available", state.passBudget.available)
            .put("unavailableReason", state.passBudget.unavailableReason)

        val j = JSONObject()
            .put("ok", state.ok)
            .put("mode", state.mode)
            .put("categories", categories)
            .put("remainingSeconds", state.remainingSeconds)
            .put("opensInSeconds", state.opensInSeconds)
            .put("serverNowEpochSeconds", state.serverNowEpochSeconds)
            .put("passOpensAtEpochSeconds", state.passOpensAtEpochSeconds)
            .put("passExpiresAtEpochSeconds", state.passExpiresAtEpochSeconds)
            .put("score", state.score)
            .put("title", state.title)
            .put("profile", state.profile)
            .put("devEnabled", state.devEnabled)
            .put("devDelaySeconds", state.devDelaySeconds)
            .put("devDurationMinutes", state.devDurationMinutes)
            .put("passBudget", budget)
            .put("currentPassGrantedMinutes", state.currentPassGrantedMinutes)
            .put("error", state.error ?: "")

        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STATE_JSON, j.toString())
            .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            .apply()
    }

    fun cachedAvatarFileOrNull(context: Context, avatarPath: String?): File? {
        if (avatarPath.isNullOrBlank()) return null

        val file = avatarFile(context, avatarPath)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun cacheAvatarsFromUser(context: Context, user: JSONObject) {
        val profile = user.optJSONObject("profile") ?: return
        cacheAvatarsFromProfile(context, profile)
    }

    fun cacheAvatarsFromProfile(context: Context, profile: JSONObject) {
        val paths = linkedSetOf<String>()

        profile.optString("avatar", "")
            .takeIf { it.startsWith("/uploads/") }
            ?.let { paths.add(it) }

        val history = profile.optJSONArray("avatar_history")
        if (history != null) {
            for (i in 0 until history.length()) {
                val url = history.optJSONObject(i)?.optString("url", "") ?: ""
                if (url.startsWith("/uploads/")) {
                    paths.add(url)
                }
            }
        }

        paths.take(4).forEach { path ->
            cacheAvatar(context, path)
        }
    }

    fun cacheAvatar(context: Context, avatarPath: String): Boolean {
        if (!avatarPath.startsWith("/uploads/")) return false

        val finalFile = avatarFile(context, avatarPath)

        if (finalFile.exists() && finalFile.length() > 0L) {
            return true
        }

        finalFile.parentFile?.mkdirs()

        val temp = File(finalFile.parentFile, finalFile.name + ".tmp")

        return try {
            URL(mobileAvatarUrlLocal(avatarPath)).openStream().use { input ->
                temp.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (temp.length() <= 0L) {
                temp.delete()
                return false
            }

            if (finalFile.exists()) {
                finalFile.delete()
            }

            temp.renameTo(finalFile)
            true
        } catch (_: Exception) {
            temp.delete()
            false
        }
    }

    fun forceReplaceAvatar(context: Context, avatarPath: String) {
        if (!avatarPath.startsWith("/uploads/")) return

        val file = avatarFile(context, avatarPath)
        if (file.exists()) file.delete()
        cacheAvatar(context, avatarPath)
    }

    private fun avatarFile(context: Context, avatarPath: String): File {
        val dir = File(context.filesDir, "profile_avatars")
        val ext = when {
            avatarPath.endsWith(".png", ignoreCase = true) -> ".png"
            avatarPath.endsWith(".webp", ignoreCase = true) -> ".webp"
            else -> ".jpg"
        }

        return File(dir, sha256(avatarPath) + ext)
    }

    private fun mobileAvatarUrlLocal(path: String): String {
        return FocusGateConfig.API_BASE +
            "/api/mobile/avatar?path=" +
            URLEncoder.encode(path.trim(), "UTF-8")
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))

        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun jsonArrayToStringList(arr: org.json.JSONArray?): List<String> {
        if (arr == null) return emptyList()

        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            arr.optString(i, "")
                .takeIf { it.isNotBlank() }
                ?.let { result.add(it) }
        }

        return result
    }
}

class LegacyProfileCache(
    context: Context
) : ProfileCache {
    private val appContext = context.applicationContext

    override fun cachedUser(): JSONObject? = ProfileCacheStore.cachedUser(appContext)

    override fun cachedState(): RemoteFocusState? = ProfileCacheStore.cachedRemoteState(appContext)

    override fun save(user: JSONObject, state: RemoteFocusState?) {
        ProfileCacheStore.saveUser(appContext, user)
        ProfileCacheStore.cacheAvatarsFromUser(appContext, user)
        state?.let { ProfileCacheStore.saveRemoteState(appContext, it) }
    }
}
