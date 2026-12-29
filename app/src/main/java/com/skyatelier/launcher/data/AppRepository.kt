package com.skyatelier.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import com.skyatelier.launcher.model.AppIconAssets
import com.skyatelier.launcher.model.AppInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Loads launchable apps across all user profiles (personal + work), keeps icons in a bounded
 * LRU cache off the main thread, and listens to package install/update/remove callbacks.
 */
class AppRepository(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val iconCache = LruCache<String, AppIconAssets>(160)
    private val activityLookup = mutableMapOf<String, LauncherActivityInfo>()
    private val lock = Any()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            refreshApps()

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            refreshApps()
    }

    private var registered = false

    fun start() {
        if (!registered && launcherApps != null) {
            try {
                launcherApps.registerCallback(callback)
                registered = true
            } catch (_: SecurityException) {
                // Fallback safely if OS denies callback registration
            }
        }
        refreshApps()
    }

    fun stop() {
        if (registered && launcherApps != null) {
            runCatching { launcherApps.unregisterCallback(callback) }
            registered = false
        }
    }

    fun refreshApps() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { queryInstalledApps() }
            _apps.value = loaded
        }
    }

    private fun queryInstalledApps(): List<AppInfo> {
        val la = launcherApps ?: return emptyList()
        val um = userManager
        val profiles = runCatching { um?.userProfiles }.getOrNull().orEmpty()
            .ifEmpty { listOf(android.os.Process.myUserHandle()) }
        val primaryHandle = android.os.Process.myUserHandle()

        val result = mutableListOf<AppInfo>()
        val newLookup = mutableMapOf<String, LauncherActivityInfo>()

        for (profile in profiles) {
            val serial = runCatching { um?.getSerialNumberForUser(profile) ?: 0L }.getOrDefault(0L)
            val isWork = profile != primaryHandle
            val activities = runCatching { la.getActivityList(null, profile) }.getOrDefault(emptyList())
            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                // Hide our own launcher icon from the drawer/home to keep things clean
                if (pkg == context.packageName) continue
                val cls = info.componentName.className
                val key = AppInfo.buildKey(pkg, cls, serial)
                val label = info.label?.toString()?.trim().orEmpty().ifEmpty { pkg }
                result += AppInfo(
                    key = key,
                    packageName = pkg,
                    activityName = cls,
                    label = label,
                    userSerialNumber = serial,
                    isWorkProfile = isWork
                )
                newLookup[key] = info
            }
        }

        synchronized(lock) {
            activityLookup.clear()
            activityLookup.putAll(newLookup)
            iconCache.evictAll()
        }

        return result.sortedBy { it.label.lowercase() }
    }

    suspend fun loadIconAssets(appKey: String, iconSizePx: Int = 144): AppIconAssets? {
        iconCache.get(appKey)?.let { return it }

        val info = synchronized(lock) { activityLookup[appKey] } ?: return null
        return withContext(Dispatchers.IO) {
            iconCache.get(appKey)?.let { return@withContext it }
            runCatching {
                val drawable = info.getBadgedIcon(0)
                val nativeBmp = drawableToBitmap(drawable, iconSizePx)
                val monoBmp = extractMonochromeBitmap(drawable, iconSizePx)
                AppIconAssets(
                    nativeBitmap = nativeBmp.asImageBitmap(),
                    monochromeBitmap = monoBmp?.asImageBitmap()
                ).also { iconCache.put(appKey, it) }
            }.getOrNull()
        }
    }

    fun launchApp(app: AppInfo): Boolean {
        val la = launcherApps ?: return false
        val info = synchronized(lock) { activityLookup[app.key] }
        val user = info?.user ?: userManager?.getUserForSerialNumber(app.userSerialNumber)
            ?: android.os.Process.myUserHandle()
        val component = info?.componentName ?: ComponentName(app.packageName, app.activityName)

        return runCatching {
            la.startMainActivity(component, user, null, null)
            true
        }.getOrElse {
            // Secondary fallback via package launch intent
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun openAppInfo(app: AppInfo): Boolean {
        val la = launcherApps ?: return false
        val info = synchronized(lock) { activityLookup[app.key] }
        val user = info?.user ?: userManager?.getUserForSerialNumber(app.userSerialNumber)
            ?: android.os.Process.myUserHandle()
        val component = info?.componentName ?: ComponentName(app.packageName, app.activityName)
        return runCatching {
            la.startAppDetailsActivity(component, user, null, null)
            true
        }.getOrDefault(false)
    }

    fun requestUninstall(app: AppInfo): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }

    private fun extractMonochromeBitmap(drawable: Drawable, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                val inset = (sizePx * 0.14f).toInt()
                mono.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                mono.draw(canvas)
                return bitmap
            }
        }
        // Graceful warm-ink monochrome fallback for icons without an Android 13 monochrome layer
        val base = drawableToBitmap(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val desat = ColorMatrix().apply { setSaturation(0f) }
        // Subtle warm sepia-ink contrast
        val contrast = ColorMatrix(
            floatArrayOf(
                1.08f, 0f, 0f, 0f, -14f,
                0f, 1.05f, 0f, 0f, -14f,
                0f, 0f, 0.96f, 0f, -16f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        desat.postConcat(contrast)
        paint.colorFilter = ColorMatrixColorFilter(desat)
        canvas.drawBitmap(base, 0f, 0f, paint)
        return out
    }
}
