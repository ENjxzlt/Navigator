package app.navigator.ui

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import app.navigator.App
import app.navigator.data.Station
import app.navigator.data.Stopover
import app.navigator.data.TrainPosition
import app.navigator.data.Trip
import app.navigator.data.distanceKm
import app.navigator.data.nextStopIndex
import app.navigator.data.positionAt
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.roundToInt

/** Projektion der Halte in das 390×360-Kartenraster (Platz für Kopfleiste oben, Sheet unten). */
private class MapProjection(stops: List<Stopover>) {
    private val minLat = stops.minOf { it.station.lat }
    private val maxLat = stops.maxOf { it.station.lat }
    private val minLon = stops.minOf { it.station.lon }
    private val maxLon = stops.maxOf { it.station.lon }
    private val k = cos(Math.toRadians((minLat + maxLat) / 2))
    private val left = 36f; private val right = 354f; private val top = 110f; private val bottom = 300f
    private val scale: Double
    private val ox: Double
    private val oy: Double

    init {
        val w = ((maxLon - minLon) * k).coerceAtLeast(1e-6)
        val h = (maxLat - minLat).coerceAtLeast(1e-6)
        scale = minOf((right - left) / w, (bottom - top) / h)
        ox = left + ((right - left) - w * scale) / 2
        oy = top + ((bottom - top) - h * scale) / 2
    }

    fun x(lon: Double) = (ox + (lon - minLon) * k * scale).toFloat()
    fun y(lat: Double) = (oy + (maxLat - lat) * scale).toFloat()
    fun of(s: Station) = Offset(x(s.lon), y(s.lat))
}

@Composable
fun LiveScreen(onBack: () -> Unit) {
    val c = LocalColors.current
    val tripId = App.saved.liveTripId.value
    if (tripId == null) {
        LiveEmpty("Keine Fahrt ausgewählt", "Wähle in der Suche oder unter „Gespeichert“ eine Verbindung und tippe auf „Live verfolgen“.")
        return
    }
    var trip by remember(tripId) { mutableStateOf<Trip?>(null) }
    var error by remember(tripId) { mutableStateOf<String?>(null) }
    var fetchedAt by remember(tripId) { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(tripId) {
        while (true) {
            runCatching { App.timetable.trip(tripId) }
                .onSuccess { trip = it; error = null; fetchedAt = LocalDateTime.now() }
                .onFailure { if (trip == null) error = it.message ?: "Fahrt konnte nicht geladen werden" }
            delay(30_000)
        }
    }
    val now by produceState(LocalDateTime.now()) { while (true) { delay(1000); value = LocalDateTime.now() } }

    val tr = trip
    if (tr == null) {
        if (error != null) LiveEmpty("Das hat nicht geklappt", error!!)
        else Box(Modifier.fillMaxSize().background(c.map), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandRed)
        }
        return
    }
    LiveContent(tr, now, fetchedAt, onBack)
}

@Composable
private fun LiveEmpty(title: String, body: String) {
    val c = LocalColors.current
    Column(
        Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.statusBars).padding(start = 20.dp, end = 20.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Live", style = ts(26, FontWeight.ExtraBold, c.ink, -0.02f))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = ts(15, FontWeight.Bold, c.ink))
            Text(body, style = ts(13, color = c.muted))
        }
    }
}

@Composable
private fun LiveContent(trip: Trip, now: LocalDateTime, fetchedAt: LocalDateTime, onBack: () -> Unit) {
    val c = LocalColors.current
    val context = LocalContext.current
    val stops = trip.stopovers
    val proj = remember(trip.id, stops.size) { MapProjection(stops) }
    val pos = trip.positionAt(now)
    val nextIdx = trip.nextStopIndex(now)
    val next = nextIdx?.let { stops[it] }
    val last = stops.last()

    // aktueller Ort in Kartenkoordinaten + Index des zuletzt erreichten Halts
    val (here, passedIdx) = when (pos) {
        is TrainPosition.NotStarted -> proj.of(stops[0].station) to -1
        is TrainPosition.AtStop -> proj.of(stops[pos.index].station) to pos.index
        is TrainPosition.Between -> {
            val a = proj.of(stops[pos.from].station)
            val b = proj.of(stops[pos.from + 1].station)
            Offset(a.x + (b.x - a.x) * pos.fraction.toFloat(), a.y + (b.y - a.y) * pos.fraction.toFloat()) to pos.from
        }
        TrainPosition.Arrived -> proj.of(last.station) to stops.lastIndex
    }
    val bubble = when (pos) {
        is TrainPosition.Between -> "${pos.speedKmh} km/h"
        is TrainPosition.AtStop -> "hält"
        is TrainPosition.NotStarted -> "ab ${hm(pos.departsAt)}"
        TrainPosition.Arrived -> "angekommen"
    }
    val kmLeft: Int? = when (pos) {
        is TrainPosition.Between -> {
            val a = stops[pos.from].station; val b = stops[pos.from + 1].station
            (distanceKm(a, b) * (1 - pos.fraction)).roundToInt()
        }
        else -> null
    }
    val secAgo = Duration.between(fetchedAt, now).seconds
    val updated = if (secAgo < 3) "gerade eben" else if (secAgo < 60) "vor $secAgo s" else "vor ${secAgo / 60} min"
    val delayNow = next?.arrivalDelay ?: last.arrivalDelay ?: 0

    BoxWithConstraints(Modifier.fillMaxSize().background(c.map)) {
        val mapH = maxWidth * (360f / 390f)

        RouteMap(trip, proj, here, passedIdx, nextIdx, Modifier.fillMaxWidth().height(mapH))

        Box(Modifier.offset(x = maxWidth * (here.x / 390f), y = mapH * (here.y / 360f))) {
            TrainMarker(bubble)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleButton(Icons.Back, "Zurück", c.card, c.ink, Modifier.softShadow(CircleShape, 4.dp), strokeWidth = 2.4f, onClick = onBack)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .height(44.dp)
                    .softShadow(RoundedCornerShape(22.dp), 4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.card)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(BrandRed))
                Text("Live · aktualisiert $updated", style = ts(13, FontWeight.Bold, c.ink), maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            CircleButton(Icons.Share, "Fahrt teilen", c.card, c.ink, Modifier.softShadow(CircleShape, 4.dp), strokeWidth = 2.2f, iconSize = 19.dp) {
                val text = buildString {
                    append("Ich bin im ${trip.line} nach ${trip.direction}")
                    if (next != null) append(" – nächster Halt ${next.station.name} ${hm(next.arrival ?: next.departure)}")
                    append(", Ankunft voraussichtlich ${hm(last.arrival)}")
                    if ((last.arrivalDelay ?: 0) > 0) append(" (+${last.arrivalDelay} min)")
                    append(".")
                }
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(send, "Fahrt teilen"))
            }
        }

        val sheetTop = mapH * (322f / 360f)
        Column(
            Modifier
                .padding(top = sheetTop)
                .fillMaxSize()
                .softShadow(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), 10.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(c.card),
        ) {
            Box(
                Modifier
                    .padding(top = 8.dp)
                    .align(Alignment.CenterHorizontally)
                    .size(40.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.line),
            )
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (App.timetable.isDemo) DemoNotice()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TrainBadge(trip.line, c.inv, c.invInk)
                        Text("nach ${trip.direction}", style = ts(18, FontWeight.ExtraBold, c.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val (ink, bg) = if (delayNow > 0) c.redInk to c.redBg else c.grnInk to c.grnBg
                    Text(
                        if (delayNow > 0) "+$delayNow min" else "pünktlich",
                        style = ts(13, FontWeight.ExtraBold, ink),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (next != null) {
                        StatTile(
                            "Nächster Halt", next.station.name.removeSuffix(" Hbf"),
                            "${hm(next.arrival ?: next.departure)} · Gl. ${next.platform ?: "–"}",
                            if ((next.arrivalDelay ?: 0) > 0 || next.platformChanged) c.redInk else c.muted,
                            FontWeight.Bold, Modifier.weight(1f),
                        )
                        StatTile(
                            "Noch", if (kmLeft != null) "$kmLeft km" else "–",
                            "bis ${next.station.name.removeSuffix(" Hbf")}", c.muted, FontWeight.Normal, Modifier.weight(1f),
                        )
                    } else {
                        StatTile("Status", "Angekommen", last.station.name, c.muted, FontWeight.Normal, Modifier.weight(2f))
                    }
                    StatTile("Ankunft", hm(last.arrival), null, c.muted, FontWeight.Normal, Modifier.weight(1f)) {
                        Row {
                            if (last.arrival != last.plannedArrival) {
                                Text(hm(last.plannedArrival), style = ts(12, color = c.muted).copy(textDecoration = TextDecoration.LineThrough))
                                Text(" ", style = ts(12))
                            }
                            Text(last.station.name.removeSuffix(" Hbf"), style = ts(12, color = c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.div))
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
            ) {
                itemsIndexed(stops, key = { i, s -> "$i-${s.station.id}" }) { i, s ->
                    StopRow(i, s, stops.size, passedIdx, nextIdx)
                    if (pos is TrainPosition.Between && i == pos.from) TrainHereRow(bubble)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String, value: String, sub: String?, subColor: Color, subWeight: FontWeight,
    modifier: Modifier, subContent: (@Composable () -> Unit)? = null,
) {
    val c = LocalColors.current
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(c.bg).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = ts(11, FontWeight.SemiBold, c.muted), maxLines = 1)
        Text(value, style = ts(14, FontWeight.ExtraBold, c.ink), maxLines = 1)
        if (subContent != null) subContent() else Text(sub ?: "", style = ts(12, subWeight, subColor), maxLines = 1)
    }
}

@Composable
private fun StopRow(i: Int, s: Stopover, n: Int, passedIdx: Int, nextIdx: Int?) {
    val c = LocalColors.current
    val passed = i <= passedIdx
    val shownReal = if (i == 0) s.departure else s.arrival
    val shownPlan = if (i == 0) s.plannedDeparture else s.plannedArrival
    val late = shownReal != shownPlan
    val ink = if (passed) c.faint else c.ink
    val realInk = if (passed) c.faint else if (late) c.redInk else c.grnInk
    val trackInk = if (s.platformChanged && !passed) c.redInk else if (passed) c.faint else c.muted
    val weight = if (i == nextIdx || i == n - 1) FontWeight.ExtraBold else FontWeight.Medium
    val dot = if (i == 0 || i == n - 1) 14.dp else 12.dp
    val dotStroke = if (passed) BrandRed else c.ink
    val lineColor = if (i <= passedIdx) BrandRed else c.line

    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(hm(shownPlan), style = ts(13, FontWeight.SemiBold, ink), modifier = Modifier.width(44.dp))
        Text(hm(shownReal), style = ts(13, FontWeight.Bold, realInk), modifier = Modifier.width(44.dp))
        Box(
            Modifier
                .width(20.dp)
                .height(40.dp)
                .drawBehind {
                    val x = 8.dp.toPx()
                    val top = if (i == 0) size.height / 2 else 0f
                    val bottom = if (i == n - 1) size.height / 2 else size.height
                    drawRect(lineColor, Offset(x, top), Size(3.dp.toPx(), bottom - top))
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(dot).clip(CircleShape).background(c.card).border(2.5.dp, dotStroke, CircleShape))
        }
        Text(
            s.station.name, style = ts(14, weight, ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text("Gl. ${s.platform ?: "–"}", style = ts(12, FontWeight.SemiBold, trackInk), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun TrainHereRow(bubble: String) {
    val c = LocalColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Spacer(Modifier.width(44.dp))
        Spacer(Modifier.width(44.dp))
        Box(
            Modifier
                .width(20.dp)
                .height(30.dp)
                .drawBehind {
                    val x = 8.dp.toPx()
                    drawRect(BrandRed, Offset(x, 0f), Size(3.dp.toPx(), size.height / 2))
                    drawRect(c.line, Offset(x, size.height / 2), Size(3.dp.toPx(), size.height / 2))
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(BrandRed)
                    .padding(1.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(BrandRed),
            )
        }
        Text("Zug ist hier · $bubble", style = ts(12, FontWeight.Bold, c.redInk))
    }
}

@Composable
private fun TrainMarker(bubble: String) {
    val c = LocalColors.current
    val pulse = rememberInfiniteTransition(label = "pulse")
    val p by pulse.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "p",
    )
    // Box-Ursprung = Zugposition; Kinder werden um diesen Punkt zentriert.
    Box(Modifier.size(0.dp)) {
        Box(
            Modifier
                .offset((-14).dp, (-14).dp)
                .size(28.dp)
                .graphicsLayer {
                    scaleX = 1f + 1.4f * p
                    scaleY = 1f + 1.4f * p
                    alpha = 0.45f * (1f - p)
                }
                .clip(CircleShape)
                .background(BrandRed),
        )
        Box(
            Modifier
                .offset((-15).dp, (-15).dp)
                .size(30.dp)
                .softShadow(CircleShape, 4.dp)
                .clip(CircleShape)
                .background(Color.White)
                .padding(3.dp)
                .clip(CircleShape)
                .background(BrandRed),
            contentAlignment = Alignment.Center,
        ) { LineIconView(Icons.Train, 14.dp, Color.White, 2.4f) }
        Text(
            bubble,
            style = ts(11, FontWeight.Bold, c.invInk),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .offset((-36).dp, (-46).dp)
                .width(72.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.inv)
                .padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun RouteMap(trip: Trip, proj: MapProjection, here: Offset, passedIdx: Int, nextIdx: Int?, modifier: Modifier) {
    val c = LocalColors.current
    val measurer = rememberTextMeasurer()
    val stops = trip.stopovers
    val pts = remember(trip.id, stops.size) { stops.map { proj.of(it.station) } }
    // Beschriftet werden Start, Ziel und der nächste Halt
    val labelled = setOfNotNull(0, stops.lastIndex, nextIdx)
    Canvas(modifier.semantics { contentDescription = "Karte: ${trip.line} von ${stops.first().station.name} nach ${stops.last().station.name} mit aktueller Zugposition" }) {
        val k = size.width / 390f
        withTransform({ scale(k, k, pivot = Offset.Zero) }) {
            drawRect(c.map, size = Size(390f, 360f))
            // dezentes Raster als Kartenhintergrund
            for (gx in 0..390 step 39) drawLine(c.road, Offset(gx.toFloat(), 0f), Offset(gx.toFloat(), 360f), 1f)
            for (gy in 0..360 step 40) drawLine(c.road, Offset(0f, gy.toFloat()), Offset(390f, gy.toFloat()), 1f)

            val all = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
            val done = Path().apply {
                if (passedIdx >= 0) {
                    pts.take(passedIdx + 1).forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                    lineTo(here.x, here.y)
                }
            }
            val routeStroke = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(all, c.route, style = routeStroke)
            drawPath(done, BrandRed, style = routeStroke)
            pts.forEachIndexed { i, p ->
                val r = if (i in labelled) 5f else 3.5f
                drawCircle(c.card, r, p)
                drawCircle(if (i <= passedIdx) BrandRed else c.ink, r, p, style = Stroke(2.5f))
            }
        }
        for (i in labelled) {
            val p = pts[i]
            val name = stops[i].station.name.removeSuffix(" Hbf")
            val layout = measurer.measure(
                name,
                ts(11, FontWeight.Bold, if (i == nextIdx) c.ink else c.label).copy(fontSize = (11f * k / (density * fontScale)).sp),
            )
            val lx = if (p.x * k + 8 * k + layout.size.width > size.width) p.x * k - 8 * k - layout.size.width else p.x * k + 8 * k
            drawText(layout, topLeft = Offset(lx, p.y * k - layout.size.height - 2 * k))
        }
    }
}
