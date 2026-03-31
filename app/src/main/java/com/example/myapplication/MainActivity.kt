package com.example.myapplication

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HealthTrackerApp()
                }
            }
        }
    }
}

data class WaterRecord(val time: String, val amount: Double)

data class HealthEntryApp(
    val date: String,
    val sleepHours: Double,
    val waterRecords: List<WaterRecord> = emptyList()
) {
    val totalWater: Double get() = waterRecords.sumOf { it.amount }
}

object PersistenceManager {
    private const val PREFS_NAME = "health_prefs"
    private const val KEY_ENTRIES = "entries_list"

    fun saveEntries(context: Context, entries: List<HealthEntryApp>) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(entries)
        sharedPreferences.edit().putString(KEY_ENTRIES, json).apply()
    }

    fun loadEntries(context: Context): List<HealthEntryApp> {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = sharedPreferences.getString(KEY_ENTRIES, null) ?: return emptyList()
        val type = object : TypeToken<List<HealthEntryApp>>() {}.type
        return try {
            Gson().fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthTrackerApp() {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(PersistenceManager.loadEntries(context)) }
    
    var sleepHoursInput by remember { mutableStateOf("") }
    var sleepMinutesInput by remember { mutableStateOf("") }
    var waterAmountInput by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf(LocalTime.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var statsTab by remember { mutableIntStateOf(0) } // 0: Dodaj, 1: Analiza, 2: Historia

    LaunchedEffect(entries) {
        PersistenceManager.saveEntries(context, entries)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = statsTab == 0,
                    onClick = { statsTab = 0 },
                    icon = { Icon(Icons.Default.DateRange, null) },
                    label = { Text("Dodaj") }
                )
                NavigationBarItem(
                    selected = statsTab == 1,
                    onClick = { statsTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, null) },
                    label = { Text("Analiza") }
                )
                NavigationBarItem(
                    selected = statsTab == 2,
                    onClick = { statsTab = 2 },
                    icon = { Icon(Icons.Default.List, null) },
                    label = { Text("Historia") }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            when (statsTab) {
                0 -> DataEntryScreen(
                    selectedDate = selectedDate, 
                    onDateClick = { showDatePicker = true },
                    selectedTime = selectedTime, 
                    onTimeClick = { showTimePicker = true },
                    sleepHoursInput = sleepHoursInput,
                    onSleepHoursChange = { sleepHoursInput = it },
                    sleepMinutesInput = sleepMinutesInput,
                    onSleepMinutesChange = { sleepMinutesInput = it },
                    waterAmountInput = waterAmountInput, 
                    onWaterChange = { waterAmountInput = it },
                    entries = entries, 
                    onEntriesChange = { entries = it }
                )
                1 -> AnalysisScreen(entries)
                2 -> HistoryScreen(entries, onEntriesChange = { entries = it })
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= System.currentTimeMillis()
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(selectedTime.hour, selectedTime.minute, true)
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    showTimePicker = false
                }) { Text("OK") }
            }
        ) { TimePicker(state = timePickerState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataEntryScreen(
    selectedDate: LocalDate, onDateClick: () -> Unit,
    selectedTime: LocalTime, onTimeClick: () -> Unit,
    sleepHoursInput: String, onSleepHoursChange: (String) -> Unit,
    sleepMinutesInput: String, onSleepMinutesChange: (String) -> Unit,
    waterAmountInput: String, onWaterChange: (String) -> Unit,
    entries: List<HealthEntryApp>, onEntriesChange: (List<HealthEntryApp>) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Health Tracker", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            onValueChange = { },
            readOnly = true,
            label = { Text("Data") },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                IconButton(onClick = onDateClick) { Icon(Icons.Default.DateRange, "Kalendarz") }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Sekcja: Sen
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Sen (maks. 24h)", style = MaterialTheme.typography.titleMedium)
                val totalMins = (sleepHoursInput.toIntOrNull() ?: 0) * 60 + (sleepMinutesInput.toIntOrNull() ?: 0)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = sleepHoursInput,
                            onValueChange = { 
                                if (it.isEmpty() || ((it.toIntOrNull() ?: 0) <= 24)) {
                                    onSleepHoursChange(it)
                                }
                            },
                            label = { Text("h") },
                            modifier = Modifier.width(65.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Text(":", modifier = Modifier.padding(horizontal = 4.dp))
                        OutlinedTextField(
                            value = sleepMinutesInput,
                            onValueChange = {
                                if (it.isEmpty() || ((it.toIntOrNull() ?: 0) < 60)) {
                                    onSleepMinutesChange(it)
                                }
                            },
                            label = { Text("m") },
                            modifier = Modifier.width(65.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row {
                            Button(
                                onClick = { 
                                    val h = (sleepHoursInput.toIntOrNull() ?: 0) + 1
                                    if (h <= 24) onSleepHoursChange(h.toString())
                                },
                                modifier = Modifier.height(48.dp).padding(2.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("+1h", fontSize = 14.sp) }
                            Button(
                                onClick = { 
                                    val h = ((sleepHoursInput.toIntOrNull() ?: 0) - 1).coerceAtLeast(0)
                                    onSleepHoursChange(h.toString())
                                },
                                modifier = Modifier.height(48.dp).padding(2.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("-1h", fontSize = 14.sp) }
                        }
                        Row {
                            Button(
                                onClick = { 
                                    var current = (sleepHoursInput.toIntOrNull() ?: 0) * 60 + (sleepMinutesInput.toIntOrNull() ?: 0)
                                    current = (current + 5).coerceAtMost(1440)
                                    onSleepHoursChange((current / 60).toString())
                                    onSleepMinutesChange((current % 60).toString())
                                },
                                modifier = Modifier.height(48.dp).padding(2.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("+5m", fontSize = 14.sp) }
                            Button(
                                onClick = { 
                                    var current = (sleepHoursInput.toIntOrNull() ?: 0) * 60 + (sleepMinutesInput.toIntOrNull() ?: 0)
                                    current = (current - 5).coerceAtLeast(0)
                                    onSleepHoursChange((current / 60).toString())
                                    onSleepMinutesChange((current % 60).toString())
                                },
                                modifier = Modifier.height(48.dp).padding(2.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("-5m", fontSize = 14.sp) }
                        }
                    }
                }
                
                if (totalMins > 1440) {
                    Text("Przekroczono 24h!", color = Color.Red, style = MaterialTheme.typography.labelSmall)
                }

                Button(
                    onClick = {
                        val h = sleepHoursInput.toIntOrNull() ?: 0
                        val m = sleepMinutesInput.toIntOrNull() ?: 0
                        val sleepDecimal = (h * 60 + m) / 60.0
                        val dateStr = selectedDate.toString()
                        val existing = entries.find { it.date == dateStr }
                        onEntriesChange(if (existing != null) {
                            entries.map { if (it.date == dateStr) it.copy(sleepHours = sleepDecimal) else it }
                        } else {
                            entries + HealthEntryApp(dateStr, sleepHours = sleepDecimal)
                        })
                    },
                    enabled = totalMins <= 1440,
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Zapisz czas snu") }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Woda", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = waterAmountInput,
                        onValueChange = onWaterChange,
                        modifier = Modifier.weight(1f),
                        label = { Text("Ilość (L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { 
                        val current = waterAmountInput.toDoubleOrNull() ?: 0.0
                        onWaterChange((current + 0.25).toString())
                    }) { Text("+0.25") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = selectedTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Godzina") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = onTimeClick) { Icon(Icons.Default.DateRange, "Zegar") }
                    }
                )
                Button(
                    onClick = {
                        val amount = waterAmountInput.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            val timeStr = selectedTime.format(DateTimeFormatter.ofPattern("HH:mm"))
                            val newRecord = WaterRecord(timeStr, amount)
                            val dateStr = selectedDate.toString()
                            val existing = entries.find { it.date == dateStr }
                            onEntriesChange(if (existing != null) {
                                entries.map { 
                                    if (it.date == dateStr) it.copy(waterRecords = it.waterRecords + newRecord) 
                                    else it 
                                }
                            } else {
                                entries + HealthEntryApp(dateStr, 0.0, listOf(newRecord))
                            })
                            onWaterChange("")
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp)
                ) { Text("Dodaj wodę") }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Dzisiejsze podsumowanie:", style = MaterialTheme.typography.titleMedium)
        val todayStr = selectedDate.toString()
        entries.find { it.date == todayStr }?.let { entry ->
            Text("Sen: ${ (entry.sleepHours.toInt()) }h ${ ((entry.sleepHours % 1) * 60).toInt() }m")
            Text("Woda łącznie: ${entry.totalWater}L", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(entries: List<HealthEntryApp>) {
    var period by remember { mutableStateOf("Tydzień") }
    
    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Analiza danych", style = MaterialTheme.typography.headlineMedium)
        Row {
            FilterChip(selected = period == "Tydzień", onClick = { period = "Tydzień" }, label = { Text("Tydzień") })
            Spacer(modifier = Modifier.width(8.dp))
            FilterChip(selected = period == "Miesiąc", onClick = { period = "Miesiąc" }, label = { Text("Miesiąc") })
        }

        val daysToFetch = if (period == "Tydzień") 7L else 30L
        val startDate = LocalDate.now().minusDays(daysToFetch - 1)
        
        val filteredEntries = entries.filter { 
            val date = try { LocalDate.parse(it.date) } catch(e: Exception) { null }
            date != null && !date.isBefore(startDate)
        }.sortedBy { it.date }

        val dateFormatter = DateTimeFormatter.ofPattern("dd.MM")
        val labels = filteredEntries.map { 
            val date = LocalDate.parse(it.date)
            date.format(dateFormatter)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Wykres Snu (h)", style = MaterialTheme.typography.titleMedium)
        SimpleBarChartWithAxes(filteredEntries.map { it.sleepHours }, labels, Color(0xFF9C27B0), 24f, "h")
        
        Spacer(modifier = Modifier.height(32.dp))
        Text("Wykres Wody (L)", style = MaterialTheme.typography.titleMedium)
        SimpleBarChartWithAxes(filteredEntries.map { it.totalWater }, labels, Color(0xFF2196F3), 5f, "L")
        
        Spacer(modifier = Modifier.height(32.dp))
        if (filteredEntries.isNotEmpty()) {
            val avgSleep = filteredEntries.map { it.sleepHours }.average()
            val avgWater = filteredEntries.map { it.totalWater }.average()
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Średnie z okresu:", style = MaterialTheme.typography.titleSmall)
                    val avgH = avgSleep.toInt()
                    val avgM = ((avgSleep % 1) * 60).toInt()
                    Text("Sen: ${avgH}h ${avgM}m")
                    Text("Woda: %.2f L".format(avgWater))
                }
            }
        }
    }
}

@Composable
fun SimpleBarChartWithAxes(data: List<Double>, labels: List<String>, barColor: Color, maxValue: Float, unit: String) {
    if (data.isEmpty()) {
        Box(modifier = Modifier.height(180.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Brak danych", color = Color.Gray)
        }
        return
    }

    Box(modifier = Modifier.padding(start = 40.dp, end = 8.dp, bottom = 40.dp)) {
        Canvas(modifier = Modifier.height(180.dp).fillMaxWidth()) {
            val canvasHeight = size.height
            val canvasWidth = size.width
            
            // Rysowanie osi Y i linii pomocniczych
            val gridLines = 4
            for (i in 0..gridLines) {
                val y = canvasHeight - (i * (canvasHeight / gridLines))
                val labelValue = (i * (maxValue / gridLines))
                
                drawLine(
                    color = Color.LightGray.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(canvasWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
                
                drawContext.canvas.nativeCanvas.drawText(
                    "%.1f%s".format(labelValue, unit),
                    -100f,
                    y + 10f,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.GRAY
                        textSize = 28f
                    }
                )
            }

            // Rysowanie słupków i dat na osi X
            val spacing = canvasWidth / (data.size + 1)
            data.forEachIndexed { index, value ->
                val barHeight = (value.toFloat() / maxValue).coerceAtMost(1f) * canvasHeight
                val x = (index + 0.5f) * spacing
                
                drawLine(
                    color = barColor,
                    start = Offset(x, canvasHeight),
                    end = Offset(x, canvasHeight - barHeight),
                    strokeWidth = (spacing * 0.5f).coerceAtLeast(4f)
                )
                
                // Podpis datą (dzień.miesiąc)
                if (labels.size > index) {
                    drawContext.canvas.nativeCanvas.save()
                    drawContext.canvas.nativeCanvas.rotate(-45f, x, canvasHeight + 40f)
                    drawContext.canvas.nativeCanvas.drawText(
                        labels[index],
                        x - 30f,
                        canvasHeight + 40f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.DKGRAY
                            textSize = 24f
                        }
                    )
                    drawContext.canvas.nativeCanvas.restore()
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(entries: List<HealthEntryApp>, onEntriesChange: (List<HealthEntryApp>) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Pełna Historia", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (entries.isEmpty()) {
            Text("Brak zapisanych danych.", color = Color.Gray)
        }

        entries.sortedByDescending { it.date }.forEach { entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(entry.date, style = MaterialTheme.typography.titleLarge)
                        IconButton(onClick = {
                            onEntriesChange(entries.filter { it.date != entry.date })
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Usuń", tint = Color.Red)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Sen: ${entry.sleepHours.toInt()}h ${((entry.sleepHours % 1) * 60).toInt()}m", style = MaterialTheme.typography.bodyLarge)
                    Text("Woda łącznie: ${entry.totalWater} L", style = MaterialTheme.typography.bodyLarge)
                    
                    if (entry.waterRecords.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Szczegóły wody:", style = MaterialTheme.typography.labelSmall)
                        entry.waterRecords.forEach { record ->
                            Text("- ${record.time}: ${record.amount} L", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        text = { content() }
    )
}
