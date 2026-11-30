package com.cherry.focusgate.core.storage

import android.content.Context
import org.json.JSONObject

object AuthStore {
    private const val PREFS = "focusgate_auth"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER_JSON = "user_json"
    private const val KEY_ENCRYPTED_TOKEN = "encrypted_token_v1"
    private const val KEY_ENCRYPTED_USER_JSON = "encrypted_user_json_v1"

    @Volatile
    private var initialized = false

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedUserJson: String? = null

    @Synchronized
    fun init(context: Context) {
        if (initialized) return

        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cipher = AndroidKeystoreStringCipher()
        cachedToken = decryptOrNull(prefs.getString(KEY_ENCRYPTED_TOKEN, null), cipher)
            ?: prefs.getString(KEY_TOKEN, null)
        cachedUserJson = decryptOrNull(prefs.getString(KEY_ENCRYPTED_USER_JSON, null), cipher)
            ?: prefs.getString(KEY_USER_JSON, null)
        migrateLegacySession(prefs, cipher)
        initialized = true
    }

    fun tokenOrNull(): String? {
        return cachedToken?.takeIf { it.isNotBlank() }
    }

    fun hasSession(context: Context): Boolean {
        init(context)
        return !cachedToken.isNullOrBlank()
    }

    @Synchronized
    fun saveSession(context: Context, token: String, user: JSONObject?) {
        val app = context.applicationContext
        cachedToken = token
        cachedUserJson = user?.toString()

        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cipher = AndroidKeystoreStringCipher()
        runCatching {
            prefs.edit()
                .putString(KEY_ENCRYPTED_TOKEN, cipher.encrypt(token))
                .putString(
                    KEY_ENCRYPTED_USER_JSON,
                    cachedUserJson?.let(cipher::encrypt)
                )
                .remove(KEY_TOKEN)
                .remove(KEY_USER_JSON)
                .apply()
        }.onFailure {
            // Compatibilidad de último recurso: no perder la sesión si el
            // proveedor Keystore del dispositivo falla temporalmente.
            prefs.edit()
                .remove(KEY_ENCRYPTED_TOKEN)
                .remove(KEY_ENCRYPTED_USER_JSON)
                .putString(KEY_TOKEN, token)
                .putString(KEY_USER_JSON, cachedUserJson)
                .apply()
        }

        initialized = true
    }

    @Synchronized
    fun clear(context: Context) {
        cachedToken = null
        cachedUserJson = null

        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()

        initialized = true
    }

    fun displayName(): String {
        val raw = cachedUserJson ?: return "FocusGate"
        return try {
            val user = JSONObject(raw)
            user.optString("display_name", "FocusGate")
        } catch (_: Exception) {
            "FocusGate"
        }
    }

    fun accountId(): String? = cachedIdentityValue("account_id")

    fun username(): String? = cachedIdentityValue("username")

    private fun cachedIdentityValue(key: String): String? {
        val raw = cachedUserJson ?: return null
        return runCatching { JSONObject(raw).optString(key).takeIf(String::isNotBlank) }.getOrNull()
    }

    fun role(): String {
        val raw = cachedUserJson ?: return "user"
        return try {
            JSONObject(raw).optString("role", "user")
        } catch (_: Exception) {
            "user"
        }
    }

    private fun decryptOrNull(value: String?, cipher: StringCipher): String? =
        value?.let { encrypted -> runCatching { cipher.decrypt(encrypted) }.getOrNull() }

    private fun migrateLegacySession(
        prefs: android.content.SharedPreferences,
        cipher: StringCipher
    ) {
        val token = prefs.getString(KEY_TOKEN, null) ?: return
        runCatching {
            prefs.edit()
                .putString(KEY_ENCRYPTED_TOKEN, cipher.encrypt(token))
                .putString(
                    KEY_ENCRYPTED_USER_JSON,
                    cachedUserJson?.let(cipher::encrypt)
                )
                .remove(KEY_TOKEN)
                .remove(KEY_USER_JSON)
                .apply()
        }
    }
}

interface SessionPersistence {
    fun hasSession(): Boolean
    fun saveSession(token: String, user: JSONObject?)
    fun updateUser(user: JSONObject?)
    fun clear()
}

class SharedPreferencesSessionPersistence(
    context: Context
) : SessionPersistence {
    private val appContext = context.applicationContext

    init {
        AuthStore.init(appContext)
    }

    override fun hasSession(): Boolean = AuthStore.hasSession(appContext)

    override fun saveSession(token: String, user: JSONObject?) {
        AuthStore.saveSession(appContext, token, user)
    }

    override fun updateUser(user: JSONObject?) {
        AuthStore.tokenOrNull()?.let { token ->
            AuthStore.saveSession(appContext, token, user)
        }
    }

    override fun clear() {
        AuthStore.clear(appContext)
    }
}
