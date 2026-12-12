package app.navigator.data

import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Station(val id: String, val name: String, val lat: Double, val lon: Double)

/** Halt einer Fahrt. Zeiten sind Soll-Zeiten, Verspätungen in Minuten (null = unbekannt). */
data class Stopover(
    val station: Station,
    val plannedArrival: LocalDateTime?,
    val arrivalDelay: Int?,
    val plannedDeparture: LocalDateTime?,
    val departureDelay: Int?,
    val platform: String?,
    val plannedPlatform: String?,
    val cancelled: Boolean = false,
) {
    val arrival: LocalDateTime? get() = plannedArrival?.plusMinutes((arrivalDelay ?: 0).toLong())
    val departure: LocalDateTime? get() = plannedDeparture?.plusMinutes((departureDelay ?: 0).toLong())
    val platformChanged: Boolean get() = platform != null && plannedPlatform != null && platform != plannedPlatform
}

data class Leg(
    val tripId: String,
    val line: String,
    val direction: String,
    val origin: Stopover,
    val destination: Stopover,
)

data class Journey(val legs: List<Leg>) {
    val first get() = legs.first()
    val last get() = legs.last()
    val plannedDeparture: LocalDateTime get() = first.origin.plannedDeparture!!
    val plannedArrival: LocalDateTime get() = last.destination.plannedArrival!!
    val departure: LocalDateTime get() = first.origin.departure!!
    val arrival: LocalDateTime get() = last.destination.arrival!!
    val duration: Duration get() = Duration.between(departure, arrival)
    val transfers: Int get() = legs.size - 1
    val cancelled: Boolean get() = legs.any { it.origin.cancelled || it.destination.cancelled }
}

data class Trip(val id: String, val line: String, val direction: String, val stopovers: List<Stopover>)

data class SearchQuery(val from: Station, val to: Station, val time: LocalDateTime, val arrival: Boolean)

/**
 * Quelle für Fahrplandaten. Die App kennt nur diese Schnittstelle. Eine echte Anbindung
 * (z. B. eine selbst gehostete db-rest-/db-vendo-Instanz, Transitous/MOTIS oder die DB-API-Marketplace-APIs)
 * ersetzt nur [DemoTimetable] in [app.navigator.App].
 */
interface TimetableSource {
    val isDemo: Boolean
    suspend fun searchStations(query: String): List<Station>
    suspend fun journeys(query: SearchQuery): List<Journey>
    suspend fun trip(tripId: String): Trip
}

/** Großkreisdistanz in km. */
fun distanceKm(a: Station, b: Station): Double = distanceKm(a.lat, a.lon, b.lat, b.lon)

fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val h = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(h), sqrt(1 - h))
}

/** Wo befindet sich der Zug gerade? Ergebnis der Interpolation über die Ist-Zeiten. */
sealed interface TrainPosition {
    data class NotStarted(val departsAt: LocalDateTime) : TrainPosition
    /** Zug steht an Halt [index]. */
    data class AtStop(val index: Int) : TrainPosition
    /** Zug fährt zwischen Halt [from] und [from]+1; [fraction] 0..1. */
    data class Between(val from: Int, val fraction: Double, val speedKmh: Int) : TrainPosition
    data object Arrived : TrainPosition
}

fun Trip.positionAt(now: LocalDateTime): TrainPosition {
    val s = stopovers
    val firstDep = s.first().departure ?: return TrainPosition.Arrived
    if (now.isBefore(firstDep)) return TrainPosition.NotStarted(firstDep)
    for (i in s.indices) {
        val arr = s[i].arrival
        val dep = s[i].departure
        if (arr != null && dep != null && !now.isBefore(arr) && now.isBefore(dep)) return TrainPosition.AtStop(i)
        if (i < s.lastIndex) {
            val d = s[i].departure ?: continue
            val a = s[i + 1].arrival ?: continue
            if (!now.isBefore(d) && now.isBefore(a)) {
                val total = Duration.between(d, a).seconds.coerceAtLeast(1)
                val done = Duration.between(d, now).seconds
                val km = distanceKm(s[i].station, s[i + 1].station)
                val speed = (km / (total / 3600.0)).toInt()
                return TrainPosition.Between(i, done.toDouble() / total, speed)
            }
        }
    }
    return TrainPosition.Arrived
}

/** Index des nächsten Halts, den der Zug noch nicht erreicht hat (null = angekommen). */
fun Trip.nextStopIndex(now: LocalDateTime): Int? = when (val p = positionAt(now)) {
    is TrainPosition.NotStarted -> 0
    is TrainPosition.AtStop -> if (p.index < stopovers.lastIndex) p.index + 1 else null
    is TrainPosition.Between -> p.from + 1
    TrainPosition.Arrived -> null
}
