package com.archak.tessera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.TesseraTheme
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
  GALLERY("Packs", Icons.Rounded.AutoAwesomeMosaic),
  STACKS("Stacks", Icons.Rounded.Layers),
  STUDIO("Studio", Icons.Rounded.Palette),
  SETTINGS("Sensors", Icons.Rounded.Tune),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TesseraTheme {
        TesseraAppShell()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TesseraAppShell() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val repo = remember { WidgetServiceLocator.repository(context) }
  val aggregator = remember { WidgetServiceLocator.aggregator(context) }

  var destination by remember { mutableStateOf(TesseraDestination.GALLERY) }
  var renderData by remember { mutableStateOf(WidgetRenderData()) }
  var customBlueprints by remember { mutableStateOf<List<WidgetBlueprint>>(emptyList()) }
  var stacks by remember { mutableStateOf<List<StackConfig>>(emptyList()) }
  var studioTarget by remember { mutableStateOf(BuiltInBlueprints.all.first()) }

  LaunchedEffect(Unit) {
    renderData = aggregator.collectSnapshot()
    customBlueprints = repo.getCustomBlueprints()
    stacks = repo.getAllStacks()
    if (repo.isWeatherStale()) {
      WeatherSyncWorker.enqueueImmediate(context)
    }
  }

  val showMessage: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  NavigationSuiteScaffold(
    navigationSuiteItems = {
      TesseraDestination.entries.forEach { dest ->
        item(
          selected = destination == dest,
          onClick = { destination = dest },
          icon = { Icon(dest.icon, contentDescription = dest.label) },
          label = { Text(dest.label) },
        )
      }
    },
  ) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Tessera") },
        )
      },
      snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        when (destination) {
          TesseraDestination.GALLERY -> GalleryScreen(
            customBlueprints = customBlueprints,
            renderData = renderData,
            onOpenInStudio = { bp ->
              studioTarget = bp
              destination = TesseraDestination.STUDIO
            },
            onPinMessage = showMessage,
          )

          TesseraDestination.STACKS -> StackBuilderScreen(
            stacks = stacks,
            renderData = renderData,
            onSaveStack = { updated ->
              repo.saveStack(updated)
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
            },
            onStatusMessage = showMessage,
          )

          TesseraDestination.SETTINGS -> PermissionsAndSettingsScreen(
            onStatusMessage = showMessage,
          )
        }
      }
    }
  }
}
