package app.navigator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.navigator.App
import app.navigator.data.Rule
import app.navigator.data.SavedRoute
import app.navigator.data.SavedTrip
import app.navigator.data.Station
import app.navigator.data.Stopover
import app.navigator.data.Trip
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime

/** Ab- und Ankunfts-Halt der gespeicherten Teilstrecke innerhalb der (ggf. längeren) Zugfahrt. */
private fun Trip.section(from: Station, to: Station): Pair<Stopover, Stopover> =
    (stopovers.firstOrNull { it.station.id == from.id } ?: stopovers.first()) to
        (stopovers.lastOrNull { it.station.id == to.id } ?: stopovers.last())

/** Hinweis für das Banner, falls eine aktive Regel greift. */
private fun alertFor(s: SavedTrip, trip: Trip, now: LocalDateTime): Pair<String, String>? {
    if (!s.notify) return null
    val (dep, arr) = trip.section(s.from, s.to)
    val delay = maxOf(dep.departureDelay ?: 0, arr.arrivalDelay ?: 0)
    val day = dayText(s.plannedDeparture)
    return when {
        Rule.Cancel in s.rules && (dep.cancelled || arr.cancelled) ->
            "${s.line} $day: Ausfall" to "Die Fahrt ${s.from.name} → ${s.to.name} fällt aus."
        Rule.Platform in s.rules && dep.platformChanged ->
            "${s.line} $day: Gleiswechsel" to "Abfahrt ${s.from.name} jetzt von Gleis ${dep.platform} statt ${dep.plannedPlatform}"
        Rule.Delay in s.rules && delay >= 5 ->
            "${s.line} $day: +$delay min" to "Ankunft ${s.to.name} voraussichtlich ${hm(arr.arrival)}"
        Rule.Before in s.rules && dep.departure != null &&
            Duration.between(now, dep.departure).toMinutes() in 0..30 ->
            "${s.line} fährt bald" to "Abfahrt ${hm(dep.departure)} in ${s.from.name}, Gleis ${dep.platform ?: "–"}"
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(onOpenLive: (String) -> Unit, onSearchRoute: (Station, Station) -> Unit, onGoSearch: () -> Unit) {
    val c = LocalColors.current
    val store = App.saved
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val live = remember { mutableStateMapOf<String, Trip>() }
    val ids = store.trips.map { it.tripId }
    LaunchedEffect(ids) {
        while (true) {
            for (id in ids) runCatching { App.timetable.trip(id) }.onSuccess { live[id] = it }
            delay(60_000)
        }
    }
    val now by produceState(LocalDateTime.now()) { while (true) { delay(30_000); value = LocalDateTime.now() } }
    val alert = store.trips.firstNotNullOfOrNull { s -> live[s.tripId]?.let { alertFor(s, it, now) } }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Gespeichert", style = ts(26, FontWeight.ExtraBold, c.ink, -0.02f), modifier = Modifier.weight(1f))
            CircleButton(Icons.Plus, "Fahrt suchen und speichern", c.inv, c.invInk, strokeWidth = 2.4f, onClick = onGoSearch)
        }

        if (alert != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.yelBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(c.card),
                    contentAlignment = Alignment.Center,
                ) { LineIconView(Icons.Bell, 17.dp, c.yelInk, 2.2f) }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(alert.first, style = ts(13, FontWeight.Bold, c.yelInk))
                    Text(alert.second, style = ts(13, color = c.yelInk))
                }
            }
        }

        Segmented(
            listOf("Fahrten · ${store.trips.size}", "Pendelstrecken · ${store.routes.size}"),
            tab, { tab = it }, Modifier.fillMaxWidth(), fill = true,
        )

        if (tab == 0) {
            if (store.trips.isEmpty()) {
                Empty("Noch keine Fahrten gespeichert", "Tippe in den Suchergebnissen auf das Lesezeichen.")
            }
            for (s in store.trips) {
                val trip = live[s.tripId]
                SavedTripCard(s, trip, now, onOpenLive = { onOpenLive(s.tripId) })
            }
        } else {
            if (store.routes.isEmpty()) {
                Empty("Keine Pendelstrecken", "Speichere eine Strecke mit dem Lesezeichen oben in den Suchergebnissen.")
            }
            for (r in store.routes) RouteCard(r, onSearch = { onSearchRoute(r.from, r.to) })
        }
    }
}

@Composable
private fun Empty(title: String, body: String) {
    val c = LocalColors.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.card).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = ts(15, FontWeight.Bold, c.ink))
        Text(body, style = ts(13, color = c.muted))
    }
}

@Composable
private fun RouteCard(r: SavedRoute, onSearch: () -> Unit) {
    val c = LocalColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.card).clickable(onClick = onSearch)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(r.from.name, style = ts(15, FontWeight.ExtraBold, c.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("→ ${r.to.name}", style = ts(13, FontWeight.SemiBold, c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("Verbindungen ›", style = ts(13, FontWeight.Bold, c.redLink))
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).tap("Pendelstrecke entfernen") { App.saved.toggleRoute(r.from, r.to) },
            contentAlignment = Alignment.Center,
        ) { LineIconView(Icons.BookmarkFilled, 20.dp, BrandRed) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedTripCard(s: SavedTrip, trip: Trip?, now: LocalDateTime, onOpenLive: () -> Unit) {
    val c = LocalColors.current
    val store = App.saved
    val section = trip?.section(s.from, s.to)
    val dep = section?.first?.departure ?: s.plannedDeparture
    val arr = section?.second?.arrival ?: s.plannedArrival
    val status = section?.let { statusOf(it.first, it.second) } ?: StatusInfo("Lädt …", 1)
    val (statusInk, statusBg) = c.statusColors(status.level)
    // „Live verfolgen“ ab 2 h vor Abfahrt bis zur Ankunft
    val trackable = now.isAfter(dep.minusHours(2)) && now.isBefore(arr.plusMinutes(10))

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TrainBadge(s.line, c.inv, c.invInk)
                Text(
                    "${dayText(s.plannedDeparture)} · Gl. ${section?.first?.platform ?: "–"}",
                    style = ts(12, color = c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            BellSwitch(s.notify, "Hinweise für ${s.line}") { store.update(s.tripId) { it.copy(notify = !it.notify) } }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(hm(dep), style = ts(20, FontWeight.ExtraBold, c.ink))
                Text(s.from.name, style = ts(12, color = c.muted), maxLines = 1)
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).height(2.dp).background(c.line))
                Text(durationText(Duration.between(dep, arr)), style = ts(11, FontWeight.SemiBold, c.faint))
                Box(Modifier.weight(1f).height(2.dp).background(c.line))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(hm(arr), style = ts(20, FontWeight.ExtraBold, c.ink))
                Text(s.to.name, style = ts(12, color = c.muted), maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) { StatusChip(status.text, statusBg, statusInk) }
            Text(
                "Entfernen", style = ts(13, FontWeight.SemiBold, c.muted),
                modifier = Modifier.heightIn(min = 32.dp).clickable { store.remove(s.tripId) }.padding(top = 7.dp),
            )
            if (trackable) {
                Box(Modifier.heightIn(min = 32.dp).clickable(onClick = onOpenLive), contentAlignment = Alignment.Center) {
                    Text("Live verfolgen ›", style = ts(13, FontWeight.Bold, c.redLink))
                }
            }
        }
        AnimatedVisibility(s.notify) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.div))
                Text("Hinweis anzeigen bei", style = ts(12, FontWeight.SemiBold, c.muted), modifier = Modifier.padding(top = 2.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (rule in Rule.entries) {
                        val on = rule in s.rules
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            Modifier
                                .height(32.dp)
                                .clip(shape)
                                .background(if (on) c.inv else c.card)
                                .border(1.dp, if (on) c.inv else c.line, shape)
                                .clickable { store.update(s.tripId) { it.copy(rules = if (on) it.rules - rule else it.rules + rule) } }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(rule.label, style = ts(12, FontWeight.SemiBold, if (on) c.invInk else c.ink)) }
                    }
                }
            }
        }
    }
}
