package app.navigator.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.navigator.data.Journey
import app.navigator.data.SearchQuery
import app.navigator.data.Station
import app.navigator.data.TimetableSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDateTime

sealed interface Results {
    data object Loading : Results
    data class Ok(val journeys: List<Journey>) : Results
    data class Error(val message: String) : Results
}

/** Zustand der Suche; lebt in MainActivity, damit Tabs ihn teilen (z. B. Pendelstrecke → Suche). */
class SearchModel(private val source: TimetableSource, private val scope: CoroutineScope) {
    var fromText by mutableStateOf("Köln Hbf")
    var toText by mutableStateOf("Berlin Hbf")
    var from by mutableStateOf<Station?>(null)
        private set
    var to by mutableStateOf<Station?>(null)
        private set

    /** null = „Jetzt“. */
    var time by mutableStateOf<LocalDateTime?>(null)
    var arrival by mutableStateOf(false)

    var query by mutableStateOf<SearchQuery?>(null)
        private set
    var results by mutableStateOf<Results?>(null)
        private set
    var formError by mutableStateOf<String?>(null)
        private set

    private var job: Job? = null

    fun pickFrom(s: Station) { from = s; fromText = s.name; formError = null }
    fun pickTo(s: Station) { to = s; toText = s.name; formError = null }

    fun editFrom(t: String) { fromText = t; if (t != from?.name) from = null }
    fun editTo(t: String) { toText = t; if (t != to?.name) to = null }

    fun swap() {
        val f = from; val ft = fromText
        from = to; fromText = toText
        to = f; toText = ft
    }

    suspend fun suggestions(text: String): List<Station> = runCatching { source.searchStations(text) }.getOrDefault(emptyList())

    /** Startet die Suche; löst freie Texte auf den besten Treffer auf. */
    fun search(at: LocalDateTime? = null) {
        job?.cancel()
        job = scope.launch {
            formError = null
            val f = from ?: suggestions(fromText).firstOrNull()?.also { pickFrom(it) }
            val t = to ?: suggestions(toText).firstOrNull()?.also { pickTo(it) }
            when {
                f == null -> { formError = "Startbahnhof „$fromText“ nicht gefunden"; return@launch }
                t == null -> { formError = "Zielbahnhof „$toText“ nicht gefunden"; return@launch }
                f.id == t.id -> { formError = "Start und Ziel sind gleich"; return@launch }
            }
            val q = SearchQuery(f!!, t!!, at ?: time ?: LocalDateTime.now(), arrival)
            query = q
            results = Results.Loading
            results = runCatching { Results.Ok(source.journeys(q)) }
                .getOrElse { Results.Error(it.message ?: "Verbindungen konnten nicht geladen werden") }
        }
    }

    /** Früher/Später: verschiebt das Suchfenster um eine Stunde. */
    fun shift(hours: Long) {
        val q = query ?: return
        val r = results as? Results.Ok
        val base = when {
            r == null || r.journeys.isEmpty() -> q.time.plusHours(hours)
            hours > 0 -> r.journeys.last().plannedDeparture.plusMinutes(1)
            else -> r.journeys.first().plannedDeparture.minusHours(4)
        }
        arrival = false
        search(base)
    }

    fun closeResults() { job?.cancel(); query = null; results = null }

    fun searchRoute(f: Station, t: Station) {
        pickFrom(f); pickTo(t); time = null; arrival = false
        search()
    }
}
