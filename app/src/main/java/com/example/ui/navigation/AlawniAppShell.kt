package com.example.ui.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.HandleSide
import com.example.service.EdgePanelOverlayContent
import com.example.ui.screens.AppInfoScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.ClipboardScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.ServiceSettingsScreen
import com.example.ui.screens.ShortcutsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.util.LocaleHelper

object AlawniRoutes {
  const val WELCOME = "welcome"
  const val PERMISSIONS = "permissions"
  const val HOME = "home"
  const val APPS = "apps"
  const val TOOLS = "tools"
  const val FAVORITES = "favorites"
  const val SHORTCUTS = "shortcuts"
  const val PROFILES = "profiles"
  const val CUSTOMIZATION = "customization"
  const val SERVICE_SETTINGS = "service_settings"
  const val APP_INFO = "app_info"
  const val CLIPBOARD = "clipboard"
  const val CONTACTS = "contacts"
}

private data class TopNavItem(
  val route: String,
  val labelRes: Int,
  val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlawniAppShell(
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val profiles by viewModel.profiles.collectAsStateWithLifecycle()
  val apps by viewModel.apps.collectAsStateWithLifecycle()
  val folders by viewModel.folders.collectAsStateWithLifecycle()
  val clipboard by viewModel.clipboardEntries.collectAsStateWithLifecycle()
  val contacts by viewModel.contacts.collectAsStateWithLifecycle()
  val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
  val notes by viewModel.notes.collectAsStateWithLifecycle()
  val toolsCatalog by viewModel.toolsCatalog.collectAsStateWithLifecycle()
  val permissions by viewModel.permissions.collectAsStateWithLifecycle()
  val serviceRunning by viewModel.serviceRunning.collectAsStateWithLifecycle()
  val timerSec by viewModel.timerRemainingSec.collectAsStateWithLifecycle()
  val timerRunning by viewModel.timerRunning.collectAsStateWithLifecycle()

  val isArabic = LocaleHelper.isArabic(context, settings.appLanguage)
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route

  var showInAppPanelPreview by remember { mutableStateOf(false) }

  // Refresh permission/service state on resume (after returning from system settings)
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshEnvironmentState()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val startDest = remember {
    if (settings.onboardingCompleted) AlawniRoutes.HOME else AlawniRoutes.WELCOME
  }
  val topNavItems =
    listOf(
      TopNavItem(AlawniRoutes.HOME, R.string.nav_home, Icons.Default.Home),
      TopNavItem(AlawniRoutes.APPS, R.string.nav_apps, Icons.Default.Apps),
      TopNavItem(AlawniRoutes.TOOLS, R.string.nav_tools, Icons.Default.Build),
      TopNavItem(AlawniRoutes.PROFILES, R.string.card_profiles, Icons.Default.Person),
      TopNavItem(AlawniRoutes.CUSTOMIZATION, R.string.nav_customize, Icons.Default.Palette),
    )
  val topLevelRoutes = topNavItems.map { it.route }.toSet()
  val showChrome = currentRoute != AlawniRoutes.WELCOME
  val showBackButton = currentRoute != null && currentRoute !in topLevelRoutes && currentRoute != AlawniRoutes.WELCOME

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (showChrome && useRail) {
        NavigationRail {
          topNavItems.forEach { item ->
            NavigationRailItem(
              selected = currentRoute == item.route,
              onClick = { navigateTopLevel(item.route) },
              icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
              label = { Text(stringResource(item.labelRes)) },
              modifier = Modifier.testTag("nav_${item.route}"),
            )
          }
        }
      }

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
          if (showBackButton) {
            TopAppBar(
              title = { Text(stringResource(R.string.app_name)) },
              navigationIcon = {
                IconButton(
                  onClick = { navController.popBackStack() },
                  modifier = Modifier.testTag("top_back_btn"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                  )
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.background
                ),
            )
          }
        },
        bottomBar = {
          if (showChrome && !useRail) {
            NavigationBar {
              topNavItems.forEach { item ->
                NavigationBarItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateTopLevel(item.route) },
                  icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                  label = { Text(stringResource(item.labelRes)) },
                  modifier = Modifier.testTag("nav_${item.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = startDest,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
          ) {
            composable(AlawniRoutes.WELCOME) {
              WelcomeScreen(
                isArabic = isArabic,
                onGetStarted = {
                  viewModel.completeOnboarding()
                  navController.navigate(AlawniRoutes.PERMISSIONS) {
                    popUpTo(AlawniRoutes.WELCOME) { inclusive = true }
                  }
                },
                onSkipToHome = {
                  viewModel.completeOnboarding()
                  navController.navigate(AlawniRoutes.HOME) {
                    popUpTo(AlawniRoutes.WELCOME) { inclusive = true }
                  }
                },
              )
            }
            composable(AlawniRoutes.PERMISSIONS) {
              PermissionsScreen(
                permissions = permissions,
                onRefresh = { viewModel.refreshEnvironmentState() },
                onContinue = {
                  navController.navigate(AlawniRoutes.HOME) {
                    popUpTo(AlawniRoutes.PERMISSIONS) { inclusive = true }
                  }
                },
              )
            }
            composable(AlawniRoutes.HOME) {
              HomeScreen(
                settings = settings,
                profiles = profiles,
                permissions = permissions,
                serviceRunning = serviceRunning,
                heapMb = viewModel.appHeapMb(),
                cachedIcons = viewModel.cachedIconCount(),
                isArabic = isArabic,
                onStartEdge = {
                  if (!viewModel.startEdgeService()) {
                    navController.navigate(AlawniRoutes.PERMISSIONS)
                  }
                },
                onStopEdge = { viewModel.stopEdgeService() },
                onPreviewPanel = { showInAppPanelPreview = true },
                onActivateProfile = { viewModel.activateProfile(it) },
                onNavigate = { route -> navController.navigate(route) },
              )
            }
            composable(AlawniRoutes.APPS) {
              AppsScreen(
                apps = apps,
                folders = folders,
                appRepository = viewModel.container.appDiscoveryRepository,
                isArabic = isArabic,
                onRefresh = { viewModel.refreshApps() },
                onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
                onToggleFavorite = { viewModel.toggleFavoriteApp(it) },
                onSetHidden = { pkg, hidden -> viewModel.setAppHidden(pkg, hidden) },
                onAssignFolder = { pkg, fid -> viewModel.assignAppFolder(pkg, fid) },
                onMoveOrder = { pkg, delta -> viewModel.moveAppOrder(pkg, delta) },
                onCreateFolder = { viewModel.createFolder(it) },
                onDeleteFolder = { viewModel.deleteFolder(it) },
              )
            }
            composable(AlawniRoutes.TOOLS) {
              ToolsScreen(
                tools = toolsCatalog,
                toolsExecutor = viewModel.container.toolsExecutor,
                timerRemainingSec = timerSec,
                timerRunning = timerRunning,
                notes = notes,
                isArabic = isArabic,
                onSaveNote = { title, content -> viewModel.saveNote(title, content) },
                onDeleteNote = { viewModel.deleteNote(it) },
              )
            }
            composable(AlawniRoutes.FAVORITES) {
              FavoritesScreen(
                apps = apps,
                appRepository = viewModel.container.appDiscoveryRepository,
                isArabic = isArabic,
                onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
                onToggleFavorite = { viewModel.toggleFavoriteApp(it) },
              )
            }
            composable(AlawniRoutes.SHORTCUTS) {
              ShortcutsScreen(
                shortcuts = shortcuts,
                apps = apps,
                isArabic = isArabic,
                onCreateShortcut = { title, type, target, cb ->
                  viewModel.createShortcut(title, type, target, cb)
                },
                onExecuteShortcut = { sc -> viewModel.executeShortcut(sc) },
                onDeleteShortcut = { viewModel.deleteShortcut(it) },
              )
            }
            composable(AlawniRoutes.CLIPBOARD) {
              ClipboardScreen(
                entries = clipboard,
                onSaveCurrent = { cb -> viewModel.saveCurrentClipboard(cb) },
                onCopy = { viewModel.copyClip(it) },
                onTogglePin = { id, pin -> viewModel.togglePinClip(id, pin) },
                onDelete = { viewModel.deleteClip(it) },
                onClearUnpinned = { viewModel.clearUnpinnedClips() },
                onClearAll = { viewModel.clearAllClips() },
              )
            }
            composable(AlawniRoutes.CONTACTS) {
              ContactsScreen(
                contacts = contacts,
                hasPermission = permissions.contactsGranted,
                isArabic = isArabic,
                onPermissionResult = { viewModel.refreshEnvironmentState() },
                onPickedContactUri = { uri -> viewModel.addPickedContactUri(uri) },
                onAddManualContact = { name, phone -> viewModel.addManualContact(name, phone) },
                onToggleFavorite = { id, fav -> viewModel.toggleFavoriteContact(id, fav) },
                onDeleteContact = { viewModel.deleteContact(it) },
                onDial = { phone -> viewModel.dialContact(phone) },
                onMessage = { phone -> viewModel.messageContact(phone) },
              )
            }
            composable(AlawniRoutes.PROFILES) {
              ProfilesScreen(
                profiles = profiles,
                activeProfileId = settings.activeProfileId,
                isArabic = isArabic,
                onActivateProfile = { viewModel.activateProfile(it) },
                onToggleSection = { prof, sec -> viewModel.toggleSectionInProfile(prof, sec) },
                onToggleTool = { prof, tool -> viewModel.toggleToolInProfile(prof, tool) },
              )
            }
            composable(AlawniRoutes.CUSTOMIZATION) {
              CustomizationScreen(
                settings = settings,
                isArabic = isArabic,
                onUpdateSettings = { viewModel.updateSettings(it) },
              )
            }
            composable(AlawniRoutes.SERVICE_SETTINGS) {
              ServiceSettingsScreen(
                settings = settings,
                permissions = permissions,
                serviceRunning = serviceRunning,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onRestartService = { viewModel.restartEdgeServiceSafely() },
                onTrimMemory = {
                  viewModel.trimIconCache()
                  Toast.makeText(
                      context,
                      if (isArabic) "تم تفريغ ذاكرة الأيقونات" else "Icon cache cleared",
                      Toast.LENGTH_SHORT,
                    )
                    .show()
                },
              )
            }
            composable(AlawniRoutes.APP_INFO) {
              AppInfoScreen(isArabic = isArabic)
            }
          }
        }
      }
    }

    // Live In-App Edge Panel Preview (works even before granting overlay permission!)
    if (showInAppPanelPreview) {
      BackHandler { showInAppPanelPreview = false }
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { showInAppPanelPreview = false },
        contentAlignment =
          if (settings.handleSide == HandleSide.RIGHT) Alignment.CenterEnd
          else Alignment.CenterStart,
      ) {
        Box(modifier = Modifier.clickable(enabled = false) {}) {
          EdgePanelOverlayContent(
            container = viewModel.container,
            initialSection = EdgePanelSection.FAVORITES,
            onClosePanel = { showInAppPanelPreview = false },
            onOpenSettingsApp = {
              showInAppPanelPreview = false
              navigateTopLevel(AlawniRoutes.CUSTOMIZATION)
            },
          )
        }
      }
    }
  }
}
