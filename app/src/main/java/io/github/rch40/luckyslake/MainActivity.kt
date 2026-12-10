package io.github.rch40.luckyslake

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.health.HealthConnectImporter
import io.github.rch40.luckyslake.ui.AppViewModel
import io.github.rch40.luckyslake.ui.BadgesScreen
import io.github.rch40.luckyslake.ui.ConditionsScreen
import io.github.rch40.luckyslake.ui.LeaderboardScreen
import io.github.rch40.luckyslake.ui.LuckysTheme
import io.github.rch40.luckyslake.ui.SwimEditor
import io.github.rch40.luckyslake.ui.SwimsScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleStravaRedirect(intent)
        setContent { LuckysTheme { LuckysApp(vm) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleStravaRedirect(intent)
    }

    private fun handleStravaRedirect(intent: Intent?) {
        val uri = intent?.data
        if (vm.strava.isRedirect(uri)) vm.finishStravaSignIn(uri!!)
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    SWIMS("Swims", Icons.Filled.Pool),
    CONDITIONS("Conditions", Icons.Filled.WbSunny),
    LEADERBOARD("Leaderboard", Icons.Filled.Leaderboard),
    BADGES("Badges", Icons.Filled.EmojiEvents),
}

/** Marker for "log a new swim" in the editor state, as opposed to editing an existing one. */
private val NEW_SWIM = Swim(id = "", source = io.github.rch40.luckyslake.domain.SwimSource.MANUAL, startMillis = 0, endMillis = 0, distanceMeters = 0.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LuckysApp(vm: AppViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val swims by vm.swims.collectAsStateWithLifecycle()
    val conditions by vm.conditions.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val stravaConnected by vm.stravaConnected.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.SWIMS) }
    var editing by remember { mutableStateOf<Swim?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.messageShown() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(HealthConnectImporter.permissionContract()) { granted ->
        if (granted.containsAll(HealthConnectImporter.REQUIRED_PERMISSIONS)) vm.importFromHealthConnect()
        else vm.showMessage("Health Connect access is needed to import swims")
    }

    fun startImport() {
        when (vm.healthConnect.status()) {
            HealthConnectImporter.Status.AVAILABLE -> scope.launch {
                if (vm.healthConnect.hasPermissions()) vm.importFromHealthConnect()
                else permissionLauncher.launch(HealthConnectImporter.ALL_PERMISSIONS)
            }
            else -> {
                // Android 13 and older need the Health Connect app from the Play Store.
                vm.showMessage("Install or update Health Connect to import swims")
                val uri = Uri.parse("market://details?id=com.google.android.apps.healthdata&url=healthconnect%3A%2F%2Fonboarding")
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.android.vending"))
                } catch (_: ActivityNotFoundException) { }
            }
        }
    }

    fun startStrava() {
        when {
            !vm.strava.isConfigured -> vm.showMessage("Add your Strava API keys to secrets.properties (see README)")
            stravaConnected -> vm.importFromStrava()
            else -> try {
                context.startActivity(Intent(Intent.ACTION_VIEW, vm.strava.authorizeUri()))
            } catch (_: ActivityNotFoundException) {
                vm.showMessage("No browser found to sign in to Strava")
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Lucky's Lake Swim") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (tab == Tab.SWIMS) {
                FloatingActionButton(onClick = { editing = NEW_SWIM }) { Icon(Icons.Filled.Add, contentDescription = "Log a swim") }
            }
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.SWIMS -> SwimsScreen(
                swims,
                stravaConnected = stravaConnected,
                syncing = syncing,
                onImport = ::startImport,
                onStrava = ::startStrava,
                onDisconnectStrava = vm::disconnectStrava,
                onOpen = { editing = it },
                modifier = modifier,
            )
            Tab.CONDITIONS -> ConditionsScreen(conditions, onRefresh = vm::refreshConditions, modifier = modifier)
            Tab.LEADERBOARD -> LeaderboardScreen(swims, vm.sampleSwimmers, modifier = modifier)
            Tab.BADGES -> BadgesScreen(swims.sumOf { it.crossings }, modifier = modifier)
        }
    }

    editing?.let { swim ->
        SwimEditor(
            existing = swim.takeIf { it !== NEW_SWIM },
            defaultWeather = vm.currentWeatherSummary(),
            onSave = { vm.saveSwim(it); editing = null },
            onDelete = { vm.deleteSwim(it); editing = null },
            onDismiss = { editing = null },
        )
    }
}
