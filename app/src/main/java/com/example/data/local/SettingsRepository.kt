package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.KomaViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "perdenota_settings"
)

data class EngineSettings(
    val referenceA4Hz: Double = 440.0,
    val selectedAhenkId: String = "bolahenk",
    val masterVolume: Float = 0.85f,
    val attackScale: Float = 1.0f,
    val releaseScale: Float = 1.0f,
    val selectedWesternInstrument: String = "piano",
    val selectedTurkishInstrument: String = "tanbur",
    val komaViewMode: KomaViewMode = KomaViewMode.COMMON,
    val sampleSetupDismissed: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val REFERENCE_A4_HZ = doublePreferencesKey("reference_a4_hz")
        val SELECTED_AHENK_ID = stringPreferencesKey("selected_ahenk_id")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val ATTACK_SCALE = floatPreferencesKey("attack_scale")
        val RELEASE_SCALE = floatPreferencesKey("release_scale")
        val WESTERN_INSTRUMENT = stringPreferencesKey("western_instrument")
        val TURKISH_INSTRUMENT = stringPreferencesKey("turkish_instrument")
        val KOMA_VIEW_MODE = stringPreferencesKey("koma_view_mode")
        val SAMPLE_SETUP_DISMISSED = booleanPreferencesKey("sample_setup_dismissed")
    }

    val settings: Flow<EngineSettings> = context.settingsDataStore.data.map { prefs ->
        val rawMode = prefs[Keys.KOMA_VIEW_MODE] ?: KomaViewMode.COMMON.id
        EngineSettings(
            referenceA4Hz = (prefs[Keys.REFERENCE_A4_HZ] ?: 440.0).coerceIn(415.0, 466.0),
            selectedAhenkId = prefs[Keys.SELECTED_AHENK_ID] ?: "bolahenk",
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            attackScale = (prefs[Keys.ATTACK_SCALE] ?: 1.0f).coerceIn(0.25f, 3.0f),
            releaseScale = (prefs[Keys.RELEASE_SCALE] ?: 1.0f).coerceIn(0.25f, 3.0f),
            selectedWesternInstrument = prefs[Keys.WESTERN_INSTRUMENT] ?: "piano",
            selectedTurkishInstrument = prefs[Keys.TURKISH_INSTRUMENT] ?: "tanbur",
            komaViewMode = KomaViewMode.entries.find { it.id == rawMode } ?: KomaViewMode.COMMON,
            sampleSetupDismissed = prefs[Keys.SAMPLE_SETUP_DISMISSED] ?: false
        )
    }

    suspend fun setReferenceA4Hz(hz: Double) {
        context.settingsDataStore.edit { it[Keys.REFERENCE_A4_HZ] = hz.coerceIn(415.0, 466.0) }
    }

    suspend fun setAhenkId(id: String) {
        context.settingsDataStore.edit { it[Keys.SELECTED_AHENK_ID] = id }
    }

    suspend fun setMasterVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAttackScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.ATTACK_SCALE] = scale.coerceIn(0.25f, 3.0f) }
    }

    suspend fun setReleaseScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.RELEASE_SCALE] = scale.coerceIn(0.25f, 3.0f) }
    }

    suspend fun setWesternInstrument(id: String) {
        context.settingsDataStore.edit { it[Keys.WESTERN_INSTRUMENT] = id }
    }

    suspend fun setTurkishInstrument(id: String) {
        context.settingsDataStore.edit { it[Keys.TURKISH_INSTRUMENT] = id }
    }

    suspend fun setKomaViewMode(mode: KomaViewMode) {
        context.settingsDataStore.edit { it[Keys.KOMA_VIEW_MODE] = mode.id }
    }

    suspend fun setSampleSetupDismissed(dismissed: Boolean) {
        context.settingsDataStore.edit { it[Keys.SAMPLE_SETUP_DISMISSED] = dismissed }
    }
}
