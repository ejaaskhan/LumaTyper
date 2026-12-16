package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.ContentPasteGo
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.dashboard.AppearanceSettingsScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dashboard.HomeDashboardScreen
import com.example.ui.dashboard.LanguagesSettingsScreen
import com.example.ui.dashboard.PrivacySettingsScreen
import com.example.ui.dashboard.SmartPasteSettingsScreen
import com.example.ui.theme.LumaTyperTheme

private enum class DashboardTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    SMART_PASTE("smart_paste", "Smart Paste", Icons.Filled.ContentPasteGo, Icons.Outlined.ContentPasteGo),
    LANGUAGES("languages", "Languages", Icons.Filled.Translate, Icons.Outlined.Translate),
    THEMES("themes", "Themes", Icons.Filled.Palette, Icons.Outlined.Palette),
    PRIVACY("privacy", "Privacy", Icons.Filled.Shield, Icons.Outlined.Shield)
}

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumaTyperTheme {
                LumaTyperDashboardApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LumaTyperDashboardApp(viewModel: DashboardViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val clipboardHistory by viewModel.clipboardHistory.collectAsStateWithLifecycle()
    val personalWords by viewModel.personalWords.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val sandboxSource by viewModel.sandboxSourceText.collectAsStateWithLifecycle()
    val sandboxOutput by viewModel.sandboxOutputText.collectAsStateWithLifecycle()
    val sandboxState by viewModel.sandboxPasteState.collectAsStateWithLifecycle()
    val clipboardNotice by viewModel.clipboardNotice.collectAsStateWithLifecycle()
    val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val pendingInstallApk by viewModel.pendingInstallApk.collectAsStateWithLifecycle()

    val apkInstallerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onInstallerReturned(result.resultCode)
    }

    // Automatically launch Android's official package installer once an APK is verified & permission is granted
    LaunchedEffect(pendingInstallApk) {
        val apkFile = pendingInstallApk ?: return@LaunchedEffect
        viewModel.consumePendingInstallApk()
        runCatching {
            val installIntent = viewModel.updateManager.createInstallApkIntent(apkFile)
            apkInstallerLauncher.launch(installIntent)
        }.onFailure {
            viewModel.onInstallerReturned(android.app.Activity.RESULT_FIRST_USER)
        }
    }

    // Refresh IME status & auto-resume verified APK install if user just enabled "Allow from this source"
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onHostResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        DashboardTab.entries.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        DashboardTab.entries.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardTab.HOME.route
                    ) {
                        composable(DashboardTab.HOME.route) {
                            HomeDashboardScreen(
                                settings = settings,
                                imeStatus = imeStatus,
                                onRefreshStatus = { viewModel.refreshImeStatus() },
                                onNavigateToSmartPaste = { navigateToTab(DashboardTab.SMART_PASTE.route) },
                                onNavigateToLanguages = { navigateToTab(DashboardTab.LANGUAGES.route) },
                                onNavigateToThemes = { navigateToTab(DashboardTab.THEMES.route) },
                                onCheckUpdatesFromHome = {
                                    navigateToTab(DashboardTab.PRIVACY.route)
                                    viewModel.checkForUpdates()
                                }
                            )
                        }

                        composable(DashboardTab.SMART_PASTE.route) {
                            SmartPasteSettingsScreen(
                                config = settings.smartPasteConfig,
                                sandboxSource = sandboxSource,
                                sandboxOutput = sandboxOutput,
                                sandboxState = sandboxState,
                                clipboardNotice = clipboardNotice,
                                estimatedDurationMs = viewModel.estimateSmartPasteMs(
                                    sandboxSource,
                                    settings.smartPasteConfig
                                ),
                                onUpdateConfig = viewModel::updateSmartPasteConfig,
                                onSourceChange = viewModel::setSandboxSourceText,
                                onReadSystemClipboard = viewModel::loadSystemClipboardIntoSandbox,
                                onStartSandbox = viewModel::startSandboxSmartPaste,
                                onPauseSandbox = viewModel::pauseSandboxSmartPaste,
                                onResumeSandbox = viewModel::resumeSandboxSmartPaste,
                                onStopSandbox = viewModel::stopSandboxSmartPaste,
                                onClearOutput = viewModel::clearSandboxOutput
                            )
                        }

                        composable(DashboardTab.LANGUAGES.route) {
                            LanguagesSettingsScreen(
                                settings = settings,
                                onSelectLanguage = viewModel::setLanguage,
                                onSpacebarModeChange = viewModel::setSpacebarSwipeMode,
                                onAutoCapChange = viewModel::setAutoCapitalization,
                                onIntelligentPunctChange = viewModel::setIntelligentPunctuation,
                                onAutocorrectChange = viewModel::setAutocorrectEnabled,
                                onAutocorrectLevelChange = viewModel::setAutocorrectLevel,
                                onSpellCheckSuggestionsChange = viewModel::setSpellCheckSuggestionsEnabled,
                                onShowSuggestionStripChange = viewModel::setShowSuggestionStrip,
                                onEmojiSuggestionsChange = viewModel::setEmojiSuggestionsEnabled,
                                onAutoSpaceAfterSuggestionChange = viewModel::setAutoSpaceAfterSuggestion,
                                onNextWordChange = viewModel::setNextWordSuggestions,
                                transliterateSentence = viewModel::transliterateAvroSentence,
                                transliterateWord = viewModel::transliterateAvroWord
                            )
                        }

                        composable(DashboardTab.THEMES.route) {
                            AppearanceSettingsScreen(
                                settings = settings,
                                clipboardHistory = clipboardHistory,
                                recentEmojis = recentEmojis,
                                onThemeSelect = viewModel::setThemeType,
                                onCustomColorsSelect = viewModel::setCustomColors,
                                onCustomBackgroundUriChange = viewModel::setCustomBackgroundUri,
                                onCustomOverlayOpacityChange = viewModel::setCustomOverlayOpacity,
                                onHeightScaleChange = viewModel::setKeyboardHeightScale,
                                onFontSizeScaleChange = viewModel::setKeyFontSizeScale,
                                onKeyCornerRadiusChange = viewModel::setKeyCornerRadiusDp,
                                onShowKeyBordersChange = viewModel::setShowKeyBorders,
                                onShowSubKeyHintsChange = viewModel::setShowSubKeyHints,
                                onOneHandedModeChange = viewModel::setOneHandedMode,
                                onBottomPaddingChange = viewModel::setBottomPaddingDp,
                                onLongPressShortcutsChange = viewModel::setLongPressShortcutsEnabled,
                                onLongPressDelayChange = viewModel::setLongPressDelayMs,
                                onNumberRowChange = viewModel::setShowNumberRow,
                                onAnimationsChange = viewModel::setAnimationsEnabled,
                                onSoundChange = viewModel::setSoundEnabled,
                                onHapticChange = viewModel::setHapticEnabled,
                                onHapticStrengthChange = viewModel::setHapticStrength,
                                onTogglePreviewLanguage = { viewModel.setLanguage(settings.language.toggle()) }
                            )
                        }

                        composable(DashboardTab.PRIVACY.route) {
                            PrivacySettingsScreen(
                                settings = settings,
                                clipboardHistory = clipboardHistory,
                                personalWords = personalWords,
                                updateState = updateState,
                                onCheckForUpdates = viewModel::checkForUpdates,
                                onDownloadUpdate = viewModel::startUpdateDownload,
                                onCancelDownload = viewModel::cancelUpdateDownload,
                                onOpenInstallPermissionSettings = {
                                    runCatching {
                                        context.startActivity(
                                            viewModel.updateManager.createUnknownSourcesSettingsIntent()
                                        )
                                    }
                                },
                                onInstallVerifiedApk = viewModel::triggerVerifiedInstall,
                                onClipboardHistoryEnabledChange = viewModel::setClipboardHistoryEnabled,
                                onClipboardHistoryLimitChange = viewModel::setClipboardHistoryLimit,
                                onDeleteClip = viewModel::deleteClip,
                                onClearClipboardHistory = viewModel::clearClipboardHistory,
                                onPersonalLearningChange = viewModel::setPersonalDictionaryLearning,
                                onDeletePersonalWord = viewModel::deletePersonalWord,
                                onClearPersonalDictionary = viewModel::clearPersonalDictionary,
                                onClearAllData = viewModel::clearAllStoredData
                            )
                        }
                    }
                }
            }
        }
    }
}
