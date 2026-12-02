package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentName: String,
    val queryText: String,
    val hasImage: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)
