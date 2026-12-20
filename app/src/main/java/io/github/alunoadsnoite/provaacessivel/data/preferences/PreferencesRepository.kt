package io.github.alunoadsnoite.provaacessivel.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppPreferences(
    val remindersEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    val cardTextScale: Float = 1.0f
)

/** DataStore é o dono único das preferências (C7). Nada disso mora no Room. */
interface PreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setRemindersEnabled(enabled: Boolean)
    suspend fun setOnboardingDone(done: Boolean)
    suspend fun setCardTextScale(scale: Float)

    /** Apaga todas as preferências (só na ação explícita de apagar dados). */
    suspend fun clearAll()
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferences")

class DataStorePreferencesRepository(context: Context) : PreferencesRepository {

    private val store = context.applicationContext.dataStore

    override val preferences: Flow<AppPreferences> = store.data.map { prefs ->
        AppPreferences(
            remindersEnabled = prefs[KEY_REMINDERS] ?: true,
            onboardingDone = prefs[KEY_ONBOARDING] ?: false,
            cardTextScale = prefs[KEY_CARD_SCALE] ?: 1.0f
        )
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        store.edit { it[KEY_REMINDERS] = enabled }
    }

    override suspend fun setOnboardingDone(done: Boolean) {
        store.edit { it[KEY_ONBOARDING] = done }
    }

    override suspend fun setCardTextScale(scale: Float) {
        store.edit { it[KEY_CARD_SCALE] = scale.coerceIn(0.8f, 1.8f) }
    }

    override suspend fun clearAll() {
        store.edit { it.clear() }
    }

    private companion object {
        val KEY_REMINDERS = booleanPreferencesKey("reminders_enabled")
        val KEY_ONBOARDING = booleanPreferencesKey("onboarding_done")
        val KEY_CARD_SCALE = floatPreferencesKey("card_text_scale")
    }
}
