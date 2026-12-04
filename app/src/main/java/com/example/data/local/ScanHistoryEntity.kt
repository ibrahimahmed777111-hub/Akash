package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val docType: String,
    val title: String,
    val fieldsJson: String,
    val rawSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)
