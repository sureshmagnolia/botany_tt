package com.example.botanytimetable.data

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

data class ScheduleEntry(
    val day: Int,
    val periodLabel: String,
    val className: String,
    val subject: String,
    val room: String,
    val teacherName: String
)

class XmlParser {

    fun parse(xmlString: String): List<ScheduleEntry> {
        val entries = mutableListOf<ScheduleEntry>()
        try {
            val factory = DocumentBuilderFactory.newInstance()
            // Ignore namespaces to make it easier to query 'Row' and 'Cell'
            factory.isNamespaceAware = false 
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(xmlString.byteInputStream())
            
            val rows = doc.getElementsByTagName("Row")
            
            // Skip header row (i = 0)
            for (i in 1 until rows.length) {
                val row = rows.item(i) as Element
                val cells = row.getElementsByTagName("Cell")
                
                // Helper to get Data text by expected index (1-based, matching Excel columns)
                fun getCellText(expectedIndex: Int): String {
                    var currentIndex = 1
                    for (j in 0 until cells.length) {
                        val cell = cells.item(j) as Element
                        val indexAttr = cell.getAttribute("ss:Index")
                        
                        if (indexAttr.isNotEmpty()) {
                            currentIndex = indexAttr.toInt()
                        }
                        
                        if (currentIndex == expectedIndex) {
                            val dataNodes = cell.getElementsByTagName("Data")
                            if (dataNodes.length > 0) {
                                return dataNodes.item(0).textContent.trim()
                            }
                        }
                        currentIndex++
                    }
                    return ""
                }
                
                // Based on standard columns in Type 1 Excel (1-based indices from XML)
                val courseName = getCellText(2)   // ss:Index="2"
                val teacherName = getCellText(5)  // ss:Index="5"
                val expression = getCellText(6)   // ss:Index="6"
                val room = getCellText(11)        // ss:Index="11"
                
                if (expression.isNotEmpty() && expression.contains("(")) {
                    val expRegex = Regex("""(\d+)\(([^)]+)\)""")
                    val matches = expRegex.findAll(expression)
                    
                    val dayMap = mapOf("A" to 1, "B" to 2, "C" to 3, "D" to 4, "E" to 5)
                    
                    for (match in matches) {
                        val periodNumber = match.groupValues[1]
                        val periodLabel = "P$periodNumber"
                        val daysStr = match.groupValues[2] // e.g., "C,E"
                        
                        val daysArr = daysStr.split(",")
                        for (d in daysArr) {
                            val dayChar = d.trim().uppercase()
                            val dayInt = dayMap[dayChar]
                            if (dayInt != null) {
                                entries.add(
                                    ScheduleEntry(
                                        day = dayInt,
                                        periodLabel = periodLabel,
                                        className = courseName,
                                        subject = courseName,
                                        room = room,
                                        teacherName = teacherName
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return entries
    }
}
