package com.skyatelier.launcher

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.skyatelier.launcher.data.AvailableWidgetInfo
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.ui.LauncherScreen
import com.skyatelier.launcher.ui.theme.SkyAtelierTheme
import java.util.UUID

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private var homeResetSignal by mutableIntStateOf(0)

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetPageIndex: Int = 0
    private var pendingWidgetInfo: AvailableWidgetInfo? = null

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val info = pendingWidgetInfo
        if (result.resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
            proceedToConfigureOrCommitWidget(widgetId, pendingWidgetPageIndex, info)
        } else {
            cleanupPendingWidget()
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val info = pendingWidgetInfo
        if (result.resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
            commitWidget(widgetId, pendingWidgetPageIndex, info)
        } else {
            cleanupPendingWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Transparent status & navigation bars with dark icons matching Sky Atelier's light rice-paper bar
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            SkyAtelierTheme {
                LauncherScreen(
                    viewModel = viewModel,
                    homeResetSignal = homeResetSignal,
                    onRequestAddWidget = ::startAddWidgetFlow,
                    onOpenClockApp = ::openClockApp,
                    onOpenCalendarApp = ::openCalendarApp,
                    onOpenDefaultLauncherSettings = ::openDefaultHomeSettings
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetController.startListening()
    }

    override fun onStop() {
        viewModel.widgetController.stopListening()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeResetSignal++
        }
    }

    private fun startAddWidgetFlow(pageIndex: Int, info: AvailableWidgetInfo) {
        val controller = viewModel.widgetController
        val widgetId = controller.allocateWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetPageIndex = pageIndex
        pendingWidgetInfo = info

        val bound = controller.bindWidgetIfAllowed(widgetId, info.providerInfo.provider)
        if (bound) {
            proceedToConfigureOrCommitWidget(widgetId, pageIndex, info)
        } else {
            runCatching {
                bindWidgetLauncher.launch(controller.createBindIntent(widgetId, info.providerInfo.provider))
            }.onFailure {
                cleanupPendingWidget()
                viewModel.emitToast("Unable to bind widget")
            }
        }
    }

    private fun proceedToConfigureOrCommitWidget(
        widgetId: Int,
        pageIndex: Int,
        info: AvailableWidgetInfo
    ) {
        val configureComponent = info.providerInfo.configure
        if (configureComponent != null) {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            runCatching {
                configureWidgetLauncher.launch(intent)
            }.onFailure {
                // Some OEM widgets declare a non-exported configure activity; commit directly
                commitWidget(widgetId, pageIndex, info)
            }
        } else {
            commitWidget(widgetId, pageIndex, info)
        }
    }

    private fun commitWidget(widgetId: Int, pageIndex: Int, info: AvailableWidgetInfo) {
        val item = HomeItem.WidgetItem(
            id = "widget_${UUID.randomUUID()}",
            appWidgetId = widgetId,
            providerComponent = info.providerInfo.provider.flattenToShortString(),
            label = info.widgetLabel
        )
        viewModel.addWidgetToPage(pageIndex, item)
        clearPendingStateOnly()
    }

    private fun cleanupPendingWidget() {
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.widgetController.deleteWidgetId(pendingWidgetId)
        }
        clearPendingStateOnly()
    }

    private fun clearPendingStateOnly() {
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetInfo = null
    }

    private fun openClockApp() {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
            .onFailure { viewModel.emitToast("No Clock app available") }
    }

    private fun openCalendarApp() {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
            .onFailure { viewModel.emitToast("No Calendar app available") }
    }

    private fun openDefaultHomeSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
                .onFailure { viewModel.emitToast("Open Android Settings → Default apps → Home app") }
        }
    }
}
