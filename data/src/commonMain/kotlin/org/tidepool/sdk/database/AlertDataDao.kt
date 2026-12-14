package org.tidepool.sdk.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.tidepool.sdk.database.entity.data.AlertDataEntity

@Dao
interface AlertDataDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(data: AlertDataEntity)

    @Delete
    suspend fun delete(data: AlertDataEntity)

    @Delete
    suspend fun delete(data: List<AlertDataEntity>)

    @Query("SELECT * FROM alert_data WHERE id = :id")
    suspend fun getById(id: String): AlertDataEntity?

    @Query("SELECT * FROM alert_data")
    suspend fun getAll(): List<AlertDataEntity>

    @Query("SELECT * FROM alert_data ORDER BY time ASC, rowid ASC LIMIT :limit")
    suspend fun getAll(limit: Int): List<AlertDataEntity>

    @Query("DELETE FROM alert_data")
    suspend fun deleteAll()
}
