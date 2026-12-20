package com.shotlab.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShotDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(shot: ShotEntity): Long

    @Query("SELECT * FROM shots ORDER BY timestampMillis DESC")
    fun observeHistory(): Flow<List<ShotEntity>>

    @Query("SELECT * FROM shots ORDER BY averageForceN DESC, speedKmh DESC LIMIT 1")
    fun observeTopRecord(): Flow<ShotEntity?>

    @Query("DELETE FROM shots WHERE id = :shotId")
    suspend fun deleteById(shotId: Long)
}
