package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val handle: String,
    val statusText: String,
    val avatarKey: String, // "maya", "leo", "sofia", or "initials"
    val isOnline: Boolean,
    val isFavorite: Boolean,
    val preferredMaskId: String,
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val contactName: String,
    val avatarKey: String,
    val maskId: String,
    val durationSeconds: Int,
    val timestampMs: Long,
    val isVideo: Boolean = true,
)

@Entity(tableName = "mask_presets")
data class MaskPresetEntity(
    @PrimaryKey val maskId: String,
    val isFavorite: Boolean = false,
    val useCount: Int = 0,
    val intensity: Float = 1f,
    val tintId: String = "default",
)
