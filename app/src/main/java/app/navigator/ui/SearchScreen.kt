package app.navigator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private data class Shortcut(val label: String, val sub: String, val to: String, val icon: LineIcon, val kind: Int)

private val shortcuts = listOf(
    Shortcut("Nach Hause", "Bonn Hbf", "Bonn Hbf", Icons.Home, 0),
    Shortcut("Zur Arbeit", "Düsseldorf Hbf", "Düsseldorf Hbf", Icons.Work, 1),
    Shortcut("Uni", "Aachen West", "Aachen West", Icons.Uni, 2),
    Shortcut("Flughafen", "Köln/Bonn Flugh.", "Köln/Bonn Flughafen", Icons.Plane, 3),
)

@Composable
fun SearchScreen(onOpenLive: () -> Unit, onSearch: (String, String, Boolean) -> Unit) {
    val c = LocalColors.current
    var from by rememberSaveable { mutableStateOf("Köln Hbf") }
    var to by rememberSaveable { mutableStateOf("Berlin Hbf") }
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Ab, 1 = An

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Wohin heute?", style = ts(26, FontWeight.ExtraBold, c.ink, -0.02f), modifier = Modifier.weight(1f))
            CircleButton(Icons.Profile, "Profil", c.card, c.ink)
        }

        RouteCard(
            from = from, to = to,
            onFrom = { from = it }, onTo = { to = it },
            onSwap = { val f = from; from = to; to = f },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Segmented(listOf("Ab", "An"), mode, { mode = it })
            Row(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.card)
                    .clickable { },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LineIconView(Icons.Clock, 15.dp, c.muted)
                Text("Jetzt · ${rememberClock()}", style = ts(13, FontWeight.SemiBold, c.ink), maxLines = 1)
            }
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.card)
                    .clickable { }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("1 · 2. Kl.", style = ts(13, FontWeight.SemiBold, c.ink), maxLines = 1) }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.card)
                    .tap("Weitere Optionen") { },
                contentAlignment = Alignment.Center,
            ) { LineIconView(Icons.Sliders, 18.dp, c.ink) }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BrandRed)
                .clickable { onSearch(from, to, mode == 1) },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Verbindungen suchen", style = ts(17, FontWeight.Bold, Color.White))
            LineIconView(Icons.Arrow, 18.dp, Color.White, 2.4f)
        }

        // Schnellzugriff
        Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Schnellzugriff", style = ts(15, FontWeight.Bold, c.ink), modifier = Modifier.weight(1f))
                Text("Bearbeiten", style = ts(13, FontWeight.SemiBold, c.muted), modifier = Modifier.clickable { })
            }
            // Bricht aus dem 20dp-Rand aus, damit die Liste bis zum Bildschirmrand scrollt.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                LazyRow(
                    Modifier.width(maxWidth + 40.dp).offset(x = (-20).dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shortcuts) { s -> ShortcutCard(s) { to = s.to } }
                    item {
                        Box(
                            Modifier
                                .size(56.dp, 84.dp)
                                .dashedBorder(c.line2, 16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .tap("Schnellzugriff hinzufügen") { },
                            contentAlignment = Alignment.Center,
                        ) { LineIconView(Icons.Plus, 18.dp, c.muted, 2.2f) }
                    }
                }
            }
        }

        Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Deine letzte Fahrt", style = ts(15, FontWeight.Bold, c.ink))
            LastTripCard(onOpenLive)
        }
    }
}

@Composable
private fun rememberClock(): String {
    val fmt = DateTimeFormatter.ofPattern("HH:mm")
    var now by rememberSaveable { mutableStateOf(LocalTime.now().format(fmt)) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now().format(fmt)
            delay(15_000)
        }
    }
    return now
}

@Composable
private fun RouteCard(from: String, to: String, onFrom: (String) -> Unit, onTo: (String) -> Unit, onSwap: () -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .softShadow(shape)
            .clip(shape)
            .background(c.card)
            // Verbindungslinie zwischen den Punkten (left 27 / top 44 / bottom 44 wie im Design).
            .drawBehind {
                drawRect(
                    color = c.line,
                    topLeft = Offset(27.dp.toPx(), 44.dp.toPx()),
                    size = Size(2.dp.toPx(), size.height - 88.dp.toPx()),
                )
            }
            .padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StationField("Von", from, onFrom, ImeAction.Next) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(c.card)
                        .border(3.dp, c.ink, CircleShape),
                )
            }
            Box(
                Modifier
                    .padding(start = 32.dp, end = 56.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.div),
            )
            StationField("Nach", to, onTo, ImeAction.Search) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(BrandRed))
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 2.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(c.card)
                .border(1.dp, c.line, CircleShape)
                .tap("Start und Ziel tauschen", onClick = onSwap),
            contentAlignment = Alignment.Center,
        ) { LineIconView(Icons.Swap, 20.dp, c.ink) }
    }
}

@Composable
private fun StationField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    ime: ImeAction,
    dot: @Composable () -> Unit,
) {
    val c = LocalColors.current
    Row(
        Modifier.heightIn(min = 72.dp).padding(end = 52.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dot()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label.uppercase(), style = ts(12, FontWeight.SemiBold, c.muted, 0.06f))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = ts(30, FontWeight.ExtraBold, c.ink, -0.02f),
                cursorBrush = SolidColor(BrandRed),
                keyboardOptions = KeyboardOptions(imeAction = ime),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ShortcutCard(s: Shortcut, onPick: () -> Unit) {
    val c = LocalColors.current
    val (tint, ink) = when (s.kind) {
        0 -> c.redBg to c.redLink
        1 -> c.blueBg to c.blueInk
        2 -> c.grnBg to c.grnInk
        else -> c.purBg to c.purInk
    }
    Column(
        Modifier
            .size(116.dp, 84.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.card)
            .clickable(onClick = onPick)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(tint),
            contentAlignment = Alignment.Center,
        ) { LineIconView(s.icon, 15.dp, ink, 2.2f) }
        Column {
            Text(s.label, style = ts(13, FontWeight.Bold, c.ink), maxLines = 1)
            Text(s.sub, style = ts(11, FontWeight.Normal, c.muted), maxLines = 1)
        }
    }
}

@Composable
private fun LastTripCard(onOpenLive: () -> Unit) {
    val c = LocalColors.current
    val sub = Color(0xFFB4B9C2)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.hero)
            .clickable(onClick = onOpenLive)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TrainBadge("ICE 945", Color.White, Color(0xFF131821))
                Text("Heute · Gleis 4", style = ts(12, color = sub))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF5A5A)))
                Text("Live · +4 min", style = ts(12, FontWeight.Bold, Color(0xFFFF8A8A)))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text("15:10", style = ts(22, FontWeight.ExtraBold, Color.White))
                Text("Köln Hbf", style = ts(12, color = sub))
            }
            ProgressTrack(0.58f, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("19:36", style = ts(22, FontWeight.ExtraBold, Color.White))
                Text("Berlin Hbf", style = ts(12, color = sub))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF2B313B)))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Nächster Halt: Hannover Hbf 17:56", style = ts(13, color = sub), modifier = Modifier.weight(1f), maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Text("Live verfolgen ›", style = ts(13, FontWeight.Bold, Color.White))
        }
    }
}

@Composable
private fun ProgressTrack(progress: Float, modifier: Modifier) {
    BoxWithConstraints(modifier.height(14.dp), contentAlignment = Alignment.CenterStart) {
        val w = maxWidth
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF3A404B)))
        Box(Modifier.width(w * progress).height(4.dp).clip(RoundedCornerShape(2.dp)).background(BrandRed))
        Box(
            Modifier
                .offset(x = w * progress - 7.dp)
                .size(14.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.dp, BrandRed, CircleShape),
        )
    }
}
