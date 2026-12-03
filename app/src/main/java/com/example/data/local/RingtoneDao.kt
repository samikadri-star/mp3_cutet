package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RingtoneDao {
    @Query("SELECT * FROM recent_audio ORDER BY lastOpenedAt DESC LIMIT 20")
    fun observeRecentAudio(): Flow<List<RecentAudioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentAudio(item: RecentAudioEntity)

    @Query("DELETE FROM recent_audio WHERE uriString = :uriString")
    suspend fun deleteRecentAudio(uriString: String)

    @Query("SELECT * FROM saved_ringtones ORDER BY createdAt DESC")
    fun observeSavedRingtones(): Flow<List<SavedRingtoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedRingtone(item: SavedRingtoneEntity): Long

    @Query("DELETE FROM saved_ringtones WHERE id = :id")
    suspend fun deleteSavedRingtone(id: Long)
}
