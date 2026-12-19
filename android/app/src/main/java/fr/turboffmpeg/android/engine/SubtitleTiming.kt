package fr.turboffmpeg.android.engine

import java.util.Locale
import java.util.regex.Pattern

/** Décale les horodatages d'un sous-titre .srt ou .vtt (portage de SubtitleTiming.java). */
object SubtitleTiming {

    private val TIME = Pattern.compile("(\\d{1,2}):(\\d{2}):(\\d{2})([,.'])(\\d{1,3})")

    /** Positif = plus tard, négatif = plus tôt, jamais avant 0. */
    fun shift(content: String, offsetSeconds: Double): String {
        if (content.isEmpty() || kotlin.math.abs(offsetSeconds) < 0.0005) return content
        val offsetMs = Math.round(offsetSeconds * 1000.0)
        val m = TIME.matcher(content)
        val sb = StringBuilder()
        while (m.find()) {
            val ms = toMillis(m.group(1)!!, m.group(2)!!, m.group(3)!!, m.group(5)!!)
            val shifted = maxOf(0L, ms + offsetMs)
            val replacement = format(shifted, m.group(4)!!)
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(replacement))
        }
        m.appendTail(sb)
        return sb.toString()
    }

    private fun toMillis(h: String, min: String, sec: String, frac: String): Long {
        val millis = when (frac.length) {
            1 -> frac.toLong() * 100
            2 -> frac.toLong() * 10
            else -> frac.substring(0, 3).toLong()
        }
        return ((h.toLong() * 60 + min.toLong()) * 60 + sec.toLong()) * 1000 + millis
    }

    private fun format(millis: Long, separator: String): String {
        val total = maxOf(0L, millis)
        val ms = total % 1000
        val totalSeconds = total / 1000
        val sec = totalSeconds % 60
        val totalMinutes = totalSeconds / 60
        val min = totalMinutes % 60
        val hours = totalMinutes / 60
        return String.format(Locale.ROOT, "%02d:%02d:%02d%s%03d", hours, min, sec, separator, ms)
    }
}
