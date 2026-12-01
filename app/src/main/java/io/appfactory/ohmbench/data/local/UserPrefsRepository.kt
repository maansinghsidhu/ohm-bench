package io.appfactory.ohmbench.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore by preferencesDataStore(name = "ohmbench_user_prefs")

enum class ThemeMode(
    val label: String,
) {
    SYSTEM("System"),
    DARK("Solder-Mask Dark"),
    LIGHT("Vellum Light"),
}

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val lastDecodedResistor: String = "10 kΩ ±5%",
    val lastDecodedBands: String = "Brown • Black • Orange • Gold",
)

class UserPrefsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.applicationContext.userPrefsDataStore)

    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val onboardingDismissedKey = booleanPreferencesKey("onboarding_dismissed")
    private val lastResistorKey = stringPreferencesKey("last_decoded_resistor")
    private val lastBandsKey = stringPreferencesKey("last_decoded_bands")

    val prefs: Flow<UserPrefs> =
        dataStore.data.map { p ->
            val mode =
                runCatching { ThemeMode.valueOf(p[themeModeKey] ?: ThemeMode.SYSTEM.name) }
                    .getOrDefault(ThemeMode.SYSTEM)
            UserPrefs(
                themeMode = mode,
                dynamicColor = p[dynamicColorKey] ?: false,
                onboardingDismissed = p[onboardingDismissedKey] ?: false,
                lastDecodedResistor = p[lastResistorKey] ?: "10 kΩ ±5%",
                lastDecodedBands = p[lastBandsKey] ?: "Brown • Black • Orange • Gold",
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun dismissOnboarding() {
        dataStore.edit { it[onboardingDismissedKey] = true }
    }

    suspend fun saveLastDecodedResistor(
        reading: String,
        bandsLabel: String,
    ) {
        dataStore.edit {
            it[lastResistorKey] = reading
            it[lastBandsKey] = bandsLabel
        }
    }
}
