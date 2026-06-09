package com.example.botanytimetable.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.botanytimetable.data.AppPreferences
import com.example.botanytimetable.data.ScheduleEntry
import com.example.botanytimetable.data.TimetableRepository
import com.example.botanytimetable.data.XmlParser
import com.example.botanytimetable.worker.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TimetableViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = AppPreferences(application)
    private val repo = TimetableRepository()
    private val parser = XmlParser()

    private val _allEntries = MutableStateFlow<List<ScheduleEntry>>(emptyList())
    
    // Derived state
    val scheduleEntries: StateFlow<List<ScheduleEntry>> = _allEntries

    private val _teachers = MutableStateFlow<List<String>>(emptyList())
    val teachers: StateFlow<List<String>> = _teachers

    private val _selectedTeacher = MutableStateFlow(prefs.selectedTeacherName ?: "")
    val selectedTeacher: StateFlow<String> = _selectedTeacher
    
    private val _isAlarmEnabled = MutableStateFlow(prefs.isAlarmEnabled)
    val isAlarmEnabled: StateFlow<Boolean> = _isAlarmEnabled
    
    private val _alarmAdvanceMinutes = MutableStateFlow(prefs.alarmAdvanceMinutes)
    val alarmAdvanceMinutes: StateFlow<Int> = _alarmAdvanceMinutes

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        fetchData()
    }

    fun fetchData() {
        viewModelScope.launch {
            _isLoading.value = true
            val xml = repo.fetchTimetableXml()
            if (xml != null) {
                val entries = parser.parse(xml)
                _allEntries.value = entries
                _teachers.value = entries.map { it.teacherName }.distinct().sorted()
                
                updateAlarms()
            }
            _isLoading.value = false
        }
    }

    fun selectTeacher(name: String) {
        _selectedTeacher.value = name
        prefs.selectedTeacherName = name
        updateAlarms()
    }

    fun setAlarmEnabled(enabled: Boolean) {
        _isAlarmEnabled.value = enabled
        prefs.isAlarmEnabled = enabled
        updateAlarms()
    }

    fun setAlarmAdvance(minutes: Int) {
        _alarmAdvanceMinutes.value = minutes
        prefs.alarmAdvanceMinutes = minutes
        updateAlarms()
    }

    private fun updateAlarms() {
        val scheduler = AlarmScheduler(getApplication())
        if (_isAlarmEnabled.value && _selectedTeacher.value.isNotEmpty()) {
            val entries = _allEntries.value.filter { it.teacherName == _selectedTeacher.value }
            scheduler.scheduleAlarms(entries, _alarmAdvanceMinutes.value)
        } else {
            scheduler.scheduleAlarms(emptyList(), 0) // Cancels all
        }
    }
}
