package com.pdm0126.smartair.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pdm0126.smartair.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Archivo donde DataStore guarda la sesión en el celular
private val Context.sessionDataStore by preferencesDataStore(name = "smartair_session")

class SessionManager(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore

    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
    }

    private val preferences = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val token: Flow<String?> = preferences.map { it[Keys.TOKEN] }

    val user: Flow<User?> = preferences.map { prefs ->
        val id = prefs[Keys.USER_ID]
        val name = prefs[Keys.USER_NAME]
        val email = prefs[Keys.USER_EMAIL]
        if (id != null && name != null && email != null) User(id, name, email) else null
    }

    suspend fun saveSession(token: String, user: User) {
        dataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.USER_NAME] = user.name
            prefs[Keys.USER_EMAIL] = user.email
        }
    }

    suspend fun clearSession() {
        dataStore.edit { it.clear() }
    }
}