package com.example.suryashakti.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.suryashakti.data.AppDatabase
import com.example.suryashakti.data.EnergyLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SolarViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).energyDao()

    val allLogs: StateFlow<List<EnergyLog>> = dao.getAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unitRate = 7.0 // Cost per kWh in local currency

    fun simulateDailyGeneration(weather: String, baseGeneration: Double = 10.0): Double {
        val simulatedGeneration = when (weather.lowercase()) {
            "sunny" -> baseGeneration
            "cloudy" -> baseGeneration * 0.65
            "rainy" -> baseGeneration * 0.35
            else -> baseGeneration * 0.8
        }
        return (simulatedGeneration * 10).toInt() / 10.0
    }

    fun addLog(generation: Double, consumption: Double, batteryLevel: Int, weather: String) {
        viewModelScope.launch {
            val log = EnergyLog(
                date = System.currentTimeMillis(),
                generation = generation,
                consumption = consumption,
                batteryLevel = batteryLevel,
                weatherCondition = weather
            )
            dao.insertLog(log)
        }
    }

    fun calculateTotalSavings(logs: List<EnergyLog>): Double {
        return logs.sumOf { (it.generation - it.consumption).coerceAtLeast(0.0) * unitRate }
    }

    fun calculateExportedEnergy(logs: List<EnergyLog>): Double {
        return logs.sumOf { (it.generation - it.consumption).coerceAtLeast(0.0) }
    }

    fun calculateGridImport(logs: List<EnergyLog>): Double {
        return logs.sumOf { (it.consumption - it.generation).coerceAtLeast(0.0) }
    }

    fun getIndependenceScore(generation: Double, consumption: Double): Int {
        if (consumption == 0.0) return 100
        val ratio = (generation / consumption) * 100
        return ratio.toInt().coerceIn(0, 100)
    }
}

