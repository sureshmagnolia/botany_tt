package com.example.botanytimetable.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("BotanyTimetablePrefs", Context.MODE_PRIVATE)

    var selectedTeacherName: String?
        get() = prefs.getString("selectedTeacherName", null)
        set(value) = prefs.edit().putString("selectedTeacherName", value).apply()

    // Alarm timing in minutes before the class starts (e.g. 5, 10, 15)
    var alarmAdvanceMinutes: Int
        get() = prefs.getInt("alarmAdvanceMinutes", 5)
        set(value) = prefs.edit().putInt("alarmAdvanceMinutes", value).apply()
        
    var isAlarmEnabled: Boolean
        get() = prefs.getBoolean("isAlarmEnabled", false)
        set(value) = prefs.edit().putBoolean("isAlarmEnabled", value).apply()
}
