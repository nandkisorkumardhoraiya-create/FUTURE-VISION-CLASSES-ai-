package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.studentDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "future_vision_student_prefs"
)

class StudentPreferences(private val context: Context) {

    private object Keys {
        val STUDENT_NAME = stringPreferencesKey("student_name")
    }

    val studentNameFlow: Flow<String?> = context.studentDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            prefs[Keys.STUDENT_NAME]?.takeIf { it.isNotBlank() }
        }

    suspend fun saveStudentName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            context.studentDataStore.edit { prefs ->
                prefs[Keys.STUDENT_NAME] = trimmed
            }
        }
    }

    suspend fun clearStudentName() {
        context.studentDataStore.edit { prefs ->
            prefs.remove(Keys.STUDENT_NAME)
        }
    }
}
