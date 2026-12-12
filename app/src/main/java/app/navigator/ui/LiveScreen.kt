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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.vector.PathParser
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
import kotlin.math.roundToInt

/** Streckenpunkte im 390×360-Kartenraster des Designs. */
private val routePts = listOf(
    56f to 300f, 50f to 266f, 48f to 240f, 72f to 226f, 104f to 218f, 128f to 206f,
    176f to 172f, 232f to 140f, 272f to 128f, 328f to 106f, 350f to 112f,
)
private const val SEG = 6 // Zug fährt zwischen Bielefeld (6) und Hannover (7)

private data class Stop(val plan: String, val real: String, val name: String, val track: String)

private val stops = listOf(
    Stop("15:10", "15:10", "Köln Hbf", "4"), Stop("15:33", "15:35", "Düsseldorf Hbf", "16"),
    Stop("15:47", "15:49", "Duisburg Hbf", "12"), Stop("16:00", "16:03", "Essen Hbf", "2"),
    Stop("16:22", "16:25", "Dortmund Hbf", "11"), Stop("16:45", "16:50", "Hamm (Westf)", "8"),
    Stop("17:16", "17:20", "Bielefeld Hbf", "2"), Stop("17:52", "17:56", "Hannover Hbf", "9"),
    Stop("18:23", "18:27", "Wolfsburg Hbf", "5"), Stop("19:16", "19:20", "Berlin-Spandau", "3"),
    Stop("19:32", "19:36", "Berlin Hbf", "14"),
)

@Composable
fun LiveScreen(onBack: () -> Unit) {
    val c = LocalColors.current
    val context = LocalContext.current

    // Simulation wie im Design: t läuft jede Sekunde um 0,004 weiter (0,42 … 0,9).
    var t by remember { mutableFloatStateOf(0.42f) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            t = if (t >= 0.9f) 0.42f else t + 0.004f
            tick++
        }
    }
    val speed = 238 + ((tick * 7) % 19)
    val sec = tick % 30
    val updated = if (sec < 2) "gerade eben" else "vor $sec s"
    val kmLeft = (110 * (1 - t)).roundToInt()

    val a = routePts[SEG]
    val b = routePts[SEG + 1]
    val tx = a.first + (b.first - a.first) * t
    val ty = a.second + (b.second - a.second) * t

    BoxWithConstraints(Modifier.fillMaxSize().background(c.map)) {
        val mapH = maxWidth * (360f / 390f)

        RouteMap(tx, ty, Modifier.fillMaxWidth().height(mapH))

        // Zug-Marker mit Puls und Geschwindigkeit
        Box(Modifier.offset(x = maxWidth * (tx / 390f), y = mapH * (ty / 360f))) {
            TrainMarker(speed)
        }

        // Obere Leiste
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
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Ich bin im ICE 945 nach Berlin Hbf – nächster Halt Hannover Hbf 17:56, Ankunft voraussichtlich 19:36 (+4 min).",
                    )
                }
                context.startActivity(Intent.createChooser(send, "Fahrt teilen"))
            }
        }

        // Bottom-Sheet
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TrainBadge("ICE 945", c.inv, c.invInk)
                        Text("nach Berlin Hbf", style = ts(18, FontWeight.ExtraBold, c.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        "+4 min",
                        style = ts(13, FontWeight.ExtraBold, c.redInk),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.redBg).padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Nächster Halt", "Hannover", "17:56 · Gl. 9", c.redInk, FontWeight.Bold, Modifier.weight(1f))
                    StatTile("Noch", "$kmLeft km", "bis Hannover", c.muted, FontWeight.Normal, Modifier.weight(1f))
                    StatTile("Ankunft", "19:36", null, c.muted, FontWeight.Normal, Modifier.weight(1f)) {
                        Row {
                            Text("19:32", style = ts(12, color = c.muted).copy(textDecoration = TextDecoration.LineThrough))
                            Text(" Berlin", style = ts(12, color = c.muted))
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.div))
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
            ) {
                itemsIndexed(stops) { i, s ->
                    StopRow(i, s)
                    if (i == SEG) TrainHereRow(speed)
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
private fun StopRow(i: Int, s: Stop) {
    val c = LocalColors.current
    val n = stops.size
    val passed = i <= SEG
    val late = s.plan != s.real
    val ink = if (passed) c.faint else c.ink
    val realInk = if (passed) c.faint else if (late) c.redInk else c.grnInk
    val trackInk = if (i == SEG + 1) c.redInk else if (passed) c.faint else c.muted
    val weight = if (i == SEG + 1 || i == n - 1) FontWeight.ExtraBold else FontWeight.Medium
    val dot = if (i == 0 || i == n - 1) 14.dp else 12.dp
    val dotStroke = if (passed) BrandRed else c.ink
    val lineColor = if (i <= SEG) BrandRed else c.line

    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(s.plan, style = ts(13, FontWeight.SemiBold, ink), modifier = Modifier.width(44.dp))
        Text(s.real, style = ts(13, FontWeight.Bold, realInk), modifier = Modifier.width(44.dp))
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
            s.name, style = ts(14, weight, ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text("Gl. ${s.track}", style = ts(12, FontWeight.SemiBold, trackInk), textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
    }
}

@Composable
private fun TrainHereRow(speed: Int) {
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
        Text("Zug ist hier · $speed km/h", style = ts(12, FontWeight.Bold, c.redInk))
    }
}

@Composable
private fun TrainMarker(speed: Int) {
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
            "$speed km/h",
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
private fun RouteMap(tx: Float, ty: Float, modifier: Modifier) {
    val c = LocalColors.current
    val measurer = rememberTextMeasurer()
    val roads = remember {
        listOf(
            PathParser().parsePathString("M0 250 C60 240 90 270 150 255 S260 230 390 250").toPath() to 22f,
            PathParser().parsePathString("M150 0 C170 80 140 140 200 200 S260 300 240 360").toPath() to 14f,
        )
    }
    val waters = remember {
        listOf(
            PathParser().parsePathString("M30 360 C40 320 34 290 46 250 S60 180 40 120").toPath() to 5f,
            PathParser().parsePathString("M300 60 C320 90 360 80 390 96").toPath() to 4f,
        )
    }
    val labels = listOf(
        Triple("Köln", Offset(64f, 304f), true), Triple("Dortmund", Offset(114f, 232f), false),
        Triple("Bielefeld", Offset(146f, 164f), false), Triple("Hannover", Offset(222f, 160f), true),
        Triple("Berlin", Offset(318f, 130f), true),
    )
    Canvas(modifier.semantics { contentDescription = "Karte: Strecke Köln – Berlin mit aktueller Zugposition zwischen Bielefeld und Hannover" }) {
        val k = size.width / 390f
        withTransform({ scale(k, k, pivot = Offset.Zero) }) {
            drawRect(c.map, size = Size(390f, 360f))
            for ((p, w) in roads) drawPath(p, c.road, style = Stroke(w))
            drawOval(c.forest, Offset(240f, 166f), Size(120f, 68f))
            drawOval(c.forest, Offset(76f, 94f), Size(88f, 52f))
            for ((p, w) in waters) drawPath(p, c.water, style = Stroke(w))

            val all = Path().apply {
                routePts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
            }
            val done = Path().apply {
                routePts.take(SEG + 1).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
                lineTo(tx, ty)
            }
            val routeStroke = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(all, c.route, style = routeStroke)
            drawPath(done, BrandRed, style = routeStroke)

            routePts.forEachIndexed { i, (x, y) ->
                val r = if (i == 0 || i == SEG + 1 || i == routePts.size - 1) 5f else 3.5f
                drawCircle(c.card, r, Offset(x, y))
                drawCircle(if (i <= SEG) BrandRed else c.ink, r, Offset(x, y), style = Stroke(2.5f))
            }
        }
        // Text separat in Pixeln (sonst skaliert die Glyphen-Rasterung unsauber).
        for ((name, pos, strong) in labels) {
            val color = if (name == "Hannover") c.ink else c.label
            val layout = measurer.measure(
                name,
                ts(11, if (strong) FontWeight.Bold else FontWeight.SemiBold, color).copy(
                    // 11 Karteneinheiten → Pixel → sp
                    fontSize = (11f * k / (density * fontScale)).sp,
                ),
            )
            // SVG-y ist die Grundlinie
            drawText(layout, topLeft = Offset(pos.x * k, pos.y * k - layout.firstBaseline))
        }
    }
}
