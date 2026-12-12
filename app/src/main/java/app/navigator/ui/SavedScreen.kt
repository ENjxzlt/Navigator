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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class Status { Late, Platform, OnTime }

private data class SavedTrip(
    val id: String, val train: String, val whenText: String,
    val dep: String, val from: String, val arr: String, val to: String, val dur: String,
    val status: String, val kind: Status, val live: Boolean, val hasRules: Boolean, val commute: Boolean,
)

private val trips = listOf(
    SavedTrip("a", "ICE 945", "Heute · Gl. 4", "15:10", "Köln Hbf", "19:36", "Berlin Hbf", "4:22 h",
        "+4 min · unterwegs", Status.Late, live = true, hasRules = true, commute = false),
    SavedTrip("b", "RE 5", "Mo–Fr · täglich", "07:42", "Bonn Hbf", "08:31", "Düsseldorf Hbf", "0:49 h",
        "Gleis 3 statt 2", Status.Platform, live = false, hasRules = false, commute = true),
    SavedTrip("c", "IC 2013", "Sa, 20. Dez", "09:18", "Köln Hbf", "12:05", "Stuttgart Hbf", "2:47 h",
        "Pünktlich", Status.OnTime, live = false, hasRules = false, commute = false),
    SavedTrip("d", "RB 20", "Mo–Do · täglich", "08:05", "Köln Hbf", "08:58", "Aachen West", "0:53 h",
        "Pünktlich", Status.OnTime, live = false, hasRules = false, commute = true),
)

private val ruleDefs = listOf(
    "delay" to "Verspätung ab 5 min",
    "platform" to "Gleiswechsel",
    "cancel" to "Ausfall",
    "before" to "30 min vor Abfahrt",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(onOpenLive: () -> Unit) {
    val c = LocalColors.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val notify = remember { mutableStateMapOf("a" to true, "b" to true, "c" to false, "d" to false) }
    val rules = remember { mutableStateMapOf("delay" to true, "platform" to true, "cancel" to true, "before" to false) }

    // Wie im Design: der Fahrten-Tab zeigt alle drei Einträge (auch die Pendelfahrt RE 5).
    val oneOff = trips.take(3)
    val commutes = trips.filter { it.commute }
    val shown = if (tab == 0) oneOff else commutes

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
            CircleButton(Icons.Plus, "Fahrt speichern", c.inv, c.invInk, strokeWidth = 2.4f)
        }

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
                Text("RE 5 morgen: Gleiswechsel", style = ts(13, FontWeight.Bold, c.yelInk))
                Text("Abfahrt Bonn Hbf jetzt von Gleis 3 statt 2 · vor 8 min", style = ts(13, color = c.yelInk))
            }
        }

        Segmented(
            listOf("Fahrten · ${oneOff.size}", "Pendelstrecken · ${commutes.size}"),
            tab, { tab = it }, Modifier.fillMaxWidth(), fill = true,
        )

        for (t in shown) {
            val on = notify[t.id] == true
            TripCard(
                t = t,
                notifyOn = on,
                onToggle = { notify[t.id] = !on },
                onOpenLive = onOpenLive,
            ) {
                AnimatedVisibility(t.hasRules && on) {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.div))
                        Text("Benachrichtige mich bei", style = ts(12, FontWeight.SemiBold, c.muted), modifier = Modifier.padding(top = 2.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for ((key, label) in ruleDefs) {
                                val ruleOn = rules[key] == true
                                val shape = RoundedCornerShape(10.dp)
                                Box(
                                    Modifier
                                        .height(32.dp)
                                        .clip(shape)
                                        .background(if (ruleOn) c.inv else c.card)
                                        .border(1.dp, if (ruleOn) c.inv else c.line, shape)
                                        .clickable { rules[key] = !ruleOn }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) { Text(label, style = ts(12, FontWeight.SemiBold, if (ruleOn) c.invInk else c.ink)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripCard(
    t: SavedTrip,
    notifyOn: Boolean,
    onToggle: () -> Unit,
    onOpenLive: () -> Unit,
    extra: @Composable () -> Unit,
) {
    val c = LocalColors.current
    val (statusInk, statusBg) = when (t.kind) {
        Status.Late -> c.redInk to c.redBg
        Status.Platform -> c.yelInk to c.yelBg
        Status.OnTime -> c.grnInk to c.grnBg
    }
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
                TrainBadge(t.train, c.inv, c.invInk)
                Text(t.whenText, style = ts(12, color = c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BellSwitch(notifyOn, "Benachrichtigungen für ${t.train}", onToggle)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(t.dep, style = ts(20, FontWeight.ExtraBold, c.ink))
                Text(t.from, style = ts(12, color = c.muted), maxLines = 1)
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).height(2.dp).background(c.line))
                Text(t.dur, style = ts(11, FontWeight.SemiBold, c.faint))
                Box(Modifier.weight(1f).height(2.dp).background(c.line))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(t.arr, style = ts(20, FontWeight.ExtraBold, c.ink))
                Text(t.to, style = ts(12, color = c.muted), maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { StatusChip(t.status, statusBg, statusInk) }
            if (t.live) {
                Box(
                    Modifier.heightIn(min = 32.dp).clickable(onClick = onOpenLive),
                    contentAlignment = Alignment.Center,
                ) { Text("Live verfolgen ›", style = ts(13, FontWeight.Bold, c.redLink)) }
            }
        }
        extra()
    }
}
