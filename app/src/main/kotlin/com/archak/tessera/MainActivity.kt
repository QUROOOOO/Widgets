package com.archak.tessera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.TesseraTheme
import com.archak.tessera.core.model.AppThemeMode
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.feature.studio.GalleryScreen
import com.archak.tessera.feature.studio.PermissionsAndSettingsScreen
import com.archak.tessera.feature.studio.StackBuilderScreen
import com.archak.tessera.feature.studio.StudioEditorScreen
import com.archak.tessera.feature.widgets.WeatherSyncWorker
import com.archak.tessera.feature.widgets.WidgetServiceLocator
import com.archak.tessera.feature.widgets.WidgetUpdateDispatcher
import kotlinx.coroutines.launch

enum class TesseraDestination(val label: String, val icon: ImageVector) {
  EXPLORE("Explore", Icons.Rounded.AutoAwesomeMosaic),
  STACKS("Stacks", Icons.Rounded.Layers),
  STUDIO("Studio", Icons.Rounded.Palette),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val context = LocalContext.current
      val repo = remember { WidgetServiceLocator.repository(context) }
      val themeMode by repo.themeModeFlow.collectAsState(initial = AppThemeMode.SYSTEM)
      val dynamicColor by repo.dynamicColorEnabledFlow.collectAsState(initial = true)
      val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
          },
        )
        onDispose {}
      }

      TesseraTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
        TesseraAppShell(
          themeMode = themeMode,
          dynamicColor = dynamicColor,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TesseraAppShell(
  themeMode: AppThemeMode,
  dynamicColor: Boolean,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val repo = remember { WidgetServiceLocator.repository(context) }
  val aggregator = remember { WidgetServiceLocator.aggregator(context) }

  var destination by remember { mutableStateOf(TesseraDestination.EXPLORE) }
  var showSettings by remember { mutableStateOf(false) }
  var renderData by remember { mutableStateOf(WidgetRenderData()) }
  var customBlueprints by remember { mutableStateOf<List<WidgetBlueprint>>(emptyList()) }
  var stacks by remember { mutableStateOf<List<StackConfig>>(emptyList()) }
  var studioTarget by remember { mutableStateOf(BuiltInBlueprints.all.first()) }
  val favoriteIds by repo.favoritesFlow.collectAsState(initial = emptySet())

  BackHandler(enabled = showSettings) {
    showSettings = false
  }

  LaunchedEffect(Unit) {
    renderData = aggregator.collectSnapshot()
    customBlueprints = repo.getCustomBlueprints()
    stacks = repo.getAllStacks()
    if (repo.isWeatherStale()) {
      WeatherSyncWorker.enqueueImmediate(context)
    }
  }

  LaunchedEffect(themeMode, dynamicColor) {
    WidgetUpdateDispatcher.refreshAll(context)
  }

  val showMessage: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  NavigationSuiteScaffold(
    navigationSuiteItems = {
      TesseraDestination.entries.forEach { dest ->
        item(
          selected = !showSettings && destination == dest,
          onClick = {
            showSettings = false
            destination = dest
          },
          icon = { Icon(dest.icon, contentDescription = dest.label) },
          label = { Text(dest.label) },
        )
      }
    },
  ) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
        if (showSettings || destination != TesseraDestination.EXPLORE) {
          TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
            title = {
              Text(
                text = when {
                  showSettings -> "Settings"
                  destination == TesseraDestination.STACKS -> "Stacks"
                  else -> "Studio"
                },
                fontWeight = FontWeight.Bold,
              )
            },
            navigationIcon = {
              if (showSettings) {
                IconButton(onClick = { showSettings = false }) {
                  Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
              }
            },
            actions = {
              if (!showSettings) {
                val currentlyDark = when (themeMode) {
                  AppThemeMode.DARK -> true
                  AppThemeMode.LIGHT -> false
                  AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                }
                IconButton(onClick = {
                  val nextMode = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                  scope.launch { repo.setThemeMode(nextMode) }
                }) {
                  Icon(
                    imageVector = if (currentlyDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle Light/Dark theme",
                  )
                }
                IconButton(onClick = { showSettings = true }) {
                  Icon(Icons.Rounded.Settings, contentDescription = "Settings & Sensors")
                }
              }
            },
          )
        }
      },
      snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        AnimatedContent(
          targetState = showSettings,
          transitionSpec = {
            if (targetState) {
              (slideInVertically(M3ExpressiveMotion.defaultSpatial()) { it / 8 } +
                fadeIn(M3ExpressiveMotion.fastEffects())) togetherWith
                fadeOut(M3ExpressiveMotion.fastEffects())
            } else {
              fadeIn(M3ExpressiveMotion.fastEffects()) togetherWith
                (slideOutVertically(M3ExpressiveMotion.defaultSpatial()) { it / 8 } +
                  fadeOut(M3ExpressiveMotion.fastEffects()))
            }
          },
          label = "settingsOverlayTransition",
        ) { isSettingsOpen ->
          if (isSettingsOpen) {
            PermissionsAndSettingsScreen(
              themeMode = themeMode,
              dynamicColor = dynamicColor,
              onThemeModeChange = { m -> scope.launch { repo.setThemeMode(m) } },
              onDynamicColorChange = { d -> scope.launch { repo.setDynamicColor(d) } },
              onStatusMessage = showMessage,
            )
          } else {
            AnimatedContent(
              targetState = destination,
              transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                val inSlide = slideInHorizontally(M3ExpressiveMotion.defaultSpatial()) { w ->
                  if (forward) w / 6 else -w / 6
                }
                val outSlide = slideOutHorizontally(M3ExpressiveMotion.defaultSpatial()) { w ->
                  if (forward) -w / 6 else w / 6
                }
                (inSlide + fadeIn(M3ExpressiveMotion.fastEffects())) togetherWith
                  (outSlide + fadeOut(M3ExpressiveMotion.fastEffects()))
              },
              label = "mainTabTransition",
            ) { tab ->
              when (tab) {
                TesseraDestination.EXPLORE -> GalleryScreen(
                  customBlueprints = customBlueprints,
                  favoriteIds = favoriteIds,
                  renderData = renderData,
                  onToggleFavorite = { id -> scope.launch { repo.toggleFavorite(id) } },
                  onOpenInStudio = { bp ->
                    studioTarget = bp
                    destination = TesseraDestination.STUDIO
                  },
                  onPinMessage = showMessage,
                  onOpenSettings = { showSettings = true },
                  themeMode = themeMode,
                  onThemeModeChange = { m -> scope.launch { repo.setThemeMode(m) } },
                )

                TesseraDestination.STACKS -> StackBuilderScreen(
                  stacks = stacks,
                  renderData = renderData,
                  customBlueprints = customBlueprints,
                  onSaveStack = { updated ->
                    repo.saveStack(updated)
                    val template = updated.copy(appWidgetId = 0)
                    repo.saveStack(template)
                    repo.getAllStacks()
                      .filter { it.appWidgetId != 0 && it.appWidgetId != updated.appWidgetId }
                      .forEach { live ->
                        repo.saveStack(
                          live.copy(
                            cards = updated.cards,
                            mode = updated.mode,
                            smartContextEnabled = updated.smartContextEnabled,
                          ),
                        )
                      }
                    stacks = repo.getAllStacks()
                    WidgetUpdateDispatcher.refreshAll(context)
                  },
                  onStatusMessage = showMessage,
                )

                TesseraDestination.STUDIO -> StudioEditorScreen(
                  initialBlueprint = studioTarget,
                  renderData = renderData,
                  onSaveBlueprint = { saved ->
                    repo.saveCustomBlueprint(saved)
                    customBlueprints = repo.getCustomBlueprints()
                    WidgetUpdateDispatcher.refreshAll(context)
                  },
                  onStatusMessage = showMessage,
                )
              }
            }
          }
        }
      }
    }
  }
}
