package com.example.botanytimetable.ui.main

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.NavKey
import com.example.botanytimetable.ui.TimetableViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// Color Palette matching HTML
val TealPrimary = Color(0xFF00796b)
val TealLight = Color(0xFFb2dfdb)
val TealBg = Color(0xFFe0f2f1)
val PurpleAccent = Color(0xFF7b1fa2)
val HighlightHourBg = Color(0xFF004d40)

fun getDayName(dayInt: Int): String {
    return when(dayInt) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        else -> "Day $dayInt"
    }
}

fun getCurrentAppDay(): Int {
    val cal = Calendar.getInstance()
    val day = cal.get(Calendar.DAY_OF_WEEK)
    return if (day == Calendar.SUNDAY || day == Calendar.SATURDAY) -1 else day - 1
}

fun getCurrentPeriodLabel(): String? {
    val cal = Calendar.getInstance()
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    val time = h * 60 + m
    
    return when {
        time in (9 * 60 + 30)..(10 * 60 + 30) -> "P1"
        time in (10 * 60 + 30)..(11 * 60 + 30) -> "P2"
        time in (11 * 60 + 30)..(12 * 60 + 30) -> "P3"
        time in (13 * 60 + 30)..(14 * 60 + 30) -> "P4"
        time in (14 * 60 + 30)..(15 * 60 + 30) -> "P5"
        time in (15 * 60 + 30)..(16 * 60 + 30) -> "P6"
        else -> null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: TimetableViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(context.applicationContext as Application)
    )

    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val selectedTeacher by viewModel.selectedTeacher.collectAsStateWithLifecycle()
    val isAlarmEnabled by viewModel.isAlarmEnabled.collectAsStateWithLifecycle()
    val alarmAdvance by viewModel.alarmAdvanceMinutes.collectAsStateWithLifecycle()
    val scheduleEntries by viewModel.scheduleEntries.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    var expanded by remember { mutableStateOf(false) }
    
    var currentDay by remember { mutableIntStateOf(getCurrentAppDay()) }
    var currentPeriod by remember { mutableStateOf(getCurrentPeriodLabel()) }
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentDay = getCurrentAppDay()
                currentPeriod = getCurrentPeriodLabel()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Auto-scroll logic
    LaunchedEffect(scheduleEntries, selectedTeacher, currentDay, currentPeriod) {
        if (scheduleEntries.isNotEmpty() && selectedTeacher.isNotEmpty()) {
            val myClasses = scheduleEntries.filter { it.teacherName == selectedTeacher }.sortedWith(compareBy({ it.day }, { it.periodLabel }))
            if (myClasses.isNotEmpty()) {
                val grouped = myClasses.groupBy { it.day }
                var index = 1 // 0 is Settings Card
                var targetIndex = -1
                
                grouped.forEach { (dayInt, entries) ->
                    if (dayInt == currentDay && targetIndex == -1) {
                        val pIndex = entries.indexOfFirst { it.periodLabel == currentPeriod }
                        if (pIndex != -1) {
                            targetIndex = index + 1 + pIndex // Scroll to specific period
                        } else {
                            targetIndex = index // Scroll to day header
                        }
                    }
                    index += 1 + entries.size
                }
                
                if (targetIndex != -1) {
                    delay(300) // Small delay to let Compose render the list items first
                    listState.animateScrollToItem(targetIndex)
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFFFAFAFA))) {
        // App Bar
        Surface(color = TealPrimary, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Botany Timetable", 
                color = Color.White, 
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            item {
                // Settings Card
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Staff Settings", style = MaterialTheme.typography.titleMedium, color = TealPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))

                        // Teacher Selection Dropdown
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = if (selectedTeacher.isEmpty()) "Select your name" else selectedTeacher,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Staff Name") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TealPrimary,
                                    focusedLabelColor = TealPrimary
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                teachers.forEach { teacherName ->
                                    DropdownMenuItem(
                                        text = { Text(teacherName) },
                                        onClick = {
                                            viewModel.selectTeacher(teacherName)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Alarm Settings
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable Class Alarms", modifier = Modifier.weight(1f))
                            Switch(
                                checked = isAlarmEnabled,
                                onCheckedChange = { viewModel.setAlarmEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = PurpleAccent, checkedTrackColor = TealLight)
                            )
                        }
                        
                        if (isAlarmEnabled) {
                            Spacer(Modifier.height(8.dp))
                            Text("Alert me $alarmAdvance minutes before class", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = alarmAdvance.toFloat(),
                                onValueChange = { viewModel.setAlarmAdvance(it.toInt()) },
                                valueRange = 1f..30f,
                                steps = 28,
                                colors = SliderDefaults.colors(thumbColor = PurpleAccent, activeTrackColor = PurpleAccent)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                
                Text("Your Timetable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TealPrimary)
                Spacer(Modifier.height(8.dp))
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PurpleAccent)
                    }
                }
            } else if (selectedTeacher.isNotEmpty()) {
                val myClasses = scheduleEntries.filter { it.teacherName == selectedTeacher }.sortedWith(compareBy({ it.day }, { it.periodLabel }))
                if (myClasses.isEmpty()) {
                    item {
                        Text("No classes found for $selectedTeacher.", modifier = Modifier.padding(16.dp), color = Color.Gray)
                    }
                } else {
                    // Group classes by day
                    val grouped = myClasses.groupBy { it.day }
                    
                    grouped.forEach { (dayInt, entries) ->
                        val isToday = dayInt == currentDay
                        
                        item {
                            Spacer(Modifier.height(16.dp))
                            // Day Ribbon
                            Surface(
                                color = if (isToday) PurpleAccent else TealPrimary, 
                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    (if (isToday) getDayName(dayInt).uppercase() + " (TODAY)" else getDayName(dayInt).uppercase()),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        
                        items(entries) { entry ->
                            val isCurrentPeriod = isToday && entry.periodLabel == currentPeriod
                            
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isCurrentPeriod) TealLight else Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrentPeriod) 6.dp else 2.dp),
                                shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp, topStart = 0.dp, topEnd = 0.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Period Badge
                                    Surface(
                                        color = if (isCurrentPeriod) HighlightHourBg else TealBg,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.padding(end = 16.dp)
                                    ) {
                                        Text(
                                            entry.periodLabel,
                                            color = if (isCurrentPeriod) Color.White else TealPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                    
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.className, fontWeight = FontWeight.Bold, color = if (isCurrentPeriod) HighlightHourBg else Color.DarkGray)
                                        Text("Room: ${entry.room}", style = MaterialTheme.typography.bodyMedium, color = if (isCurrentPeriod) HighlightHourBg else Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
