package de.towermapbw

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONException
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AdminDashboardScreen(session: AccountSession) {
    val api = remember(session.serverUrl) { AccountApi(session.serverUrl) }
    var dashboard by remember(session.token) { mutableStateOf<AdminDashboard?>(null) }
    var serverReachable by remember(session.token) { mutableStateOf<Boolean?>(null) }
    var errorMessage by remember(session.token) { mutableStateOf("") }
    var loading by remember(session.token) { mutableStateOf(true) }
    var refreshRequest by remember { mutableIntStateOf(0) }

    LaunchedEffect(session.token, refreshRequest) {
        while (true) {
            loading = dashboard == null
            try {
                dashboard = api.getAdminDashboard(session.token)
                serverReachable = true
                errorMessage = ""
            } catch (failure: IOException) {
                serverReachable = false
                errorMessage = failure.message ?: "Keine Verbindung zum Server."
            } catch (failure: AccountApiException) {
                serverReachable = true
                errorMessage = failure.message ?: "Admin-Daten konnten nicht geladen werden."
            } catch (failure: IllegalStateException) {
                serverReachable = false
                errorMessage = failure.message ?: "Admin-Daten konnten nicht gelesen werden."
            } catch (failure: IllegalArgumentException) {
                serverReachable = false
                errorMessage = failure.message ?: "Die Serveradresse ist ungültig."
            } catch (failure: JSONException) {
                serverReachable = true
                errorMessage = failure.message ?: "Die Serverantwort ist ungültig."
            } finally {
                loading = false
            }
            delay(30_000)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("ADMIN", style = MaterialTheme.typography.headlineSmall)
                Text("Server- und App-Status", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { refreshRequest++ }) {
                Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                Text("Aktualisieren", Modifier.padding(start = 6.dp))
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = when (serverReachable) {
                true -> MaterialTheme.colorScheme.primaryContainer
                false -> MaterialTheme.colorScheme.errorContainer
                null -> MaterialTheme.colorScheme.surfaceVariant
            }
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = when (serverReachable) {
                        true -> Icons.Default.CheckCircle
                        false -> Icons.Default.ErrorOutline
                        null -> Icons.Default.Warning
                    },
                    contentDescription = null
                )
                Column {
                    Text(
                        when (serverReachable) {
                            true -> "Server erreichbar"
                            false -> "Serververbindung fehlgeschlagen"
                            null -> "Server wird geprüft"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (errorMessage.isNotBlank()) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }

        dashboard?.let { data ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard("Konten", data.totalAccounts.toString(), Modifier.weight(1f))
                MetricCard("Gerade online", data.onlineUsers.toString(), Modifier.weight(1f))
            }
            Text(
                "Online bedeutet: Die App hat sich in den letzten zwei Minuten gemeldet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Letzte App-Fehler", style = MaterialTheme.typography.titleLarge)
                Text(
                    formatAdminTimestamp(data.checkedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (data.recentErrors.isEmpty()) {
                Text("Keine gemeldeten App-Fehler.")
            } else {
                data.recentErrors.forEach { appError ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                appError.category.replace('_', ' '),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(appError.message)
                            Text(
                                listOfNotNull(
                                    appError.username,
                                    appError.clientVersion?.let { "Version $it" },
                                    formatAdminTimestamp(appError.createdAt)
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } ?: if (loading) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        } else {
            Button(onClick = { refreshRequest++ }, modifier = Modifier.fillMaxWidth()) {
                Text("Erneut versuchen")
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun formatAdminTimestamp(timestamp: Long): String =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(timestamp))
