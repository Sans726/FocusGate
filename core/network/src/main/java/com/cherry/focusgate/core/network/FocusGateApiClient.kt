package com.cherry.focusgate.core.network

import android.util.Base64
import android.os.SystemClock
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.model.PassBudget
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private fun JSONObject.optionalString(name: String): String? {
    return if (!has(name) || isNull(name)) null else optString(name)
}

internal fun parsePassBudget(json: JSONObject?): PassBudget = PassBudget(
    serverNow = json?.optLong("server_now", 0L) ?: 0L,
    creditsTotal = json?.takeUnless { it.isNull("credits_total") }?.optInt("credits_total", 0),
    creditsRemaining = json?.takeUnless { it.isNull("credits_remaining") }?.optInt("credits_remaining", 0),
    rolloverCredit = json?.optBoolean("rollover_credit", false) ?: false,
    earnedMaxMinutes = json?.optInt("earned_max_minutes", 0) ?: 0,
    minimumMinutes = json?.optInt("minimum_minutes", 5) ?: 5,
    stepMinutes = json?.optInt("step_minutes", 5) ?: 5,
    cutoffAt = json?.optLong("cutoff_at", 0L) ?: 0L,
    requestAllowedUntil = json?.optLong("request_allowed_until", 0L) ?: 0L,
    openingDelaySeconds = json?.optInt("opening_delay_seconds", 0) ?: 0,
    cutoffKind = json?.optString("cutoff_kind", "night") ?: "night",
    unlimited = json?.optBoolean("unlimited", false) ?: false,
    untilCutoffAllowed = json?.optBoolean("until_cutoff_allowed", false) ?: false,
    normalMaxMinutes = json?.optInt("normal_max_minutes", 0) ?: 0,
    available = json?.optBoolean("available", false) ?: false,
    unavailableReason = json?.optString("unavailable_reason", "") ?: ""
)

data class SimpleResult(
    val ok: Boolean,
    val error: String? = null
)

data class SecuritySession(
    val id: String,
    val accountId: String,
    val current: Boolean,
    val createdAt: Long,
    val expiresAt: Long,
    val ageSeconds: Long,
    val expiresInSeconds: Long
)

data class SecuritySessionsResult(
    val ok: Boolean,
    val sessions: List<SecuritySession> = emptyList(),
    val error: String? = null
)

data class AccountResult(
    val ok: Boolean,
    val user: JSONObject? = null,
    val account: JSONObject? = null,
    val error: String? = null
)

data class EmailBeginResult(
    val ok: Boolean,
    val pendingEmail: String? = null,
    val devVerificationCode: String? = null,
    val expiresInSeconds: Long = 0L,
    val error: String? = null
)

data class EmailConfirmResult(
    val ok: Boolean,
    val email: String? = null,
    val emailVerified: Boolean = false,
    val user: JSONObject? = null,
    val error: String? = null
)

data class UsernameChangeResult(
    val ok: Boolean,
    val accountId: String? = null,
    val username: String? = null,
    val displayName: String? = null,
    val user: JSONObject? = null,
    val error: String? = null
)

data class TwoFactorStatusResult(
    val ok: Boolean,
    val enabled: Boolean = false,
    val pending: Boolean = false,
    val issuer: String = "FocusGate",
    val digits: Int = 6,
    val period: Int = 30,
    val error: String? = null
)

data class TwoFactorBeginResult(
    val ok: Boolean,
    val secret: String? = null,
    val otpauthUri: String? = null,
    val expiresInSeconds: Long = 0L,
    val issuer: String = "FocusGate",
    val digits: Int = 6,
    val period: Int = 30,
    val error: String? = null
)

data class MeResult(
    val ok: Boolean,
    val user: JSONObject? = null,
    val state: RemoteFocusState? = null,
    val error: String? = null
)

data class LoginResult(
    val ok: Boolean,
    val token: String? = null,
    val accountId: String? = null,
    val username: String? = null,
    val displayName: String? = null,
    val role: String? = null,
    val user: JSONObject? = null,
    val error: String? = null,
    val twoFactorRequired: Boolean = false
)

internal fun loginRequestBody(username: String, password: String, totpCode: String): JSONObject {
    val body = JSONObject()
        .put("client_app", "focusgate")
        .put("username", username)
        .put("password", password)
    val cleanTotp = totpCode.filter { it.isDigit() }.take(6)
    if (cleanTotp.isNotBlank()) body.put("totp_code", cleanTotp)
    return body
}

internal fun categoryPassRequestBody(
    categories: List<String>,
    reason: String,
    durationMinutes: Int?,
    untilCutoff: Boolean,
    requestId: String
): JSONObject {
    com.cherry.focusgate.core.model.validatePassCategories(categories)
    return JSONObject()
        .put("categories", org.json.JSONArray(categories))
        .put("reason", reason)
        .put("until_cutoff", untilCutoff)
        .apply {
            if (durationMinutes != null && !untilCutoff) put("duration_minutes", durationMinutes)
            if (requestId.isNotBlank()) put("request_id", requestId)
        }
}

internal fun gateHttpResponse(root: JSONObject, code: Int): JSONObject = root.apply {
    put("http_code", code)
    if (code !in 200..299) {
        put("ok", false)
        if (code == 401) {
            put("error", "La sesión expiró o fue revocada. Inicia sesión de nuevo.")
        } else if (optString("error").isBlank()) {
            put("error", "Error del servidor ($code).")
        }
    }
}

internal fun parseLoginResult(root: JSONObject): LoginResult {
    if (!root.optBoolean("ok", false)) {
        return LoginResult(
            ok = false,
            error = root.optString("error", "Login failed"),
            twoFactorRequired = root.optBoolean("two_factor_required", false)
        )
    }
    val user = root.optJSONObject("user")
    return LoginResult(
        ok = true,
        token = root.optionalString("token"),
        accountId = user?.optionalString("account_id"),
        username = user?.optionalString("username"),
        displayName = user?.optionalString("display_name"),
        role = user?.optionalString("role"),
        user = user
    )
}

class ApiClientConfig(
    apiBaseUrl: String,
    val mobileKey: String,
    val accessToken: () -> String?
) {
    val apiBaseUrl: String = apiBaseUrl.trimEnd('/')
}

fun interface GateRemoteDataSource {
    fun fetchStatus(): RemoteFocusState
}

interface GateControlRemoteDataSource : GateRemoteDataSource {
    fun seal(): RemoteFocusState
    fun cancel(): RemoteFocusState
    fun requestPass(
        categories: List<String>,
        reason: String,
        durationMinutes: Int? = null,
        untilCutoff: Boolean = false,
        requestId: String = ""
    ): RemoteFocusState
}

fun interface AuthRemoteDataSource {
    fun login(username: String, password: String, totpCode: String): LoginResult
}

interface AccountSecurityRemoteDataSource {
    fun fetchSecuritySessions(): SecuritySessionsResult
    fun revokeSecuritySession(sessionId: String): SimpleResult
    fun remoteLogout(): SimpleResult
    fun fetchTwoFactorStatus(): TwoFactorStatusResult
    fun beginTwoFactorSetup(currentPassword: String): TwoFactorBeginResult
    fun confirmTwoFactorSetup(code: String): SimpleResult
    fun disableTwoFactor(currentPassword: String, code: String): SimpleResult
    fun fetchAccount(): AccountResult
    fun beginEmailVerification(email: String, currentPassword: String): EmailBeginResult
    fun confirmEmailVerification(code: String): EmailConfirmResult
    fun changeUsername(newUsername: String, currentPassword: String): UsernameChangeResult
    fun changePassword(currentPassword: String, newPassword: String): SimpleResult
}

interface ProfileRemoteDataSource {
    fun fetchMe(): MeResult
    fun updateProfile(profile: JSONObject): SimpleResult
    fun selectAvatar(avatar: String): SimpleResult
    fun uploadAvatar(imageBytes: ByteArray, ext: String): SimpleResult
}

object FocusGateApiClient :
    GateControlRemoteDataSource,
    ScheduleRemoteDataSource,
    AuthRemoteDataSource,
    AccountSecurityRemoteDataSource,
    ProfileRemoteDataSource {
    @Volatile
    private var installedConfig: ApiClientConfig? = null

    fun install(config: ApiClientConfig) {
        require(config.apiBaseUrl.startsWith("https://")) {
            "FocusGate API must use HTTPS."
        }
        require(config.mobileKey.isNotBlank()) {
            "FocusGate mobile key must not be blank."
        }

        installedConfig = config
    }

    private fun config(): ApiClientConfig {
        return checkNotNull(installedConfig) {
            "FocusGateApiClient.install must run during application startup."
        }
    }

    override fun uploadAvatar(imageBytes: ByteArray, ext: String): SimpleResult {
        val body = JSONObject()
            .put("image_base64", Base64.encodeToString(imageBytes, Base64.NO_WRAP))
            .put("ext", ext)

        val root = request("POST", "/api/mobile/profile/avatar/upload", body, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo subir el avatar.")
            )
        }
    }

    override fun updateProfile(profile: JSONObject): SimpleResult {
        val root = request("POST", "/api/mobile/profile", profile, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo guardar el perfil.")
            )
        }
    }

    override fun selectAvatar(avatar: String): SimpleResult {
        val body = JSONObject().put("avatar", avatar)
        val root = request("POST", "/api/mobile/profile/avatar/select", body, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo cambiar el avatar.")
            )
        }
    }

    override fun fetchMe(): MeResult {
        val me = request("GET", "/api/mobile/me", actionRequest = false)
        if (!me.optBoolean("ok", false)) {
            return MeResult(
                ok = false,
                error = me.optString("error", "No se pudo cargar el perfil.")
            )
        }

        val status = request("GET", "/api/mobile/status", actionRequest = false)
        val parsedState = if (status.optBoolean("ok", false)) {
            parseStateEnvelope(status)
        } else {
            null
        }

        return MeResult(
            ok = true,
            user = me.optJSONObject("user"),
            state = parsedState,
            error = null
        )
    }

    override fun login(username: String, password: String, totpCode: String): LoginResult {
        val body = loginRequestBody(username, password, totpCode)
        val root = requestJsonAllowError("POST", "/api/mobile/login", body, actionRequest = true, auth = false)

        return parseLoginResult(root)
    }

    override fun fetchStatus(): RemoteFocusState {
        val root = request("GET", "/api/mobile/status", actionRequest = false)
        return parseStateEnvelope(root)
    }

    override fun saveSchedule(schedule: com.cherry.focusgate.core.model.WeeklySchedule, bootstrap: Boolean): RemoteFocusState {
        val endpoint = if (bootstrap) "/api/mobile/schedule/bootstrap" else "/api/mobile/schedule"
        val root = request("POST", endpoint, scheduleJson(schedule), actionRequest = true)
        if (!root.optBoolean("ok", false)) throw ScheduleSyncException(
            root.optString("error", "No se pudo sincronizar el horario con Pi-hole."))
        val receipt = parseStateEnvelope(root)
        if (!receipt.ok || receipt.weeklySchedule == null) throw ScheduleSyncException(
            "El servidor no confirmó el horario. Sincroniza antes de volver a intentar.")
        return receipt
    }

    override fun seal(): RemoteFocusState {
        val root = request("POST", "/api/mobile/seal", actionRequest = true)
        return parseStateEnvelope(root)
    }

    override fun cancel(): RemoteFocusState {
        val root = request("POST", "/api/mobile/cancel", actionRequest = true)
        return parseStateEnvelope(root)
    }

    override fun requestPass(
        categories: List<String>,
        reason: String,
        durationMinutes: Int?,
        untilCutoff: Boolean,
        requestId: String
    ): RemoteFocusState {
        val body = categoryPassRequestBody(categories, reason, durationMinutes, untilCutoff, requestId)

        val root = request("POST", "/api/mobile/pass", body, actionRequest = true)
        return parseStateEnvelope(root)
    }


    override fun fetchSecuritySessions(): SecuritySessionsResult {
        val root = request("GET", "/api/mobile/security/sessions", actionRequest = false)

        if (!root.optBoolean("ok", false)) {
            return SecuritySessionsResult(
                ok = false,
                error = root.optString("error", "No se pudieron cargar las sesiones.")
            )
        }

        val rows = mutableListOf<SecuritySession>()
        val arr = root.optJSONArray("sessions")

        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                rows.add(
                    SecuritySession(
                        id = item.optString("id", ""),
                        accountId = item.optString("account_id", ""),
                        current = item.optBoolean("current", false),
                        createdAt = item.optLong("created_at", 0L),
                        expiresAt = item.optLong("expires_at", 0L),
                        ageSeconds = item.optLong("age_seconds", 0L),
                        expiresInSeconds = item.optLong("expires_in_seconds", 0L)
                    )
                )
            }
        }

        return SecuritySessionsResult(ok = true, sessions = rows)
    }

    override fun fetchAccount(): AccountResult {
        val root = requestJsonAllowError("GET", "/api/mobile/account", actionRequest = false)

        if (!root.optBoolean("ok", false)) {
            return AccountResult(
                ok = false,
                error = root.optString("error", "No se pudo cargar la cuenta.")
            )
        }

        return AccountResult(
            ok = true,
            user = root.optJSONObject("user"),
            account = root.optJSONObject("account")
        )
    }

    override fun beginEmailVerification(email: String, currentPassword: String): EmailBeginResult {
        val body = JSONObject()
            .put("email", email)
            .put("current_password", currentPassword)

        val root = requestJsonAllowError("POST", "/api/mobile/account/email/begin", body, actionRequest = true)

        if (!root.optBoolean("ok", false)) {
            return EmailBeginResult(
                ok = false,
                error = root.optString("error", "No se pudo iniciar verificación de email.")
            )
        }

        return EmailBeginResult(
            ok = true,
            pendingEmail = root.optString("pending_email", "").takeIf { it.isNotBlank() },
            devVerificationCode = root.optString("dev_verification_code", "").takeIf { it.isNotBlank() },
            expiresInSeconds = root.optLong("expires_in_seconds", 0L)
        )
    }

    override fun confirmEmailVerification(code: String): EmailConfirmResult {
        val body = JSONObject().put("code", code.filter { it.isDigit() }.take(6))
        val root = requestJsonAllowError("POST", "/api/mobile/account/email/confirm", body, actionRequest = true)

        if (!root.optBoolean("ok", false)) {
            return EmailConfirmResult(
                ok = false,
                error = root.optString("error", "No se pudo verificar el email.")
            )
        }

        return EmailConfirmResult(
            ok = true,
            email = root.optString("email", "").takeIf { it.isNotBlank() },
            emailVerified = root.optBoolean("email_verified", false),
            user = root.optJSONObject("user")
        )
    }

    override fun changeUsername(newUsername: String, currentPassword: String): UsernameChangeResult {
        val body = JSONObject()
            .put("username", newUsername)
            .put("current_password", currentPassword)

        val root = requestJsonAllowError("POST", "/api/mobile/account/username", body, actionRequest = true)

        if (!root.optBoolean("ok", false)) {
            return UsernameChangeResult(
                ok = false,
                error = root.optString("error", "No se pudo cambiar el username.")
            )
        }

        return UsernameChangeResult(
            ok = true,
            accountId = root.optString("account_id", "").takeIf { it.isNotBlank() },
            username = root.optString("username", "").takeIf { it.isNotBlank() },
            displayName = root.optString("display_name", "").takeIf { it.isNotBlank() },
            user = root.optJSONObject("user")
        )
    }

    override fun fetchTwoFactorStatus(): TwoFactorStatusResult {
        val root = request("GET", "/api/mobile/security/2fa/status", actionRequest = false)

        if (!root.optBoolean("ok", false)) {
            return TwoFactorStatusResult(
                ok = false,
                error = root.optString("error", "No se pudo cargar 2FA.")
            )
        }

        return TwoFactorStatusResult(
            ok = true,
            enabled = root.optBoolean("totp_enabled", false),
            pending = root.optBoolean("pending", false),
            issuer = root.optString("issuer", "FocusGate"),
            digits = root.optInt("digits", 6),
            period = root.optInt("period", 30)
        )
    }

    override fun beginTwoFactorSetup(currentPassword: String): TwoFactorBeginResult {
        val body = JSONObject().put("current_password", currentPassword)
        val root = request("POST", "/api/mobile/security/2fa/begin", body, actionRequest = true)

        if (!root.optBoolean("ok", false)) {
            return TwoFactorBeginResult(
                ok = false,
                error = root.optString("error", "No se pudo iniciar 2FA.")
            )
        }

        return TwoFactorBeginResult(
            ok = true,
            secret = root.optionalString("secret"),
            otpauthUri = root.optionalString("otpauth_uri"),
            expiresInSeconds = root.optLong("expires_in_seconds", 0L),
            issuer = root.optString("issuer", "FocusGate"),
            digits = root.optInt("digits", 6),
            period = root.optInt("period", 30)
        )
    }

    override fun confirmTwoFactorSetup(code: String): SimpleResult {
        val body = JSONObject().put("totp_code", code.filter { it.isDigit() }.take(6))
        val root = request("POST", "/api/mobile/security/2fa/confirm", body, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo confirmar 2FA.")
            )
        }
    }

    override fun disableTwoFactor(currentPassword: String, code: String): SimpleResult {
        val body = JSONObject()
            .put("current_password", currentPassword)
            .put("totp_code", code.filter { it.isDigit() }.take(6))

        val root = request("POST", "/api/mobile/security/2fa/disable", body, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo desactivar 2FA.")
            )
        }
    }

    override fun changePassword(currentPassword: String, newPassword: String): SimpleResult {
        val body = JSONObject()
            .put("current_password", currentPassword)
            .put("new_password", newPassword)

        val root = request("POST", "/api/mobile/security/password", body, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo cambiar el password.")
            )
        }
    }

    override fun revokeSecuritySession(sessionId: String): SimpleResult {
        val body = JSONObject().put("session_id", sessionId)
        val root = request("POST", "/api/mobile/security/sessions/revoke", body, actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo cerrar esa sesión.")
            )
        }
    }

    override fun remoteLogout(): SimpleResult {
        val root = request("POST", "/api/mobile/logout", actionRequest = true)

        return if (root.optBoolean("ok", false)) {
            SimpleResult(ok = true)
        } else {
            SimpleResult(
                ok = false,
                error = root.optString("error", "No se pudo cerrar sesión.")
            )
        }
    }

    private fun requestJsonAllowError(
        method: String,
        path: String,
        body: JSONObject? = null,
        actionRequest: Boolean = false,
        auth: Boolean = true
    ): JSONObject {
        val requestStarted = SystemClock.elapsedRealtime()
        val config = config()
        val url = URL("${config.apiBaseUrl}$path")

        val connectTimeoutMs = if (actionRequest) 15_000 else 8_000
        val readTimeoutMs = if (actionRequest) 60_000 else 12_000

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")

            if (auth) {
                val token = config.accessToken()
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
        }

        return try {
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) {
                conn.inputStream
            } else {
                conn.errorStream ?: conn.inputStream
            }

            val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = if (text.isBlank()) JSONObject() else JSONObject(text)

            if (!root.has("ok")) {
                root.put("ok", code in 200..299)
            }

            root.put("_http_code", code)
            root.put("_request_started_elapsed_millis", requestStarted)
            root
        } catch (e: Exception) {
            JSONObject()
                .put("ok", false)
                .put("error", e.message ?: "Network error")
        } finally {
            conn.disconnect()
        }
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        actionRequest: Boolean = false
    ): JSONObject {
        val requestStarted = SystemClock.elapsedRealtime()
        val config = config()
        val url = URL("${config.apiBaseUrl}$path")

        val connectTimeoutMs = if (actionRequest) 15_000 else 8_000
        val readTimeoutMs = if (actionRequest) 60_000 else 12_000

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            val token = config.accessToken()
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            } else {
                setRequestProperty("X-FocusGate-Mobile-Key", config.mobileKey)
            }

            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        return try {
            if (body != null) {
                conn.outputStream.bufferedWriter().use { it.write(body.toString()) }
            }

            val code = conn.responseCode
            val text = if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
            }

            if (code !in 200..299) {
                try {
                    val errorJson = JSONObject(text)
                    gateHttpResponse(errorJson, code)
                } catch (_: Exception) {
                    JSONObject()
                        .put("ok", false)
                        .put("http_code", code)
                        .put("error", when (code) {
                            401 -> "La sesión expiró o fue revocada. Inicia sesión de nuevo."
                            403 -> "No tienes permiso para esta acción."
                            404 -> "Ruta no encontrada."
                            500 -> "El servidor tuvo un problema."
                            else -> "Error del servidor ($code)."
                        })
                }
            } else {
                JSONObject(text)
            }
        } catch (e: java.net.SocketTimeoutException) {
            JSONObject()
                .put("ok", false)
                .put("error", if (actionRequest) {
                    "La acción tardó demasiado. Puede que Pi-hole siga aplicando cambios; espera unos segundos."
                } else {
                    "No se pudo sincronizar a tiempo."
                })
        } catch (e: Exception) {
            JSONObject()
                .put("ok", false)
                .put("error", e.message ?: e::class.java.simpleName)
        } finally {
            conn.disconnect()
        }.also { it.put("_request_started_elapsed_millis", requestStarted) }
    }

    internal fun parseStateEnvelope(root: JSONObject): RemoteFocusState {
        if (!root.optBoolean("ok", false)) {
            return RemoteFocusState(
                ok = false,
                mode = "offline",
                categories = emptyList(),
                remainingSeconds = 0,
                opensInSeconds = 0,
                score = 0,
                title = "FocusGate unavailable",
                profile = "—",
                error = root.optString("error", "Unknown error"),
                errorCode = root.optionalString("error_code"),
                httpStatus = root.optInt("http_code", 0)
            )
        }

        return try {
            val envelope = root.optJSONObject("state") ?: root
            if (envelope.optInt("api_contract_version", 0) != 2) {
                return RemoteFocusState(
                    ok = false, mode = "offline", score = 0,
                    title = "FocusGate unavailable", profile = "—",
                    error = "La API de FocusGate necesita actualizarse para esta versión de la app.",
                    errorCode = "incompatible_api_contract"
                )
            }
            val status = envelope.optJSONObject("status")
                ?: return RemoteFocusState(
                    ok = false,
                    mode = "offline",
                    categories = emptyList(),
                    remainingSeconds = 0,
                    opensInSeconds = 0,
                    score = 0,
                    title = "FocusGate unavailable",
                    profile = "—",
                    error = "Respuesta incompleta del servidor: falta status."
                )

            val score = envelope.optJSONObject("score")
            val profile = status.optJSONObject("profile")
            val dev = envelope.optJSONObject("dev") ?: root.optJSONObject("dev")
            val budget = status.optJSONObject("pass_budget")
            val currentPass = status.optJSONObject("current_pass")

            val categoriesJson = status.optJSONArray("categories")
            val categories = mutableListOf<String>()
            if (categoriesJson != null) {
                for (i in 0 until categoriesJson.length()) {
                    categoriesJson.optString(i)
                        .takeIf { it.isNotBlank() }
                        ?.let { categories.add(it) }
                }
            }
            val currentPassCategories = mutableListOf<String>()
            currentPass?.optJSONArray("categories")?.let { passCategories ->
                for (i in 0 until passCategories.length()) {
                    passCategories.optString(i)
                        .takeIf { it.isNotBlank() }
                        ?.let(currentPassCategories::add)
                }
            }
            val mode = status.optString("mode", "unknown")
            val remainingSeconds = status.optInt("remaining_seconds", 0)
            val serverNowEpochSeconds = status.optLong("now", 0L)
            val weeklySchedule = status.optJSONObject("weekly_schedule")?.let(::parseWeeklySchedule)
            val scheduleRevision = status.optLong("weekly_schedule_revision", 0L)
            val explicitPassExpiresAt = listOf(
                status.optLong("pass_expires_at", 0L),
                currentPass?.optLong("expires_at", 0L) ?: 0L
            ).firstOrNull { it > 0L } ?: 0L
            val effectiveCategories = effectiveOpenCategories(
                statusCategories = categories,
                mode = mode,
                currentPassKind = currentPass?.optString("kind", ""),
                currentPassCategory = currentPass?.optString("category", ""),
                currentPassCategories = currentPassCategories
            )

            RemoteFocusState(
                ok = envelope.optBoolean("ok", true),
                mode = mode,
                categories = effectiveCategories,
                remainingSeconds = remainingSeconds,
                opensInSeconds = status.optInt("opens_in_seconds", 0),
                serverNowEpochSeconds = serverNowEpochSeconds,
                passOpensAtEpochSeconds = status.optLong(
                    "pass_opens_at",
                    currentPass?.optLong("opens_at", 0L) ?: 0L
                ),
                passExpiresAtEpochSeconds = effectivePassExpiryEpochSeconds(
                    mode = mode,
                    explicitExpiryEpochSeconds = explicitPassExpiresAt,
                    serverNowEpochSeconds = serverNowEpochSeconds,
                    remainingSeconds = remainingSeconds
                ),
                score = score?.optInt("score", 0) ?: 0,
                title = score?.optString("title", "FocusGate") ?: "FocusGate",
                profile = profile?.optString("display_name", "FocusGate") ?: "FocusGate",
                devEnabled = dev?.optBoolean("enabled", false) ?: false,
                devDelaySeconds = dev?.optInt("delay_seconds", 0) ?: 0,
                devDurationMinutes = dev?.optInt("duration_minutes", 0) ?: 0,
                passBudget = parsePassBudget(budget),
                currentPassGrantedMinutes = currentPass?.optInt("granted_minutes", 0) ?: 0,
                weeklyScheduleSupported = status.optBoolean("weekly_schedule_supported", false),
                weeklySchedule = weeklySchedule,
                weeklyScheduleRevision = scheduleRevision,
                scheduleAccessLease = parseScheduleAccessLease(status.optJSONObject("weekly_schedule_access"),
                    weeklySchedule, scheduleRevision, serverNowEpochSeconds),
                requestStartedElapsedMillis = root.optLong("_request_started_elapsed_millis", -1L),
                error = null
            )
        } catch (e: Exception) {
            RemoteFocusState(
                ok = false,
                mode = "offline",
                categories = emptyList(),
                remainingSeconds = 0,
                opensInSeconds = 0,
                score = 0,
                title = "FocusGate unavailable",
                profile = "—",
                error = e.message ?: e::class.java.simpleName
            )
        }
    }
}

/**
 * Older status payloads expose only the server clock and remaining duration.
 * Together they still form an authoritative, bounded lease that Accessibility
 * can honor after the cached state becomes stale.
 */
internal fun effectivePassExpiryEpochSeconds(
    mode: String,
    explicitExpiryEpochSeconds: Long,
    serverNowEpochSeconds: Long,
    remainingSeconds: Int
): Long {
    if (explicitExpiryEpochSeconds > 0L) return explicitExpiryEpochSeconds
    if (mode != "open" || serverNowEpochSeconds <= 0L || remainingSeconds <= 0) return 0L

    val remaining = remainingSeconds.toLong()
    if (serverNowEpochSeconds > Long.MAX_VALUE - remaining) return 0L
    return serverNowEpochSeconds + remaining
}

/**
 * Some server revisions describe an active pass only inside `current_pass`.
 * Preserve the summarized status categories, but recover the authoritative
 * pass scope while the gate is confirmed open so an active global/category
 * pass cannot be turned into a local false block.
 */
internal fun effectiveOpenCategories(
    statusCategories: List<String>,
    mode: String,
    currentPassKind: String?,
    currentPassCategory: String?,
    currentPassCategories: List<String>
): List<String> {
    val effective = linkedSetOf<String>()
    statusCategories.mapTo(effective, String::trim)
    if (mode == "open") {
        listOf(currentPassKind, currentPassCategory)
            .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
            .forEach(effective::add)
        currentPassCategories.mapTo(effective, String::trim)
    }
    return effective.filter(String::isNotEmpty)
}
