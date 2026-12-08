package de.towermapbw

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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

    suspend fun register(username: String, email: String, password: String) =
        post("/api/v1/auth/register", JSONObject()
            .put("username", username)
            .put("email", email)
            .put("password", password))

    suspend fun verify(email: String, code: String): AccountSession {
        val reply = post("/api/v1/auth/verify", JSONObject().put("email", email).put("code", code))
        return reply.toSession()
    }

    suspend fun resendVerification(email: String) =
        post("/api/v1/auth/verification/resend", JSONObject().put("email", email))

    suspend fun login(identifier: String, password: String): AccountSession {
        val reply = post("/api/v1/auth/login", JSONObject()
            .put("usernameOrEmail", identifier)
            .put("password", password))
        return reply.toSession()
    }

    suspend fun requestPasswordReset(email: String) =
        post("/api/v1/auth/password-reset", JSONObject().put("email", email))

    suspend fun completePasswordReset(email: String, code: String, password: String) =
        post("/api/v1/auth/password-reset/complete", JSONObject()
            .put("email", email)
            .put("code", code)
            .put("newPassword", password))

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
                    throw IllegalStateException(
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
