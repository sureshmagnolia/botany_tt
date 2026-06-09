package com.example.botanytimetable.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.botanytimetable.data.ScheduleEntry
import java.util.Calendar

class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAlarms(entries: List<ScheduleEntry>, advanceMinutes: Int) {
        cancelAllAlarms()
        
        val today = Calendar.getInstance()
        val currentDayOfWeek = today.get(Calendar.DAY_OF_WEEK)
        // Convert to app day format: Mon=1, Tue=2, Wed=3, Thu=4, Fri=5
        val appDay = if (currentDayOfWeek == Calendar.SUNDAY || currentDayOfWeek == Calendar.SATURDAY) -1 else currentDayOfWeek - 1
        
        val todaysClasses = entries.filter { it.day == appDay }
        
        for ((index, entry) in todaysClasses.withIndex()) {
            val periodStart = getPeriodStartTime(entry.periodLabel) ?: continue
            
            val classTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, periodStart.first)
                set(Calendar.MINUTE, periodStart.second)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            // Subtract advance minutes
            classTime.add(Calendar.MINUTE, -advanceMinutes)
            
            if (classTime.timeInMillis > System.currentTimeMillis()) {
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("EXTRA_CLASS_NAME", entry.className)
                    putExtra("EXTRA_SUBJECT", entry.subject)
                    putExtra("EXTRA_ROOM", entry.room)
                    putExtra("EXTRA_PERIOD", entry.periodLabel)
                }
                
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    index, // unique request code
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                
                // Use exact alarm for time-sensitive class notifications
                try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                classTime.timeInMillis,
                                pendingIntent
                            )
                        }
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            classTime.timeInMillis,
                            pendingIntent
                        )
                    }
                } catch (e: SecurityException) {
                    // Fallback to inexact if permission denied
                    alarmManager.set(AlarmManager.RTC_WAKEUP, classTime.timeInMillis, pendingIntent)
                }
            }
        }
    }

    private fun cancelAllAlarms() {
        // In a real app we'd keep track of intent IDs and cancel them, 
        // but for simplicity we assume max 10 periods a day
        for (i in 0..10) {
            val intent = Intent(context, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, i, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    private fun getPeriodStartTime(periodLabel: String): Pair<Int, Int>? {
        return when (periodLabel) {
            "P1" -> Pair(9, 30)
            "P2" -> Pair(10, 30)
            "P3" -> Pair(11, 30)
            "P4" -> Pair(13, 30)
            "P5" -> Pair(14, 30)
            "P6" -> Pair(15, 30)
            else -> null
        }
    }
}
