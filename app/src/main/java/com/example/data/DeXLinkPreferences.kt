package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ConnectionProfile
import com.example.model.DefaultProfiles
import com.example.model.NetworkMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dexLinkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dexlink_prefs",
)

data class StoredPreferences(
    val selectedMode: NetworkMode = NetworkMode.AUTO_SMART,
    val selectedProfileId: String = DefaultProfiles.first().id,
    val customProfiles: List<ConnectionProfile> = emptyList(),
    val favoriteMacs: Set<String> = emptySet(),
    val checkedTipIds: Set<String> = emptySet(),
    val keepScreenOn: Boolean = true,
    val autoDiscoverOnStart: Boolean = true,
    val autoPromptCastWhenReady: Boolean = true,
    val lastWinningMode: NetworkMode? = null,
    val lastWinningReason: String = "",
)

class DeXLinkPreferences(private val context: Context) {

    private object Keys {
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val SELECTED_PROFILE_ID = stringPreferencesKey("selected_profile_id")
        val CUSTOM_PROFILES_JSON = stringPreferencesKey("custom_profiles_json")
        val FAVORITE_MACS = stringSetPreferencesKey("favorite_macs")
        val CHECKED_TIPS = stringSetPreferencesKey("checked_tips")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_DISCOVER = booleanPreferencesKey("auto_discover_on_start")
        val AUTO_PROMPT_CAST = booleanPreferencesKey("auto_prompt_cast")
        val LAST_WINNING_MODE = stringPreferencesKey("last_winning_mode")
        val LAST_WINNING_REASON = stringPreferencesKey("last_winning_reason")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.dexLinkDataStore.data.map { prefs ->
        StoredPreferences(
            selectedMode = NetworkMode.fromId(prefs[Keys.SELECTED_MODE]),
            selectedProfileId = prefs[Keys.SELECTED_PROFILE_ID] ?: DefaultProfiles.first().id,
            customProfiles = decodeProfiles(prefs[Keys.CUSTOM_PROFILES_JSON]),
            favoriteMacs = prefs[Keys.FAVORITE_MACS] ?: emptySet(),
            checkedTipIds = prefs[Keys.CHECKED_TIPS] ?: emptySet(),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoDiscoverOnStart = prefs[Keys.AUTO_DISCOVER] ?: true,
            autoPromptCastWhenReady = prefs[Keys.AUTO_PROMPT_CAST] ?: true,
            lastWinningMode = NetworkMode.concreteFromId(prefs[Keys.LAST_WINNING_MODE]),
            lastWinningReason = prefs[Keys.LAST_WINNING_REASON].orEmpty(),
        )
    }

    suspend fun setSelectedMode(mode: NetworkMode) {
        context.dexLinkDataStore.edit { it[Keys.SELECTED_MODE] = mode.id }
    }

    suspend fun setSelectedProfile(profileId: String, mode: NetworkMode) {
        context.dexLinkDataStore.edit {
            it[Keys.SELECTED_PROFILE_ID] = profileId
            it[Keys.SELECTED_MODE] = mode.id
        }
    }

    suspend fun saveCustomProfiles(profiles: List<ConnectionProfile>) {
        context.dexLinkDataStore.edit {
            it[Keys.CUSTOM_PROFILES_JSON] = encodeProfiles(profiles)
        }
    }

    suspend fun toggleFavoriteMac(mac: String) {
        context.dexLinkDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_MACS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(mac)) {
                current.remove(mac)
            }
            prefs[Keys.FAVORITE_MACS] = current
        }
    }

    suspend fun toggleTipChecked(tipId: String) {
        context.dexLinkDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_TIPS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(tipId)) {
                current.remove(tipId)
            }
            prefs[Keys.CHECKED_TIPS] = current
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dexLinkDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setAutoDiscoverOnStart(enabled: Boolean) {
        context.dexLinkDataStore.edit { it[Keys.AUTO_DISCOVER] = enabled }
    }

    suspend fun setAutoPromptCastWhenReady(enabled: Boolean) {
        context.dexLinkDataStore.edit { it[Keys.AUTO_PROMPT_CAST] = enabled }
    }

    suspend fun setLastWinningMode(mode: NetworkMode, reason: String) {
        if (mode == NetworkMode.AUTO_SMART) return
        context.dexLinkDataStore.edit {
            it[Keys.LAST_WINNING_MODE] = mode.id
            it[Keys.LAST_WINNING_REASON] = reason
        }
    }

    suspend fun clearLastWinningMode() {
        context.dexLinkDataStore.edit {
            it.remove(Keys.LAST_WINNING_MODE)
            it.remove(Keys.LAST_WINNING_REASON)
        }
    }

    private fun encodeProfiles(profiles: List<ConnectionProfile>): String {
        val array = JSONArray()
        profiles.forEach { profile ->
            val obj = JSONObject().apply {
                put("id", profile.id)
                put("name", profile.name)
                put("subtitle", profile.subtitle)
                put("mode", profile.mode.id)
                put("targetDeviceName", profile.targetDeviceName)
                put("targetMac", profile.targetMac)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeProfiles(json: String?): List<ConnectionProfile> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ConnectionProfile(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            subtitle = obj.optString("subtitle"),
                            mode = NetworkMode.fromId(obj.optString("mode")),
                            targetDeviceName = obj.optString("targetDeviceName"),
                            targetMac = obj.optString("targetMac"),
                            isBuiltIn = false,
                        ),
                    )
                }
            }.filter { it.id.isNotBlank() && it.name.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
