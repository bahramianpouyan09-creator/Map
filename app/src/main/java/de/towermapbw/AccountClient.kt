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
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

data class AccountSession(
    val serverUrl: String,
    val certificatePin: String,
    val token: String,
    val username: String,
    val email: String
)

object AccountConfig {
    const val SERVER_URL = "https://192.168.178.24:9443"
    const val CERTIFICATE_SHA256 = "5EDA124E447005BD200D701CFE5A40AF4395FC42C0BE3A7FEF6CAC1DEA5359B8"
}

class AccountApi(serverUrl: String, certificatePin: String) {
    private val baseUrl = serverUrl.trim().trimEnd('/')
    private val expectedFingerprint = certificatePin.replace(":", "").replace(" ", "").uppercase()
    private val client: OkHttpClient

    init {
        require(baseUrl.startsWith("https://")) { "Serveradresse muss mit https:// beginnen." }
        require(expectedFingerprint.matches(Regex("[A-F0-9]{64}"))) { "Zertifikat-Fingerabdruck muss 64 Hex-Zeichen enthalten." }
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                throw java.security.cert.CertificateException("Client-Zertifikate werden nicht akzeptiert.")
            }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val certificate = chain?.firstOrNull()
                    ?: throw java.security.cert.CertificateException("Server hat kein Zertifikat gesendet.")
                certificate.checkValidity()
                val actual = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
                    .joinToString("") { "%02X".format(it) }
                if (!MessageDigest.isEqual(actual.toByteArray(), expectedFingerprint.toByteArray())) {
                    throw java.security.cert.CertificateException("Zertifikat-Fingerabdruck stimmt nicht überein.")
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustManager), SecureRandom())
        }
        client = OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustManager)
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

    suspend fun saveAccountBackup(token: String, expectedRevision: Long, state: String) =
        post(
            "/api/v1/sync",
            JSONObject().put("expectedRevision", expectedRevision).put("state", state),
            token
        )

    private suspend fun post(path: String, payload: JSONObject, bearerToken: String? = null): JSONObject =
        request(path, payload, bearerToken)

    private suspend fun get(path: String, bearerToken: String): JSONObject =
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
        certificatePin = expectedFingerprint,
        token = getString("token"),
        username = getString("username"),
        email = getString("email")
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
        return AccountSession(
            serverUrl = data.getString("serverUrl"),
            certificatePin = data.getString("certificatePin"),
            token = data.getString("token"),
            username = data.getString("username"),
            email = data.getString("email")
        )
    }

    fun save(session: AccountSession) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val plaintext = JSONObject()
            .put("serverUrl", session.serverUrl)
            .put("certificatePin", session.certificatePin)
            .put("token", session.token)
            .put("username", session.username)
            .put("email", session.email)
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
