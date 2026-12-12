package app.navigator.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

enum class Rule(val label: String) {
    Delay("Verspätung ab 5 min"),
    Platform("Gleiswechsel"),
    Cancel("Ausfall"),
    Before("30 min vor Abfahrt"),
}

/** Gespeicherte konkrete Fahrt (ein Zug an einem Tag). */
data class SavedTrip(
    val tripId: String,
    val line: String,
    val from: Station,
    val to: Station,
    val plannedDeparture: LocalDateTime,
    val plannedArrival: LocalDateTime,
    val notify: Boolean = true,
    val rules: Set<Rule> = setOf(Rule.Delay, Rule.Platform, Rule.Cancel),
)

/** Gespeicherte Pendelstrecke (Relation ohne festen Zug). */
data class SavedRoute(val from: Station, val to: Station)

/** Persistenz in SharedPreferences als JSON; Compose beobachtet die Listen direkt. */
class SavedStore(context: Context) {
    private val prefs = context.getSharedPreferences("saved", Context.MODE_PRIVATE)

    val trips = mutableStateListOf<SavedTrip>()
    val routes = mutableStateListOf<SavedRoute>()
    /** Zuletzt live verfolgte Fahrt (für „Deine letzte Fahrt“ und den Live-Tab). */
    val liveTripId = mutableStateOf<String?>(null)

    init {
        runCatching { trips += readArray("trips").map(::tripFromJson) }
        runCatching { routes += readArray("routes").map { SavedRoute(st(it.getJSONObject("from")), st(it.getJSONObject("to"))) } }
        liveTripId.value = prefs.getString("live", null)
        // Vergangene Fahrten (Ankunft > 6 h her) automatisch aufräumen
        val cutoff = LocalDateTime.now().minusHours(6)
        if (trips.removeAll { it.plannedArrival.isBefore(cutoff) }) persist()
    }

    fun isSaved(tripId: String) = trips.any { it.tripId == tripId }

    fun toggleSaved(j: Journey) {
        val id = j.first.tripId
        if (isSaved(id)) {
            trips.removeAll { it.tripId == id }
        } else {
            trips += SavedTrip(
                tripId = id,
                line = j.legs.joinToString(" · ") { it.line },
                from = j.first.origin.station,
                to = j.last.destination.station,
                plannedDeparture = j.plannedDeparture,
                plannedArrival = j.plannedArrival,
            )
            trips.sortBy { it.plannedDeparture }
        }
        persist()
    }

    fun update(tripId: String, f: (SavedTrip) -> SavedTrip) {
        val i = trips.indexOfFirst { it.tripId == tripId }
        if (i >= 0) {
            trips[i] = f(trips[i]); persist()
        }
    }

    fun remove(tripId: String) {
        trips.removeAll { it.tripId == tripId }; persist()
    }

    fun isRouteSaved(from: Station, to: Station) = routes.any { it.from.id == from.id && it.to.id == to.id }

    fun toggleRoute(from: Station, to: Station) {
        if (isRouteSaved(from, to)) routes.removeAll { it.from.id == from.id && it.to.id == to.id }
        else routes += SavedRoute(from, to)
        persist()
    }

    fun setLive(tripId: String?) {
        liveTripId.value = tripId
        prefs.edit().putString("live", tripId).apply()
    }

    private fun persist() {
        prefs.edit()
            .putString("trips", JSONArray(trips.map(::tripToJson)).toString())
            .putString("routes", JSONArray(routes.map { JSONObject().put("from", js(it.from)).put("to", js(it.to)) }).toString())
            .apply()
    }

    private fun readArray(key: String): List<JSONObject> {
        val a = JSONArray(prefs.getString(key, "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun js(s: Station) = JSONObject().put("id", s.id).put("name", s.name).put("lat", s.lat).put("lon", s.lon)
    private fun st(o: JSONObject) = Station(o.getString("id"), o.getString("name"), o.getDouble("lat"), o.getDouble("lon"))

    private fun tripToJson(t: SavedTrip) = JSONObject()
        .put("tripId", t.tripId).put("line", t.line)
        .put("from", js(t.from)).put("to", js(t.to))
        .put("dep", t.plannedDeparture.toString()).put("arr", t.plannedArrival.toString())
        .put("notify", t.notify)
        .put("rules", JSONArray(t.rules.map { it.name }))

    private fun tripFromJson(o: JSONObject): SavedTrip {
        val r = o.getJSONArray("rules")
        return SavedTrip(
            tripId = o.getString("tripId"), line = o.getString("line"),
            from = st(o.getJSONObject("from")), to = st(o.getJSONObject("to")),
            plannedDeparture = LocalDateTime.parse(o.getString("dep")),
            plannedArrival = LocalDateTime.parse(o.getString("arr")),
            notify = o.getBoolean("notify"),
            rules = (0 until r.length()).mapNotNull { runCatching { Rule.valueOf(r.getString(it)) }.getOrNull() }.toSet(),
        )
    }
}
