package com.skyatelier.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.skyatelier.launcher.model.LauncherLayoutState
import com.skyatelier.launcher.model.LayoutReducer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.layoutDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sky_atelier_layout"
)

/**
 * Atomic, corruption-resistant persistence for pages, dock, folders, widgets, and visual settings.
 */
class LayoutRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val layoutKey = stringPreferencesKey("layout_state_json")

    val layoutFlow: Flow<LauncherLayoutState> = context.layoutDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw ex
        }
        .map { prefs ->
            val raw = prefs[layoutKey]
            if (raw.isNullOrBlank()) {
                LauncherLayoutState()
            } else {
                runCatching {
                    LayoutReducer.ensureMinimumPages(json.decodeFromString<LauncherLayoutState>(raw))
                }.getOrElse {
                    LauncherLayoutState()
                }
            }
        }

    suspend fun save(state: LauncherLayoutState) {
        val encoded = json.encodeToString(LayoutReducer.ensureMinimumPages(state))
        context.layoutDataStore.edit { prefs ->
            prefs[layoutKey] = encoded
        }
    }

    suspend fun update(transform: (LauncherLayoutState) -> LauncherLayoutState): LauncherLayoutState {
        var result = LauncherLayoutState()
        context.layoutDataStore.edit { prefs ->
            val current = prefs[layoutKey]?.let { raw ->
                runCatching { json.decodeFromString<LauncherLayoutState>(raw) }.getOrNull()
            } ?: LauncherLayoutState()
            result = LayoutReducer.ensureMinimumPages(transform(current))
            prefs[layoutKey] = json.encodeToString(result)
        }
        return result
    }
}
