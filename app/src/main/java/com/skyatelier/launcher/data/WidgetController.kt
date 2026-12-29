package com.skyatelier.launcher.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF

data class AvailableWidgetInfo(
    val providerInfo: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val minWidthDp: Int,
    val minHeightDp: Int
)

/**
 * Defensive wrapper around Android's AppWidgetHost so hosted third-party widgets
 * never leak widget IDs or crash the launcher during lifecycle changes.
 */
class WidgetController(private val context: Context) {

    companion object {
        const val APP_WIDGET_HOST_ID = 1042
    }

    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    private val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, APP_WIDGET_HOST_ID)
    private var listening = false

    fun startListening() {
        if (listening) return
        runCatching {
            appWidgetHost.startListening()
            listening = true
        }
    }

    fun stopListening() {
        if (!listening) return
        runCatching {
            appWidgetHost.stopListening()
        }
        listening = false
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun bindWidgetIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? =
        runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()

    fun createHostView(appWidgetId: Int, widthDp: Int, heightDp: Int): AppWidgetHostView? {
        val info = getProviderInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
                applyWidgetSize(this, widthDp, heightDp)
            }
        }.getOrNull()
    }

    fun applyWidgetSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        val w = widthDp.coerceAtLeast(120)
        val h = heightDp.coerceAtLeast(80)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(Bundle.EMPTY, listOf(SizeF(w.toFloat(), h.toFloat())))
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(Bundle.EMPTY, w, h, w, h)
        }
    }

    fun listAvailableWidgets(): List<AvailableWidgetInfo> {
        val pm = context.packageManager
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
        return providers.mapNotNull { info ->
            runCatching {
                val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                val appLabel = pm.getApplicationLabel(appInfo).toString()
                val widgetLabel = info.loadLabel(pm).orEmpty().ifBlank { appLabel }
                AvailableWidgetInfo(
                    providerInfo = info,
                    appLabel = appLabel,
                    widgetLabel = widgetLabel,
                    minWidthDp = info.minWidth,
                    minHeightDp = info.minHeight
                )
            }.getOrNull()
        }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
    }

    fun pruneOrphanedIds(activeWidgetIds: Set<Int>) {
        val hosted = runCatching { appWidgetHost.appWidgetIds }.getOrNull() ?: return
        for (id in hosted) {
            if (id !in activeWidgetIds) {
                deleteWidgetId(id)
            }
        }
    }
}
