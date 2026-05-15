package com.example.suryashakti.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "energy_logs")
data class EnergyLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: Long, // Timestamp
    val generation: Double, // kWh
    val consumption: Double, // kWh
    val batteryLevel: Int = 0, // Percentage
    val weatherCondition: String = "Sunny"
)

