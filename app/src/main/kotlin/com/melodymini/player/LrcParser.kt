package com.melodymini.player

import com.melodymini.data.LyricLine

object LrcParser {

    private val PATTERN = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})](.*)""")

    fun parse(lrcText: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        for (line in lrcText.split("\n")) {
            val match = PATTERN.find(line) ?: continue
            val minutes = match.groupValues[1].toLongOrNull() ?: continue
            val seconds = match.groupValues[2].toLongOrNull() ?: continue
            var millis = match.groupValues[3].toLongOrNull() ?: continue
            if (match.groupValues[3].length == 2) millis *= 10 // xx.xx format
            val timeMs = minutes * 60_000 + seconds * 1000 + millis
            val text = match.groupValues[4].trim()
            if (text.isNotEmpty()) {
                lines.add(LyricLine(timeMs, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }
}
