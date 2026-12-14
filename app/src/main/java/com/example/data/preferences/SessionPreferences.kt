package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_fertilizer_prefs")

class SessionPreferences(private val context: Context) {
  companion object {
    private val KEY_ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
    private val KEY_DEFAULT_TRIAL_DAYS = intPreferencesKey("default_trial_days")
  }

  val activeUserId: Flow<String?> = context.dataStore.data.map { it[KEY_ACTIVE_USER_ID] }
  val defaultTrialDays: Flow<Int> = context.dataStore.data.map { it[KEY_DEFAULT_TRIAL_DAYS] ?: 15 }

  suspend fun setActiveUserId(userId: String?) {
    context.dataStore.edit { prefs ->
      if (userId == null) {
        prefs.remove(KEY_ACTIVE_USER_ID)
      } else {
        prefs[KEY_ACTIVE_USER_ID] = userId
      }
    }
  }

  suspend fun setDefaultTrialDays(days: Int) {
    context.dataStore.edit { prefs ->
      prefs[KEY_DEFAULT_TRIAL_DAYS] = days
    }
  }
}
