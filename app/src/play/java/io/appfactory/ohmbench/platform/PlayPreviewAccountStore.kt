package io.appfactory.ohmbench.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.playPreviewAccountDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_preview_account",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal class PlayPreviewAccountStore(context: Context) {
    private val dataStore = context.applicationContext.playPreviewAccountDataStore
    private val uidKey = stringPreferencesKey("preview_uid")
    private val nameKey = stringPreferencesKey("preview_name")
    private val emailKey = stringPreferencesKey("preview_email")
    private val providerKey = stringPreferencesKey("preview_provider")
    private val lastSignInKey = longPreferencesKey("preview_last_sign_in_ms")

    suspend fun readSavedAccount(): AccountState.SignedIn? = try {
        val prefs = dataStore.data.first()
        val uid = prefs[uidKey]
        if (uid.isNullOrBlank()) {
            null
        } else {
            val provider =
                runCatching { AuthProvider.valueOf(prefs[providerKey] ?: AuthProvider.LOCAL_PREVIEW.name) }
                    .getOrDefault(AuthProvider.LOCAL_PREVIEW)
            AccountState.SignedIn(
                uid = uid,
                displayName = prefs[nameKey].orEmpty().ifBlank { "OhmBench Preview" },
                email = prefs[emailKey].orEmpty(),
                provider = provider,
                isPreviewSession = true,
            )
        }
    } catch (_: IOException) {
        null
    } catch (_: SQLiteException) {
        null
    }

    suspend fun saveSession(
        displayName: String,
        email: String,
        provider: AuthProvider,
        timestampMs: Long,
    ): AccountState.SignedIn {
        val uid = "preview-${email.lowercase().hashCode().toUInt()}"
        dataStore.edit { prefs ->
            prefs[uidKey] = uid
            prefs[nameKey] = displayName
            prefs[emailKey] = email
            prefs[providerKey] = provider.name
            prefs[lastSignInKey] = timestampMs
        }
        return AccountState.SignedIn(
            uid = uid,
            displayName = displayName,
            email = email,
            provider = provider,
            isPreviewSession = true,
        )
    }

    suspend fun touchLastSignIn(timestampMs: Long) {
        dataStore.edit { prefs ->
            prefs[lastSignInKey] = timestampMs
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}
