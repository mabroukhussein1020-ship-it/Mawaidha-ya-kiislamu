package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val speaker: String,
    val category: String,
    val videoUri: String,
    val durationMs: Long = 0L,
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)
