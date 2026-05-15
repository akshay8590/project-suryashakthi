package com.example.suryashakti.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EnergyDao {
    @Query("SELECT * FROM energy_logs ORDER BY date DESC")
    fun getAllLogs(): Flow<List<EnergyLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: EnergyLog)

    @Query("SELECT * FROM energy_logs WHERE date >= :startDate")
    fun getLogsFrom(startDate: Long): Flow<List<EnergyLog>>
}

