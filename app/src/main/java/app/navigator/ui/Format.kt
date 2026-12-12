package app.navigator.ui

import androidx.compose.ui.graphics.Color
import app.navigator.data.Journey
import app.navigator.data.Stopover
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HM = DateTimeFormatter.ofPattern("HH:mm")
private val DAY = DateTimeFormatter.ofPattern("EE, d. MMM", Locale.GERMAN)

fun hm(t: LocalDateTime?): String = t?.format(HM) ?: "–"

fun durationText(d: Duration): String {
    val m = d.toMinutes().coerceAtLeast(0)
    return "%d:%02d h".format(m / 60, m % 60)
}

fun dayText(t: LocalDateTime): String {
    val today = LocalDate.now()
    return when (t.toLocalDate()) {
        today -> "Heute"
        today.plusDays(1) -> "Morgen"
        today.plusDays(2) -> "Übermorgen"
        else -> t.format(DAY)
    }
}

/** Status-Chip-Text + Farbstufe (0 = grün, 1 = gelb, 2 = rot). */
data class StatusInfo(val text: String, val level: Int)

fun statusOf(dep: Stopover, arr: Stopover): StatusInfo {
    val delay = maxOf(dep.departureDelay ?: 0, arr.arrivalDelay ?: 0)
    return when {
        dep.cancelled || arr.cancelled -> StatusInfo("Fällt aus", 2)
        dep.platformChanged -> StatusInfo("Gleis ${dep.platform} statt ${dep.plannedPlatform}", 1)
        delay >= 5 -> StatusInfo("+$delay min", 2)
        delay > 0 -> StatusInfo("+$delay min", 1)
        dep.departureDelay == null -> StatusInfo("Keine Echtzeitdaten", 1)
        else -> StatusInfo("Pünktlich", 0)
    }
}

fun statusOf(j: Journey) = statusOf(j.first.origin, j.last.destination)

fun AppColors.statusColors(level: Int): Pair<Color, Color> = when (level) {
    0 -> grnInk to grnBg
    1 -> yelInk to yelBg
    else -> redInk to redBg
}

fun transfersText(n: Int) = when (n) {
    0 -> "Direkt"
    1 -> "1 Umstieg"
    else -> "$n Umstiege"
}
