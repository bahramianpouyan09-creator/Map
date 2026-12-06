package de.towermapbw

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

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
    onSessionChanged: (AccountSession) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var imageError by remember { mutableStateOf("") }
    var cropUri by remember { mutableStateOf<Uri?>(null) }
    var editingUsername by remember { mutableStateOf(false) }
    var changingPassword by remember { mutableStateOf(false) }
    var username by remember(session.username) { mutableStateOf(session.username) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }
    var savingUsername by remember { mutableStateOf(false) }
    var savingPassword by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf("") }
    var profileMessage by remember { mutableStateOf("") }
    val api = remember(session.serverUrl, session.certificatePin) {
        AccountApi(session.serverUrl, session.certificatePin)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            cropUri = uri
            imageError = ""
        }
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)
        AccountAvatar(avatarUri, Modifier.size(112.dp))
        Text(session.username, style = MaterialTheme.typography.titleLarge)
        Text(session.email, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Kartenobjekte, Objektarten, Karteneinstellungen, Profilbild und lokale Objektfotos werden automatisch auf dem Heimserver gesichert, solange du angemeldet bist. Die Kartendatenbank ist auf diesem Gerät noch gemeinsam genutzt. Passwörter werden nie in Sicherungsdateien geschrieben.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = { editingUsername = true; profileError = "" }) {
            Text("Nutzernamen ändern")
        }
        OutlinedButton(onClick = {
            changingPassword = true
            profileError = ""
            currentPassword = ""
            newPassword = ""
            passwordConfirmation = ""
        }) {
            Text("Passwort ändern")
        }
        Button(onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Text("Profilbild aus Galerie auswählen") }
        if (imageError.isNotBlank()) Text(imageError, color = MaterialTheme.colorScheme.error)
        if (profileError.isNotBlank()) Text(profileError, color = MaterialTheme.colorScheme.error)
        if (profileMessage.isNotBlank()) Text(profileMessage, color = MaterialTheme.colorScheme.primary)
        if (avatarUri != null) TextButton(onClick = { onAvatarChanged(null) }) { Text("Profilbild entfernen") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onLogout) { Text("Abmelden") }
    }

    if (editingUsername) {
        AlertDialog(
            onDismissRequest = { if (!savingUsername) editingUsername = false },
            title = { Text("Nutzernamen ändern") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Neuer Nutzername") },
                        singleLine = true
                    )
                    Text("3–32 Zeichen: Buchstaben, Zahlen, Punkt, Unterstrich oder Bindestrich.")
                    if (profileError.isNotBlank()) Text(profileError, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !savingUsername, onClick = {
                    savingUsername = true
                    profileError = ""
                    profileMessage = ""
                    scope.launch {
                        try {
                            val updated = api.updateUsername(session.token, username.trim())
                            onSessionChanged(
                                session.copy(
                                    username = updated.getString("username"),
                                    email = updated.getString("email")
                                )
                            )
                            editingUsername = false
                            profileMessage = "Nutzername gespeichert."
                        } catch (failure: IOException) {
                            profileError = failure.message ?: "Keine Verbindung zum Server."
                        } catch (failure: IllegalStateException) {
                            profileError = failure.message ?: "Nutzername konnte nicht geändert werden."
                        } catch (failure: IllegalArgumentException) {
                            profileError = failure.message ?: "Nutzername ist ungültig."
                        } catch (failure: GeneralSecurityException) {
                            profileError = failure.message ?: "Sichere Serververbindung fehlgeschlagen."
                        } catch (failure: JSONException) {
                            profileError = failure.message ?: "Serverantwort ist ungültig."
                        } finally {
                            savingUsername = false
                        }
                    }
                }) {
                    if (savingUsername) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Speichern")
                }
            },
            dismissButton = {
                TextButton(enabled = !savingUsername, onClick = { editingUsername = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (changingPassword) {
        AlertDialog(
            onDismissRequest = { if (!savingPassword) changingPassword = false },
            title = { Text("Passwort ändern") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Aktuelles Passwort") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Neues Passwort (12–128 Zeichen)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = passwordConfirmation,
                        onValueChange = { passwordConfirmation = it },
                        label = { Text("Neues Passwort wiederholen") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (profileError.isNotBlank()) Text(profileError, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !savingPassword, onClick = {
                    profileError = when {
                        newPassword.length !in 12..128 -> "Das neue Passwort muss 12–128 Zeichen lang sein."
                        newPassword != passwordConfirmation -> "Die neuen Passwörter stimmen nicht überein."
                        else -> ""
                    }
                    if (profileError.isNotBlank()) return@TextButton
                    savingPassword = true
                    profileMessage = ""
                    scope.launch {
                        try {
                            onSessionChanged(
                                api.changePassword(session.token, currentPassword, newPassword)
                            )
                            changingPassword = false
                            currentPassword = ""
                            newPassword = ""
                            passwordConfirmation = ""
                            profileMessage = "Passwort geändert. Andere Anmeldungen wurden abgemeldet."
                        } catch (failure: IOException) {
                            profileError = failure.message ?: "Keine Verbindung zum Server."
                        } catch (failure: IllegalStateException) {
                            profileError = failure.message ?: "Passwort konnte nicht geändert werden."
                        } catch (failure: IllegalArgumentException) {
                            profileError = failure.message ?: "Passwort ist ungültig."
                        } catch (failure: GeneralSecurityException) {
                            profileError = failure.message ?: "Sichere Serververbindung fehlgeschlagen."
                        } catch (failure: JSONException) {
                            profileError = failure.message ?: "Serverantwort ist ungültig."
                        } finally {
                            savingPassword = false
                        }
                    }
                }) {
                    if (savingPassword) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Ändern")
                }
            },
            dismissButton = {
                TextButton(enabled = !savingPassword, onClick = { changingPassword = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    cropUri?.let { uri ->
        ProfileImageCropDialog(
            uri = uri,
            email = session.email,
            onDismiss = { cropUri = null },
            onSaved = { savedUri ->
                onAvatarChanged(savedUri)
                cropUri = null
            }
        )
    }
}

@Composable
private fun ProfileImageCropDialog(
    uri: Uri,
    email: String,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember(uri) { mutableStateOf("") }
    var loading by remember(uri) { mutableStateOf(true) }
    var saving by remember(uri) { mutableStateOf(false) }
    var viewportSize by remember(uri) { mutableIntStateOf(0) }
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(uri) { mutableFloatStateOf(0f) }

    LaunchedEffect(uri) {
        try {
            bitmap = withContext(Dispatchers.IO) { loadImageForCrop(context, uri) }
        } catch (failure: IOException) {
            error = failure.message ?: "Bild konnte nicht geladen werden."
        } catch (failure: SecurityException) {
            error = "Auf dieses Bild kann nicht zugegriffen werden."
        } finally {
            loading = false
        }
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val source = bitmap
        if (source != null && viewportSize > 0) {
            val nextZoom = (zoom * zoomChange).coerceIn(1f, 6f)
            val fitScale = max(viewportSize.toFloat() / source.width, viewportSize.toFloat() / source.height)
            val renderedScale = fitScale * nextZoom
            val maxOffsetX = max(0f, (source.width * renderedScale - viewportSize) / 2f)
            val maxOffsetY = max(0f, (source.height * renderedScale - viewportSize) / 2f)
            offsetX = (offsetX + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
            offsetY = (offsetY + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
            zoom = nextZoom
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Profilbild zuschneiden") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val source = bitmap
                if (source != null) {
                    Box(
                        Modifier
                            .size(250.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .onSizeChanged { viewportSize = it.width }
                            .transformable(transformState)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    ) {
                        Image(
                            bitmap = source.asImageBitmap(),
                            contentDescription = "Bildauswahl für das runde Profilbild",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        )
                    }
                    Text("Mit zwei Fingern zoomen und das Bild verschieben.")
                } else if (loading) {
                    CircularProgressIndicator()
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = bitmap != null && viewportSize > 0 && !saving,
                onClick = {
                    val source = bitmap ?: return@TextButton
                    saving = true
                    error = ""
                    scope.launch {
                        try {
                            val savedUri = withContext(Dispatchers.IO) {
                                cropAndSaveAvatar(context, email, source, viewportSize, zoom, offsetX, offsetY)
                            }
                            onSaved(savedUri)
                        } catch (failure: IOException) {
                            error = failure.message ?: "Profilbild konnte nicht gespeichert werden."
                        } catch (failure: SecurityException) {
                            error = "Profilbild konnte nicht im App-Speicher abgelegt werden."
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Übernehmen")
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}

private fun loadImageForCrop(context: android.content.Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = resolver.openInputStream(uri) ?: throw IOException("Bild konnte nicht geöffnet werden.")
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Die ausgewählte Datei ist kein lesbares Bild.")

    var sampleSize = 1
    while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 2048) sampleSize *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Bild konnte nicht dekodiert werden.")
    val orientation = resolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
    }
    if (matrix.isIdentity) return decoded
    val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    decoded.recycle()
    return oriented
}

private fun cropAndSaveAvatar(
    context: android.content.Context,
    email: String,
    source: Bitmap,
    viewportSize: Int,
    zoom: Float,
    offsetX: Float,
    offsetY: Float
): String {
    val fitScale = max(viewportSize.toFloat() / source.width, viewportSize.toFloat() / source.height)
    val renderedScale = fitScale * zoom
    val cropSize = (viewportSize / renderedScale).roundToInt().coerceIn(1, minOf(source.width, source.height))
    val centerX = (source.width / 2f - offsetX / renderedScale)
        .coerceIn(cropSize / 2f, source.width - cropSize / 2f)
    val centerY = (source.height / 2f - offsetY / renderedScale)
        .coerceIn(cropSize / 2f, source.height - cropSize / 2f)
    val left = (centerX - cropSize / 2f).roundToInt().coerceIn(0, source.width - cropSize)
    val top = (centerY - cropSize / 2f).roundToInt().coerceIn(0, source.height - cropSize)
    val square = Bitmap.createBitmap(source, left, top, cropSize, cropSize)
    val output = Bitmap.createScaledBitmap(square, 512, 512, true)
    val filenameHash = MessageDigest.getInstance("SHA-256")
        .digest(email.trim().lowercase().toByteArray(Charsets.UTF_8))
        .take(12)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    val target = File(context.filesDir, "profile-avatar-$filenameHash.webp")
    val temporary = File(context.filesDir, "${target.name}.tmp")
    try {
        temporary.outputStream().use { stream ->
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            if (!output.compress(format, 90, stream)) throw IOException("Profilbild konnte nicht komprimiert werden.")
            stream.flush()
        }
        try {
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        return Uri.fromFile(target).toString()
    } finally {
        if (output !== square) output.recycle()
        if (square !== source) square.recycle()
        temporary.delete()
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
