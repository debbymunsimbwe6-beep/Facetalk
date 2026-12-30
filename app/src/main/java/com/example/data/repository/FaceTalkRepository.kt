package com.example.data.repository

import com.example.data.local.CallLogEntity
import com.example.data.local.ContactEntity
import com.example.data.local.FaceTalkDao
import com.example.data.local.FaceTalkDatabase
import com.example.data.local.MaskPresetEntity
import com.example.data.model.ArMaskId
import kotlinx.coroutines.flow.Flow

class FaceTalkRepository(private val dao: FaceTalkDao) {
    val contacts: Flow<List<ContactEntity>> = dao.observeContacts()
    val callLogs: Flow<List<CallLogEntity>> = dao.observeCallLogs()
    val maskPresets: Flow<List<MaskPresetEntity>> = dao.observeMaskPresets()

    suspend fun ensureSeeded() {
        FaceTalkDatabase.seedIfEmpty(dao)
    }

    suspend fun getContactById(id: Long): ContactEntity? = dao.getContactById(id)

    suspend fun addContact(name: String, handle: String, maskId: ArMaskId): Long {
        val cleanName = name.trim()
        val cleanHandle = handle.trim().ifEmpty {
            "@" + cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").take(12)
        }.let { if (it.startsWith("@")) it else "@$it" }
        return dao.insertContact(
            ContactEntity(
                name = cleanName,
                handle = cleanHandle,
                statusText = "Available on FaceTalk",
                avatarKey = "initials",
                isOnline = true,
                isFavorite = false,
                preferredMaskId = maskId.name,
            )
        )
    }

    suspend fun setContactFavorite(id: Long, favorite: Boolean) {
        dao.setContactFavorite(id, favorite)
    }

    suspend fun deleteContact(id: Long) {
        dao.deleteContact(id)
    }

    suspend fun recordCall(
        contact: ContactEntity,
        maskId: ArMaskId,
        durationSeconds: Int,
        isVideo: Boolean,
    ) {
        dao.insertCallLog(
            CallLogEntity(
                contactId = contact.id,
                contactName = contact.name,
                avatarKey = contact.avatarKey,
                maskId = maskId.name,
                durationSeconds = durationSeconds.coerceAtLeast(1),
                timestampMs = System.currentTimeMillis(),
                isVideo = isVideo,
            )
        )
    }

    suspend fun deleteCallLog(id: Long) = dao.deleteCallLog(id)

    suspend fun clearCallLogs() = dao.clearCallLogs()

    suspend fun upsertMaskPreset(preset: MaskPresetEntity) = dao.upsertMaskPreset(preset)
}
