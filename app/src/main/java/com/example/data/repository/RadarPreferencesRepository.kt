package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdsbProvider
import com.example.data.model.AviationHubs
import com.example.data.model.RadarCenter
import com.example.data.model.TagDisplayMode
import com.example.data.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.radarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "skyscope_radar_prefs"
)

data class RadarPreferences(
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val provider: AdsbProvider = AdsbProvider.AUTO,
    val rangeNm: Int = 100,
    val tagMode: TagDisplayMode = TagDisplayMode.SMART,
    val showVectors: Boolean = true,
    val refreshIntervalSec: Int = 8,
    val center: RadarCenter = AviationHubs.defaultHub
)

class RadarPreferencesRepository(private val context: Context) {

    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val PROVIDER = stringPreferencesKey("provider")
        val RANGE_NM = intPreferencesKey("range_nm")
        val TAG_MODE = stringPreferencesKey("tag_mode")
        val SHOW_VECTORS = booleanPreferencesKey("show_vectors")
        val REFRESH_SEC = intPreferencesKey("refresh_sec")
        val CENTER_CODE = stringPreferencesKey("center_code")
        val CENTER_NAME = stringPreferencesKey("center_name")
        val CENTER_SUBTITLE = stringPreferencesKey("center_subtitle")
        val CENTER_LAT = doublePreferencesKey("center_lat")
        val CENTER_LON = doublePreferencesKey("center_lon")
        val CENTER_IS_DEVICE = booleanPreferencesKey("center_is_device")
    }

    val preferencesFlow: Flow<RadarPreferences> = context.radarDataStore.data.map { prefs ->
        val savedCode = prefs[Keys.CENTER_CODE]
        val center = if (savedCode != null && prefs[Keys.CENTER_LAT] != null && prefs[Keys.CENTER_LON] != null) {
            RadarCenter(
                code = savedCode,
                name = prefs[Keys.CENTER_NAME] ?: savedCode,
                subtitle = prefs[Keys.CENTER_SUBTITLE] ?: "",
                latitude = prefs[Keys.CENTER_LAT] ?: AviationHubs.defaultHub.latitude,
                longitude = prefs[Keys.CENTER_LON] ?: AviationHubs.defaultHub.longitude,
                isDeviceLocation = prefs[Keys.CENTER_IS_DEVICE] ?: false
            )
        } else {
            AviationHubs.defaultHub
        }

        RadarPreferences(
            unitSystem = UnitSystem.fromId(prefs[Keys.UNIT_SYSTEM]),
            provider = AdsbProvider.fromId(prefs[Keys.PROVIDER]),
            rangeNm = prefs[Keys.RANGE_NM] ?: 100,
            tagMode = TagDisplayMode.fromId(prefs[Keys.TAG_MODE]),
            showVectors = prefs[Keys.SHOW_VECTORS] ?: true,
            refreshIntervalSec = prefs[Keys.REFRESH_SEC] ?: 8,
            center = center
        )
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        context.radarDataStore.edit { it[Keys.UNIT_SYSTEM] = unitSystem.id }
    }

    suspend fun setProvider(provider: AdsbProvider) {
        context.radarDataStore.edit { it[Keys.PROVIDER] = provider.id }
    }

    suspend fun setRangeNm(rangeNm: Int) {
        context.radarDataStore.edit { it[Keys.RANGE_NM] = rangeNm }
    }

    suspend fun setTagMode(tagMode: TagDisplayMode) {
        context.radarDataStore.edit { it[Keys.TAG_MODE] = tagMode.id }
    }

    suspend fun setShowVectors(show: Boolean) {
        context.radarDataStore.edit { it[Keys.SHOW_VECTORS] = show }
    }

    suspend fun setRefreshIntervalSec(seconds: Int) {
        context.radarDataStore.edit { it[Keys.REFRESH_SEC] = seconds }
    }

    suspend fun setRadarCenter(center: RadarCenter) {
        context.radarDataStore.edit { prefs ->
            prefs[Keys.CENTER_CODE] = center.code
            prefs[Keys.CENTER_NAME] = center.name
            prefs[Keys.CENTER_SUBTITLE] = center.subtitle
            prefs[Keys.CENTER_LAT] = center.latitude
            prefs[Keys.CENTER_LON] = center.longitude
            prefs[Keys.CENTER_IS_DEVICE] = center.isDeviceLocation
        }
    }
}
