package de.towermapbw

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import coil.compose.AsyncImage
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import de.towermapbw.data.Tower
import de.towermapbw.data.PREINSTALLED_MAP_SOURCE
import de.towermapbw.data.isPreinstalled
import de.towermapbw.data.isUserCreated
import de.towermapbw.data.matchesObjectTypeFilter
import de.towermapbw.data.toggleObjectTypeFilter
import de.towermapbw.data.ObjectTypeDefinition
import de.towermapbw.data.DEFAULT_HEIGHT_ENABLED_OBJECT_TYPES
import de.towermapbw.data.DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS
import de.towermapbw.data.OBJECT_TYPE_INFO_FIELDS
import de.towermapbw.data.isHeightEnabledForType
import de.towermapbw.data.visibleInfoFieldsForType
import de.towermapbw.data.TowerDatabase
import de.towermapbw.data.TowerRepository
import de.towermapbw.data.MARKER_EMOJIS
import de.towermapbw.data.MAP_SCOPE_PERSONAL
import de.towermapbw.data.MAP_SCOPE_SHARED
import de.towermapbw.data.MAP_SCOPE_LOCAL
import de.towermapbw.map.MapStyle
import de.towermapbw.map.TowerMapView
import de.towermapbw.ui.SidequestMapTheme
import de.towermapbw.ui.heightColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, TowerDatabase::class.java, "tower-map-bw.db")
            .addMigrations(
                TowerDatabase.MIGRATION_1_2,
                TowerDatabase.MIGRATION_2_3,
                TowerDatabase.MIGRATION_3_4,
                TowerDatabase.MIGRATION_4_5,
                TowerDatabase.MIGRATION_5_6,
                TowerDatabase.MIGRATION_6_7,
                TowerDatabase.MIGRATION_7_8
            )
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        MapLibre.getInstance(this)
        val repository = TowerRepository(database.towerDao())
        val sessionStore = AccountSessionStore(applicationContext)
        setContent {
            var darkMode by rememberSaveable { mutableStateOf(true) }
            var accountSession by remember { mutableStateOf(sessionStore.load()) }
            SideEffect {
                val systemBars = WindowCompat.getInsetsController(window, window.decorView)
                systemBars.isAppearanceLightStatusBars = !darkMode
                systemBars.isAppearanceLightNavigationBars = !darkMode
            }
            SidequestMapTheme(darkMode) {
                TowerMapApp(
                    repository = repository,
                    darkMode = darkMode,
                    onDarkModeChange = { darkMode = it },
                    session = accountSession,
                    onSessionChange = { session ->
                        if (session == null) sessionStore.clear() else sessionStore.save(session)
                        accountSession = session
                    }
                )
            }
        }
    }
}

private enum class Page { MAP, LIST, FAVORITES, STATS, TRASH, OBJECT_TYPES, ADMIN, SETTINGS, ACCOUNT, PROFILE }
private data class CustomFieldDraft(val originalName: String?, val name: String)
private data class SharedMapConflict(val revision: Long, val state: String)

@Composable
private fun rememberNetworkAvailability(context: Context): Boolean {
    val appContext = context.applicationContext
    val connectivityManager = remember(appContext) {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var available by remember(connectivityManager) {
        mutableStateOf(hasInternetCapability(connectivityManager))
    }
    DisposableEffect(connectivityManager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                available = hasInternetCapability(connectivityManager)
            }

            override fun onLost(network: Network) {
                available = hasInternetCapability(connectivityManager)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                available = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        connectivityManager.registerDefaultNetworkCallback(callback)
        available = hasInternetCapability(connectivityManager)
        onDispose { connectivityManager.unregisterNetworkCallback(callback) }
    }
    return available
}

private fun hasInternetCapability(connectivityManager: ConnectivityManager): Boolean =
    connectivityManager.activeNetwork
        ?.let { connectivityManager.getNetworkCapabilities(it) }
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        ?: false

private data class AccountBackupSnapshot(
    val towers: List<Tower>,
    val trash: List<Tower>,
    val objectTypes: List<ObjectTypeDefinition>,
    val darkMode: Boolean,
    val mapStyle: MapStyle,
    val avatarUri: String?,
    val search: String,
    val onlyVisited: Boolean,
    val onlyNotVisited: Boolean,
    val onlyInteresting: Boolean,
    val structureFilter: String,
    val materialFilter: String,
    val objectTypeFilter: Set<String>,
    val minHeight: Double,
    val heightLimit: Double,
    val username: String,
    val email: String
)
private data class ImportedMapSettings(
    val darkMode: Boolean?,
    val mapStyle: MapStyle?,
    val search: String?,
    val onlyVisited: Boolean?,
    val onlyNotVisited: Boolean?,
    val onlyInteresting: Boolean?,
    val structureFilter: String?,
    val materialFilter: String?,
    val objectTypeFilter: Set<String>?,
    val minHeight: Double?,
    val heightLimit: Double?
)
private const val DISABLED_PEAK_OBJECT_TYPE = "Berggipfel"
private const val MAX_ACCOUNT_BACKUP_LENGTH = 45_000_000
private val OBJECT_TYPES = listOf("Turm", "Sendeturm", "Aussichtspunkt", "Denkmal", "Brücke", "Bunker", "Industrieanlage", "Wasserturm", "Sonstiges", "Eigener Typ")
private fun defaultObjectTypeDefinition(name: String) = ObjectTypeDefinition(
    name = name,
    heightEnabled = name in DEFAULT_HEIGHT_ENABLED_OBJECT_TYPES
)

private fun defaultMarkerEmoji(type: String): String = when (type) {
    "Turm" -> "🗼"
    "Sendeturm" -> "📡"
    "Aussichtspunkt" -> "⛰️"
    "Denkmal" -> "🏛️"
    "Brücke" -> "🌉"
    "Bunker" -> "🪖"
    "Industrieanlage" -> "🏭"
    "Wasserturm" -> "💧"
    else -> "📍"
}
private enum class ExportFormat(val mime: String, val extension: String) {
    CSV("text/csv", "csv"), GEOJSON("application/geo+json", "geojson"), KML("application/vnd.google-earth.kml+xml", "kml"), BACKUP("application/json", "json"), MAP("application/json", "json")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TowerMapApp(
    repository: TowerRepository,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    session: AccountSession?,
    onSessionChange: (AccountSession?) -> Unit
) {
    val context = LocalContext.current
    val networkAvailable = rememberNetworkAvailability(context)
    val lifecycleOwner = LocalLifecycleOwner.current
    var appInForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> appInForeground = true
                Lifecycle.Event.ON_STOP -> appInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val towers by repository.observeTowers().collectAsState(initial = emptyList())
    val trash by repository.observeTrash().collectAsState(initial = emptyList())
    val objectTypeDefinitions by repository.observeObjectTypes().collectAsState(initial = emptyList())
    var page by rememberSaveable { mutableStateOf(Page.MAP) }
    var mapStyle by rememberSaveable { mutableStateOf(MapStyle.DARK) }
    var selectedTower by remember { mutableStateOf<Tower?>(null) }
    var editTower by remember { mutableStateOf<Tower?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var mapStylePickerOpen by remember { mutableStateOf(false) }
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var onlyVisited by rememberSaveable { mutableStateOf(false) }
    var onlyNotVisited by rememberSaveable { mutableStateOf(false) }
    var onlyInteresting by rememberSaveable { mutableStateOf(false) }
    var structureFilter by rememberSaveable { mutableStateOf("") }
    var materialFilter by rememberSaveable { mutableStateOf("") }
    var objectTypeFilter by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var minHeight by rememberSaveable { mutableDoubleStateOf(0.0) }
    var heightLimit by rememberSaveable { mutableDoubleStateOf(1000.0) }
    var status by remember { mutableStateOf("") }
    val profilePreferences = remember { context.getSharedPreferences("account_profile", Context.MODE_PRIVATE) }
    val avatarKey = "avatar_${session?.email?.lowercase() ?: "guest"}"
    var avatarUri by remember(avatarKey) { mutableStateOf(profilePreferences.getString(avatarKey, null)) }
    var syncing by remember { mutableStateOf(false) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var sharedMapRevision by remember(session?.token) { mutableLongStateOf(-1L) }
    var restoredAccountRevision by remember(session?.token) { mutableLongStateOf(-1L) }
    var lastPublishedSharedMap by remember(session?.token) { mutableStateOf<String?>(null) }
    var sharedMapConflict by remember(session?.token) { mutableStateOf<SharedMapConflict?>(null) }
    var offlineAreas by remember { mutableStateOf(OfflineMapAreaStore.load(context)) }
    var offlineMapDownloadOpen by remember { mutableStateOf(false) }
    var selectingLocation by remember { mutableStateOf(false) }
    var pendingLocationTower by remember { mutableStateOf<Tower?>(null) }
    var distanceMode by remember { mutableStateOf(false) }
    var distanceStart by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var distanceText by remember { mutableStateOf("") }
    var showEmfInfo by remember { mutableStateOf(false) }
    var duplicateWarning by remember { mutableStateOf(false) }
    var duplicateWarningText by remember { mutableStateOf("") }
    var pendingSave by remember { mutableStateOf<Tower?>(null) }
    var permanentlyDeleting by remember { mutableStateOf<Tower?>(null) }
    var deletingObjectType by remember { mutableStateOf<String?>(null) }
    var editingObjectType by remember { mutableStateOf<ObjectTypeDefinition?>(null) }
    var addingObjectType by remember { mutableStateOf(false) }
    var pendingObjectTypeTower by remember { mutableStateOf<Tower?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val appErrorQueue = remember(context) { AppErrorQueue(context) }
    fun canEditAt(latitude: Double, longitude: Double): Boolean =
        session?.isAdmin == true || offlineAreas.any { it.contains(latitude, longitude) }
    fun canEditTower(tower: Tower): Boolean = canEditAt(tower.latitude, tower.longitude)
    fun withCurrentEditScope(tower: Tower): Tower =
        tower.copy(mapScope = if (session?.isAdmin == true) MAP_SCOPE_SHARED else MAP_SCOPE_PERSONAL)

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val savedUris = mutableListOf<String>()
            val failures = mutableListOf<String>()
            uris.forEach { uri ->
                try {
                    savedUris += withContext(Dispatchers.IO) {
                        TowerFileTransfer.copySelectedPhoto(context, uri.toString())
                    }
                } catch (_: SecurityException) {
                    failures += "Zugriff auf ein ausgewähltes Foto fehlt."
                } catch (failure: IOException) {
                    failures += failure.message ?: "Ein ausgewähltes Foto konnte nicht gespeichert werden."
                } catch (failure: IllegalArgumentException) {
                    failures += failure.message ?: "Ein ausgewähltes Foto ist ungültig."
                }
            }
            if (savedUris.isNotEmpty()) {
                editTower = editTower?.copy(
                    photoUris = (editTower?.photoUris.orEmpty().lines() + savedUris)
                        .filter(String::isNotBlank)
                        .distinct()
                        .joinToString("\n")
                )
            }
            failures.firstOrNull()?.let { message ->
                snackbar.showSnackbar("Fotoauswahl: $message")
            }
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Datei konnte nicht geöffnet werden")
                val name = uri.lastPathSegment.orEmpty()
                val importedSettings = TowerFileTransfer.parseMapSettings(input)
                if (session?.isAdmin == true) {
                    TowerFileTransfer.parseObjectTypes(input).forEach { repository.saveObjectType(it) }
                }
                val imported = withContext(Dispatchers.IO) {
                    TowerFileTransfer.parseWithMedia(context, name, input)
                }
                val importedProfileImage = if (input.trimStart().startsWith("{")) {
                    withContext(Dispatchers.IO) {
                        TowerFileTransfer.restoreProfileImage(context, input)
                    }
                } else {
                    null
                }
                if (importedProfileImage != null) {
                    avatarUri = importedProfileImage
                    profilePreferences.edit().putString(avatarKey, importedProfileImage).apply()
                }
                val permittedImports = imported
                    .filter(::canEditTower)
                    .map { if (session?.isAdmin == true) it else it.copy(mapScope = MAP_SCOPE_PERSONAL) }
                permittedImports.forEach { repository.saveImported(it) }
                importedSettings?.let { settings ->
                    settings.darkMode?.let(onDarkModeChange)
                    settings.mapStyle?.let { mapStyle = it }
                    settings.search?.let { search = it }
                    settings.onlyVisited?.let { onlyVisited = it }
                    settings.onlyNotVisited?.let { onlyNotVisited = it }
                    settings.onlyInteresting?.let { onlyInteresting = it }
                    settings.structureFilter?.let { structureFilter = it }
                    settings.materialFilter?.let { materialFilter = it }
                    settings.objectTypeFilter?.let { objectTypeFilter = it }
                    settings.minHeight?.let { minHeight = it }
                    settings.heightLimit?.let { heightLimit = it }
                }
                val skipped = imported.size - permittedImports.size
                snackbar.showSnackbar(
                    if (skipped == 0) "${permittedImports.size} Objekte importiert"
                    else "${permittedImports.size} Objekte importiert, $skipped außerhalb heruntergeladener Bereiche übersprungen"
                )
            }.onFailure { snackbar.showSnackbar("Import fehlgeschlagen: ${it.message}") }
        }
    }
    var pendingExport by remember { mutableStateOf(ExportFormat.CSV) }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val data = if (pendingExport == ExportFormat.BACKUP) repository.getAll() else towers
                val backupMedia = if (pendingExport == ExportFormat.BACKUP) {
                    withContext(Dispatchers.IO) { TowerFileTransfer.toTowerMedia(context, data, avatarUri) }
                } else {
                    JSONArray()
                }
                val backupSettings = if (pendingExport == ExportFormat.BACKUP) {
                    TowerFileTransfer.mapSettingsJson(
                        darkMode,
                        mapStyle,
                        search,
                        onlyVisited,
                        onlyNotVisited,
                        onlyInteresting,
                        structureFilter,
                        materialFilter,
                        objectTypeFilter,
                        minHeight,
                        heightLimit
                    )
                        .put("username", session?.username ?: "")
                        .put("email", session?.email ?: "")
                        .put("profile_image_uri", avatarUri ?: JSONObject.NULL)
                } else {
                    JSONObject()
                }
                val text = when (pendingExport) {
                    ExportFormat.CSV -> TowerFileTransfer.toCsv(data)
                    ExportFormat.GEOJSON -> TowerFileTransfer.toGeoJson(data)
                    ExportFormat.KML -> TowerFileTransfer.toKml(data)
                    ExportFormat.BACKUP -> TowerFileTransfer.toBackup(data, objectTypeDefinitions, backupSettings, backupMedia)
                        .also {
                            if (it.length > MAX_ACCOUNT_BACKUP_LENGTH) {
                                throw IllegalArgumentException("Das Backup ist zu groß für den Dateiexport.")
                            }
                        }
                    ExportFormat.MAP -> withContext(Dispatchers.IO) {
                        TowerFileTransfer.toShareableMap(
                            context,
                            data,
                            objectTypeDefinitions,
                            darkMode,
                            mapStyle,
                            search,
                            onlyVisited,
                            onlyNotVisited,
                            onlyInteresting,
                            structureFilter,
                            materialFilter,
                            objectTypeFilter,
                            minHeight,
                            heightLimit
                        )
                    }
                }
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(text) }
                    ?: error("Datei konnte nicht angelegt werden")
                snackbar.showSnackbar(if (pendingExport == ExportFormat.MAP) "Karte gespeichert" else "Export gespeichert")
            }.onFailure { snackbar.showSnackbar("Export fehlgeschlagen: ${it.message}") }
        }
    }
    val shareMap: () -> Unit = {
        scope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    TowerFileTransfer.toShareableMap(
                        context,
                        towers,
                        objectTypeDefinitions,
                        darkMode,
                        mapStyle,
                        search,
                        onlyVisited,
                        onlyNotVisited,
                        onlyInteresting,
                        structureFilter,
                        materialFilter,
                        objectTypeFilter,
                        minHeight,
                        heightLimit
                    )
                }
                val file = withContext(Dispatchers.IO) {
                    val directory = File(context.cacheDir, "shared")
                    if (!directory.exists() && !directory.mkdirs()) {
                        throw IOException("Freigabeordner konnte nicht erstellt werden")
                    }
                    File(directory, "karte.json").apply { writeText(text, Charsets.UTF_8) }
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, "karte.json", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Karte teilen"))
            }.onFailure {
                snackbar.showSnackbar("Karte konnte nicht geteilt werden: ${it.message}")
            }
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) locateUser(context, mapRef) else Toast.makeText(context, "Standortzugriff wurde nicht erteilt", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        syncing = true
        runCatching { repository.syncOpenStreetMap() }
            .onSuccess { status = "$it OSM-Objekte synchronisiert" }
            .onFailure { status = "Offline: lokale Einträge verfügbar (${it.message.orEmpty().take(90)})" }
        syncing = false
    }

    LaunchedEffect(session?.token, networkAvailable, appInForeground) {
        val activeSession = session ?: return@LaunchedEffect
        if (!appInForeground) return@LaunchedEffect
        if (!networkAvailable) {
            appErrorQueue.add(AppErrorReport("server_connection", "The device has no internet connection."))
            return@LaunchedEffect
        }
        val api = AccountApi(activeSession.serverUrl)
        val clientVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        try {
            val isAdmin = api.hasAdminAccess(activeSession.token)
            if (isAdmin != activeSession.isAdmin) {
                onSessionChange(activeSession.copy(isAdmin = isAdmin))
            }
        } catch (_: java.io.IOException) {
            appErrorQueue.add(AppErrorReport("server_connection", "The app could not refresh account permissions.", clientVersion))
        } catch (failure: AccountApiException) {
            appErrorQueue.add(
                AppErrorReport(
                    "server_api",
                    "The account server returned HTTP ${failure.statusCode} while refreshing account permissions.",
                    clientVersion
                )
            )
        }
        while (true) {
            val heartbeatSent = try {
                api.sendHeartbeat(activeSession.token)
                true
            } catch (_: java.io.IOException) {
                appErrorQueue.add(AppErrorReport("server_connection", "The app could not reach the account server.", clientVersion))
                false
            } catch (failure: AccountApiException) {
                appErrorQueue.add(
                    AppErrorReport(
                        "server_api",
                        "The account server returned HTTP ${failure.statusCode}.",
                        clientVersion
                    )
                )
                false
            }
            if (heartbeatSent) {
                while (true) {
                    val pendingError = appErrorQueue.peek() ?: break
                    try {
                        api.reportAppError(activeSession.token, pendingError.copy(clientVersion = clientVersion))
                        appErrorQueue.removeFirst()
                    } catch (_: java.io.IOException) {
                        break
                    } catch (_: AccountApiException) {
                        break
                    }
                }
            }
            delay(60_000)
        }
    }

    LaunchedEffect(session?.token, networkAvailable) {
        if (!networkAvailable) {
            status = "Offline: Serverkarte wird bei Verbindung aktualisiert."
            return@LaunchedEffect
        }
        val api = AccountApi(AccountConfig.SERVER_URL)
        while (true) {
            try {
                val remote = api.getSharedMap()
                val revision = remote.optLong("revision", 0L)
                val state = remote.optString("state").takeIf { it.isNotBlank() && it != "null" }
                if (state == null && session?.isAdmin == true && revision == 0L) {
                    installDefaultMap(context, repository)
                    val initialMap = sharedMapSnapshot(context, repository)
                    val saved = api.saveSharedMap(session.token, revision, initialMap)
                    sharedMapRevision = saved.optLong("revision", 1L)
                    lastPublishedSharedMap = initialMap
                    status = "Gemeinsame Karte veröffentlicht."
                } else if (state != null && (sharedMapRevision < 0L || revision > sharedMapRevision)) {
                    val localMap = if (session?.isAdmin == true && lastPublishedSharedMap != null) {
                        sharedMapSnapshot(context, repository)
                    } else null
                    if (localMap != null && localMap != lastPublishedSharedMap) {
                        sharedMapConflict = SharedMapConflict(revision, state)
                        status = "Serverkarte wurde geändert; lokale Admin-Änderungen wurden nicht überschrieben."
                    } else {
                        val sharedTowers = withContext(Dispatchers.IO) {
                            TowerFileTransfer.parseWithMedia(context, "shared-map.json", state)
                        }
                        val sharedTypes = TowerFileTransfer.parseObjectTypes(state)
                        repository.replaceSharedMap(sharedTowers, sharedTypes)
                        sharedMapRevision = revision
                        sharedMapConflict = null
                        lastPublishedSharedMap = if (session?.isAdmin == true) {
                            sharedMapSnapshot(context, repository)
                        } else null
                        status = "Gemeinsame Karte aktualisiert (Version $revision)."
                    }
                } else if (sharedMapRevision < 0L) {
                    sharedMapRevision = revision
                }
            } catch (failure: java.io.IOException) {
                status = "Gemeinsame Karte offline: ${failure.message.orEmpty().take(60)}"
            } catch (failure: IllegalStateException) {
                status = "Gemeinsame Karte konnte nicht geladen werden: ${failure.message.orEmpty().take(60)}"
            } catch (failure: IllegalArgumentException) {
                status = "Gemeinsame Karte enthält ungültige Daten."
                snackbar.showSnackbar("Gemeinsame Karte konnte nicht angewendet werden: ${failure.message}")
            } catch (failure: org.json.JSONException) {
                status = "Gemeinsame Karte enthält ungültige Daten."
                snackbar.showSnackbar("Gemeinsame Karte konnte nicht gelesen werden: ${failure.message}")
            } catch (failure: SecurityException) {
                status = "Gemeinsame Karte enthält nicht zugängliche Fotos."
                snackbar.showSnackbar("Gemeinsame Karte konnte nicht angewendet werden: ${failure.message ?: "Fotozugriff fehlt."}")
            }
            delay(30_000)
        }
    }

    LaunchedEffect(session?.token, session?.isAdmin, networkAvailable, sharedMapRevision, sharedMapConflict, towers, trash, objectTypeDefinitions) {
        val administrator = session?.takeIf { it.isAdmin } ?: return@LaunchedEffect
        if (!networkAvailable || sharedMapRevision < 0L || sharedMapConflict != null) return@LaunchedEffect
        delay(1500)
        try {
            val mapState = sharedMapSnapshot(context, repository)
            if (mapState == lastPublishedSharedMap) return@LaunchedEffect
            val saved = AccountApi(administrator.serverUrl).saveSharedMap(
                administrator.token,
                sharedMapRevision,
                mapState
            )
            sharedMapRevision = saved.optLong("revision", sharedMapRevision + 1L)
            lastPublishedSharedMap = mapState
            status = "Gemeinsame Karte veröffentlicht (Version $sharedMapRevision)."
        } catch (failure: java.io.IOException) {
            status = "Serverkarte konnte nicht veröffentlicht werden: ${failure.message.orEmpty().take(60)}"
        } catch (failure: IllegalStateException) {
            status = "Serverkarte konnte nicht veröffentlicht werden: ${failure.message.orEmpty().take(60)}"
            snackbar.showSnackbar("Serverkarte konnte nicht veröffentlicht werden. Bitte Synchronisierung prüfen.")
        } catch (failure: IllegalArgumentException) {
            status = "Serverkarte ist zu groß oder ungültig."
            snackbar.showSnackbar("Serverkarte konnte nicht veröffentlicht werden: ${failure.message}")
        } catch (failure: SecurityException) {
            status = "Serverkarte enthält nicht zugängliche Fotos."
            snackbar.showSnackbar("Serverkarte konnte nicht veröffentlicht werden: ${failure.message ?: "Fotozugriff fehlt."}")
        } catch (failure: org.json.JSONException) {
            status = "Serverkarte enthält ungültige Daten."
            snackbar.showSnackbar("Serverkarte konnte nicht veröffentlicht werden: ${failure.message}")
        }
    }

    var lastSavedBackup by remember(session?.token) { mutableStateOf<String?>(null) }
    LaunchedEffect(session, networkAvailable) {
        val activeSession = session ?: return@LaunchedEffect
        if (!networkAvailable) {
            status = "Offline: Serversicherung wartet auf Verbindung."
            return@LaunchedEffect
        }
        snapshotFlow {
            AccountBackupSnapshot(
                towers = towers,
                trash = trash,
                objectTypes = objectTypeDefinitions,
                darkMode = darkMode,
                mapStyle = mapStyle,
                avatarUri = avatarUri,
                search = search,
                onlyVisited = onlyVisited,
                onlyNotVisited = onlyNotVisited,
                onlyInteresting = onlyInteresting,
                structureFilter = structureFilter,
                materialFilter = materialFilter,
                objectTypeFilter = objectTypeFilter,
                minHeight = minHeight,
                heightLimit = heightLimit,
                username = activeSession.username,
                email = activeSession.email
            )
        }
            .collectLatest { snapshot ->
                delay(1500)
                val latestSnapshot = AccountBackupSnapshot(
                    towers = towers,
                    trash = trash,
                    objectTypes = objectTypeDefinitions,
                    darkMode = darkMode,
                    mapStyle = mapStyle,
                    avatarUri = avatarUri,
                    search = search,
                    onlyVisited = onlyVisited,
                    onlyNotVisited = onlyNotVisited,
                    onlyInteresting = onlyInteresting,
                    structureFilter = structureFilter,
                    materialFilter = materialFilter,
                    objectTypeFilter = objectTypeFilter,
                    minHeight = minHeight,
                    heightLimit = heightLimit,
                    username = activeSession.username,
                    email = activeSession.email
                )
                if (snapshot != latestSnapshot) return@collectLatest
                val backup = try {
                    val settings = TowerFileTransfer.mapSettingsJson(
                        snapshot.darkMode,
                        snapshot.mapStyle,
                        snapshot.search,
                        snapshot.onlyVisited,
                        snapshot.onlyNotVisited,
                        snapshot.onlyInteresting,
                        snapshot.structureFilter,
                        snapshot.materialFilter,
                        snapshot.objectTypeFilter,
                        snapshot.minHeight,
                        snapshot.heightLimit
                    )
                        .put("username", snapshot.username)
                        .put("email", snapshot.email)
                        .put("profile_image_uri", snapshot.avatarUri ?: JSONObject.NULL)
                    val media = withContext(Dispatchers.IO) {
                        TowerFileTransfer.toMedia(context, snapshot)
                    }
                    val backup = TowerFileTransfer.toBackup(
                        snapshot.towers + snapshot.trash,
                        snapshot.objectTypes,
                        settings,
                        media
                    )
                    if (backup.length > MAX_ACCOUNT_BACKUP_LENGTH) {
                        throw IllegalArgumentException("Die Sicherung ist zu groß für den Server.")
                    }
                    backup
                } catch (failure: java.io.IOException) {
                    status = "Automatische Sicherung fehlgeschlagen: ${failure.message.orEmpty().take(60)}"
                    snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: ${failure.message ?: "Keine Serververbindung."}")
                    return@collectLatest
                } catch (failure: IllegalArgumentException) {
                    status = "Automatische Sicherung fehlgeschlagen"
                    snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: ${failure.message ?: "Ungültige Serverantwort."}")
                    return@collectLatest
                } catch (failure: SecurityException) {
                    status = "Automatische Sicherung fehlgeschlagen"
                    snackbar.showSnackbar(
                        failure.message
                            ?: "Ein gespeichertes Bild ist nicht mehr zugänglich. Entferne betroffene Fotos im Objekt-Editor und wähle sie erneut aus."
                    )
                    return@collectLatest
                } catch (failure: org.json.JSONException) {
                    status = "Automatische Sicherung fehlgeschlagen"
                    snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: Serverantwort ist ungültig.")
                    return@collectLatest
                }
                if (backup == lastSavedBackup) return@collectLatest

                var connectionFailureShown = false
                while (true) {
                    try {
                        val api = AccountApi(activeSession.serverUrl)
                        val current = api.getAccountBackup(activeSession.token)
                        val remoteState = current.optString("state")
                        val remoteRevision = current.optLong("revision", 0L)
                        if (!current.isNull("state") && remoteState.isNotBlank() &&
                            remoteRevision != restoredAccountRevision
                        ) {
                            val restoredTowers = withContext(Dispatchers.IO) {
                                TowerFileTransfer.parseWithMedia(context, "account-backup.json", remoteState)
                            }
                            var restored = repository.mergeAccountBackup(
                                restoredTowers,
                                TowerFileTransfer.parseObjectTypes(remoteState)
                            )
                            val settings = TowerFileTransfer.parseMapSettings(remoteState)
                            settings?.let { imported ->
                                imported.darkMode?.let {
                                    if (darkMode != it) restored = true
                                    onDarkModeChange(it)
                                }
                                imported.mapStyle?.let {
                                    if (mapStyle != it) restored = true
                                    mapStyle = it
                                }
                                imported.search?.let {
                                    if (search != it) restored = true
                                    search = it
                                }
                                imported.onlyVisited?.let {
                                    if (onlyVisited != it) restored = true
                                    onlyVisited = it
                                }
                                imported.onlyNotVisited?.let {
                                    if (onlyNotVisited != it) restored = true
                                    onlyNotVisited = it
                                }
                                imported.onlyInteresting?.let {
                                    if (onlyInteresting != it) restored = true
                                    onlyInteresting = it
                                }
                                imported.structureFilter?.let {
                                    if (structureFilter != it) restored = true
                                    structureFilter = it
                                }
                                imported.materialFilter?.let {
                                    if (materialFilter != it) restored = true
                                    materialFilter = it
                                }
                                imported.objectTypeFilter?.let {
                                    if (objectTypeFilter != it) restored = true
                                    objectTypeFilter = it
                                }
                                imported.minHeight?.let {
                                    if (minHeight != it) restored = true
                                    minHeight = it
                                }
                                imported.heightLimit?.let {
                                    if (heightLimit != it) restored = true
                                    heightLimit = it
                                }
                            }
                            if (avatarUri == null) {
                                val profileImage = withContext(Dispatchers.IO) {
                                    TowerFileTransfer.restoreProfileImage(context, remoteState)
                                }
                                if (profileImage != null) {
                                    avatarUri = profileImage
                                    profilePreferences.edit().putString(avatarKey, profileImage).apply()
                                    restored = true
                                }
                            }
                            restoredAccountRevision = remoteRevision
                            if (restored) return@collectLatest
                        }
                        val saved = api.saveAccountBackup(
                            activeSession.token,
                            remoteRevision,
                            backup
                        )
                        lastSavedBackup = backup
                        status = "Automatische Sicherung gespeichert (Version ${saved.optLong("revision")})."
                        break
                    } catch (failure: java.io.IOException) {
                        status = "Automatische Sicherung fehlgeschlagen: ${failure.message.orEmpty().take(60)}"
                        if (!connectionFailureShown) {
                            snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: ${failure.message ?: "Keine Serververbindung."}")
                            connectionFailureShown = true
                        }
                        delay(15_000)
                    } catch (failure: IllegalStateException) {
                        status = "Automatische Sicherung fehlgeschlagen"
                        snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: ${failure.message ?: "Serveranfrage fehlgeschlagen."}")
                        break
                    } catch (failure: IllegalArgumentException) {
                        status = "Automatische Sicherung fehlgeschlagen"
                        snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: ${failure.message ?: "Ungültige Serverantwort."}")
                        break
                    } catch (failure: java.security.GeneralSecurityException) {
                        status = "Automatische Sicherung fehlgeschlagen"
                        snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: Zertifikatsprüfung nicht möglich.")
                        break
                    } catch (failure: org.json.JSONException) {
                        status = "Automatische Sicherung fehlgeschlagen"
                        snackbar.showSnackbar("Automatische Sicherung fehlgeschlagen: Serverantwort ist ungültig.")
                        break
                    }
                }
            }
    }

    val activeTowers = towers.filterNot { it.objectType.equals(DISABLED_PEAK_OBJECT_TYPE, ignoreCase = true) }
    val visibleTrash = trash.filterNot { it.objectType.equals(DISABLED_PEAK_OBJECT_TYPE, ignoreCase = true) }
    val visibleTowers = activeTowers.filter { tower ->
        val searchMatch = search.isBlank() || listOf(
            tower.name, tower.objectType, tower.municipality, tower.county, tower.structure, tower.material, tower.category, tower.notes,
            tower.heightMeters?.toString().orEmpty(), tower.constructionYear?.toString().orEmpty()
        ).any { it.contains(search, true) }
        searchMatch && (page != Page.FAVORITES || tower.favorite) &&
            (!onlyVisited || tower.visited) && (!onlyNotVisited || !tower.visited) &&
            (!onlyInteresting || tower.interesting) &&
            (!isHeightEnabledForType(tower.objectType, objectTypeDefinitions) ||
                (tower.heightMeters == null && minHeight == 0.0) ||
                (tower.heightMeters != null && tower.heightMeters >= minHeight && tower.heightMeters <= heightLimit)) &&
            matchesObjectTypeFilter(tower.objectType, objectTypeFilter) &&
            (structureFilter.isBlank() || tower.structure.contains(structureFilter, true)) &&
            (materialFilter.isBlank() || tower.material.contains(materialFilter, true))
    }
    val deletedObjectTypes = objectTypeDefinitions.filter { it.isDeleted }.mapTo(mutableSetOf()) { it.name }
    val customObjectTypes = (activeTowers + visibleTrash)
        .map { it.objectType.trim() }
        .filter {
            it.isNotBlank() && it != "Eigener Typ" &&
                !it.equals(DISABLED_PEAK_OBJECT_TYPE, ignoreCase = true) &&
                it !in OBJECT_TYPES && it !in deletedObjectTypes
        }
        .plus(objectTypeDefinitions.filterNot {
            it.isDeleted || it.name.equals(DISABLED_PEAK_OBJECT_TYPE, ignoreCase = true)
        }.map { it.name })
        .distinct()
        .sortedBy { it.lowercase() }
    val allObjectTypes = (OBJECT_TYPES.filter { it != "Eigener Typ" && it !in deletedObjectTypes } + customObjectTypes)
        .distinct()
        .sortedBy { it.lowercase() }
    val showHeightFilter = objectTypeFilter.isEmpty() ||
        objectTypeFilter.any { isHeightEnabledForType(it, objectTypeDefinitions) }

    LaunchedEffect(objectTypeFilter, allObjectTypes) {
        val validTypes = objectTypeFilter intersect allObjectTypes.toSet()
        if (validTypes != objectTypeFilter) objectTypeFilter = validTypes
    }

    var lastBackPressMillis by remember { mutableLongStateOf(0L) }
    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            editingObjectType != null || addingObjectType -> {
                editingObjectType = null
                addingObjectType = false
            }
            filterOpen -> filterOpen = false
            editTower != null -> editTower = null
            duplicateWarning -> {
                duplicateWarning = false
                pendingSave = null
            }
            deletingObjectType != null -> deletingObjectType = null
            permanentlyDeleting != null -> permanentlyDeleting = null
            selectedTower != null -> selectedTower = null
            showEmfInfo -> showEmfInfo = false
            page != Page.MAP -> page = Page.MAP
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMillis < 2000L) {
                    (context as? ComponentActivity)?.finish()
                } else {
                    lastBackPressMillis = now
                    Toast.makeText(context, "Zum Beenden erneut Zurück drücken", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), shape = RoundedCornerShape(18.dp), modifier = Modifier.size(64.dp)) {
                        androidx.compose.foundation.Image(painterResource(R.drawable.ic_towermap_logo), "Sidequest map Logo", Modifier.padding(7.dp))
                    }
                    Text("Sidequest map", style = MaterialTheme.typography.titleLarge)
                    Text("KARTENATLAS BADEN-WUERTTEMBERG", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                NavigationDrawerItem(
                    label = { Text("Karte") }, icon = { Icon(Icons.Default.Map, null) }, selected = page == Page.MAP,
                    onClick = { page = Page.MAP; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Alle Objekte") }, icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, selected = page == Page.LIST,
                    onClick = { page = Page.LIST; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Favoriten") }, icon = { Icon(Icons.Default.Star, null) }, selected = page == Page.FAVORITES,
                    onClick = { page = Page.FAVORITES; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Statistik") }, icon = { Icon(Icons.Default.BarChart, null) }, selected = page == Page.STATS,
                    onClick = { page = Page.STATS; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                if (session?.isAdmin == true) NavigationDrawerItem(
                    label = { Text("Objektarten verwalten") }, icon = { Icon(Icons.Default.Tune, null) }, selected = page == Page.OBJECT_TYPES,
                    onClick = { page = Page.OBJECT_TYPES; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                if (session?.isAdmin == true) NavigationDrawerItem(
                    label = { Text("ADMIN") }, icon = { Icon(Icons.Default.Warning, null) }, selected = page == Page.ADMIN,
                    onClick = { page = Page.ADMIN; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Papierkorb (${trash.size})") }, icon = { Icon(Icons.Default.Delete, null) }, selected = page == Page.TRASH,
                    onClick = { page = Page.TRASH; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Einstellungen") }, icon = { Icon(Icons.Default.Tune, null) }, selected = page == Page.SETTINGS,
                    onClick = { page = Page.SETTINGS; scope.launch { drawerState.close() } }, modifier = Modifier.padding(horizontal = 12.dp)
                )
                NavigationDrawerItem(
                    label = { Text("Offline-Karte herunterladen") },
                    icon = { Icon(Icons.Default.Download, null) },
                    selected = false,
                    onClick = { offlineMapDownloadOpen = true; scope.launch { drawerState.close() } },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        page = if (session == null) Page.ACCOUNT else Page.PROFILE
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    if (session == null) Text("Login / Registrieren")
                    else {
                        AccountAvatar(avatarUri, Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(session.username)
                    }
                }
                }
            }
        }
    ) {
    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                tonalElevation = 0.dp
            ) {
            TopAppBar(
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(38.dp).clickable { scope.launch { drawerState.open() } }
                        ) {
                            androidx.compose.foundation.Image(painterResource(R.drawable.ic_towermap_logo), "Menü öffnen", Modifier.padding(4.dp))
                        }
                        if (page !in setOf(Page.STATS, Page.TRASH, Page.OBJECT_TYPES, Page.ADMIN, Page.SETTINGS, Page.ACCOUNT, Page.PROFILE)) {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                modifier = Modifier.weight(1f).padding(start = 8.dp).height(56.dp),
                                trailingIcon = {
                                    if (search.isNotEmpty()) IconButton(onClick = { search = "" }) {
                                        Icon(Icons.Default.Close, "Suche leeren")
                                    }
                                },
                                placeholder = {
                                    Text("Suchen", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                                shape = RoundedCornerShape(14.dp)
                            )
                        } else {
                            Text(
                                when (page) {
                                    Page.OBJECT_TYPES -> "Objektarten"
                                    Page.ADMIN -> "ADMIN"
                                    Page.SETTINGS -> "Einstellungen"
                                    Page.ACCOUNT -> "Konto"
                                    Page.PROFILE -> "Profil"
                                    else -> "Sidequest map"
                                },
                                Modifier.padding(start = 10.dp),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (page !in setOf(Page.MAP, Page.LIST, Page.FAVORITES, Page.STATS)) {
                        IconButton(onClick = { page = Page.MAP }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }
                    }
                },
                actions = {
                    if (page !in setOf(Page.STATS, Page.TRASH, Page.OBJECT_TYPES, Page.ADMIN, Page.SETTINGS, Page.ACCOUNT, Page.PROFILE)) {
                        IconButton(onClick = {
                            filterOpen = true
                        }) { Icon(Icons.Default.FilterAlt, "Filter") }
                    }
                    IconButton(onClick = { page = if (session == null) Page.ACCOUNT else Page.PROFILE }) {
                        AccountAvatar(avatarUri, Modifier.size(34.dp))
                    }
                }
            )
            }
        },
        floatingActionButton = {
            if ((page == Page.LIST || page == Page.FAVORITES) && (session?.isAdmin == true || offlineAreas.isNotEmpty())) FloatingActionButton(onClick = {
                val area = offlineAreas.firstOrNull()
                val center = mapRef?.cameraPosition?.target
                val latitude = if (session?.isAdmin == true) center?.latitude ?: 48.55 else (area!!.south + area.north) / 2.0
                val longitude = if (session?.isAdmin == true) center?.longitude ?: 9.0 else (area!!.west + area.east) / 2.0
                editTower = Tower(
                    name = "",
                    objectType = "Turm",
                    markerEmoji = defaultMarkerEmoji("Turm"),
                    latitude = latitude,
                    longitude = longitude,
                    mapScope = if (session?.isAdmin == true) MAP_SCOPE_SHARED else MAP_SCOPE_PERSONAL
                )
            }, shape = RoundedCornerShape(16.dp)) { Icon(Icons.Default.Add, "Objekt hinzufügen") }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        val contentModifier = if (page == Page.MAP) {
            Modifier.fillMaxSize().background(Color.Transparent)
        } else {
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)))
                .padding(padding)
        }
        Column(contentModifier) {
            if (page != Page.STATS && page != Page.TRASH) {
            }
            when (page) {
                Page.MAP -> Box(Modifier.fillMaxSize()) {
                    TowerMapView(
                        towers = visibleTowers,
                        mapStyle = mapStyle,
                        onTowerSelected = { selectedTower = it },
                        onMapTapped = { lat, lon ->
                            if (selectingLocation && pendingLocationTower != null) {
                                if (canEditAt(lat, lon)) {
                                    pendingLocationTower?.let { editTower = it.copy(latitude = lat, longitude = lon) }
                                    pendingLocationTower = null
                                    selectingLocation = false
                                } else {
                                    scope.launch {
                                        snackbar.showSnackbar("Bearbeiten ist nur in heruntergeladenen Offline-Bereichen möglich.")
                                    }
                                }
                            } else if (distanceMode) {
                                val start = distanceStart
                                if (start == null) {
                                    distanceStart = lat to lon
                                    distanceText = "Startpunkt gewählt"
                                } else {
                                    distanceText = "${distanceMeters(start.first, start.second, lat, lon)}"
                                    distanceStart = null
                                    distanceMode = false
                                }
                            }
                        },
                        onMapReady = { mapRef = it },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (page == Page.MAP) Column(
                        Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 88.dp, end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            OutlinedButton(
                                onClick = { mapStylePickerOpen = true },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f))
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(mapStyle.label)
                            }
                        }
                        OutlinedButton(
                            onClick = { resetMapNorth(mapRef) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f))
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Nord")
                        }
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 14.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmallFloatingActionButton(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                ) locateUser(context, mapRef) else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = "Zum eigenen Standort")
                        }
                        if (session?.isAdmin == true || offlineAreas.isNotEmpty()) {
                            FloatingActionButton(
                                onClick = {
                                    val center = mapRef?.cameraPosition?.target
                                    val area = offlineAreas.firstOrNull()
                                    val latitude = center?.latitude ?: area?.let { (it.south + it.north) / 2.0 } ?: 48.55
                                    val longitude = center?.longitude ?: area?.let { (it.west + it.east) / 2.0 } ?: 9.0
                                    if (canEditAt(latitude, longitude)) {
                                        editTower = Tower(
                                            name = "",
                                            objectType = "Turm",
                                            markerEmoji = defaultMarkerEmoji("Turm"),
                                            latitude = latitude,
                                            longitude = longitude,
                                            mapScope = if (session?.isAdmin == true) MAP_SCOPE_SHARED else MAP_SCOPE_PERSONAL
                                        )
                                    } else {
                                        scope.launch {
                                            snackbar.showSnackbar("Zum Bearbeiten zuerst den angezeigten Bereich offline herunterladen.")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Add, "Objekt hinzufügen")
                            }
                        }
                    }
                    if (selectingLocation || distanceText.isNotBlank()) Column(
                        Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 10.dp, top = 88.dp)
                    ) {
                        if (selectingLocation || distanceText.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), shape = MaterialTheme.shapes.small, modifier = Modifier.padding(top = 6.dp)) {
                                Text(if (selectingLocation) "Kartenpunkt antippen" else distanceText, Modifier.padding(10.dp))
                            }
                        }
                    }
                    Row(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { distanceMode = !distanceMode; distanceStart = null; distanceText = if (distanceMode) "Ersten Punkt antippen" else "" },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f))
                        ) {
                            Icon(Icons.Default.Straighten, null); Spacer(Modifier.width(6.dp)); Text("Distanz")
                        }
                        if (selectingLocation) OutlinedButton(
                            onClick = { selectingLocation = false; editTower = pendingLocationTower; pendingLocationTower = null },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f))
                        ) { Text("Abbrechen") }
                    }
                }
                Page.LIST, Page.FAVORITES -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    item {
                        Text(
                            "${visibleTowers.size} Objekte${if (syncing) " · Synchronisiere …" else if (status.isNotBlank()) " · ${status.take(64)}" else ""}",
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(visibleTowers, key = { it.id }) { tower -> TowerRow(tower, onClick = { selectedTower = tower }) }
                }
                Page.STATS -> StatisticsPage(activeTowers, activeTowers.size)
                Page.ADMIN -> session?.takeIf { it.isAdmin }?.let { AdminDashboardScreen(it) }
                Page.OBJECT_TYPES -> ObjectTypeManagementPage(
                    types = allObjectTypes,
                    definitions = objectTypeDefinitions,
                    onAdd = {
                        editingObjectType = ObjectTypeDefinition(name = "")
                        addingObjectType = true
                    },
                    onEdit = { type ->
                        editingObjectType = objectTypeDefinitions.firstOrNull { it.name == type && !it.isDeleted }
                            ?: defaultObjectTypeDefinition(type)
                        addingObjectType = false
                    },
                    onDelete = { deletingObjectType = it }
                )
                Page.TRASH -> LazyColumn(Modifier.fillMaxSize()) {
                    item { Text("Gelöschte Einträge", Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge) }
                    items(visibleTrash, key = { it.id }) { tower ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(tower.name); Text("${tower.latitude}, ${tower.longitude}", style = MaterialTheme.typography.bodySmall) }
                            if (canEditTower(tower)) {
                                IconButton(onClick = {
                                    scope.launch {
                                        repository.restore(
                                            if (session?.isAdmin == true) tower
                                            else tower.copy(mapScope = MAP_SCOPE_PERSONAL)
                                        )
                                        snackbar.showSnackbar("Eintrag wiederhergestellt")
                                    }
                                }) { Icon(Icons.Default.Restore, "Wiederherstellen") }
                            }
                            if (session?.isAdmin == true || tower.mapScope == MAP_SCOPE_PERSONAL) {
                                IconButton(onClick = { permanentlyDeleting = tower }) { Icon(Icons.Default.Delete, "Endgültig löschen") }
                            }
                        }
                    }
                    }
                    Page.SETTINGS -> Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Darstellung", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { onDarkModeChange(!darkMode) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (darkMode) "Light Mode" else "Dark Mode")
                        }
                        Text("Daten", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (session?.isAdmin == true) {
                                "Administrator: Kartenänderungen werden für alle Nutzer veröffentlicht."
                            } else {
                                "Gemeinsame Karte: nur lesbar. Eigene Änderungen sind nur in heruntergeladenen Bereichen möglich."
                            }
                        )
                        Text("Offline-Bereiche: ${offlineAreas.size}")
                        Text("Offline-Kacheln verwenden den Straßen- oder Dunkel-Stil.")
                        OutlinedButton(
                            enabled = !syncing,
                            onClick = { offlineMapDownloadOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Offline-Karte herunterladen")
                        }
                        if (session?.isAdmin == true && sharedMapConflict != null) {
                            Text(
                                "Eine andere Admin-Sitzung hat die Serverkarte geändert. Wähle, welche Version gelten soll.",
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                enabled = networkAvailable && !syncing,
                                onClick = {
                                    scope.launch {
                                        val pending = sharedMapConflict ?: return@launch
                                        try {
                                            val sharedTowers = withContext(Dispatchers.IO) {
                                                TowerFileTransfer.parseWithMedia(context, "shared-map.json", pending.state)
                                            }
                                            val sharedTypes = TowerFileTransfer.parseObjectTypes(pending.state)
                                            repository.replaceSharedMap(sharedTowers, sharedTypes)
                                            sharedMapRevision = pending.revision
                                            lastPublishedSharedMap = sharedMapSnapshot(context, repository)
                                            sharedMapConflict = null
                                            snackbar.showSnackbar("Serverstand übernommen.")
                                        } catch (failure: java.io.IOException) {
                                            snackbar.showSnackbar("Serverstand konnte nicht geladen werden: ${failure.message}")
                                        } catch (failure: IllegalStateException) {
                                            snackbar.showSnackbar("Serverstand konnte nicht übernommen werden: ${failure.message}")
                                        } catch (failure: IllegalArgumentException) {
                                            snackbar.showSnackbar("Serverstand enthält ungültige Daten: ${failure.message}")
                                        } catch (failure: org.json.JSONException) {
                                            snackbar.showSnackbar("Serverstand ist ungültig: ${failure.message}")
                                        } catch (failure: SecurityException) {
                                            snackbar.showSnackbar(
                                                "Serverstand enthält nicht zugängliche Fotos: ${failure.message ?: "Fotozugriff fehlt."}"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Serverstand übernehmen (lokale Änderungen verwerfen)") }
                            OutlinedButton(
                                enabled = networkAvailable && !syncing,
                                onClick = {
                                    scope.launch {
                                        val pending = sharedMapConflict ?: return@launch
                                        val administrator = session?.takeIf { it.isAdmin } ?: return@launch
                                        try {
                                            val state = sharedMapSnapshot(context, repository)
                                            val saved = AccountApi(administrator.serverUrl).saveSharedMap(
                                                administrator.token,
                                                pending.revision,
                                                state
                                            )
                                            sharedMapRevision = saved.optLong("revision", pending.revision + 1L)
                                            lastPublishedSharedMap = state
                                            sharedMapConflict = null
                                            snackbar.showSnackbar("Lokale Admin-Änderungen veröffentlicht.")
                                        } catch (failure: java.io.IOException) {
                                            snackbar.showSnackbar("Änderungen konnten nicht veröffentlicht werden: ${failure.message}")
                                        } catch (failure: IllegalStateException) {
                                            val latest = try {
                                                AccountApi(administrator.serverUrl).getSharedMap()
                                            } catch (refreshFailure: java.io.IOException) {
                                                snackbar.showSnackbar("Serverstand konnte nicht aktualisiert werden: ${refreshFailure.message}")
                                                return@launch
                                            } catch (refreshFailure: IllegalStateException) {
                                                snackbar.showSnackbar("Serverstand konnte nicht aktualisiert werden: ${refreshFailure.message}")
                                                return@launch
                                            }
                                            val latestState = latest.optString("state")
                                                .takeIf { it.isNotBlank() && it != "null" }
                                            if (latestState != null) {
                                                sharedMapConflict = SharedMapConflict(
                                                    latest.optLong("revision", pending.revision),
                                                    latestState
                                                )
                                                snackbar.showSnackbar("Serverstand hat sich erneut geändert. Bitte erneut auswählen.")
                                            } else {
                                                snackbar.showSnackbar("Serverkarte enthält keinen Stand zum Übernehmen.")
                                            }
                                        } catch (failure: IllegalArgumentException) {
                                            snackbar.showSnackbar("Änderungen sind ungültig: ${failure.message}")
                                        } catch (failure: org.json.JSONException) {
                                            snackbar.showSnackbar("Änderungen konnten nicht serialisiert werden: ${failure.message}")
                                        } catch (failure: SecurityException) {
                                            snackbar.showSnackbar(
                                                "Änderungen enthalten nicht zugängliche Fotos: ${failure.message ?: "Fotozugriff fehlt."}"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Lokale Änderungen veröffentlichen") }
                        }
                        OutlinedButton(enabled = !syncing, onClick = {
                            scope.launch {
                                syncing = true
                                runCatching { repository.syncOpenStreetMap() }
                                    .onSuccess { snackbar.showSnackbar("$it OSM-Objekte synchronisiert") }
                                    .onFailure { snackbar.showSnackbar("Synchronisierung fehlgeschlagen: ${it.message}") }
                                syncing = false
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (syncing) "Synchronisiere …" else "OSM-Daten aktualisieren") }
                        OutlinedButton(onClick = { showEmfInfo = true }, modifier = Modifier.fillMaxWidth()) { Text("EMF-Daten") }
                        OutlinedButton(onClick = { page = Page.TRASH }, modifier = Modifier.fillMaxWidth()) { Text("Papierkorb (${trash.size})") }
                        Text("Dateien", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { importPicker.launch(arrayOf("text/*", "application/json", "application/geo+json", "application/vnd.google-earth.kml+xml", "*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Datei importieren") }
                        OutlinedButton(onClick = shareMap, modifier = Modifier.fillMaxWidth()) { Text("Karte teilen") }
                        OutlinedButton(onClick = { pendingExport = ExportFormat.MAP; exportPicker.launch("karte.json") }, modifier = Modifier.fillMaxWidth()) { Text("Karte als Datei speichern") }
                        OutlinedButton(onClick = { pendingExport = ExportFormat.CSV; exportPicker.launch("towermap-bw.csv") }, modifier = Modifier.fillMaxWidth()) { Text("CSV exportieren") }
                        OutlinedButton(onClick = { pendingExport = ExportFormat.GEOJSON; exportPicker.launch("towermap-bw.geojson") }, modifier = Modifier.fillMaxWidth()) { Text("GeoJSON exportieren") }
                        OutlinedButton(onClick = { pendingExport = ExportFormat.KML; exportPicker.launch("towermap-bw.kml") }, modifier = Modifier.fillMaxWidth()) { Text("KML exportieren") }
                        OutlinedButton(onClick = { pendingExport = ExportFormat.BACKUP; exportPicker.launch("towermap-bw-backup.json") }, modifier = Modifier.fillMaxWidth()) { Text("Backup erstellen") }
                    }
                    Page.ACCOUNT -> AccountScreen(
                        onAuthenticated = { authenticated ->
                            onSessionChange(authenticated)
                            page = Page.PROFILE
                        },
                        onCancel = { page = Page.MAP }
                    )
                    Page.PROFILE -> session?.let { activeSession ->
                        ProfileScreen(
                            session = activeSession,
                            avatarUri = avatarUri,
                            onSessionChanged = onSessionChange,
                            onAvatarChanged = { uri ->
                                avatarUri = uri
                                profilePreferences.edit().putString(avatarKey, uri).apply()
                            },
                            onLogout = {
                                scope.launch {
                                    var serverLogoutFailed = false
                                    try {
                                        AccountApi(activeSession.serverUrl)
                                            .logout(activeSession.token)
                                    } catch (_: java.io.IOException) {
                                        serverLogoutFailed = true
                                    } catch (_: IllegalStateException) {
                                        serverLogoutFailed = true
                                    } catch (_: IllegalArgumentException) {
                                        serverLogoutFailed = true
                                    } catch (_: java.security.GeneralSecurityException) {
                                        serverLogoutFailed = true
                                    } catch (_: org.json.JSONException) {
                                        serverLogoutFailed = true
                                    }
                                    onSessionChange(null)
                                    page = Page.MAP
                                    if (serverLogoutFailed) snackbar.showSnackbar("Lokal abgemeldet; Server konnte nicht erreicht werden.")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (mapStylePickerOpen) {
        ModalBottomSheet(
            onDismissRequest = { mapStylePickerOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Kartenstil", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Wähle eine Kartenansicht",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(MapStyle.entries, key = { it.name }) { style ->
                        MapStyleOption(
                            style = style,
                            selected = mapStyle == style,
                            onClick = {
                                mapStyle = style
                                mapStylePickerOpen = false
                            }
                        )
                    }
                }
            }
        }
    }

    if (filterOpen) {
        ModalBottomSheet(
            onDismissRequest = { filterOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Filter", style = MaterialTheme.typography.titleLarge)

                Text("Objektart", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FilterChip(
                        selected = objectTypeFilter.isEmpty(),
                        onClick = { objectTypeFilter = emptySet() },
                        label = { Text("Alle") }
                    )
                    allObjectTypes.forEach { type ->
                        FilterChip(
                            selected = type in objectTypeFilter,
                            onClick = {
                                objectTypeFilter = toggleObjectTypeFilter(objectTypeFilter, type)
                            },
                            label = { Text(type) }
                        )
                    }
                }

                if (showHeightFilter) {
                    Text("Höhenbereich: ${minHeight.toInt()}–${heightLimit.toInt()} m", style = MaterialTheme.typography.titleSmall)
                    RangeSlider(
                        value = minHeight.toFloat()..heightLimit.toFloat(),
                        onValueChange = { range ->
                            minHeight = range.start.toDouble()
                            heightLimit = range.endInclusive.toDouble()
                        },
                        valueRange = 0f..1000f
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = onlyVisited, onClick = { onlyVisited = !onlyVisited; if (onlyVisited) onlyNotVisited = false }, label = { Text("Besucht") })
                    FilterChip(selected = onlyNotVisited, onClick = { onlyNotVisited = !onlyNotVisited; if (onlyNotVisited) onlyVisited = false }, label = { Text("Offen") })
                    FilterChip(selected = onlyInteresting, onClick = { onlyInteresting = !onlyInteresting }, label = { Text("Interessant") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(structureFilter, { structureFilter = it }, Modifier.weight(1f), label = { Text("Bauart") }, singleLine = true)
                    OutlinedTextField(materialFilter, { materialFilter = it }, Modifier.weight(1f), label = { Text("Material") }, singleLine = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        minHeight = 0.0
                        heightLimit = 1000.0
                        objectTypeFilter = emptySet()
                        onlyVisited = false
                        onlyNotVisited = false
                        onlyInteresting = false
                        structureFilter = ""
                        materialFilter = ""
                    }) { Text("Zurücksetzen") }
                    TextButton(onClick = { filterOpen = false }) { Text("Anwenden") }
                }
            }
        }
    }

    if (editingObjectType != null) {
        ObjectTypeDefinitionDialog(
            definition = editingObjectType!!,
            isNew = addingObjectType,
            onDismiss = {
                editingObjectType = null
                addingObjectType = false
                editTower = pendingObjectTypeTower
                pendingObjectTypeTower = null
            },
            onSave = { draft, renamedFields ->
                val typeName = draft.name.trim()
                if (typeName.isBlank() || typeName.equals("Eigener Typ", ignoreCase = true)) {
                    scope.launch { snackbar.showSnackbar("Bitte einen gültigen Namen für die Objektart eingeben") }
                } else if (addingObjectType && allObjectTypes.any { it.equals(typeName, ignoreCase = true) }) {
                    scope.launch { snackbar.showSnackbar("Diese Objektart gibt es bereits") }
                } else {
                    val fieldList = draft.customFieldNames.lines()
                        .map(String::trim)
                        .filter(String::isNotBlank)
                    if (fieldList.distinctBy(String::lowercase).size != fieldList.size) {
                        scope.launch { snackbar.showSnackbar("Jedes eigene Informationsfeld muss einen eindeutigen Namen haben") }
                    } else {
                        val fields = fieldList.joinToString("\n")
                        scope.launch {
                            runCatching {
                                repository.saveObjectType(
                                    draft.copy(name = typeName, customFieldNames = fields),
                                    renamedFields.filterValues(String::isNotBlank)
                                )
                            }.onSuccess {
                                editingObjectType = null
                                addingObjectType = false
                                pendingObjectTypeTower?.let { tower ->
                                    editTower = tower.copy(
                                        objectType = typeName,
                                        markerEmoji = defaultMarkerEmoji(typeName),
                                        heightMeters = if (draft.heightEnabled) tower.heightMeters else null
                                    )
                                }
                                pendingObjectTypeTower = null
                                snackbar.showSnackbar("Objektart gespeichert")
                            }.onFailure {
                                snackbar.showSnackbar("Objektart konnte nicht gespeichert werden: ${it.message}")
                            }
                        }
                    }
                }
            }
        )
    }

    if (editTower != null) TowerEditorDialog(
        tower = editTower!!,
        objectTypes = allObjectTypes,
        objectTypeDefinitions = objectTypeDefinitions,
        onDismiss = { editTower = null; duplicateWarning = false; pendingSave = null },
        onPickLocation = { draft -> pendingLocationTower = draft; editTower = null; selectingLocation = true; page = Page.MAP },
        onPickPhotos = { draft -> editTower = draft; photoPicker.launch(arrayOf("image/*")) },
        onCreateObjectType = { draft ->
            pendingObjectTypeTower = draft
            editTower = null
            editingObjectType = ObjectTypeDefinition(name = "")
            addingObjectType = true
        },
        onSave = { draft ->
            scope.launch {
                val scopedDraft = withCurrentEditScope(draft)
                val original = editTower
                if (session?.isAdmin != true &&
                    (!canEditTower(scopedDraft) || (original != null && original.id != 0L && !canEditTower(original)))
                ) {
                    snackbar.showSnackbar("Bearbeiten ist nur innerhalb heruntergeladener Offline-Bereiche möglich.")
                    return@launch
                }
                if (scopedDraft.name.isBlank() ||
                    scopedDraft.objectType.isBlank() ||
                    scopedDraft.objectType == "Eigener Typ" ||
                    scopedDraft.latitude !in -90.0..90.0 ||
                    scopedDraft.longitude !in -180.0..180.0
                ) {
                    snackbar.showSnackbar("Name, Objektart und gültige Koordinaten sind erforderlich")
                    return@launch
                }
                val matches = if (scopedDraft.id == 0L) {
                    (repository.nearby(scopedDraft.latitude, scopedDraft.longitude) + repository.getAll().filter { it.name.trim().equals(scopedDraft.name.trim(), true) })
                        .distinctBy { it.id }
                } else emptyList()
                if (matches.isNotEmpty() && pendingSave == null) {
                    pendingSave = scopedDraft
                    duplicateWarningText = "Ähnliche oder nahe Einträge: ${matches.joinToString { it.name }}. Trotzdem speichern?"
                    duplicateWarning = true
                } else {
                    repository.save(scopedDraft)
                    editTower = null
                    pendingSave = null
                    snackbar.showSnackbar("Turm gespeichert")
                }
            }
        }
    )

    if (duplicateWarning && pendingSave != null) AlertDialog(
        onDismissRequest = { duplicateWarning = false; pendingSave = null },
        icon = { Icon(Icons.Default.Warning, null) },
        title = { Text("Möglicher Duplikateintrag") },
        text = { Text(duplicateWarningText) },
        confirmButton = { TextButton(onClick = {
            val draft = pendingSave!!
            scope.launch { repository.save(draft); editTower = null; pendingSave = null; duplicateWarning = false; snackbar.showSnackbar("Turm gespeichert") }
        }) { Text("Trotzdem speichern") } },
        dismissButton = { TextButton(onClick = { duplicateWarning = false; pendingSave = null }) { Text("Prüfen") } }
    )

    if (permanentlyDeleting != null) AlertDialog(
        onDismissRequest = { permanentlyDeleting = null },
        icon = { Icon(Icons.Default.Warning, null) },
        title = { Text("Eintrag endgültig löschen?") },
        text = { Text("${permanentlyDeleting?.name} kann danach nicht wiederhergestellt werden.") },
        confirmButton = { TextButton(onClick = {
            val tower = permanentlyDeleting ?: return@TextButton
            scope.launch { repository.permanentlyDelete(tower); permanentlyDeleting = null; snackbar.showSnackbar("Endgültig gelöscht") }
        }) { Text("Endgültig löschen") } },
        dismissButton = { TextButton(onClick = { permanentlyDeleting = null }) { Text("Abbrechen") } }
    )

    if (deletingObjectType != null) {
        val typeName = deletingObjectType!!
        val objectCount = (towers + trash).count { it.objectType == typeName }
        AlertDialog(
            onDismissRequest = { deletingObjectType = null },
            icon = { Icon(Icons.Default.Warning, null) },
            title = { Text("Objektart endgültig löschen?") },
            text = {
                Text(
                    "„$typeName“ und alle $objectCount zugehörigen Objekte werden dauerhaft gelöscht. " +
                        "Diese Aktion kann nicht rückgängig gemacht werden."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { repository.permanentlyDeleteObjectType(typeName) }
                            .onSuccess {
                                objectTypeFilter = objectTypeFilter - typeName
                                if (selectedTower?.objectType == typeName) selectedTower = null
                                if (editTower?.objectType == typeName) editTower = null
                                deletingObjectType = null
                                snackbar.showSnackbar("Objektart und zugehörige Objekte endgültig gelöscht")
                            }
                            .onFailure {
                                snackbar.showSnackbar("Objektart konnte nicht gelöscht werden: ${it.message}")
                            }
                    }
                }) { Text("Endgültig löschen") }
            },
            dismissButton = {
                TextButton(onClick = { deletingObjectType = null }) { Text("Abbrechen") }
            }
        )
    }

    if (selectedTower != null) {
        TowerDetailDialog(
            tower = selectedTower!!,
            objectTypeDefinitions = objectTypeDefinitions,
            editable = canEditTower(selectedTower!!),
            deletable = session?.isAdmin == true || selectedTower!!.isCustom,
            onDismiss = { selectedTower = null },
            onEdit = { editTower = it; selectedTower = null },
            onDelete = { tower ->
                scope.launch {
                    repository.delete(if (session?.isAdmin == true) tower else tower.copy(mapScope = MAP_SCOPE_PERSONAL))
                    selectedTower = null
                    snackbar.showSnackbar("In Papierkorb verschoben")
                }
            },
            onUpdate = { updated ->
                scope.launch {
                    val localChange = if (session?.isAdmin == true) updated else updated.copy(mapScope = MAP_SCOPE_PERSONAL)
                    repository.save(localChange)
                    selectedTower = localChange
                }
            },
            onNavigate = { tower ->
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${tower.latitude},${tower.longitude}"))
                runCatching { context.startActivity(intent) }.onFailure { Toast.makeText(context, "Keine Navigations-App verfügbar", Toast.LENGTH_SHORT).show() }
            },
            onShare = { tower ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${tower.name}\n${tower.latitude}, ${tower.longitude}\n${tower.sourceUrl}")
                }
                context.startActivity(Intent.createChooser(intent, "Turm teilen"))
            }
        )
    }

    if (showEmfInfo) AlertDialog(
        onDismissRequest = { showEmfInfo = false },
        icon = { Icon(Icons.Default.Info, null) },
        title = { Text("EMF-Daten") },
        text = { Text("Es ist keine verifizierte, maschinenlesbare öffentliche EMF-Messdatenquelle für diese Karte konfiguriert. Daher werden keine Messwerte oder berechneten Werte angezeigt. Messungen und Berechnungen müssen getrennt und mit Quelle, Zeitpunkt und Methode ausgewiesen werden.") },
        confirmButton = { TextButton(onClick = { showEmfInfo = false }) { Text("Schließen") } }
    )

    if (offlineMapDownloadOpen) OfflineMapDownloadDialog(
        mapStyleUrl = mapStyle.styleJson.takeIf { it.startsWith("http") } ?: MapStyle.STREET.styleJson,
        onDismiss = { offlineMapDownloadOpen = false },
        onDownloaded = {
            offlineAreas = OfflineMapAreaStore.load(context)
            if (!mapStyle.styleJson.startsWith("http")) mapStyle = MapStyle.STREET
            status = "Offline-Kartenbereich vollständig heruntergeladen."
        }
    )
}

@Composable
private fun MapStyleOption(style: MapStyle, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Column {
            MapStylePreview(style, Modifier.fillMaxWidth().height(104.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(style.label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        style.description(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Ausgewählt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun MapStyle.description(): String = when (this) {
    MapStyle.STREET -> "Straßen und Orte"
    MapStyle.DARK -> "Dunkle Straßenkarte"
    MapStyle.SATELLITE -> "Satellitenansicht"
    MapStyle.HYBRID -> "Satellit mit Beschriftungen"
    MapStyle.TERRAIN -> "Relief und Höhenlinien"
}

@Composable
private fun MapStylePreview(style: MapStyle, modifier: Modifier = Modifier) {
    val palette = when (style) {
        MapStyle.STREET -> MapPreviewPalette(
            base = Color(0xFFE9E8E1), park = Color(0xFFC9DEC0), water = Color(0xFFADD4E3),
            road = Color(0xFFFCFCF8), roadEdge = Color(0xFFC9C9C1), contour = Color(0xFFB7CDAF)
        )
        MapStyle.DARK -> MapPreviewPalette(
            base = Color(0xFF202A35), park = Color(0xFF2D423B), water = Color(0xFF29485C),
            road = Color(0xFF738397), roadEdge = Color(0xFF17212B), contour = Color(0xFF465449)
        )
        MapStyle.SATELLITE -> MapPreviewPalette(
            base = Color(0xFF596348), park = Color(0xFF6D714A), water = Color(0xFF3B6672),
            road = Color(0xFFD4C8AB), roadEdge = Color(0xFF343A30), contour = Color(0xFF78805C)
        )
        MapStyle.HYBRID -> MapPreviewPalette(
            base = Color(0xFF596348), park = Color(0xFF6D714A), water = Color(0xFF3B6672),
            road = Color(0xFFFFF1D2), roadEdge = Color(0xFF333B31), contour = Color(0xFF78805C)
        )
        MapStyle.TERRAIN -> MapPreviewPalette(
            base = Color(0xFFE7E0C9), park = Color(0xFFC9D5B0), water = Color(0xFFA8CCDA),
            road = Color(0xFFFFFCF2), roadEdge = Color(0xFFD0C3A8), contour = Color(0xFFB6A77E)
        )
    }
    Canvas(modifier.clip(RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp))) {
        val w = size.width
        val h = size.height
        drawRect(palette.base)

        if (style == MapStyle.SATELLITE || style == MapStyle.HYBRID) {
            drawCircle(Color(0xFF77734A), w * 0.27f, Offset(w * 0.18f, h * 0.28f))
            drawCircle(Color(0xFF465B42), w * 0.34f, Offset(w * 0.78f, h * 0.78f))
            drawCircle(Color(0xFF766B48), w * 0.2f, Offset(w * 0.82f, h * 0.2f))
            drawCircle(Color(0xFF465943), w * 0.18f, Offset(w * 0.38f, h * 0.76f))
        } else {
            drawCircle(palette.park, w * 0.2f, Offset(w * 0.18f, h * 0.28f))
            drawCircle(palette.park, w * 0.25f, Offset(w * 0.82f, h * 0.79f))
            drawCircle(palette.park, w * 0.15f, Offset(w * 0.82f, h * 0.18f))
        }

        if (style == MapStyle.TERRAIN) {
            for (index in 0..4) {
                val y = h * (0.12f + index * 0.17f)
                val contourPath = Path().apply {
                    moveTo(-w * 0.05f, y)
                    cubicTo(w * 0.24f, y - h * 0.13f, w * 0.56f, y + h * 0.13f, w * 1.05f, y - h * 0.03f)
                }
                drawPath(contourPath, palette.contour.copy(alpha = 0.75f), style = Stroke(width = 1.2.dp.toPx()))
            }
        }

        val river = Path().apply {
            moveTo(-w * 0.08f, h * 0.68f)
            cubicTo(w * 0.23f, h * 0.42f, w * 0.47f, h * 0.91f, w * 1.08f, h * 0.37f)
        }
        drawPath(river, palette.water, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))

        val mainRoad = Path().apply {
            moveTo(-w * 0.08f, h * 0.2f)
            cubicTo(w * 0.32f, h * 0.28f, w * 0.58f, h * 0.04f, w * 1.08f, h * 0.56f)
        }
        drawPath(mainRoad, palette.roadEdge, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
        drawPath(mainRoad, palette.road, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))

        val crossRoad = Path().apply {
            moveTo(w * 0.35f, -h * 0.08f)
            cubicTo(w * 0.28f, h * 0.3f, w * 0.65f, h * 0.6f, w * 0.52f, h * 1.08f)
        }
        drawPath(crossRoad, palette.roadEdge, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
        drawPath(crossRoad, palette.road, style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))

        drawCircle(Color(0xFFE76559), w * 0.035f, Offset(w * 0.57f, h * 0.48f))
        drawCircle(Color.White, w * 0.012f, Offset(w * 0.57f, h * 0.48f))
    }
}

private data class MapPreviewPalette(
    val base: Color,
    val park: Color,
    val water: Color,
    val road: Color,
    val roadEdge: Color,
    val contour: Color
)

@Composable
private fun TowerRow(tower: Tower, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(13.dp), modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                if (tower.markerEmoji.isBlank()) {
                    Icon(Icons.Default.Place, null, tint = Color(android.graphics.Color.parseColor(tower.customColor?.let { String.format("#%06X", 0xFFFFFF and it) } ?: heightColor(tower.heightMeters))), modifier = Modifier.size(23.dp))
                } else {
                    Text(tower.markerEmoji, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tower.name, style = MaterialTheme.typography.titleSmall)
            Text(listOfNotNull(tower.objectType, tower.municipality.ifBlank { null }, tower.county.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        tower.heightMeters?.let { Text("${"%.0f".format(it)} m", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary) }
        if (tower.favorite) Icon(Icons.Default.Favorite, null, Modifier.padding(start = 8.dp).size(16.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun StatisticsPage(towers: List<Tower>, count: Int) {
    val knownHeights = towers.mapNotNull(Tower::heightMeters)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Statistik", style = MaterialTheme.typography.headlineSmall)
        Text("$count erfasste Objekte · ${knownHeights.size} mit bekannter Höhe")
        Text("Favoriten: ${towers.count { it.favorite }} · Besucht: ${towers.count { it.visited }} · Interessant: ${towers.count { it.interesting }}")
        Text("Eigene Einträge: ${towers.count { it.isUserCreated() }} · Vorinstalliert: ${towers.count { it.isPreinstalled() }} · OpenStreetMap: ${towers.count { !it.isCustom }}")
        Text("Objektarten", style = MaterialTheme.typography.titleMedium)
        towers.groupingBy { it.objectType }.eachCount().toList().sortedByDescending { it.second }.forEach { (type, amount) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(type, Modifier.weight(1f).padding(start = 10.dp))
                Text(amount.toString(), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            }
        }
        val tallest = towers.filter { it.heightMeters != null }.maxByOrNull { it.heightMeters!! }
        Text("Höhenvergleich", style = MaterialTheme.typography.titleMedium)
        Text(tallest?.let { "Höchstes Objekt: ${it.name} · ${"%.1f".format(it.heightMeters)} m" } ?: "Keine Höhenangaben verfügbar")
        listOf("< 20 m" to towers.count { it.heightMeters != null && it.heightMeters < 20 }, "20–50 m" to towers.count { it.heightMeters != null && it.heightMeters >= 20 && it.heightMeters < 50 }, "50–100 m" to towers.count { it.heightMeters != null && it.heightMeters >= 50 && it.heightMeters < 100 }, "100–150 m" to towers.count { it.heightMeters != null && it.heightMeters >= 100 && it.heightMeters <= 150 }, "> 150 m" to towers.count { it.heightMeters != null && it.heightMeters > 150 }, "Unbekannt" to towers.count { it.heightMeters == null }).forEach { (label, amount) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(Color(android.graphics.Color.parseColor(heightColor(when (label) { "< 20 m" -> 10.0; "20–50 m" -> 30.0; "50–100 m" -> 75.0; "100–150 m" -> 125.0; "> 150 m" -> 175.0; else -> null }))), CircleShape))
                Text(label, Modifier.weight(1f).padding(start = 10.dp))
                Text(amount.toString())
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun ObjectTypeManagementPage(
    types: List<String>,
    definitions: List<ObjectTypeDefinition>,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Objektarten verwalten", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Lege eigene Objektarten an und bestimme, welche Informationen angezeigt werden. Zum Löschen eine Objektart lange drücken.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Objektart erstellen")
        }
        types.forEach { type ->
            val definition = definitions.firstOrNull { it.name == type && !it.isDeleted } ?: defaultObjectTypeDefinition(type)
            Surface(
                modifier = Modifier.fillMaxWidth().combinedClickable(
                    onClick = { onEdit(type) },
                    onLongClick = { onDelete(type) }
                ),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(type, style = MaterialTheme.typography.titleMedium)
                    Text(
                        buildList {
                            if (definition.heightEnabled) add("Höhe")
                            OBJECT_TYPE_INFO_FIELDS
                                .filter { it.id in definition.visibleInfoFields.split(',') }
                                .forEach { add(it.label) }
                            definition.customFieldNames.lines().map(String::trim).filter(String::isNotBlank).forEach(::add)
                        }.ifEmpty { listOf("Keine Detailinformationen") }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ObjectTypeDefinitionDialog(
    definition: ObjectTypeDefinition,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ObjectTypeDefinition, Map<String, String>) -> Unit
) {
    var name by remember(definition.name, isNew) { mutableStateOf(definition.name) }
    var heightEnabled by remember(definition.name, isNew) { mutableStateOf(definition.heightEnabled) }
    var visibleInfoFields by remember(definition.name, isNew) {
        mutableStateOf(definition.visibleInfoFields.split(',').filter(String::isNotBlank).toSet())
    }
    var customFields by remember(definition.name, isNew) {
        mutableStateOf(
            definition.customFieldNames.lines()
                .map(String::trim)
                .filter(String::isNotBlank)
                .map { CustomFieldDraft(it, it) }
        )
    }
    var newFieldName by remember(definition.name, isNew) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Objektart erstellen" else "Objektart bearbeiten") },
        text = {
            Column(
                Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name der Objektart") },
                    singleLine = true,
                    readOnly = !isNew
                )
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { heightEnabled = !heightEnabled },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = heightEnabled, onCheckedChange = { heightEnabled = it })
                    Text("Höhenangabe verwenden")
                }
                Text("Standardinformationen in den Details anzeigen", style = MaterialTheme.typography.titleSmall)
                OBJECT_TYPE_INFO_FIELDS.forEach { field ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            visibleInfoFields = if (field.id in visibleInfoFields) {
                                visibleInfoFields - field.id
                            } else {
                                visibleInfoFields + field.id
                            }
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = field.id in visibleInfoFields,
                            onCheckedChange = { checked ->
                                visibleInfoFields = if (checked) visibleInfoFields + field.id else visibleInfoFields - field.id
                            }
                        )
                        Text(field.label)
                    }
                }
                Text("Eigene Informationsfelder", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Felder kannst du hinzufügen, umbenennen oder entfernen. Vorhandene Werte bleiben beim Umbenennen erhalten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                customFields.forEachIndexed { index, field ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = field.name,
                            onValueChange = { updated ->
                                customFields = customFields.toMutableList().also {
                                    it[index] = field.copy(name = updated)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Feldname") },
                            singleLine = true
                        )
                        IconButton(onClick = {
                            customFields = customFields.toMutableList().also { it.removeAt(index) }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Feld entfernen")
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newFieldName,
                        onValueChange = { newFieldName = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Neues Feld") },
                        singleLine = true
                    )
                    IconButton(onClick = {
                        if (newFieldName.isNotBlank()) {
                            customFields = customFields + CustomFieldDraft(null, newFieldName.trim())
                            newFieldName = ""
                        }
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Feld hinzufügen")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val renamedFields = customFields.mapNotNull { field ->
                    val oldName = field.originalName
                    val newName = field.name.trim()
                    if (oldName != null && newName.isNotBlank() && oldName != newName) oldName to newName else null
                }.toMap()
                onSave(
                    definition.copy(
                        name = name,
                        heightEnabled = heightEnabled,
                        customFieldNames = customFields.joinToString("\n") { it.name },
                        visibleInfoFields = visibleInfoFields.joinToString(",")
                    ),
                    renamedFields
                )
            }) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TowerEditorDialog(
    tower: Tower,
    objectTypes: List<String>,
    objectTypeDefinitions: List<ObjectTypeDefinition>,
    onDismiss: () -> Unit,
    onPickLocation: (Tower) -> Unit,
    onPickPhotos: (Tower) -> Unit,
    onCreateObjectType: (Tower) -> Unit,
    onSave: (Tower) -> Unit
) {
    var draft by remember(tower.id, tower.updatedAt) { mutableStateOf(tower) }
    var heightText by remember(tower.id) { mutableStateOf(tower.heightMeters?.toString().orEmpty()) }
    var yearText by remember(tower.id) { mutableStateOf(tower.constructionYear?.toString().orEmpty()) }
    var latitudeText by remember(tower.id) { mutableStateOf(tower.latitude.toString()) }
    var longitudeText by remember(tower.id) { mutableStateOf(tower.longitude.toString()) }
    var customInfoValues by remember(tower.id, tower.updatedAt) { mutableStateOf(parseCustomInfo(tower.customInfo)) }
    var enteringCustomType by remember(tower.id, tower.updatedAt) {
        mutableStateOf(tower.objectType == "Eigener Typ")
    }
    var customTypeName by remember(tower.id, tower.updatedAt) {
        mutableStateOf(tower.objectType.takeUnless { it in objectTypes || it == "Eigener Typ" }.orEmpty())
    }
    val selectedTypeDefinition = objectTypeDefinitions.firstOrNull { it.name == draft.objectType }
        ?: defaultObjectTypeDefinition(draft.objectType)
    val customFieldNames = selectedTypeDefinition.customFieldNames.lines()
        .map(String::trim)
        .filter(String::isNotBlank)
    LaunchedEffect(tower.photoUris) {
        if (tower.photoUris != draft.photoUris) draft = draft.copy(photoUris = tower.photoUris)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (tower.id == 0L) "Objekt hinzufügen" else "Objekt bearbeiten") },
        text = {
            Column(Modifier.heightIn(max = 580.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorField("Name", draft.name) { draft = draft.copy(name = it) }
                Text("Objektart", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    objectTypes.forEach { type ->
                        FilterChip(selected = draft.objectType == type, onClick = {
                            enteringCustomType = false
                            customTypeName = ""
                            val enabled = isHeightEnabledForType(type, objectTypeDefinitions)
                            heightText = if (enabled) draft.heightMeters?.toString().orEmpty() else ""
                            draft = draft.copy(
                                objectType = type,
                                markerEmoji = defaultMarkerEmoji(type),
                                heightMeters = if (enabled) draft.heightMeters else null
                            )
                        }, label = { Text(type) })
                    }
                    FilterChip(
                        selected = enteringCustomType,
                        onClick = {
                            enteringCustomType = true
                            customTypeName = ""
                            draft = draft.copy(objectType = "", markerEmoji = "📍", heightMeters = null)
                            heightText = ""
                        },
                        label = { Text("Eigener Typ") }
                    )
                }
                OutlinedButton(
                    onClick = { onCreateObjectType(draft) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Neue Objektart erstellen")
                }
                if (enteringCustomType) {
                    EditorField("Eigene Objektart", customTypeName) {
                        customTypeName = it
                        draft = draft.copy(objectType = it)
                    }
                }
                if (isHeightEnabledForType(draft.objectType, objectTypeDefinitions)) {
                    EditorField("Höhe (m)", heightText, KeyboardType.Decimal) {
                        heightText = it
                        draft = draft.copy(heightMeters = it.replace(',', '.').toDoubleOrNull())
                    }
                }
                customFieldNames.forEach { fieldName ->
                    EditorField(fieldName, customInfoValues[fieldName].orEmpty()) { value ->
                        customInfoValues = customInfoValues + (fieldName to value)
                        draft = draft.copy(customInfo = encodeCustomInfo(customInfoValues))
                    }
                }
                EditorField("Baujahr", yearText, KeyboardType.Number) { yearText = it; draft = draft.copy(constructionYear = it.toIntOrNull()) }
                EditorField("Bauart / Ausführung", draft.structure) { draft = draft.copy(structure = it) }
                EditorField("Material", draft.material) { draft = draft.copy(material = it) }
                EditorField("Betreiber", draft.operator) { draft = draft.copy(operator = it) }
                EditorField("Breitengrad", latitudeText, KeyboardType.Decimal) { latitudeText = it; it.replace(',', '.').toDoubleOrNull()?.let { value -> draft = draft.copy(latitude = value) } }
                EditorField("Längengrad", longitudeText, KeyboardType.Decimal) { longitudeText = it; it.replace(',', '.').toDoubleOrNull()?.let { value -> draft = draft.copy(longitude = value) } }
                OutlinedButton(onClick = { onPickLocation(draft) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Place, null); Spacer(Modifier.width(6.dp)); Text("Standort auf Karte wählen") }
                EditorField("Landkreis", draft.county) { draft = draft.copy(county = it) }
                EditorField("Gemeinde", draft.municipality) { draft = draft.copy(municipality = it) }
                EditorField("Eigene Kategorie", draft.category) { draft = draft.copy(category = it) }
                Row {
                    FilterChip(draft.favorite, { draft = draft.copy(favorite = !draft.favorite) }, label = { Text("Favorit") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(draft.visited, { draft = draft.copy(visited = !draft.visited) }, label = { Text("Besucht") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(draft.interesting, { draft = draft.copy(interesting = !draft.interesting) }, label = { Text("Interessant") })
                }
                Text("Markerfarbe")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(0xFF32C878, 0xFFF4D44D, 0xFFF19A38, 0xFFE95454, 0xFFA477EF, 0xFF44A7E8).forEach { argb ->
                        Box(Modifier.size(30.dp).background(Color(argb), CircleShape).clickable { draft = draft.copy(customColor = argb.toInt()) })
                    }
                    TextButton(onClick = { draft = draft.copy(customColor = null) }) { Text("Auto") }
                }
                Text("Karten-Emoji", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MARKER_EMOJIS.forEach { emoji ->
                        FilterChip(
                            selected = draft.markerEmoji == emoji,
                            onClick = { draft = draft.copy(markerEmoji = emoji) },
                            label = { Text(emoji) }
                        )
                    }
                    FilterChip(
                        selected = draft.markerEmoji.isBlank(),
                        onClick = { draft = draft.copy(markerEmoji = "") },
                        label = { Text("Farbe") }
                    )
                }
                EditorField("Notizen", draft.notes, singleLine = false) { draft = draft.copy(notes = it) }
                OutlinedButton(onClick = { onPickPhotos(draft) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text("Fotos auswählen (${draft.photoUris.lines().count(String::isNotBlank)})") }
                if (draft.photoUris.isNotBlank()) {
                    TextButton(onClick = { draft = draft.copy(photoUris = "") }) {
                        Text("Gespeicherte Fotos entfernen")
                    }
                }
                Text("Quelle: ${draft.source}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(draft) }) { Text("Speichern") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}

@Composable
private fun EditorField(label: String, value: String, keyboardType: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

private fun parseCustomInfo(value: String): Map<String, String> {
    if (value.isBlank()) return emptyMap()
    return try {
        val json = JSONObject(value)
        json.keys().asSequence().associateWith { key -> json.optString(key) }
    } catch (error: org.json.JSONException) {
        android.util.Log.w("SidequestMap", "Stored custom object information is invalid", error)
        emptyMap()
    }
}

private fun encodeCustomInfo(values: Map<String, String>): String =
    JSONObject().apply {
        values.filterValues(String::isNotBlank).forEach { (key, value) -> put(key, value) }
    }.toString()

private fun customInfoEntries(value: String): List<Pair<String, String>> =
    parseCustomInfo(value).filterValues(String::isNotBlank).toList()

@Composable
private fun TowerDetailDialog(
    tower: Tower,
    objectTypeDefinitions: List<ObjectTypeDefinition>,
    editable: Boolean,
    deletable: Boolean,
    onDismiss: () -> Unit,
    onEdit: (Tower) -> Unit,
    onDelete: (Tower) -> Unit,
    onUpdate: (Tower) -> Unit,
    onNavigate: (Tower) -> Unit,
    onShare: (Tower) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tower.name) },
        text = {
            Column(Modifier.heightIn(max = 580.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val visibleInfoFields = visibleInfoFieldsForType(tower.objectType, objectTypeDefinitions)
                if (isHeightEnabledForType(tower.objectType, objectTypeDefinitions)) {
                    TowerInfo("Höhe", tower.heightMeters?.let { "${"%.1f".format(it)} m" } ?: "Unbekannt")
                }
                if ("constructionYear" in visibleInfoFields) TowerInfo("Baujahr", tower.constructionYear?.toString() ?: "Unbekannt")
                if ("objectType" in visibleInfoFields) TowerInfo("Objektart", tower.objectType)
                if ("markerEmoji" in visibleInfoFields) TowerInfo("Kartenmarker", tower.markerEmoji.ifBlank { "Farbstufe" })
                if ("structure" in visibleInfoFields) TowerInfo("Bauart", tower.structure.ifBlank { "Unbekannt" })
                if ("material" in visibleInfoFields) TowerInfo("Material", tower.material.ifBlank { "Unbekannt" })
                if ("operator" in visibleInfoFields) TowerInfo("Betreiber", tower.operator.ifBlank { "Unbekannt" })
                if ("coordinates" in visibleInfoFields) TowerInfo("Koordinaten", "${tower.latitude}, ${tower.longitude}")
                if ("county" in visibleInfoFields) TowerInfo("Landkreis", tower.county.ifBlank { "Unbekannt" })
                if ("municipality" in visibleInfoFields) TowerInfo("Gemeinde", tower.municipality.ifBlank { "Unbekannt" })
                if ("source" in visibleInfoFields) TowerInfo("Quelle", tower.source)
                if ("source" in visibleInfoFields && tower.sourceUrl.isNotBlank()) {
                    Text(tower.sourceUrl, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                if ("category" in visibleInfoFields && tower.category.isNotBlank()) TowerInfo("Kategorie", tower.category)
                val configuredFields = objectTypeDefinitions.firstOrNull { it.name == tower.objectType }
                    ?.customFieldNames
                    ?.lines()
                    ?.map(String::trim)
                    ?.filter(String::isNotBlank)
                customInfoEntries(tower.customInfo)
                    .filter { configuredFields == null || it.first in configuredFields }
                    .forEach { (label, value) -> TowerInfo(label, value) }
                if ("notes" in visibleInfoFields && tower.notes.isNotBlank()) TowerInfo("Notizen", tower.notes)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(tower.favorite, { onUpdate(tower.copy(favorite = !tower.favorite)) }, enabled = editable, label = { Text("Favorit") })
                    FilterChip(tower.visited, { onUpdate(tower.copy(visited = !tower.visited)) }, enabled = editable, label = { Text("Besucht") })
                    FilterChip(tower.interesting, { onUpdate(tower.copy(interesting = !tower.interesting)) }, enabled = editable, label = { Text("Interessant") })
                }
                val images = tower.photoUris.lines().filter { it.startsWith("content://") || it.startsWith("https://") || it.startsWith("http://") }
                images.forEach { image -> AsyncImage(model = image, contentDescription = "Foto zu ${tower.objectType}", modifier = Modifier.fillMaxWidth().height(170.dp)) }
                if (images.isEmpty()) Text("Keine Fotos", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!editable) Text(
                    "Zum Bearbeiten zuerst diesen Bereich offline herunterladen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (editable) TextButton(onClick = { onEdit(tower) }) {
                Icon(Icons.Default.Edit, null)
                Text("Bearbeiten")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onNavigate(tower) }) { Icon(Icons.Default.Directions, null); Text("Route") }
                TextButton(onClick = { onShare(tower) }) { Icon(Icons.Default.Share, null); Text("Teilen") }
                if (editable && deletable) TextButton(onClick = { onDelete(tower) }) { Icon(Icons.Default.Delete, null); Text("Löschen") }
            }
        }
    )
}

@Composable
private fun TowerInfo(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.width(104.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

private fun resetMapNorth(map: MapLibreMap?) {
    val currentMap = map ?: return
    val camera = currentMap.cameraPosition
    currentMap.animateCamera(
        CameraUpdateFactory.newCameraPosition(
            CameraPosition.Builder()
                .target(camera.target)
                .zoom(camera.zoom)
                .bearing(0.0)
                .tilt(0.0)
                .build()
        )
    )
}

private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
    val earthRadius = 6_371_000.0
    val latitudeDelta = Math.toRadians(lat2 - lat1)
    val longitudeDelta = Math.toRadians(lon2 - lon1)
    val a = kotlin.math.sin(latitudeDelta / 2).let { it * it } +
        kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(longitudeDelta / 2).let { it * it }
    val meters = earthRadius * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return if (meters >= 1000) "Distanz: ${"%.2f".format(meters / 1000)} km" else "Distanz: ${meters.toInt()} m"
}

@Suppress("DEPRECATION")
private fun locateUser(context: Context, map: MapLibreMap?) {
    if (map == null) return
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val location = runCatching {
        manager.getProviders(true).asSequence().mapNotNull(manager::getLastKnownLocation).maxByOrNull(Location::getTime)
    }.getOrNull()
    if (location != null) {
        showLocationMarker(map, location)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(location.latitude, location.longitude), 13.0))
        return
    }
    val provider = manager.getProviders(true).firstOrNull() ?: return Toast.makeText(context, "Kein Standortanbieter aktiv", Toast.LENGTH_SHORT).show()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        manager.getCurrentLocation(provider, null, context.mainExecutor) { current ->
            if (current == null) {
                Toast.makeText(context, "Standort nicht verfügbar", Toast.LENGTH_SHORT).show()
            } else {
                showLocationMarker(map, current)
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(current.latitude, current.longitude), 13.0))
            }
        }
        return
    }
    runCatching {
        manager.requestSingleUpdate(provider, object : LocationListener {
            override fun onLocationChanged(location: Location) {
                showLocationMarker(map, location)
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(location.latitude, location.longitude), 13.0))
            }
        }, Looper.getMainLooper())
    }.onFailure { Toast.makeText(context, "Standort nicht verfügbar", Toast.LENGTH_SHORT).show() }
}

private suspend fun sharedMapSnapshot(context: Context, repository: TowerRepository, definitions: List<ObjectTypeDefinition>? = null): String {
    val towers = repository.getAll().filter { it.deletedAt == null }
    val objectTypes = definitions ?: repository.getObjectTypes()
    return withContext(Dispatchers.IO) {
        TowerFileTransfer.toShareableMap(
            context,
            towers,
            objectTypes,
            true,
            MapStyle.DARK,
            "",
            false,
            false,
            false,
            "",
            "",
            emptySet(),
            0.0,
            1000.0
        )
    }
}

private suspend fun installDefaultMap(context: Context, repository: TowerRepository): Int {
    val preferences = context.getSharedPreferences("default_map", Context.MODE_PRIVATE)
    val wasInstalled = preferences.getBoolean("karte_v1_installed", false)
    val needsSourceMigration = wasInstalled && !preferences.getBoolean("karte_source_v2_migrated", false)
    if (wasInstalled && !needsSourceMigration) return 0

    val input = context.assets.open("karte.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    val objectTypes = TowerFileTransfer.parseObjectTypes(input)
    val importedTowers = TowerFileTransfer.parse("karte.json", input)
        .map { it.copy(source = PREINSTALLED_MAP_SOURCE, mapScope = MAP_SCOPE_SHARED) }
    check(importedTowers.isNotEmpty()) { "Die gemeinsame Karte enthält keine gültigen Objekte." }

    objectTypes.forEach { repository.saveObjectType(it) }
    val existingTowers = repository.getAll().toMutableList()
    var importedCount = 0
    importedTowers.forEach { tower ->
        val existing = existingTowers.firstOrNull { candidate ->
            (tower.osmId != null && candidate.osmId == tower.osmId) ||
                (candidate.name.equals(tower.name, ignoreCase = true) &&
                    kotlin.math.abs(candidate.latitude - tower.latitude) < 0.00001 &&
                    kotlin.math.abs(candidate.longitude - tower.longitude) < 0.00001)
        }
        if (existing == null && !wasInstalled) {
            repository.saveImported(tower)
            existingTowers.add(tower)
            importedCount++
        } else if (existing != null && needsSourceMigration && existing.source == "Eigener Eintrag") {
            repository.updateSource(existing.id, PREINSTALLED_MAP_SOURCE)
        }
    }
    preferences.edit()
        .putBoolean("karte_v1_installed", true)
        .putBoolean("karte_source_v2_migrated", true)
        .apply()
    return importedCount
}

private object TowerFileTransfer {
    private const val MAX_ACCOUNT_BACKUP_MEDIA_BYTES = 20 * 1024 * 1024
    private const val MAX_ACCOUNT_BACKUP_IMAGE_BYTES = 2 * 1024 * 1024
    private const val EMBEDDED_MAP_IMAGE_PREFIX = "embedded-map-image:"
    private val SUPPORTED_IMAGE_MIME_TYPES = setOf("image/webp", "image/png", "image/jpeg", "image/gif")

    fun parse(fileName: String, input: String): List<Tower> {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when {
            input.trimStart().startsWith("{") || input.trimStart().startsWith("[") -> parseJson(input)
            ext == "kml" || input.contains("<kml", true) -> parseKml(input)
            else -> parseCsv(input)
        }
    }

    fun toCsv(towers: List<Tower>): String {
        val header = listOf("name", "object_type", "marker_emoji", "height_m", "year", "structure", "material", "operator", "latitude", "longitude", "county", "municipality", "photos", "source", "source_url", "favorite", "visited", "interesting", "category", "custom_color", "is_custom", "osm_id", "notes", "custom_info")
        return (listOf(header.joinToString(",")) + towers.map { tower ->
            listOf(tower.name, tower.objectType, tower.markerEmoji, tower.heightMeters?.toString().orEmpty(), tower.constructionYear?.toString().orEmpty(), tower.structure, tower.material, tower.operator, tower.latitude.toString(), tower.longitude.toString(), tower.county, tower.municipality, tower.photoUris, tower.source, tower.sourceUrl, tower.favorite.toString(), tower.visited.toString(), tower.interesting.toString(), tower.category, tower.customColor?.toString().orEmpty(), tower.isCustom.toString(), tower.osmId?.toString().orEmpty(), tower.notes, tower.customInfo).joinToString(",", transform = ::csvField)
        }).joinToString("\n")
    }

    fun toGeoJson(towers: List<Tower>): String = JSONObject().put("type", "FeatureCollection").put("features", org.json.JSONArray().apply {
        towers.forEach { tower -> put(feature(tower)) }
    }).toString(2)

    fun toMedia(context: Context, snapshot: AccountBackupSnapshot): JSONArray =
        toMedia(context, snapshot.avatarUri, snapshot.towers + snapshot.trash)

    fun toTowerMedia(context: Context, towers: List<Tower>, avatarUri: String? = null): JSONArray =
        toMedia(context, avatarUri, towers)

    fun copySelectedPhoto(context: Context, uri: String): String {
        val bytes = encodeLocalImage(context, uri, 1280)
        if (bytes.size > MAX_ACCOUNT_BACKUP_IMAGE_BYTES) {
            throw IllegalArgumentException("Das Foto ist zu groß und konnte nicht übernommen werden.")
        }
        return saveEmbeddedPhoto(context, bytes, "image/webp")
    }

    private fun toMedia(context: Context, avatarUri: String?, towers: List<Tower>): JSONArray {
        val media = JSONArray()
        val imagesByUri = linkedMapOf<String, JSONObject>()
        var totalBytes = 0

        fun addImage(kind: String, uri: String, towerIds: Collection<Long>, bytes: ByteArray) {
            val existing = imagesByUri[uri]
            if (existing != null) {
                if (kind == "tower_photo") existing.put("kind", kind)
                val owners = existing.getJSONArray("tower_ids")
                towerIds.filterNot { id ->
                    (0 until owners.length()).any { owners.optLong(it) == id }
                }.forEach { owners.put(it) }
                return
            }
            if (bytes.size > MAX_ACCOUNT_BACKUP_IMAGE_BYTES) {
                throw IllegalArgumentException("Ein gespeichertes Bild ist zu groß für die Sicherung oder Kartenfreigabe.")
            }
            totalBytes += bytes.size
            if (totalBytes > MAX_ACCOUNT_BACKUP_MEDIA_BYTES) {
                throw IllegalArgumentException("Die Bilddaten überschreiten die zulässige Größe der Sicherung oder Kartenfreigabe.")
            }
            val image = JSONObject()
                .put("kind", kind)
                .put("uri", uri)
                .put("tower_ids", JSONArray(towerIds))
                .put("mime_type", "image/webp")
                .put("data_base64", Base64.encodeToString(bytes, Base64.NO_WRAP))
            imagesByUri[uri] = image
            media.put(image)
        }

        avatarUri
            ?.takeIf(::isLocalImageUri)
            ?.let { uri ->
                val bytes = try {
                    encodeLocalImage(context, uri, 512)
                } catch (failure: SecurityException) {
                    throw SecurityException("Das Profilbild ist nicht mehr zugänglich. Bitte erneut auswählen.", failure)
                }
                addImage("profile_image", uri, emptyList(), bytes)
            }

        val photoOwners = linkedMapOf<String, MutableSet<Long>>()
        towers.forEach { tower ->
            tower.photoUris.lineSequence()
                .map(String::trim)
                .filter(::isLocalImageUri)
                .forEach { uri -> photoOwners.getOrPut(uri) { linkedSetOf() }.add(tower.id) }
        }
        photoOwners.forEach { (uri, towerIds) ->
            val bytes = try {
                encodeLocalImage(context, uri, 1280)
            } catch (failure: SecurityException) {
                val owners = towers.filter { it.id in towerIds }.map { it.name }.distinct().take(3).joinToString()
                    .ifBlank { "eines Objekts" }
                throw SecurityException(
                    "Das gespeicherte Foto für $owners ist nicht mehr zugänglich. Bitte im Objekt-Editor erneut auswählen.",
                    failure
                )
            }
            addImage("tower_photo", uri, towerIds, bytes)
        }
        return media
    }

    fun toBackup(
        towers: List<Tower>,
        objectTypes: List<ObjectTypeDefinition>,
        settings: JSONObject = JSONObject(),
        media: JSONArray = JSONArray()
    ): String =
        JSONObject()
            .put("format", "towermap-bw-backup-v1")
            .put("object_types", org.json.JSONArray().apply {
                objectTypes.forEach { definition ->
                    put(
                        JSONObject()
                            .put("name", definition.name)
                            .put("height_enabled", definition.heightEnabled)
                            .put("custom_field_names", definition.customFieldNames)
                            .put("visible_info_fields", definition.visibleInfoFields)
                            .put("is_deleted", definition.isDeleted)
                    )
                }
            })
            .put("towers", org.json.JSONArray().apply {
                towers.forEach { put(properties(it)) }
            })
            .put("settings", settings)
            .put("media", media)
            .toString(2)

    fun toShareableMap(
        context: Context,
        towers: List<Tower>,
        objectTypes: List<ObjectTypeDefinition>,
        darkMode: Boolean,
        mapStyle: MapStyle,
        search: String,
        onlyVisited: Boolean,
        onlyNotVisited: Boolean,
        onlyInteresting: Boolean,
        structureFilter: String,
        materialFilter: String,
        objectTypeFilter: Set<String>,
        minHeight: Double,
        heightLimit: Double
    ): String {
        val sourceMedia = toMedia(context, null, towers)
        val referencesByUri = linkedMapOf<String, String>()
        val sharedMedia = JSONArray()
        for (index in 0 until sourceMedia.length()) {
            val image = sourceMedia.getJSONObject(index)
            val sharedReference = "$EMBEDDED_MAP_IMAGE_PREFIX$index"
            referencesByUri[image.getString("uri")] = sharedReference
            sharedMedia.put(
                JSONObject(image.toString())
                    .put("uri", sharedReference)
                    .put("tower_ids", JSONArray())
            )
        }
        val sharedTowers = towers.map { tower ->
            val sharedPhotoUris = tower.photoUris.lineSequence()
                .map(String::trim)
                .filter(String::isNotBlank)
                .map { referencesByUri[it] ?: it }
                .distinct()
                .joinToString("\n")
            tower.copy(photoUris = sharedPhotoUris, deletedAt = null)
        }
        val result = toBackup(
            sharedTowers,
            objectTypes.filterNot { it.isDeleted || it.name == DISABLED_PEAK_OBJECT_TYPE },
            mapSettingsJson(
                darkMode,
                mapStyle,
                search,
                onlyVisited,
                onlyNotVisited,
                onlyInteresting,
                structureFilter,
                materialFilter,
                objectTypeFilter,
                minHeight,
                heightLimit
            ),
            sharedMedia
        )
        if (result.length > MAX_ACCOUNT_BACKUP_LENGTH) {
            throw IllegalArgumentException("Die Karte ist zu groß für eine Kartenfreigabe.")
        }
        return result
    }

    fun parseWithMedia(context: Context, fileName: String, input: String): List<Tower> {
        val towers = parse(fileName, input)
        if (!input.trimStart().startsWith("{")) return towers
        val root = JSONObject(input)
        if (root.optString("format") != "towermap-bw-backup-v1") return towers
        val referencedUris = towers.flatMap { tower ->
            tower.photoUris.lineSequence().map(String::trim).filter(String::isNotBlank).toList()
        }.toSet()
        if (referencedUris.isEmpty()) return towers
        val media = root.optJSONArray("media") ?: run {
            if (referencedUris.any { it.startsWith(EMBEDDED_MAP_IMAGE_PREFIX) }) {
                throw IllegalArgumentException("Die Kartenfreigabe enthält keine eingebetteten Objektfotos.")
            }
            return towers
        }

        val embeddedPhotos = linkedMapOf<String, ByteArray>()
        var totalBytes = 0
        for (index in 0 until media.length()) {
            val image = media.optJSONObject(index) ?: continue
            if (image.optString("kind") != "tower_photo") continue
            val reference = image.optString("uri")
            if (reference !in referencedUris) continue
            val mimeType = image.optString("mime_type")
            if (mimeType !in SUPPORTED_IMAGE_MIME_TYPES) {
                throw IllegalArgumentException("Ein eingebettetes Objektfoto hat ein nicht unterstütztes Bildformat.")
            }
            val encoded = image.optString("data_base64")
            if (encoded.isBlank()) throw IllegalArgumentException("Ein eingebettetes Objektfoto enthält keine Bilddaten.")
            val bytes = try {
                Base64.decode(encoded, Base64.DEFAULT)
            } catch (failure: IllegalArgumentException) {
                throw IllegalArgumentException("Ein eingebettetes Objektfoto ist beschädigt.", failure)
            }
            if (bytes.isEmpty() || bytes.size > MAX_ACCOUNT_BACKUP_IMAGE_BYTES) {
                throw IllegalArgumentException("Ein eingebettetes Objektfoto ist leer oder zu groß.")
            }
            totalBytes += bytes.size
            if (totalBytes > MAX_ACCOUNT_BACKUP_MEDIA_BYTES) {
                throw IllegalArgumentException("Die eingebetteten Objektfotos überschreiten die zulässige Gesamtgröße.")
            }
            if (embeddedPhotos.put(reference, bytes) != null) {
                throw IllegalArgumentException("Die Kartenfreigabe enthält eine doppelte Bildreferenz.")
            }
        }
        val requiredReferences = referencedUris.filter { it.startsWith(EMBEDDED_MAP_IMAGE_PREFIX) }.toSet()
        if (!embeddedPhotos.keys.containsAll(requiredReferences)) {
            throw IllegalArgumentException("Mindestens ein eingebettetes Objektfoto fehlt in der Kartenfreigabe.")
        }

        val restoredUris = embeddedPhotos.mapValues { (reference, bytes) ->
            val mimeType = (0 until media.length())
                .asSequence()
                .mapNotNull(media::optJSONObject)
                .first { it.optString("uri") == reference }
                .optString("mime_type")
            saveEmbeddedPhoto(context, bytes, mimeType)
        }
        return towers.map { tower ->
            val restoredPhotos = tower.photoUris.lineSequence()
                .map(String::trim)
                .filter(String::isNotBlank)
                .map { restoredUris[it] ?: it }
                .distinct()
                .joinToString("\n")
            tower.copy(photoUris = restoredPhotos)
        }
    }

    fun restoreProfileImage(context: Context, input: String): String? {
        val root = JSONObject(input)
        val settings = root.optJSONObject("settings") ?: return null
        val imageUri = settings.optString("profile_image_uri").takeIf(String::isNotBlank) ?: return null
        val media = root.optJSONArray("media") ?: return imageUri.takeIf {
            it.startsWith("https://") || it.startsWith("http://")
        }
        val image = (0 until media.length())
            .asSequence()
            .mapNotNull(media::optJSONObject)
            .firstOrNull { it.optString("uri") == imageUri }
        if (image == null && !imageUri.startsWith("data:image/")) {
            return imageUri.takeIf { it.startsWith("https://") || it.startsWith("http://") }
        }
        val mimeType = image?.optString("mime_type")
            ?: imageUri.substringAfter("data:", "").substringBefore(";base64,")
        if (mimeType !in SUPPORTED_IMAGE_MIME_TYPES) {
            throw IllegalArgumentException("Das Profilbild hat ein nicht unterstütztes Bildformat.")
        }
        val encoded = image?.optString("data_base64")
            ?: imageUri.substringAfter(";base64,", "")
        val bytes = try {
            Base64.decode(encoded, Base64.DEFAULT)
        } catch (failure: IllegalArgumentException) {
            throw IllegalArgumentException("Das Profilbild im Server-Backup ist beschädigt.", failure)
        }
        if (bytes.isEmpty() || bytes.size > MAX_ACCOUNT_BACKUP_IMAGE_BYTES) {
            throw IllegalArgumentException("Das Profilbild im Server-Backup ist leer oder zu groß.")
        }
        return saveEmbeddedPhoto(context, bytes, mimeType)
    }

    private fun saveEmbeddedPhoto(context: Context, bytes: ByteArray, mimeType: String): String {
        val directory = File(context.filesDir, "map-photos")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Ordner für importierte Kartenfotos konnte nicht erstellt werden.")
        }
        val extension = when (mimeType) {
            "image/png" -> "png"
            "image/jpeg" -> "jpg"
            "image/gif" -> "gif"
            else -> "webp"
        }
        val name = "${UUID.randomUUID()}.$extension"
        val temporary = File(directory, "$name.tmp")
        val target = File(directory, name)
        try {
            temporary.writeBytes(bytes)
            if (!temporary.renameTo(target)) {
                throw IOException("Ein importiertes Kartenfoto konnte nicht gespeichert werden.")
            }

            return try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target).toString()
            } catch (failure: IllegalArgumentException) {
                target.delete()
                throw failure
            }
        } finally {
            temporary.delete()
        }
    }

    fun mapSettingsJson(
        darkMode: Boolean,
        mapStyle: MapStyle,
        search: String,
        onlyVisited: Boolean,
        onlyNotVisited: Boolean,
        onlyInteresting: Boolean,
        structureFilter: String,
        materialFilter: String,
        objectTypeFilter: Set<String>,
        minHeight: Double,
        heightLimit: Double
    ): JSONObject = JSONObject()
        .put("dark_mode", darkMode)
        .put("map_style", mapStyle.name)
        .put(
            "map_filters",
            JSONObject()
                .put("search", search)
                .put("only_visited", onlyVisited)
                .put("only_not_visited", onlyNotVisited)
                .put("only_interesting", onlyInteresting)
                .put("structure", structureFilter)
                .put("material", materialFilter)
                .put("object_types", JSONArray().apply {
                    objectTypeFilter.sorted().forEach { put(it) }
                })
                .put("object_type", objectTypeFilter.singleOrNull().orEmpty())
                .put("min_height_m", minHeight)
                .put("max_height_m", heightLimit)
        )

    fun parseMapSettings(input: String): ImportedMapSettings? {
        if (!input.trimStart().startsWith("{")) return null
        val root = JSONObject(input)
        if (root.optString("format") != "towermap-bw-backup-v1") return null
        val settings = root.optJSONObject("settings") ?: return null
        val filters = settings.optJSONObject("map_filters")
        val objectTypeFilter = filters?.optJSONArray("object_types")?.let { values ->
            buildSet {
                for (index in 0 until values.length()) {
                    if (!values.isNull(index)) {
                        values.optString(index).takeIf(String::isNotBlank)?.let(::add)
                    }
                }
            }
        } ?: filters?.stringOrNull("object_type")
            ?.takeIf(String::isNotBlank)
            ?.let(::setOf)
            ?: emptySet()
        val minHeight = filters?.doubleInRangeOrNull("min_height_m")
        val heightLimit = filters?.doubleInRangeOrNull("max_height_m")
        val validRange = minHeight == null || heightLimit == null || minHeight <= heightLimit
        return ImportedMapSettings(
            darkMode = settings.booleanOrNull("dark_mode"),
            mapStyle = settings.optString("map_style")
                .takeIf(String::isNotBlank)
                ?.let { name -> MapStyle.entries.firstOrNull { it.name == name } },
            search = filters?.stringOrNull("search"),
            onlyVisited = filters?.booleanOrNull("only_visited"),
            onlyNotVisited = filters?.booleanOrNull("only_not_visited"),
            onlyInteresting = filters?.booleanOrNull("only_interesting"),
            structureFilter = filters?.stringOrNull("structure"),
            materialFilter = filters?.stringOrNull("material"),
            objectTypeFilter = objectTypeFilter,
            minHeight = minHeight.takeIf { validRange },
            heightLimit = heightLimit.takeIf { validRange }
        )
    }

    private fun JSONObject.booleanOrNull(key: String): Boolean? =
        if (has(key) && !isNull(key)) optBoolean(key) else null

    private fun JSONObject.stringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key) else null

    private fun JSONObject.doubleInRangeOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return value.takeIf { it.isFinite() && it in 0.0..1000.0 }
    }

    private fun isLocalImageUri(uri: String): Boolean {
        val scheme = Uri.parse(uri).scheme
        return scheme.equals("content", ignoreCase = true) || scheme.equals("file", ignoreCase = true)
    }

    private fun encodeLocalImage(context: Context, uriValue: String, maxDimension: Int): ByteArray {
        val uri = Uri.parse(uriValue)
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri)
            ?: throw IOException("Ein gespeichertes Bild konnte nicht geöffnet werden.")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Eine gespeicherte Bilddatei ist ungültig.")
        }

        var sampleSize = 1
        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimension) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Ein gespeichertes Bild konnte nicht dekodiert werden.")
        try {
            val output = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            if (!bitmap.compress(format, 82, output)) {
                throw IOException("Ein gespeichertes Bild konnte nicht komprimiert werden.")
            }
            val bytes = output.toByteArray()
            if (bytes.isEmpty()) throw IOException("Ein gespeichertes Bild ist leer.")
            return bytes
        } finally {
            bitmap.recycle()
        }
    }

    fun parseObjectTypes(input: String): List<ObjectTypeDefinition> {
        if (!input.trimStart().startsWith("{")) return emptyList()
        val root = JSONObject(input)
        if (root.optString("format") != "towermap-bw-backup-v1") return emptyList()
        val array = root.optJSONArray("object_types") ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { type ->
                val name = type.optString("name").trim()
                name.takeIf(String::isNotBlank)?.let {
                    ObjectTypeDefinition(
                        name = it,
                        heightEnabled = type.optBoolean("height_enabled"),
                        customFieldNames = type.optString("custom_field_names"),
                        visibleInfoFields = type.optString("visible_info_fields", DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS),
                        isDeleted = type.optBoolean("is_deleted")
                    )
                }
            }
        }
    }

    fun toKml(towers: List<Tower>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?><kml xmlns=\"http://www.opengis.net/kml/2.2\"><Document>")
        towers.forEach { tower ->
            append("<Placemark><name>").append(xmlEscape(tower.name)).append("</name><ExtendedData>")
            mapOf(
                "object_type" to tower.objectType, "marker_emoji" to tower.markerEmoji, "height_m" to tower.heightMeters?.toString().orEmpty(), "year" to tower.constructionYear?.toString().orEmpty(),
                "structure" to tower.structure, "material" to tower.material, "operator" to tower.operator,
                "county" to tower.county, "municipality" to tower.municipality, "photos" to tower.photoUris,
                "source" to tower.source, "source_url" to tower.sourceUrl, "favorite" to tower.favorite.toString(),
                "visited" to tower.visited.toString(), "interesting" to tower.interesting.toString(),
                "category" to tower.category, "notes" to tower.notes, "custom_info" to tower.customInfo, "is_custom" to tower.isCustom.toString(),
                "custom_color" to tower.customColor?.toString().orEmpty(), "osm_id" to tower.osmId?.toString().orEmpty()
            ).forEach { (key, value) ->
                append("<Data name=\"").append(xmlEscape(key)).append("\"><value>").append(xmlEscape(value)).append("</value></Data>")
            }
            append("</ExtendedData><Point><coordinates>").append(tower.longitude).append(',').append(tower.latitude).append(",0</coordinates></Point></Placemark>")
        }
        append("</Document></kml>")
    }

    private fun parseCsv(input: String): List<Tower> {
        val rows = parseCsvRows(input).filter { it.any(String::isNotBlank) }
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.trim().lowercase() }
        fun value(row: List<String>, key: String) = row.getOrNull(header.indexOf(key))?.trim().orEmpty()
        return rows.drop(1).mapNotNull { row ->
            val latitude = value(row, "latitude").toDoubleOrNull() ?: return@mapNotNull null
            val longitude = value(row, "longitude").toDoubleOrNull() ?: return@mapNotNull null
            if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return@mapNotNull null
            Tower(
                name = value(row, "name").ifBlank { "Unbenannter Turm" },
                objectType = value(row, "object_type").ifBlank { "Turm" },
                markerEmoji = value(row, "marker_emoji"),
                heightMeters = value(row, "height_m").toDoubleOrNull(),
                constructionYear = value(row, "year").toIntOrNull(),
                structure = value(row, "structure"), material = value(row, "material"), operator = value(row, "operator"),
                latitude = latitude, longitude = longitude, county = value(row, "county"), municipality = value(row, "municipality"),
                photoUris = value(row, "photos"), source = value(row, "source").ifBlank { "CSV-Import" }, sourceUrl = value(row, "source_url"),
                favorite = value(row, "favorite").toBoolean(), visited = value(row, "visited").toBoolean(), interesting = value(row, "interesting").toBoolean(),
                category = value(row, "category"), customColor = value(row, "custom_color").toIntOrNull(),
                isCustom = value(row, "is_custom").ifBlank { "true" }.toBoolean(), osmId = value(row, "osm_id").toLongOrNull(),
                notes = value(row, "notes"), customInfo = value(row, "custom_info")
            )
        }
    }

    private fun parseJson(input: String): List<Tower> {
        val root = JSONObject(input)
        if (root.optString("format") == "towermap-bw-backup-v1") {
            val array = root.optJSONArray("towers") ?: return emptyList()
            return (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(::towerFromProperties) }
        }
        val features = root.optJSONArray("features") ?: return emptyList()
        return (0 until features.length()).mapNotNull { index ->
            val feature = features.optJSONObject(index) ?: return@mapNotNull null
            val geometry = feature.optJSONObject("geometry") ?: return@mapNotNull null
            val coordinates = geometry.optJSONArray("coordinates") ?: return@mapNotNull null
            if (coordinates.length() < 2) return@mapNotNull null
            val properties = feature.optJSONObject("properties") ?: JSONObject()
            towerFromProperties(properties, coordinates.optDouble(0), coordinates.optDouble(1))
        }
    }

    private fun parseKml(input: String): List<Tower> {
        val parser = android.util.Xml.newPullParser()
        parser.setInput(input.reader())
        val towers = mutableListOf<Tower>()
        var event = parser.eventType
        var inPlacemark = false
        var currentTag = ""
        var dataName = ""
        var name = ""
        var coordinates: Pair<Double, Double>? = null
        var properties = linkedMapOf<String, String>()
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "Placemark") { inPlacemark = true; name = ""; coordinates = null; properties = linkedMapOf() }
                    if (currentTag == "Data") dataName = parser.getAttributeValue(null, "name").orEmpty()
                }
                org.xmlpull.v1.XmlPullParser.TEXT -> if (inPlacemark) {
                    val text = parser.text.trim()
                    if (currentTag == "name") name = text
                    if (currentTag == "value" && dataName.isNotBlank()) properties[dataName] = text
                    if (currentTag == "coordinates") {
                        val values = text.substringBefore(' ').split(',')
                        if (values.size >= 2) coordinates = values[1].toDoubleOrNull()?.let { lat -> values[0].toDoubleOrNull()?.let { lon -> lat to lon } }
                    }
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> when (parser.name) {
                    "Data" -> dataName = ""
                    "Placemark" -> {
                        coordinates?.takeIf { (lat, lon) -> lat in -90.0..90.0 && lon in -180.0..180.0 }?.let { (lat, lon) ->
                            towers.add(
                                Tower(
                                    name = name.ifBlank { "KML-Turm" },
                                    objectType = properties["object_type"] ?: "Turm",
                                    markerEmoji = properties["marker_emoji"].orEmpty(),
                                    heightMeters = properties["height_m"]?.toDoubleOrNull(),
                                    constructionYear = properties["year"]?.toIntOrNull(),
                                    structure = properties["structure"].orEmpty(), material = properties["material"].orEmpty(),
                                    operator = properties["operator"].orEmpty(), latitude = lat, longitude = lon,
                                    county = properties["county"].orEmpty(), municipality = properties["municipality"].orEmpty(),
                                    photoUris = properties["photos"].orEmpty(), source = properties["source"] ?: "KML-Import",
                                    sourceUrl = properties["source_url"].orEmpty(), isCustom = properties["is_custom"]?.toBoolean() ?: true,
                                    favorite = properties["favorite"]?.toBoolean() ?: false, visited = properties["visited"]?.toBoolean() ?: false,
                                    interesting = properties["interesting"]?.toBoolean() ?: false, category = properties["category"].orEmpty(),
                                    customColor = properties["custom_color"]?.toIntOrNull(), osmId = properties["osm_id"]?.toLongOrNull(), notes = properties["notes"].orEmpty(),
                                    customInfo = properties["custom_info"].orEmpty()
                                )
                            )
                        }
                        inPlacemark = false
                    }
                }
            }
            event = parser.next()
        }
        return towers
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        while (index < input.length) {
            val char = input[index]
            when {
                char == '"' && quoted && input.getOrNull(index + 1) == '"' -> { field.append('"'); index++ }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> { row.add(field.toString()); field.clear() }
                (char == '\n' || char == '\r') && !quoted -> {
                    row.add(field.toString()); field.clear(); rows.add(row); row = mutableListOf()
                    if (char == '\r' && input.getOrNull(index + 1) == '\n') index++
                }
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) { row.add(field.toString()); rows.add(row) }
        return rows
    }

    private fun feature(tower: Tower): JSONObject = JSONObject()
        .put("type", "Feature")
        .put("geometry", JSONObject().put("type", "Point").put("coordinates", org.json.JSONArray().put(tower.longitude).put(tower.latitude)))
        .put("properties", properties(tower))

    private fun properties(tower: Tower): JSONObject = JSONObject()
        .put("name", tower.name).put("object_type", tower.objectType).put("marker_emoji", tower.markerEmoji).put("height_m", tower.heightMeters ?: JSONObject.NULL)
        .put("year", tower.constructionYear ?: JSONObject.NULL).put("structure", tower.structure)
        .put("material", tower.material).put("operator", tower.operator).put("latitude", tower.latitude)
        .put("longitude", tower.longitude).put("county", tower.county).put("municipality", tower.municipality)
        .put("photos", tower.photoUris).put("source", tower.source).put("source_url", tower.sourceUrl)
        .put("favorite", tower.favorite).put("visited", tower.visited).put("interesting", tower.interesting)
        .put("category", tower.category).put("custom_color", tower.customColor ?: JSONObject.NULL).put("notes", tower.notes)
        .put("custom_info", tower.customInfo)
        .put("is_custom", tower.isCustom).put("osm_id", tower.osmId ?: JSONObject.NULL)
        .put("deleted_at", tower.deletedAt ?: JSONObject.NULL).put("map_scope", tower.mapScope)
        .put("sync_id", tower.syncId)

    private fun towerFromProperties(properties: JSONObject, longitude: Double? = null, latitude: Double? = null): Tower? {
        val lat = latitude ?: properties.optDouble("latitude", Double.NaN)
        val lon = longitude ?: properties.optDouble("longitude", Double.NaN)
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return Tower(
            name = properties.optString("name", "Unbenannter Turm"),
            objectType = properties.optString("object_type", "Turm"),
            markerEmoji = properties.optString("marker_emoji"),
            heightMeters = properties.optDouble("height_m").takeIf { properties.has("height_m") && !properties.isNull("height_m") },
            constructionYear = properties.optInt("year").takeIf { properties.has("year") && !properties.isNull("year") },
            structure = properties.optString("structure"), material = properties.optString("material"), operator = properties.optString("operator"),
            latitude = lat, longitude = lon, county = properties.optString("county"), municipality = properties.optString("municipality"),
            photoUris = properties.optString("photos"), source = properties.optString("source", "Dateiimport"), sourceUrl = properties.optString("source_url"),
            favorite = properties.optBoolean("favorite"), visited = properties.optBoolean("visited"), interesting = properties.optBoolean("interesting"),
            category = properties.optString("category"), customColor = properties.optInt("custom_color").takeIf { properties.has("custom_color") && !properties.isNull("custom_color") },
            notes = properties.optString("notes"), customInfo = properties.optString("custom_info"), isCustom = properties.optBoolean("is_custom", true),
            osmId = properties.optLong("osm_id").takeIf { properties.has("osm_id") && !properties.isNull("osm_id") },
            deletedAt = properties.optLong("deleted_at").takeIf { properties.has("deleted_at") && !properties.isNull("deleted_at") },
            mapScope = properties.optInt("map_scope", MAP_SCOPE_LOCAL),
            syncId = properties.optString("sync_id").ifBlank { UUID.randomUUID().toString() }
        )
    }

    private fun csvField(value: String): String = "\"${value.replace("\"", "\"\"")}\""
    private fun xmlEscape(value: String): String = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
}

private fun showLocationMarker(map: MapLibreMap, location: Location) {
    map.getStyle { style ->
        val point = Feature.fromGeometry(Point.fromLngLat(location.longitude, location.latitude))
        val source = style.getSourceAs<GeoJsonSource>("user-location-source")
        if (source == null) {
            style.addSource(GeoJsonSource("user-location-source", point))
            style.addLayer(
                CircleLayer("user-location-layer", "user-location-source").withProperties(
                    circleColor("#48C5F3"), circleRadius(8f), circleStrokeColor("#FFFFFF"), circleStrokeWidth(2f)
                )
            )
        } else {
            source.setGeoJson(point)
        }
    }
}