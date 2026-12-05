package io.appfactory.ohmbench.data.local

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPrefsDataStore by preferencesDataStore(
    name = "ohmbench_user_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Solder-Mask Dark"),
    LIGHT("Vellum Light"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                DARK -> R.string.theme_dark
                LIGHT -> R.string.theme_light
            }
}

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val lastDecodedResistor: String = "10 kΩ ±5%",
    val lastDecodedBands: String = "Brown • Black • Orange • Gold",
    val hapticsEnabled: Boolean = true,
    val defaultBandCount: BandCount = BandCount.FOUR,
    val defaultESeries: ESeries = ESeries.E24,
)

class UserPrefsRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.userPrefsDataStore)

    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val onboardingDismissedKey = booleanPreferencesKey("onboarding_dismissed")
    private val lastResistorKey = stringPreferencesKey("last_decoded_resistor")
    private val lastBandsKey = stringPreferencesKey("last_decoded_bands")
    private val hapticsEnabledKey = booleanPreferencesKey("haptics_enabled")
    private val defaultBandCountKey = stringPreferencesKey("default_band_count")
    private val defaultESeriesKey = stringPreferencesKey("default_e_series")

    val prefs: Flow<UserPrefs> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }.map { p ->
                val mode =
                    runCatching { ThemeMode.valueOf(p[themeModeKey] ?: ThemeMode.SYSTEM.name) }
                        .getOrDefault(ThemeMode.SYSTEM)
                val bandCount =
                    runCatching { BandCount.valueOf(p[defaultBandCountKey] ?: BandCount.FOUR.name) }
                        .getOrDefault(BandCount.FOUR)
                val eSeries =
                    runCatching { ESeries.valueOf(p[defaultESeriesKey] ?: ESeries.E24.name) }
                        .getOrDefault(ESeries.E24)
                UserPrefs(
                    themeMode = mode,
                    dynamicColor = p[dynamicColorKey] ?: false,
                    onboardingDismissed = p[onboardingDismissedKey] ?: false,
                    lastDecodedResistor = p[lastResistorKey] ?: "10 kΩ ±5%",
                    lastDecodedBands = p[lastBandsKey] ?: "Brown • Black • Orange • Gold",
                    hapticsEnabled = p[hapticsEnabledKey] ?: true,
                    defaultBandCount = bandCount,
                    defaultESeries = eSeries,
                )
            }

    suspend fun snapshot(): UserPrefs = prefs.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[hapticsEnabledKey] = enabled }
    }

    suspend fun setDefaultBandCount(bandCount: BandCount) {
        dataStore.edit { it[defaultBandCountKey] = bandCount.name }
    }

    suspend fun setDefaultESeries(series: ESeries) {
        dataStore.edit { it[defaultESeriesKey] = series.name }
    }

    suspend fun dismissOnboarding() {
        dataStore.edit { it[onboardingDismissedKey] = true }
    }

    suspend fun saveLastDecodedResistor(reading: String, bandsLabel: String) {
        dataStore.edit {
            it[lastResistorKey] = reading
            it[lastBandsKey] = bandsLabel
        }
    }

    suspend fun applyCloudPrefs(
        themeMode: ThemeMode,
        dynamicColor: Boolean,
        hapticsEnabled: Boolean,
        defaultBandCount: BandCount,
        defaultESeries: ESeries,
    ) {
        dataStore.edit {
            it[themeModeKey] = themeMode.name
            it[dynamicColorKey] = dynamicColor
            it[hapticsEnabledKey] = hapticsEnabled
            it[defaultBandCountKey] = defaultBandCount.name
            it[defaultESeriesKey] = defaultESeries.name
        }
    }
}
