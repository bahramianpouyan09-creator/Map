package de.towermapbw

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException
import java.security.GeneralSecurityException

private enum class AccountMode { LOGIN, REGISTER, VERIFY, RESET, RESET_COMPLETE }

@Composable
fun AccountScreen(
    onAuthenticated: (AccountSession) -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AccountMode.LOGIN) }
    var identifier by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val api = remember { AccountApi(AccountConfig.SERVER_URL, AccountConfig.CERTIFICATE_SHA256) }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            when (mode) {
                AccountMode.LOGIN -> "Anmelden"
                AccountMode.REGISTER -> "Konto erstellen"
                AccountMode.VERIFY -> "E-Mail bestätigen"
                AccountMode.RESET -> "Passwort zurücksetzen"
                AccountMode.RESET_COMPLETE -> "Neues Passwort"
            },
            style = MaterialTheme.typography.headlineSmall
        )
        if (mode == AccountMode.LOGIN || mode == AccountMode.REGISTER) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(mode == AccountMode.LOGIN, { mode = AccountMode.LOGIN; error = ""; message = "" }, label = { Text("Login") })
                FilterChip(mode == AccountMode.REGISTER, { mode = AccountMode.REGISTER; error = ""; message = "" }, label = { Text("Registrieren") })
            }
        }
        if (mode == AccountMode.LOGIN || mode == AccountMode.REGISTER) {
            Text("Heimserver verbunden", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        when (mode) {
            AccountMode.LOGIN -> {
                OutlinedTextField(identifier, { identifier = it }, Modifier.fillMaxWidth(), label = { Text("Benutzername oder E-Mail") }, singleLine = true)
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Passwort") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
            AccountMode.REGISTER -> {
                OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("Benutzername") }, singleLine = true)
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-Mail") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Passwort (mindestens 12 Zeichen)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
            AccountMode.VERIFY -> {
                OutlinedTextField(code, { code = it }, Modifier.fillMaxWidth(), label = { Text("Bestätigungscode") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                TextButton(enabled = !busy, onClick = {
                    val client = api
                    busy = true
                    scope.launch {
                        try {
                            message = client.resendVerification(email).optString("message")
                        } catch (failure: IOException) {
                            error = failure.message ?: "Code konnte nicht angefordert werden."
                        } catch (failure: IllegalStateException) {
                            error = failure.message ?: "Code konnte nicht angefordert werden."
                        } catch (failure: IllegalArgumentException) {
                            error = failure.message ?: "Code konnte nicht angefordert werden."
                        } catch (failure: GeneralSecurityException) {
                            error = failure.message ?: "TLS-Prüfung fehlgeschlagen."
                        } catch (failure: JSONException) {
                            error = failure.message ?: "Serverantwort ist ungültig."
                        }
                        busy = false
                    }
                }) { Text("Code erneut senden") }
            }
            AccountMode.RESET -> {
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-Mail") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            }
            AccountMode.RESET_COMPLETE -> {
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-Mail") }, singleLine = true)
                OutlinedTextField(code, { code = it }, Modifier.fillMaxWidth(), label = { Text("Reset-Code") }, singleLine = true)
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Neues Passwort (mindestens 12 Zeichen)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
        }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Button(enabled = !busy, onClick = {
            val client = api
            error = ""
            message = ""
            busy = true
            scope.launch {
                try {
                    when (mode) {
                        AccountMode.LOGIN -> onAuthenticated(client.login(identifier, password))
                        AccountMode.REGISTER -> {
                            val result = client.register(username, email, password)
                            message = result.optString("message")
                            mode = AccountMode.VERIFY
                        }
                        AccountMode.VERIFY -> onAuthenticated(client.verify(email, code))
                        AccountMode.RESET -> {
                            val result = client.requestPasswordReset(email)
                            message = result.optString("message")
                            mode = AccountMode.RESET_COMPLETE
                        }
                        AccountMode.RESET_COMPLETE -> {
                            val result = client.completePasswordReset(email, code, password)
                            message = result.optString("message")
                            mode = AccountMode.LOGIN
                        }
                    }
                } catch (failure: IOException) {
                    error = failure.message ?: "Keine Verbindung zum Server."
                } catch (failure: IllegalStateException) {
                    error = failure.message ?: "Anfrage fehlgeschlagen."
                } catch (failure: IllegalArgumentException) {
                    error = failure.message ?: "Anfrage ist ungültig."
                } catch (failure: GeneralSecurityException) {
                    error = failure.message ?: "Sitzung konnte nicht sicher gespeichert werden."
                } catch (failure: JSONException) {
                    error = failure.message ?: "Anfrage fehlgeschlagen."
                } finally {
                    busy = false
                }
            }
        }) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(
                when (mode) {
                    AccountMode.LOGIN -> "Anmelden"
                    AccountMode.REGISTER -> "Registrieren und Code senden"
                    AccountMode.VERIFY -> "Bestätigen"
                    AccountMode.RESET -> "Reset-Code senden"
                    AccountMode.RESET_COMPLETE -> "Passwort ändern"
                }
            )
        }
        if (mode == AccountMode.LOGIN) TextButton(onClick = { mode = AccountMode.RESET; error = ""; message = "" }) { Text("Passwort vergessen?") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Zurück") }
    }
}

@Composable
fun ProfileScreen(
    session: AccountSession,
    avatarUri: String?,
    onAvatarChanged: (String?) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var imageError by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                onAvatarChanged(uri.toString())
                imageError = ""
            } catch (_: SecurityException) {
                imageError = "Auf dieses Bild kann kein dauerhafter Zugriff gespeichert werden."
            }
        }
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)
        AccountAvatar(avatarUri, Modifier.size(112.dp))
        Text(session.username, style = MaterialTheme.typography.titleLarge)
        Text(session.email, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Änderungen an Kartenobjekten, Objektarten und ausgewählten App-Einstellungen werden automatisch auf dem Heimserver gesichert, solange du angemeldet bist. Die Kartendatenbank ist auf diesem Gerät noch gemeinsam genutzt. Passwörter werden nie in Sicherungsdateien geschrieben; Foto-URIs können gerätegebunden sein.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = { picker.launch(arrayOf("image/*")) }) { Text("Profilbild auswählen") }
        if (imageError.isNotBlank()) Text(imageError, color = MaterialTheme.colorScheme.error)
        if (avatarUri != null) TextButton(onClick = { onAvatarChanged(null) }) { Text("Profilbild entfernen") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onLogout) { Text("Abmelden") }
    }
}

@Composable
fun AccountAvatar(uri: String?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clip(CircleShape),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        if (uri != null) {
            AsyncImage(model = uri, contentDescription = "Profilbild", modifier = Modifier.fillMaxSize().clip(CircleShape))
        } else {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Text("👤", style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}
