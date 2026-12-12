package app.navigator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.navigator.App
import app.navigator.data.Journey

@Composable
fun ResultsScreen(model: SearchModel, onBack: () -> Unit, onTrack: (Journey) -> Unit) {
    val c = LocalColors.current
    val q = model.query ?: return
    val store = App.saved
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircleButton(Icons.Back, "Zurück", c.card, c.ink, strokeWidth = 2.4f, onClick = onBack)
            Column(Modifier.weight(1f)) {
                Text(
                    "${q.from.name} → ${q.to.name}",
                    style = ts(16, FontWeight.ExtraBold, c.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${if (q.arrival) "Ankunft" else "Abfahrt"} ${dayText(q.time)} · ${hm(q.time)}",
                    style = ts(12, FontWeight.SemiBold, c.muted),
                )
            }
            val routeSaved = store.isRouteSaved(q.from, q.to)
            CircleButton(
                if (routeSaved) Icons.BookmarkFilled else Icons.Bookmark,
                if (routeSaved) "Pendelstrecke entfernen" else "Als Pendelstrecke speichern",
                c.card, if (routeSaved) BrandRed else c.ink,
            ) { store.toggleRoute(q.from, q.to) }
        }
        if (App.timetable.isDemo) DemoNotice(Modifier.padding(horizontal = 20.dp, vertical = 4.dp))

        when (val r = model.results) {
            null, Results.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandRed)
            }
            is Results.Error -> Message("Das hat nicht geklappt", r.message) { model.search(q.time) }
            is Results.Ok -> if (r.journeys.isEmpty()) {
                Message("Keine Verbindungen", "Für diese Zeit wurde nichts gefunden.", null)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { ShiftButton("Früher") { model.shift(-1) } }
                    items(r.journeys, key = { it.first.tripId }) { j ->
                        JourneyCard(
                            j,
                            saved = store.isSaved(j.first.tripId),
                            onSave = { store.toggleSaved(j) },
                            onTrack = { onTrack(j) },
                        )
                    }
                    item { ShiftButton("Später") { model.shift(1) } }
                }
            }
        }
    }
}

@Composable
fun DemoNotice(modifier: Modifier = Modifier) {
    val c = LocalColors.current
    Text(
        "Demo-Fahrplan · Zeiten, Gleise und Verspätungen sind simuliert",
        style = ts(12, FontWeight.SemiBold, c.yelInk),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.yelBg).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun ShiftButton(label: String, onClick: () -> Unit) {
    val c = LocalColors.current
    Box(
        Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = ts(13, FontWeight.Bold, c.muted)) }
}

@Composable
private fun Message(title: String, body: String, onRetry: (() -> Unit)?) {
    val c = LocalColors.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = ts(17, FontWeight.ExtraBold, c.ink))
        Text(body, style = ts(13, color = c.muted))
        if (onRetry != null) {
            Text(
                "Erneut versuchen", style = ts(14, FontWeight.Bold, c.redLink),
                modifier = Modifier.padding(top = 8.dp).clickable(onClick = onRetry).padding(8.dp),
            )
        }
    }
}

@Composable
private fun JourneyCard(j: Journey, saved: Boolean, onSave: () -> Unit, onTrack: () -> Unit) {
    val c = LocalColors.current
    val st = statusOf(j)
    val (ink, bg) = c.statusColors(st.level)
    val depLate = j.departure != j.plannedDeparture
    val arrLate = j.arrival != j.plannedArrival
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.card)
            .clickable(onClick = onTrack)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                j.legs.forEach { TrainBadge(it.line, c.inv, c.invInk) }
                Text(
                    "${transfersText(j.transfers)} · Gl. ${j.first.origin.platform ?: "–"}",
                    style = ts(12, color = c.muted), maxLines = 1,
                )
            }
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).tap(if (saved) "Gespeichert" else "Fahrt speichern", onClick = onSave),
                contentAlignment = Alignment.Center,
            ) {
                LineIconView(if (saved) Icons.BookmarkFilled else Icons.Bookmark, 20.dp, if (saved) BrandRed else c.muted)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeColumn(j.departure, j.plannedDeparture.takeIf { depLate }, j.first.origin.station.name, Alignment.Start)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).height(2.dp).background(c.line))
                Text(durationText(j.duration), style = ts(11, FontWeight.SemiBold, c.faint))
                Box(Modifier.weight(1f).height(2.dp).background(c.line))
            }
            TimeColumn(j.arrival, j.plannedArrival.takeIf { arrLate }, j.last.destination.station.name, Alignment.End)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { StatusChip(st.text, bg, ink) }
            Box(Modifier.heightIn(min = 32.dp), contentAlignment = Alignment.Center) {
                Text("Live verfolgen ›", style = ts(13, FontWeight.Bold, c.redLink))
            }
        }
    }
}

@Composable
private fun TimeColumn(
    actual: java.time.LocalDateTime, planned: java.time.LocalDateTime?, station: String, align: Alignment.Horizontal,
) {
    val c = LocalColors.current
    Column(horizontalAlignment = align) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (planned != null && align == Alignment.End) Planned(planned)
            Text(hm(actual), style = ts(20, FontWeight.ExtraBold, if (planned != null) c.redInk else c.ink))
            if (planned != null && align == Alignment.Start) Planned(planned)
        }
        Text(station, style = ts(12, color = c.muted), maxLines = 1)
    }
}

@Composable
private fun Planned(t: java.time.LocalDateTime) {
    val c = LocalColors.current
    Text(
        hm(t), style = ts(12, FontWeight.SemiBold, c.faint).copy(textDecoration = TextDecoration.LineThrough),
        modifier = Modifier.padding(bottom = 3.dp),
    )
}
