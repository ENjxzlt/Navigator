package app.navigator.data

import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Demo-Fahrplan ohne Netz: erzeugt plausible, deterministische Direktverbindungen zwischen
 * echten Fernbahnhöfen (Koordinaten real). Verspätungen und Gleise sind ausgedacht.
 * Gleiche Anfrage → gleiches Ergebnis, damit gespeicherte Fahrten stabil bleiben.
 */
class DemoTimetable : TimetableSource {
    override val isDemo = true

    private val stations = listOf(
        Station("8000207", "Köln Hbf", 50.9430, 6.9589),
        Station("8000080", "Dortmund Hbf", 51.5178, 7.4593),
        Station("8000098", "Essen Hbf", 51.4513, 7.0140),
        Station("8000086", "Duisburg Hbf", 51.4296, 6.7759),
        Station("8000085", "Düsseldorf Hbf", 51.2200, 6.7944),
        Station("8000044", "Bonn Hbf", 50.7321, 7.0971),
        Station("8000001", "Aachen Hbf", 50.7678, 6.0915),
        Station("8000404", "Aachen West", 50.7804, 6.0705),
        Station("8003330", "Köln/Bonn Flughafen", 50.8788, 7.1222),
        Station("8000149", "Hamm (Westf) Hbf", 51.6781, 7.8081),
        Station("8000036", "Bielefeld Hbf", 52.0291, 8.5325),
        Station("8000152", "Hannover Hbf", 52.3767, 9.7410),
        Station("8006552", "Wolfsburg Hbf", 52.4295, 10.7879),
        Station("8010404", "Berlin-Spandau", 52.5345, 13.1975),
        Station("8011160", "Berlin Hbf", 52.5251, 13.3694),
        Station("8002549", "Hamburg Hbf", 53.5530, 10.0066),
        Station("8000105", "Frankfurt (Main) Hbf", 50.1071, 8.6638),
        Station("8000240", "Mainz Hbf", 50.0012, 8.2587),
        Station("8000096", "Stuttgart Hbf", 48.7843, 9.1818),
        Station("8000244", "Mannheim Hbf", 49.4797, 8.4689),
        Station("8000261", "München Hbf", 48.1402, 11.5600),
        Station("8000284", "Nürnberg Hbf", 49.4459, 11.0822),
        Station("8010205", "Leipzig Hbf", 51.3455, 12.3821),
        Station("8010085", "Dresden Hbf", 51.0403, 13.7320),
        Station("8000050", "Bremen Hbf", 53.0835, 8.8138),
        Station("8000128", "Göttingen", 51.5365, 9.9269),
        Station("8000115", "Fulda", 50.5547, 9.6840),
        Station("8000191", "Karlsruhe Hbf", 48.9935, 8.4020),
        Station("8000013", "Augsburg Hbf", 48.3654, 10.8855),
        Station("8000156", "Heidelberg Hbf", 49.4035, 8.6758),
        Station("8000134", "Siegburg/Bonn", 50.7937, 7.2028),
        Station("8000667", "Montabaur", 50.4445, 7.8257),
        Station("8000171", "Kassel-Wilhelmshöhe", 51.3130, 9.4470),
        Station("8000049", "Braunschweig Hbf", 52.2524, 10.5397),
        Station("8000271", "Münster (Westf) Hbf", 51.9566, 7.6352),
        Station("8000294", "Osnabrück Hbf", 52.2729, 8.0617),
    )
    private val byId = stations.associateBy { it.id }

    override suspend fun searchStations(query: String): List<Station> {
        val q = normalize(query)
        if (q.length < 2) return emptyList()
        return stations
            .filter { normalize(it.name).contains(q) }
            .sortedBy { if (normalize(it.name).startsWith(q)) 0 else 1 }
            .take(6)
    }

    override suspend fun journeys(query: SearchQuery): List<Journey> {
        delay(350) // Netzlatenz andeuten, damit Ladezustände sichtbar sind
        if (query.from.id == query.to.id) return emptyList()
        val total = runMinutes(route(query.from, query.to)).last()
        // Stundentakt mit relationsabhängiger Minute
        val minute = (abs((query.from.id + query.to.id).hashCode()) % 50) + 5
        fun slot(base: LocalDateTime) = base.truncatedTo(ChronoUnit.HOURS).plusMinutes(minute.toLong())
        val departures = if (query.arrival) {
            val latest = query.time.minusMinutes(total)
            var s = slot(latest)
            if (s.isAfter(latest)) s = s.minusHours(1)
            (3 downTo 0).map { s.minusHours(it.toLong()) }
        } else {
            var s = slot(query.time)
            if (s.isBefore(query.time)) s = s.plusHours(1)
            (0 until 5).map { s.plusHours(it.toLong()) }
        }
        return departures.map { dep ->
            val trip = buildTrip(query.from, query.to, dep)
            Journey(listOf(Leg(trip.id, trip.line, trip.direction, trip.stopovers.first(), trip.stopovers.last())))
        }
    }

    override suspend fun trip(tripId: String): Trip {
        delay(200)
        val (f, t, epoch) = tripId.split('|')
        val dep = LocalDateTime.ofEpochSecond(epoch.toLong() * 60, 0, ZoneOffset.UTC)
        return buildTrip(byId.getValue(f), byId.getValue(t), dep)
    }

    // --- intern ---

    private fun buildTrip(from: Station, to: Station, plannedDep: LocalDateTime): Trip {
        val route = route(from, to)
        val run = runMinutes(route)
        val id = "${from.id}|${to.id}|${plannedDep.toEpochSecond(ZoneOffset.UTC) / 60}"
        val seed = abs(id.hashCode())
        val dist = distanceKm(from, to)
        val product = when {
            dist > 250 -> "ICE"
            dist > 90 -> "IC"
            else -> "RE"
        }
        val number = when (product) {
            "ICE" -> 500 + seed % 499
            "IC" -> 2000 + seed % 400
            else -> 1 + seed % 19
        }
        // Verspätung wächst entlang der Strecke; manche Züge pünktlich.
        val baseDelay = listOf(0, 0, 0, 2, 4, 7, 12)[seed % 7]
        val stops = route.mapIndexed { i, st ->
            val planned = plannedDep.plusMinutes(run[i])
            val delayHere = if (baseDelay == 0) 0 else (baseDelay * (0.5 + 0.5 * i / route.lastIndex.coerceAtLeast(1))).roundToInt()
            val plannedPlatform = ((abs((st.id + id).hashCode()) % 14) + 1).toString()
            val changed = i == route.lastIndex - 1 && seed % 5 == 0
            Stopover(
                station = st,
                plannedArrival = if (i == 0) null else planned,
                arrivalDelay = if (i == 0) null else delayHere,
                plannedDeparture = if (i == route.lastIndex) null else planned.plusMinutes(if (i == 0) 0 else 2),
                departureDelay = if (i == route.lastIndex) null else delayHere,
                platform = if (changed) ((plannedPlatform.toInt() % 14) + 1).toString() else plannedPlatform,
                plannedPlatform = plannedPlatform,
            )
        }
        return Trip(id, "$product $number", to.name, stops)
    }

    /** Halte zwischen A und B: Bahnhöfe nahe der Verbindungslinie, sortiert nach Projektion. */
    private fun route(from: Station, to: Station): List<Station> {
        val dx = to.lon - from.lon
        val dy = to.lat - from.lat
        val len2 = dx * dx + dy * dy
        val total = distanceKm(from, to)
        val corridor = (total * 0.12).coerceIn(12.0, 45.0)
        val mids = stations.asSequence()
            .filter { it.id != from.id && it.id != to.id }
            .map { s -> s to ((s.lon - from.lon) * dx + (s.lat - from.lat) * dy) / len2 }
            .filter { (_, t) -> t > 0.04 && t < 0.96 }
            .filter { (s, t) ->
                val px = from.lon + dx * t
                val py = from.lat + dy * t
                distanceKm(s.lat, s.lon, py, px) < corridor
            }
            .sortedBy { it.second }
            .map { it.first }
            .toList()
        // nicht mehr als 9 Zwischenhalte, gleichmäßig ausgedünnt
        val thinned = if (mids.size <= 9) mids else mids.filterIndexed { i, _ -> i % ((mids.size + 8) / 9) == 0 }
        return listOf(from) + thinned + listOf(to)
    }

    /** Fahrminuten ab Start je Halt (inkl. 2 min Haltezeit). */
    private fun runMinutes(route: List<Station>): List<Long> {
        var acc = 0.0
        val out = mutableListOf(0L)
        for (i in 1 until route.size) {
            val km = distanceKm(route[i - 1], route[i]) * 1.2 // Schiene ist länger als Luftlinie
            val vmax = if (km > 60) 165.0 else 110.0
            acc += km / vmax * 60 + if (i > 1) 2 else 0
            out += acc.roundToLong().coerceAtLeast(out.last() + 4)
        }
        return out
    }

    private fun normalize(s: String) = s.lowercase()
        .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        .replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
}
