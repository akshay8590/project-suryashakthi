package com.example.suryashakti.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.suryashakti.data.EnergyLog
import com.example.suryashakti.ui.theme.Yellow
import com.example.suryashakti.ui.theme.Black
import com.example.suryashakti.viewmodel.SolarViewModel
import java.text.SimpleDateFormat
import java.util.*

private const val PEAK_NOTIFICATION_CHANNEL_ID = "peak_suggestion_channel"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: SolarViewModel = viewModel()) {
    val logs by viewModel.allLogs.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showPeakSuggestionNotification(context)
        }
    }

    val latestLog = logs.firstOrNull()
    val thirtyDaysAgo = remember { System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L }
    val last30Logs = logs.filter { it.date >= thirtyDaysAgo }
    val independenceScore = latestLog?.let {
        viewModel.getIndependenceScore(it.generation, it.consumption)
    } ?: 0

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("SURYA-SHAKTI", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Black,
                    titleContentColor = Yellow
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Yellow,
                contentColor = Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Log")
            }
        },
        containerColor = Black
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IndependenceCircle(score = independenceScore)

            Spacer(modifier = Modifier.height(24.dp))

            PeakSuggestionCard(
                onNotifyClick = {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        showPeakSuggestionNotification(context)
                    } else {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InfoCard(label = "Today's Gen", value = "${latestLog?.generation ?: 0.0} kWh", modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(16.dp))
                InfoCard(label = "Total Savings", value = "₹${"%.2f".format(viewModel.calculateTotalSavings(logs))}", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(24.dp))

            Last30DayReportCard(logs = last30Logs, viewModel = viewModel)

            Spacer(modifier = Modifier.height(24.dp))

            Text("Recent Logs", color = Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))

            Column(modifier = Modifier.fillMaxWidth()) {
                logs.forEach { log ->
                    LogItem(log)
                }
            }
        }
    }

    if (showAddDialog) {
        AddLogDialog(
            viewModel = viewModel,
            onDismiss = { showAddDialog = false },
            onAdd = { gen, cons, batt, weather ->
                viewModel.addLog(gen, cons, batt, weather)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun IndependenceCircle(score: Int) {
    val animatedScore by animateFloatAsState(targetValue = score.toFloat() / 100f)

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
        Canvas(modifier = Modifier.size(200.dp)) {
            drawCircle(color = Color.DarkGray, style = Stroke(width = 20.dp.toPx()))
            drawArc(
                color = Yellow,
                startAngle = -90f,
                sweepAngle = 360 * animatedScore,
                useCenter = false,
                style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score%", color = Yellow, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Text("GREEN ENERGY", color = Yellow, fontSize = 12.sp)
        }
    }
}

@Composable
fun Last30DayReportCard(logs: List<EnergyLog>, viewModel: SolarViewModel) {
    val totalGeneration = logs.sumOf { it.generation }
    val totalConsumption = logs.sumOf { it.consumption }
    val netEnergy = totalGeneration - totalConsumption
    val avgIndependence = viewModel.getIndependenceScore(totalGeneration, totalConsumption)
    val totalExportedEnergy = viewModel.calculateExportedEnergy(logs)
    val totalGridImport = viewModel.calculateGridImport(logs)
    val daysLogged = logs.map { it.date / (24L * 60L * 60L * 1000L) }.distinct().size

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Last 30 Days", color = Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                ReportMetric("Generated", "${"%.1f".format(totalGeneration)} kWh", Modifier.weight(1f))
                ReportMetric("Consumed", "${"%.1f".format(totalConsumption)} kWh", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                ReportMetric("Net Energy", "${"%.1f".format(netEnergy)} kWh", Modifier.weight(1f))
                ReportMetric("Savings", "Rs ${"%.2f".format(viewModel.calculateTotalSavings(logs))}", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                ReportMetric("Avg Green", "$avgIndependence%", Modifier.weight(1f))
                ReportMetric("Days Logged", "$daysLogged / 30", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                ReportMetric("Export to Grid", "${"%.1f".format(totalExportedEnergy)} kWh", Modifier.weight(1f))
                ReportMetric("Grid Import", "${"%.1f".format(totalGridImport)} kWh", Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ReportMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Color.Gray, fontSize = 12.sp)
        Text(value, color = Yellow, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PeakSuggestionCard(onNotifyClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Yellow),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = Black)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "High Sun: Ideal time for heavy appliances (12 PM - 3 PM)",
                color = Black,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onNotifyClick) {
                Text("Notify", color = Black)
            }
        }
    }
}

@Composable
fun InfoCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, color = Color.Gray, fontSize = 14.sp)
            Text(value, color = Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LogItem(log: EnergyLog) {
    val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(sdf.format(Date(log.date)), color = Yellow, fontWeight = FontWeight.Bold)
                Text(log.weatherCondition, color = Color.Gray, fontSize = 12.sp)
            }
            Row {
                Column(horizontalAlignment = Alignment.End) {
                    Text("Gen: ${log.generation} kWh", color = Yellow)
                    Text("Cons: ${log.consumption} kWh", color = Color.Red)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLogDialog(
    viewModel: SolarViewModel,
    onDismiss: () -> Unit,
    onAdd: (Double, Double, Int, String) -> Unit,
) {
    var gen by remember { mutableStateOf("") }
    var cons by remember { mutableStateOf("") }
    var batt by remember { mutableStateOf("80") }
    var weather by remember { mutableStateOf("Sunny") }
    var weatherMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Entry", color = Yellow) },
        containerColor = Color(0xFF1A1A1A),
        text = {
            Column {
                OutlinedTextField(
                    value = gen,
                    onValueChange = { gen = it },
                    label = { Text("Generation (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Yellow,
                        focusedLabelColor = Yellow,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Yellow
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { gen = "${viewModel.simulateDailyGeneration(weather)}" }) {
                    Text("Simulate from Weather", color = Yellow)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = cons,
                    onValueChange = { cons = it },
                    label = { Text("Consumption (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Yellow,
                        focusedLabelColor = Yellow,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Yellow
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = batt,
                    onValueChange = { batt = it },
                    label = { Text("Battery Level (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Yellow,
                        focusedLabelColor = Yellow,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Yellow
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                ExposedDropdownMenuBox(
                    expanded = weatherMenuExpanded,
                    onExpandedChange = { weatherMenuExpanded = !weatherMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = weather,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Weather") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = weatherMenuExpanded) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Yellow,
                            focusedLabelColor = Yellow,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Yellow
                        ),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = weatherMenuExpanded,
                        onDismissRequest = { weatherMenuExpanded = false }
                    ) {
                        listOf("Sunny", "Cloudy", "Rainy").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    weather = option
                                    weatherMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAdd(
                    gen.toDoubleOrNull() ?: 0.0,
                    cons.toDoubleOrNull() ?: 0.0,
                    batt.toIntOrNull() ?: 80,
                    weather
                )
            }) {
                Text("SAVE", color = Yellow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Color.Gray)
            }
        }
    )
}

private fun showPeakSuggestionNotification(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            PEAK_NOTIFICATION_CHANNEL_ID,
            "Peak Suggestion",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    val notification = NotificationCompat.Builder(context, PEAK_NOTIFICATION_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Surya-Shakti Peak Suggestion")
        .setContentText("High Sun: Ideal time for heavy appliances (12 PM - 3 PM)")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .build()

    NotificationManagerCompat.from(context).notify(1001, notification)
}

