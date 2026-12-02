package com.example.data.local

import kotlinx.coroutines.flow.Flow

class SearchHistoryRepository(private val dao: SearchHistoryDao) {

    val allHistory: Flow<List<SearchHistoryEntity>> = dao.getAllHistory()

    suspend fun logSearch(studentName: String, queryText: String, hasImage: Boolean = false) {
        val cleanName = studentName.trim().ifEmpty { "Student" }
        val cleanQuery = queryText.trim()
        if (cleanQuery.isNotEmpty()) {
            dao.insertEntry(
                SearchHistoryEntity(
                    studentName = cleanName,
                    queryText = cleanQuery,
                    hasImage = hasImage
                )
            )
        }
    }

    suspend fun deleteEntry(id: Int) {
        dao.deleteEntryById(id)
    }

    suspend fun clearAll() {
        dao.clearAllHistory()
    }
}
