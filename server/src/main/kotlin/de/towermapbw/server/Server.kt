package de.towermapbw.server

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.applicationEngineEnvironment
import io.ktor.server.engine.embeddedServer
import io.ktor.server.engine.sslConnector
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import jakarta.mail.Authenticator
import jakarta.mail.Message
import jakarta.mail.MessagingException
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.mindrot.jbcrypt.BCrypt
import java.io.FileInputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.sql.DriverManager
import java.time.Instant
import java.util.Base64
import java.util.Enumeration
import java.util.Properties
import java.util.UUID

private const val SERVER_PORT = 9443
private const val SESSION_DAYS = 30L
private const val CODE_MINUTES = 15L

@Serializable
private data class RegisterRequest(val username: String, val email: String, val password: String)

@Serializable
private data class VerifyRequest(val email: String, val code: String)

@Serializable
private data class LoginRequest(val usernameOrEmail: String, val password: String)

@Serializable
private data class ResetRequest(val email: String)

@Serializable
private data class CompleteResetRequest(val email: String, val code: String, val newPassword: String)

@Serializable
private data class ChangeUsernameRequest(val username: String)

@Serializable
private data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
private data class SessionResponse(val token: String, val username: String, val email: String)

@Serializable
private data class ProfileResponse(val username: String, val email: String)

@Serializable
private data class MessageResponse(val message: String)

@Serializable
private data class ErrorResponse(val error: String)

@Serializable
private data class SyncStateResponse(val revision: Long, val state: String? = null)

@Serializable
private data class SaveStateRequest(val expectedRevision: Long, val state: String)

private data class UserRecord(val id: Long, val username: String, val email: String, val passwordHash: String, val verified: Boolean)

private class SidequestServer(private val dataDir: Path, private val config: Properties) {
    private val database = dataDir.resolve("sidequest-users.sqlite3")
    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true }
    private val codeSecret = config.getProperty("auth.codeSecret")
        ?: UUID.randomUUID().toString().also { config.setProperty("auth.codeSecret", it); saveConfig() }

    init {
        Class.forName("org.sqlite.JDBC")
        Files.createDirectories(dataDir)
        Files.createDirectories(dataDir.resolve("photos"))
        connect().use { connection ->
            connection.createStatement().use { statement ->
                statement.execute("PRAGMA journal_mode=WAL")
                statement.execute("PRAGMA foreign_keys=ON")
                statement.execute(
                    """CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL COLLATE NOCASE UNIQUE,
                        email TEXT NOT NULL COLLATE NOCASE UNIQUE,
                        passwordHash TEXT NOT NULL,
                        verified INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )"""
                )
                statement.execute(
                    """CREATE TABLE IF NOT EXISTS email_codes (
                        userId INTEGER NOT NULL,
                        purpose TEXT NOT NULL,
                        codeHash TEXT NOT NULL,
                        expiresAt INTEGER NOT NULL,
                        attempts INTEGER NOT NULL DEFAULT 0,
                        lastSentAt INTEGER NOT NULL,
                        PRIMARY KEY(userId, purpose),
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )"""
                )
                statement.execute(
                    """CREATE TABLE IF NOT EXISTS sessions (
                        tokenHash TEXT PRIMARY KEY,
                        userId INTEGER NOT NULL,
                        expiresAt INTEGER NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )"""
                )
                statement.execute(
                    """CREATE TABLE IF NOT EXISTS auth_attempts (
                        address TEXT NOT NULL,
                        attemptedAt INTEGER NOT NULL
                    )"""
                )
                statement.execute(
                    """CREATE TABLE IF NOT EXISTS user_state (
                        userId INTEGER PRIMARY KEY,
                        revision INTEGER NOT NULL,
                        state TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(userId) REFERENCES users(id) ON DELETE CASCADE
                    )"""
                )
            }
        }
        connect().use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT id, username, email FROM users").use { rows ->
                    while (rows.next()) {
                        writeAccountMetadata(rows.getLong("id"), rows.getString("username"), rows.getString("email"))
                    }
                }
            }
        }
    }

    fun applicationModule(): Application.() -> Unit = {
        install(ContentNegotiation) { json(json) }
        routing {
            get("/health") { call.respond(MessageResponse("Sidequest map server is running")) }
            route("/api/v1/auth") {
                post("/register") {
                    if (!allowAttempt(call)) return@post
                    val body = call.receive<RegisterRequest>()
                    val username = body.username.trim()
                    val email = body.email.trim().lowercase()
                    val invalid = validateRegistration(username, email, body.password)
                    if (invalid != null) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse(invalid))
                        return@post
                    }
                    val emailConfigurationError = emailConfigurationError()
                    if (emailConfigurationError != null) {
                        call.respond(HttpStatusCode.ServiceUnavailable, ErrorResponse(emailConfigurationError))
                        return@post
                    }
                    try {
                        val userId = createUser(username, email, body.password)
                        try {
                            sendCode(userId, email, "verify")
                        } catch (error: MessagingException) {
                            deleteUnverifiedUser(userId)
                            call.respondEmailDeliveryFailure(error)
                            return@post
                        }
                        call.respond(HttpStatusCode.Accepted, MessageResponse("A verification code was sent to your email address."))
                    } catch (error: java.sql.SQLException) {
                        if (error.message.orEmpty().contains("UNIQUE", ignoreCase = true)) {
                            val existingUser = findUser(username) ?: findUserByEmail(email)
                            if (
                                existingUser != null &&
                                existingUser.username.equals(username, ignoreCase = true) &&
                                existingUser.email.equals(email, ignoreCase = true) &&
                                !existingUser.verified
                            ) {
                                try {
                                    sendCode(existingUser.id, email, "verify")
                                } catch (mailError: MessagingException) {
                                    call.respondEmailDeliveryFailure(mailError)
                                    return@post
                                }
                                call.respond(
                                    HttpStatusCode.Accepted,
                                    MessageResponse("A verification code was sent to your email address.")
                                )
                            } else {
                                call.respond(HttpStatusCode.Conflict, ErrorResponse("Username or email is already in use."))
                            }
                        } else {
                            throw error
                        }
                    }
                }

                post("/verify") {
                    if (!allowAttempt(call)) return@post
                    val body = call.receive<VerifyRequest>()
                    val user = findUserByEmail(body.email.trim()) ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid or expired verification code."))
                    if (!consumeCode(user.id, "verify", body.code)) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid or expired verification code."))
                        return@post
                    }
                    markVerified(user.id)
                    call.respond(HttpStatusCode.OK, createSession(user))
                }

                post("/verification/resend") {
                    if (!allowAttempt(call)) return@post
                    val body = call.receive<ResetRequest>()
                    val user = findUserByEmail(body.email.trim())
                    if (user != null && !user.verified) sendCode(user.id, user.email, "verify")
                    call.respond(HttpStatusCode.Accepted, MessageResponse("If the account needs verification, a code was sent."))
                }

                post("/login") {
                    if (!allowAttempt(call)) return@post
                    val body = call.receive<LoginRequest>()
                    val user = findUser(body.usernameOrEmail.trim())
                    if (user == null || !BCrypt.checkpw(body.password, user.passwordHash)) {
                        call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Incorrect username/email or password."))
                        return@post
                    }
                    if (!user.verified) {
                        call.respond(HttpStatusCode.Forbidden, ErrorResponse("Verify your email address before signing in."))
                        return@post
                    }
                    call.respond(HttpStatusCode.OK, createSession(user))
                }

                post("/password-reset") {
                    if (!allowAttempt(call)) return@post
                    val body = call.receive<ResetRequest>()
                    val user = findUserByEmail(body.email.trim())
                    if (user != null && user.verified) sendCode(user.id, user.email, "reset")
                    call.respond(HttpStatusCode.Accepted, MessageResponse("If the account exists, a reset code was sent."))
                }

                post("/password-reset/complete") {
                    if (!allowAttempt(call)) return@post
                    val body = call.receive<CompleteResetRequest>()
                    if (body.newPassword.length < 12) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse("Password must contain at least 12 characters."))
                        return@post
                    }
                    val user = findUserByEmail(body.email.trim())
                    if (user == null || !consumeCode(user.id, "reset", body.code)) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid or expired reset code."))
                        return@post
                    }
                    updatePassword(user.id, body.newPassword)
                    revokeSessions(user.id)
                    call.respond(HttpStatusCode.OK, MessageResponse("Password updated. Sign in again."))
                }

                post("/logout") {
                    val token = bearerToken(call)
                    if (token != null) revokeSession(token)
                    call.respond(HttpStatusCode.OK, MessageResponse("Signed out."))
                }
            }

            route("/api/v1/account") {
                post("/username") {
                    if (!allowAttempt(call)) return@post
                    val user = authenticatedUser(call) ?: return@post
                    val username = call.receive<ChangeUsernameRequest>().username.trim()
                    val invalid = validateUsername(username)
                    if (invalid != null) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse(invalid))
                        return@post
                    }
                    try {
                        updateUsername(user.id, username)
                    } catch (error: java.sql.SQLException) {
                        if (error.message.orEmpty().contains("UNIQUE", ignoreCase = true)) {
                            call.respond(HttpStatusCode.Conflict, ErrorResponse("Username is already in use."))
                            return@post
                        }
                        throw error
                    }
                    val updatedUser = findUserById(user.id)
                        ?: error("Account was not found after its username was updated.")
                    writeAccountMetadata(updatedUser.id, updatedUser.username, updatedUser.email)
                    call.respond(HttpStatusCode.OK, ProfileResponse(updatedUser.username, updatedUser.email))
                }

                post("/password") {
                    if (!allowAttempt(call)) return@post
                    val user = authenticatedUser(call) ?: return@post
                    val body = call.receive<ChangePasswordRequest>()
                    val invalid = validatePassword(body.newPassword)
                    if (invalid != null) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse(invalid))
                        return@post
                    }
                    if (!BCrypt.checkpw(body.currentPassword, user.passwordHash)) {
                        call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Current password is incorrect."))
                        return@post
                    }
                    if (body.currentPassword == body.newPassword) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse("Choose a different new password."))
                        return@post
                    }
                    updatePassword(user.id, body.newPassword)
                    revokeSessions(user.id)
                    val updatedUser = findUserById(user.id)
                        ?: error("Account was not found after its password was updated.")
                    call.respond(HttpStatusCode.OK, createSession(updatedUser))
                }
            }

            route("/api/v1/sync") {
                get {
                    val user = authenticatedUser(call) ?: return@get
                    call.respond(loadState(user.id))
                }
                post {
                    val user = authenticatedUser(call) ?: return@post
                    val body = call.receive<SaveStateRequest>()
                    if (body.state.length > 50_000_000) {
                        call.respond(HttpStatusCode.PayloadTooLarge, ErrorResponse("Sync data is too large."))
                        return@post
                    }
                    try {
                        json.parseToJsonElement(body.state)
                    } catch (_: IllegalArgumentException) {
                        call.respond(HttpStatusCode.BadRequest, ErrorResponse("Sync data is not valid JSON."))
                        return@post
                    }
                    val newRevision = saveState(user.id, body.expectedRevision, body.state)
                    if (newRevision == null) {
                        call.respond(HttpStatusCode.Conflict, loadState(user.id))
                    } else {
                        call.respond(HttpStatusCode.OK, SyncStateResponse(newRevision, body.state))
                    }
                }
            }
        }
    }

    private fun validateRegistration(username: String, email: String, password: String): String? {
        validateUsername(username)?.let { return it }
        if (email.length > 254 || !email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) return "Enter a valid email address."
        return validatePassword(password)
    }

    private fun validateUsername(username: String): String? =
        if (username.matches(Regex("[A-Za-z0-9._-]{3,32}"))) null
        else "Username must be 3–32 letters, numbers, dots, underscores or hyphens."

    private fun validatePassword(password: String): String? =
        if (password.length in 12..128) null else "Password must contain 12–128 characters."

    private fun emailConfigurationError(): String? {
        if (config.getProperty("smtp.host").orEmpty().isBlank() ||
            config.getProperty("smtp.from").orEmpty().isBlank()
        ) {
            return "Email verification is not configured. Set smtp.host and smtp.from in server.properties."
        }
        val port = config.getProperty("smtp.port", "587").toIntOrNull()
        if (port == null || port !in 1..65535) {
            return "The SMTP port is invalid. Set smtp.port to a value between 1 and 65535."
        }
        return null
    }

    private fun createUser(username: String, email: String, password: String): Long =
        connect().use { connection ->
            connection.prepareStatement(
                "INSERT INTO users(username,email,passwordHash,createdAt) VALUES(?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS
            ).use { statement ->
                statement.setString(1, username)
                statement.setString(2, email)
                statement.setString(3, BCrypt.hashpw(password, BCrypt.gensalt(12)))
                statement.setLong(4, now())
                statement.executeUpdate()
                statement.generatedKeys.use { keys ->
                    check(keys.next()) { "Could not create account." }
                    keys.getLong(1)
                }
            }
        }

    private fun deleteUnverifiedUser(userId: Long) {
        connect().use { connection ->
            connection.prepareStatement("DELETE FROM users WHERE id=? AND verified=0").use { statement ->
                statement.setLong(1, userId)
                statement.executeUpdate()
            }
        }
    }

    private fun findUser(identifier: String): UserRecord? =
        connect().use { connection ->
            connection.prepareStatement(
                "SELECT id, username, email, passwordHash, verified FROM users WHERE username = ? COLLATE NOCASE OR email = ? COLLATE NOCASE LIMIT 1"
            ).use { statement ->
                statement.setString(1, identifier)
                statement.setString(2, identifier)
                statement.executeQuery().use { row ->
                    if (row.next()) UserRecord(row.getLong(1), row.getString(2), row.getString(3), row.getString(4), row.getInt(5) == 1) else null
                }
            }
        }

    private fun findUserByEmail(email: String): UserRecord? =
        connect().use { connection ->
            connection.prepareStatement(
                "SELECT id, username, email, passwordHash, verified FROM users WHERE email = ? COLLATE NOCASE LIMIT 1"
            ).use { statement ->
                statement.setString(1, email)
                statement.executeQuery().use { row ->
                    if (row.next()) UserRecord(row.getLong(1), row.getString(2), row.getString(3), row.getString(4), row.getInt(5) == 1) else null
                }
            }
        }

    private fun sendCode(userId: Long, email: String, purpose: String) {
        val code = "%06d".format(random.nextInt(1_000_000))
        val created = now()
        connect().use { connection ->
            connection.prepareStatement(
                """INSERT INTO email_codes(userId,purpose,codeHash,expiresAt,attempts,lastSentAt)
                   VALUES(?,?,?,?,0,?)
                   ON CONFLICT(userId,purpose) DO UPDATE SET codeHash=excluded.codeHash,
                   expiresAt=excluded.expiresAt,attempts=0,lastSentAt=excluded.lastSentAt"""
            ).use { statement ->
                statement.setLong(1, userId)
                statement.setString(2, purpose)
                statement.setString(3, hashCode(email, purpose, code))
                statement.setLong(4, created + CODE_MINUTES * 60_000)
                statement.setLong(5, created)
                statement.executeUpdate()
            }
        }
        sendEmail(email, if (purpose == "verify") "Verify your Sidequest map account" else "Reset your Sidequest map password", "Your code is $code. It expires in $CODE_MINUTES minutes.")
    }

    private fun consumeCode(userId: Long, purpose: String, code: String): Boolean =
        connect().use { connection ->
            connection.autoCommit = false
            try {
                val actual = connection.prepareStatement(
                    "SELECT codeHash,expiresAt,attempts FROM email_codes WHERE userId=? AND purpose=?"
                ).use { statement ->
                    statement.setLong(1, userId)
                    statement.setString(2, purpose)
                    statement.executeQuery().use { row ->
                        if (row.next()) Triple(row.getString(1), row.getLong(2), row.getInt(3)) else null
                    }
                }
                if (actual == null || actual.second < now() || actual.third >= 5 ||
                    !MessageDigest.isEqual(actual.first.toByteArray(), hashCode(findUserById(userId)?.email.orEmpty(), purpose, code).toByteArray())
                ) {
                    connection.prepareStatement("UPDATE email_codes SET attempts=attempts+1 WHERE userId=? AND purpose=?").use {
                        it.setLong(1, userId)
                        it.setString(2, purpose)
                        it.executeUpdate()
                    }
                    connection.commit()
                    false
                } else {
                    connection.prepareStatement("DELETE FROM email_codes WHERE userId=? AND purpose=?").use {
                        it.setLong(1, userId)
                        it.setString(2, purpose)
                        it.executeUpdate()
                    }
                    connection.commit()
                    true
                }
            } catch (error: Throwable) {
                connection.rollback()
                throw error
            } finally {
                connection.autoCommit = true
            }
        }

    private fun findUserById(userId: Long): UserRecord? =
        connect().use { connection ->
            connection.prepareStatement("SELECT id,username,email,passwordHash,verified FROM users WHERE id=?").use { statement ->
                statement.setLong(1, userId)
                statement.executeQuery().use { row ->
                    if (row.next()) UserRecord(row.getLong(1), row.getString(2), row.getString(3), row.getString(4), row.getInt(5) == 1) else null
                }
            }
        }

    private fun markVerified(userId: Long) {
        connect().use { connection ->
            connection.prepareStatement("UPDATE users SET verified=1 WHERE id=?").use {
                it.setLong(1, userId)
                it.executeUpdate()
            }
        }
    }

    private fun createSession(user: UserRecord): SessionResponse {
        writeAccountMetadata(user.id, user.username, user.email)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
        connect().use { connection ->
            connection.prepareStatement("INSERT INTO sessions(tokenHash,userId,expiresAt) VALUES(?,?,?)").use {
                it.setString(1, sha256(token))
                it.setLong(2, user.id)
                it.setLong(3, now() + SESSION_DAYS * 24 * 60 * 60_000)
                it.executeUpdate()
            }
        }
        return SessionResponse(token, user.username, user.email)
    }

    private fun saveState(userId: Long, expectedRevision: Long, state: String): Long? {
        val revision = connect().use { connection ->
            connection.autoCommit = false
            try {
                val currentRevision = connection.prepareStatement("SELECT revision FROM user_state WHERE userId=?").use {
                    it.setLong(1, userId)
                    it.executeQuery().use { row -> if (row.next()) row.getLong(1) else 0L }
                }
                if (currentRevision != expectedRevision) {
                    connection.rollback()
                    return null
                }
                val revision = currentRevision + 1
                connection.prepareStatement(
                    """INSERT INTO user_state(userId,revision,state,updatedAt) VALUES(?,?,?,?)
                       ON CONFLICT(userId) DO UPDATE SET revision=excluded.revision,state=excluded.state,updatedAt=excluded.updatedAt"""
                ).use {
                    it.setLong(1, userId)
                    it.setLong(2, revision)
                    it.setString(3, state)
                    it.setLong(4, now())
                    it.executeUpdate()
                }
                connection.commit()
                revision
            } catch (error: Throwable) {
                connection.rollback()
                throw error
            } finally {
                connection.autoCommit = true
            }
        }
        val user = findUserById(userId) ?: error("Account was not found while saving its backup.")
        writeAccountMetadata(user.id, user.username, user.email)
        writeBackup(user, revision, state)
        return revision
    }

    private fun writeAccountMetadata(userId: Long, username: String, email: String) {
        val content = buildJsonObject {
            put("format", JsonPrimitive("sidequest-account-v1"))
            put("user_id", JsonPrimitive(userId))
            put("username", JsonPrimitive(username))
            put("email", JsonPrimitive(email))
        }
        writeUserFile(userId, "account.json", content.toString())
    }

    private fun writeBackup(user: UserRecord, revision: Long, state: String) {
        val content = buildJsonObject {
            put("format", JsonPrimitive("sidequest-account-backup-v1"))
            put("revision", JsonPrimitive(revision))
            put("saved_at", JsonPrimitive(Instant.ofEpochMilli(now()).toString()))
            put(
                "account",
                buildJsonObject {
                    put("username", JsonPrimitive(user.username))
                    put("email", JsonPrimitive(user.email))
                }
            )
            put("data", json.parseToJsonElement(state))
        }
        writeUserFile(user.id, "backup.json", content.toString())
    }

    private fun writeUserFile(userId: Long, fileName: String, content: String) {
        val userDirectory = dataDir.resolve("users").resolve(userId.toString())
        Files.createDirectories(userDirectory)
        val target = userDirectory.resolve(fileName)
        val temporary = userDirectory.resolve("$fileName.tmp")
        try {
            Files.writeString(temporary, content, StandardCharsets.UTF_8)
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun loadState(userId: Long): SyncStateResponse =
        connect().use { connection ->
            connection.prepareStatement("SELECT revision,state FROM user_state WHERE userId=?").use {
                it.setLong(1, userId)
                it.executeQuery().use { row ->
                    if (row.next()) SyncStateResponse(row.getLong(1), row.getString(2)) else SyncStateResponse(0, null)
                }
            }
        }

    private fun updatePassword(userId: Long, password: String) {
        connect().use { connection ->
            connection.prepareStatement("UPDATE users SET passwordHash=? WHERE id=?").use {
                it.setString(1, BCrypt.hashpw(password, BCrypt.gensalt(12)))
                it.setLong(2, userId)
                it.executeUpdate()
            }
        }
    }

    private fun updateUsername(userId: Long, username: String) {
        connect().use { connection ->
            connection.prepareStatement("UPDATE users SET username=? WHERE id=?").use {
                it.setString(1, username)
                it.setLong(2, userId)
                it.executeUpdate()
            }
        }
    }

    private fun revokeSessions(userId: Long) {
        connect().use { connection ->
            connection.prepareStatement("DELETE FROM sessions WHERE userId=?").use {
                it.setLong(1, userId)
                it.executeUpdate()
            }
        }
    }

    private fun revokeSession(token: String) {
        connect().use { connection ->
            connection.prepareStatement("DELETE FROM sessions WHERE tokenHash=?").use {
                it.setString(1, sha256(token))
                it.executeUpdate()
            }
        }
    }

    private suspend fun authenticatedUser(call: ApplicationCall): UserRecord? {
        val token = bearerToken(call)
        if (token == null) {
            call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Sign in required."))
            return null
        }
        val user = connect().use { connection ->
            connection.prepareStatement(
                """SELECT users.id,users.username,users.email,users.passwordHash,users.verified
                   FROM sessions JOIN users ON sessions.userId=users.id
                   WHERE sessions.tokenHash=? AND sessions.expiresAt>? AND users.verified=1"""
            ).use {
                it.setString(1, sha256(token))
                it.setLong(2, now())
                it.executeQuery().use { row ->
                    if (row.next()) UserRecord(row.getLong(1), row.getString(2), row.getString(3), row.getString(4), true) else null
                }
            }
        }
        if (user == null) call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Session expired. Sign in again."))
        return user
    }

    private fun bearerToken(call: ApplicationCall): String? =
        call.request.headers["Authorization"]?.takeIf { it.startsWith("Bearer ", true) }?.substringAfter(' ')?.takeIf(String::isNotBlank)

    private suspend fun allowAttempt(call: ApplicationCall): Boolean {
        val address = call.request.local.remoteHost.take(80)
        val current = now()
        val allowed = connect().use { connection ->
            connection.prepareStatement("DELETE FROM auth_attempts WHERE attemptedAt<?").use {
                it.setLong(1, current - 10 * 60_000L)
                it.executeUpdate()
            }
            val attempts = connection.prepareStatement("SELECT COUNT(*) FROM auth_attempts WHERE address=?").use {
                it.setString(1, address)
                it.executeQuery().use { row -> row.next(); row.getInt(1) }
            }
            if (attempts >= 20) false else {
                connection.prepareStatement("INSERT INTO auth_attempts(address,attemptedAt) VALUES(?,?)").use {
                    it.setString(1, address)
                    it.setLong(2, current)
                    it.executeUpdate()
                }
                true
            }
        }
        if (!allowed) {
            call.respond(HttpStatusCode.TooManyRequests, ErrorResponse("Too many attempts. Try again later."))
        }
        return allowed
    }

    private fun sendEmail(recipient: String, subject: String, text: String) {
        val host = config.getProperty("smtp.host").orEmpty().trim()
        val from = config.getProperty("smtp.from").orEmpty().trim()
        check(host.isNotBlank() && from.isNotBlank()) {
            "Configure smtp.host and smtp.from in server.properties before creating accounts."
        }
        val port = config.getProperty("smtp.port", "587").toInt()
        val username = config.getProperty("smtp.username").orEmpty()
        val password = config.getProperty("smtp.password").orEmpty()
        val properties = Properties().apply {
            setProperty("mail.smtp.host", host)
            setProperty("mail.smtp.port", port.toString())
            setProperty("mail.smtp.auth", (username.isNotBlank()).toString())
            setProperty("mail.smtp.starttls.enable", "true")
            setProperty("mail.smtp.starttls.required", "true")
            setProperty("mail.smtp.connectiontimeout", "10000")
            setProperty("mail.smtp.timeout", "10000")
            setProperty("mail.smtp.writetimeout", "10000")
        }
        val session = Session.getInstance(properties, if (username.isBlank()) null else object : Authenticator() {
            override fun getPasswordAuthentication() = PasswordAuthentication(username, password)
        })
        val message = MimeMessage(session).apply {
            setFrom(InternetAddress(from))
            setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient, false))
            setSubject(subject, StandardCharsets.UTF_8.name())
            setText(text, StandardCharsets.UTF_8.name())
        }
        Transport.send(message)
    }

    private fun hashCode(email: String, purpose: String, code: String): String =
        sha256("$codeSecret:$email:$purpose:$code")

    private fun saveConfig() {
        Files.newOutputStream(dataDir.resolve("server.properties")).use { config.store(it, "Sidequest map local server configuration") }
    }

    private fun connect(): Connection =
        DriverManager.getConnection("jdbc:sqlite:${database.toAbsolutePath()}").also {
            it.createStatement().use { statement -> statement.execute("PRAGMA busy_timeout=10000") }
        }

    private fun now(): Long = Instant.now().toEpochMilli()
}

fun main() {
    val dataDir = Path.of(
        System.getenv("SIDEQUEST_DATA_DIR")
            ?: Path.of(System.getProperty("user.home"), "Desktop", "server von sidequest map").toString()
    ).toAbsolutePath().normalize()
    Files.createDirectories(dataDir)
    val configPath = dataDir.resolve("server.properties")
    val config = Properties()
    if (Files.exists(configPath)) FileInputStream(configPath.toFile()).use(config::load)
    else {
        config.setProperty("smtp.host", "")
        config.setProperty("smtp.port", "587")
        config.setProperty("smtp.username", "")
        config.setProperty("smtp.password", "")
        config.setProperty("smtp.from", "")
        config.setProperty("tls.keystore", dataDir.resolve("server.p12").toString())
        config.setProperty("tls.password", "")
        Files.newOutputStream(configPath).use { config.store(it, "Fill SMTP settings. Never commit this file.") }
    }

    val keyStorePath = Path.of(config.getProperty("tls.keystore", dataDir.resolve("server.p12").toString()))
    val keyStorePassword = config.getProperty("tls.password").orEmpty()
    check(Files.exists(keyStorePath) && keyStorePassword.isNotBlank()) {
        "TLS certificate is missing. Run the server setup script first."
    }
    val keyStore = KeyStore.getInstance("PKCS12")
    FileInputStream(keyStorePath.toFile()).use { keyStore.load(it, keyStorePassword.toCharArray()) }
    val certificate = keyStore.getCertificate("sidequest-map")
        ?: error("The TLS keystore must contain the 'sidequest-map' certificate.")
    val fingerprint = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
        .joinToString(":") { "%02X".format(it) }
    val localAddress = findPrivateAddress()
    val port = config.getProperty("server.port", SERVER_PORT.toString()).toInt()
    println("Sidequest map server: https://$localAddress:$port")
    println("Certificate SHA-256: $fingerprint")
    println("User data folder: $dataDir")

    val server = SidequestServer(dataDir, config)
    val environment = applicationEngineEnvironment {
        sslConnector(
            keyStore = keyStore,
            keyAlias = "sidequest-map",
            keyStorePassword = { keyStorePassword.toCharArray() },
            privateKeyPassword = { keyStorePassword.toCharArray() }
        ) {
            host = localAddress
            this.port = port
        }
        module(server.applicationModule())
    }
    embeddedServer(Netty, environment = environment).start(wait = true)
}

private suspend fun ApplicationCall.respondEmailDeliveryFailure(error: MessagingException) {
    application.environment.log.error("Could not send the account verification email.", error)
    respond(
        HttpStatusCode.ServiceUnavailable,
        ErrorResponse("The verification email could not be sent. Check the server SMTP settings and try again.")
    )
}

private fun findPrivateAddress(): String {
    val interfaces = NetworkInterface.getNetworkInterfaces() ?: error("No active network interface was found.")
    return interfaces.asSequence()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.asSequence() }
        .filterIsInstance<Inet4Address>()
        .filter { it.isSiteLocalAddress && !it.isLoopbackAddress }
        .firstOrNull()?.hostAddress
        ?: error("No private IPv4 address was found. Connect the laptop to your Wi-Fi.")
}

private fun sha256(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray(StandardCharsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
