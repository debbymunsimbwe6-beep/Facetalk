package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ArMaskId

@Database(
    entities = [ContactEntity::class, CallLogEntity::class, MaskPresetEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FaceTalkDatabase : RoomDatabase() {
    abstract fun faceTalkDao(): FaceTalkDao

    companion object {
        @Volatile
        private var INSTANCE: FaceTalkDatabase? = null

        fun getInstance(context: Context): FaceTalkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FaceTalkDatabase::class.java,
                    "facetalk.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: FaceTalkDao) {
            if (dao.contactCount() > 0) return
            val mayaId = dao.insertContact(
                ContactEntity(
                    name = "Maya Chen",
                    handle = "@maya.c",
                    statusText = "Testing Kitsune mask",
                    avatarKey = "maya",
                    isOnline = true,
                    isFavorite = true,
                    preferredMaskId = ArMaskId.KITSUNE_FOX.name,
                )
            )
            val leoId = dao.insertContact(
                ContactEntity(
                    name = "Leo Rivera",
                    handle = "@leoriv",
                    statusText = "Ready for a quick catch-up",
                    avatarKey = "leo",
                    isOnline = true,
                    isFavorite = true,
                    preferredMaskId = ArMaskId.CYBER_VISOR.name,
                )
            )
            val sofiaId = dao.insertContact(
                ContactEntity(
                    name = "Sofia Patel",
                    handle = "@sofiap",
                    statusText = "Away · back in 15m",
                    avatarKey = "sofia",
                    isOnline = false,
                    isFavorite = false,
                    preferredMaskId = ArMaskId.ROYAL_CROWN.name,
                )
            )

            val now = System.currentTimeMillis()
            dao.insertCallLogs(
                listOf(
                    CallLogEntity(
                        contactId = mayaId,
                        contactName = "Maya Chen",
                        avatarKey = "maya",
                        maskId = ArMaskId.KITSUNE_FOX.name,
                        durationSeconds = 412,
                        timestampMs = now - 2_400_000L,
                        isVideo = true,
                    ),
                    CallLogEntity(
                        contactId = leoId,
                        contactName = "Leo Rivera",
                        avatarKey = "leo",
                        maskId = ArMaskId.CYBER_VISOR.name,
                        durationSeconds = 185,
                        timestampMs = now - 14_400_000L,
                        isVideo = true,
                    ),
                    CallLogEntity(
                        contactId = sofiaId,
                        contactName = "Sofia Patel",
                        avatarKey = "sofia",
                        maskId = ArMaskId.NEON_BUNNY.name,
                        durationSeconds = 640,
                        timestampMs = now - 86_400_000L,
                        isVideo = true,
                    ),
                )
            )

            dao.insertMaskPresets(
                ArMaskId.entries.map { mask ->
                    MaskPresetEntity(
                        maskId = mask.name,
                        isFavorite = mask == ArMaskId.CYBER_VISOR || mask == ArMaskId.KITSUNE_FOX || mask == ArMaskId.DRAGON_HORNS,
                        useCount = when (mask) {
                            ArMaskId.CYBER_VISOR -> 12
                            ArMaskId.KITSUNE_FOX -> 9
                            ArMaskId.DRAGON_HORNS -> 5
                            ArMaskId.ROYAL_CROWN -> 4
                            else -> 0
                        },
                        intensity = 1f,
                        tintId = "default",
                    )
                }
            )
        }
    }
}
