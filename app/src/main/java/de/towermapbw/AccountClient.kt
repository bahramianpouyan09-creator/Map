package de.towermapbw

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

data class AccountSession(
    val serverUrl: String,
    val token: String,
    val username: String,
    val email: String,
    val isAdmin: Boolean = false
)

data class AppErrorReport(
    val category: String,
    val message: String,
    val clientVersion: String? = null
)

data class AdminAppError(
    val id: Long,
    val username: String?,
    val category: String,
    val message: String,
    val clientVersion: String?,
    val createdAt: Long
)

data class AdminDashboard(
    val checkedAt: Long,
    val totalAccounts: Long,
    val onlineUsers: Long,
    val recentErrors: List<AdminAppError>
)

object AccountConfig {
    const val SERVER_URL = "https://server-1-d1ab.onrender.com"
}

class AccountApi(serverUrl: String) {
    private val baseUrl = serverUrl.trim().trimEnd('/')
    private val client: OkHttpClient

    init {
        require(baseUrl.startsWith("https://")) { "Serveradresse muss mit https:// beginnen." }
        client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun register(username: String, email: String, password: String): AccountSession =
        post("/api/v1/auth/register", JSONObject()
            .put("username", username)
            .put("email", email)
            .put("password", password)).toSession()

    suspend fun login(identifier: String, password: String): AccountSession {
        val reply = post("/api/v1/auth/login", JSONObject()
            .put("usernameOrEmail", identifier)
            .put("password", password))
        return reply.toSession()
    }

    suspend fun updateUsername(token: String, username: String) =
        post("/api/v1/account/username", JSONObject().put("username", username), token)

    suspend fun changePassword(token: String, currentPassword: String, newPassword: String): AccountSession =
        post(
            "/api/v1/account/password",
            JSONObject()
                .put("currentPassword", currentPassword)
                .put("newPassword", newPassword),
            token
        ).toSession()

    suspend fun logout(token: String) {
        post("/api/v1/auth/logout", JSONObject(), token)
    }

    suspend fun getAccountBackup(token: String) = get("/api/v1/sync", token)

    suspend fun getSharedMap() = get("/api/v1/map")

    suspend fun saveAccountBackup(token: String, expectedRevision: Long, state: String) =
        post(
            "/api/v1/sync",
            JSONObject().put("expectedRevision", expectedRevision).put("state", state),
            token
        )

    suspend fun saveSharedMap(token: String, expectedRevision: Long, state: String) =
        post(
            "/api/v1/map",
            JSONObject().put("expectedRevision", expectedRevision).put("state", state),
            token
        )

    suspend fun sendHeartbeat(token: String) {
        post("/api/v1/telemetry/heartbeat", JSONObject(), token)
    }

    suspend fun reportAppError(token: String, error: AppErrorReport) =
        post(
            "/api/v1/telemetry/errors",
            JSONObject()
                .put("category", error.category)
                .put("message", error.message)
                .put("clientVersion", error.clientVersion),
            token
        )

    suspend fun getAdminDashboard(token: String): AdminDashboard =
        parseAdminDashboard(get("/api/v1/admin/dashboard", token))

    suspend fun hasAdminAccess(token: String): Boolean =
        try {
            get("/api/v1/admin/dashboard", token)
            true
        } catch (failure: AccountApiException) {
            if (failure.statusCode == 403) false else throw failure
        }

    private suspend fun post(path: String, payload: JSONObject, bearerToken: String? = null): JSONObject =
        request(path, payload, bearerToken)

    private suspend fun get(path: String, bearerToken: String? = null): JSONObject =
        request(path, null, bearerToken)

    private suspend fun request(path: String, payload: JSONObject?, bearerToken: String?): JSONObject =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val builder = Request.Builder().url(baseUrl + path)
            if (bearerToken != null) builder.header("Authorization", "Bearer $bearerToken")
            val request = if (payload == null) {
                builder.get().build()
            } else {
                builder.post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            }
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                val result = try {
                    JSONObject(text)
                } catch (_: JSONException) {
                    JSONObject()
                }
                if (!response.isSuccessful) {
                    throw AccountApiException(
                        response.code,
                        result.optString("error").ifBlank { "Serverfehler (${response.code})." }
                    )
                }
                result
            }
        }

    private fun JSONObject.toSession() = AccountSession(
        serverUrl = baseUrl,
        token = getString("token"),
        username = getString("username"),
        email = getString("email"),
        isAdmin = optBoolean("isAdmin")
    )

}

internal fun parseAdminDashboard(json: JSONObject): AdminDashboard {
    val errors = json.optJSONArray("recentErrors") ?: JSONArray()
    val recentErrors = buildList {
        for (index in 0 until errors.length()) {
            val error = errors.optJSONObject(index) ?: continue
            val username = error.optString("username").takeUnless { it.isBlank() || it == "null" }
            val clientVersion = error.optString("clientVersion").takeUnless { it.isBlank() || it == "null" }
            add(
                AdminAppError(
                    id = error.getLong("id"),
                    username = username,
                    category = error.getString("category"),
                    message = error.getString("message"),
                    clientVersion = clientVersion,
                    createdAt = error.getLong("createdAt")
                )
            )
        }
    }
    return AdminDashboard(
        checkedAt = json.getLong("checkedAt"),
        totalAccounts = json.getLong("totalAccounts"),
        onlineUsers = json.getLong("onlineUsers"),
        recentErrors = recentErrors
    )
}

class AppErrorQueue(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("app_diagnostics", Context.MODE_PRIVATE)
    private val lock = Any()

    fun add(error: AppErrorReport) = synchronized(lock) {
        val stored = readQueue()
        val updated = JSONArray()
        val firstIndex = (stored.length() - 24).coerceAtLeast(0)
        for (index in firstIndex until stored.length()) {
            updated.put(stored.getJSONObject(index))
        }
        updated.put(
            JSONObject()
                .put("category", error.category)
                .put("message", error.message.take(500))
                .put("clientVersion", error.clientVersion)
        )
        preferences.edit().putString("pending_errors", updated.toString()).apply()
    }

    fun peek(): AppErrorReport? = synchronized(lock) {
        val first = readQueue().optJSONObject(0) ?: return@synchronized null
        AppErrorReport(
            category = first.optString("category"),
            message = first.optString("message"),
            clientVersion = first.optString("clientVersion").takeUnless { it.isBlank() || it == "null" }
        )
    }

    fun removeFirst() = synchronized(lock) {
        val stored = readQueue()
        val updated = JSONArray()
        for (index in 1 until stored.length()) {
            updated.put(stored.getJSONObject(index))
        }
        preferences.edit().putString("pending_errors", updated.toString()).apply()
    }

    private fun readQueue(): JSONArray =
        try {
            JSONArray(preferences.getString("pending_errors", "[]"))
        } catch (error: JSONException) {
            android.util.Log.e("AppErrorQueue", "Stored app diagnostics are invalid.", error)
            throw IllegalStateException("Gespeicherte Fehlerberichte konnten nicht gelesen werden.", error)
        }
}

class AccountApiException(val statusCode: Int, message: String) : IllegalStateException(message)

class AccountSessionStore(context: Context) {
    private val preferences = context.getSharedPreferences("account_session", Context.MODE_PRIVATE)
    private val keyAlias = "sidequest-map-account-session"

    fun load(): AccountSession? {
        val encrypted = preferences.getString("session", null) ?: return null
        val bytes = Base64.decode(encrypted, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val ciphertext = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
        val data = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
        val serverUrl = data.getString("serverUrl").trimEnd('/')
        if (serverUrl != AccountConfig.SERVER_URL) {
            clear()
            return null
        }
        return AccountSession(
            serverUrl = serverUrl,
            token = data.getString("token"),
            username = data.getString("username"),
            email = data.getString("email"),
            isAdmin = data.optBoolean("isAdmin")
        )
    }

    fun save(session: AccountSession) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val plaintext = JSONObject()
            .put("serverUrl", session.serverUrl)
            .put("token", session.token)
            .put("username", session.username)
            .put("email", session.email)
            .put("isAdmin", session.isAdmin)
            .toString()
            .toByteArray(Charsets.UTF_8)
        val encrypted = cipher.iv + cipher.doFinal(plaintext)
        preferences.edit().putString("session", Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    fun clear() {
        preferences.edit().remove("session").apply()
    }

    private fun getKey(): java.security.Key {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(keyAlias, null)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
