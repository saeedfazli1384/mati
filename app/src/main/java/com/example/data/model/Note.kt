package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: String, // format: "yyyy-MM-dd"
    val personId: String? = null,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userId: String,
    val lastUpdated: Long = System.currentTimeMillis()
)
