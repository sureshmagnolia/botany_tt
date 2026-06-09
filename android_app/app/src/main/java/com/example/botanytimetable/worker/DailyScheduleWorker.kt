package com.example.botanytimetable.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.botanytimetable.data.AppPreferences
import com.example.botanytimetable.data.TimetableRepository
import com.example.botanytimetable.data.XmlParser

class DailyScheduleWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        if (!prefs.isAlarmEnabled || prefs.selectedTeacherName.isNullOrEmpty()) {
            return Result.success()
        }

        val repo = TimetableRepository()
        val xml = repo.fetchTimetableXml() ?: return Result.retry()

        val parser = XmlParser()
        val entries = parser.parse(xml)

        val teacherEntries = entries.filter { it.teacherName == prefs.selectedTeacherName }
        
        val scheduler = AlarmScheduler(applicationContext)
        scheduler.scheduleAlarms(teacherEntries, prefs.alarmAdvanceMinutes)

        return Result.success()
    }
}
