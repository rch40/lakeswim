package io.github.rch40.luckyslake

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rch40.luckyslake.domain.Swim
import io.github.rch40.luckyslake.health.HealthConnectImporter
import io.github.rch40.luckyslake.ui.AppViewModel
import io.github.rch40.luckyslake.ui.DashboardScreen
import io.github.rch40.luckyslake.ui.HistoryScreen
import io.github.rch40.luckyslake.ui.LeaderboardScreen
import io.github.rch40.luckyslake.ui.LuckysTheme
import io.github.rch40.luckyslake.ui.SettingsScreen
import io.github.rch40.luckyslake.ui.SwimForm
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

/** The same five tabs as luckysapp.com's bottom bar. */
private enum class Tab(val label: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Filled.Home),
    LOG("Log", Icons.Filled.AddCircle),
    HISTORY("History", Icons.AutoMirrored.Filled.ListAlt),
    LEADERBOARD("Leaders", Icons.AutoMirrored.Filled.ShowChart),
    SETTINGS("Settings", Icons.Filled.Settings),
}

@Composable
private fun LuckysApp(vm: AppViewModel) {
    val context = LocalContext.current
    val swims by vm.swims.collectAsStateWithLifecycle()
    val toReview by vm.toReview.collectAsStateWithLifecycle()
    val conditions by vm.conditions.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val stravaConnected by vm.stravaConnected.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.DASHBOARD) }
    var editing by remember { mutableStateOf<Swim?>(null) }
    var logFormKey by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.messageShown() }
    }
    BackHandler(enabled = tab != Tab.DASHBOARD) { tab = Tab.DASHBOARD }

    val permissionLauncher = rememberLauncherForActivityResult(HealthConnectImporter.permissionContract()) { granted ->
        if (granted.containsAll(HealthConnectImporter.REQUIRED_PERMISSIONS)) vm.importFromHealthConnect()
        else vm.showMessage("Health Connect access is needed to import swims")
    }

    fun startHealthConnect() {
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
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = null,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.DASHBOARD -> DashboardScreen(
                profile, swims, toReview, conditions, vm::refreshConditions,
                onEdit = { editing = it },
                onConfirm = vm::confirmSwim,
                onDismiss = { vm.deleteSwim(it.id) },
                modifier = modifier,
            )
            Tab.LOG -> key(logFormKey) {
                SwimForm(
                    existing = null,
                    conditions = vm.currentConditions(),
                    onSave = {
                        vm.saveSwim(it)
                        vm.showMessage("Swim logged")
                        logFormKey++
                        tab = Tab.DASHBOARD
                    },
                    modifier = modifier,
                )
            }
            Tab.HISTORY -> HistoryScreen(
                swims, toReview, vm.sampleSwimmers, profile.displayName,
                onEdit = { editing = it },
                onConfirm = vm::confirmSwim,
                onDismiss = { vm.deleteSwim(it.id) },
                modifier = modifier,
            )
            Tab.LEADERBOARD -> LeaderboardScreen(profile, swims, vm.sampleSwimmers, modifier = modifier)
            Tab.SETTINGS -> SettingsScreen(
                profile = profile,
                stravaConnected = stravaConnected,
                stravaName = vm.strava.athleteName,
                syncing = syncing,
                onSave = vm::saveProfile,
                onHealthConnect = ::startHealthConnect,
                onStrava = ::startStrava,
                onDisconnectStrava = vm::disconnectStrava,
                modifier = modifier,
            )
        }
    }

    editing?.let { swim ->
        Dialog(onDismissRequest = { editing = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                SwimForm(
                    existing = swim,
                    conditions = null,
                    onSave = { vm.saveSwim(it); editing = null },
                    onDelete = { vm.deleteSwim(it); editing = null },
                    onCancel = { editing = null },
                )
            }
        }
    }
}
