package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FaceTalkDao {
    @Query("SELECT * FROM contacts ORDER BY isFavorite DESC, isOnline DESC, name ASC")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: Long): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<ContactEntity>)

    @Query("UPDATE contacts SET isFavorite = :favorite WHERE id = :id")
    suspend fun setContactFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteContact(id: Long)

    @Query("SELECT * FROM call_logs ORDER BY timestampMs DESC")
    fun observeCallLogs(): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(log: CallLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLogs(logs: List<CallLogEntity>)

    @Query("DELETE FROM call_logs WHERE id = :id")
    suspend fun deleteCallLog(id: Long)

    @Query("DELETE FROM call_logs")
    suspend fun clearCallLogs()

    @Query("SELECT * FROM mask_presets")
    fun observeMaskPresets(): Flow<List<MaskPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaskPreset(preset: MaskPresetEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMaskPresets(presets: List<MaskPresetEntity>)

    @Query("SELECT COUNT(*) FROM contacts")
    suspend fun contactCount(): Int
}
