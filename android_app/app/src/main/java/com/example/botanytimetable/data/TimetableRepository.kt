package com.example.botanytimetable.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class TimetableRepository {
    private val xmlUrl = "https://raw.githubusercontent.com/sureshmagnolia/botany_tt/main/ttdata.xml"

    suspend fun fetchTimetableXml(): String? = withContext(Dispatchers.IO) {
        try {
            val url = URL(xmlUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connect()

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
