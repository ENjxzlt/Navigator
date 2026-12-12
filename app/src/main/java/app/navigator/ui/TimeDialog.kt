package app.navigator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.time.LocalDateTime

/** Datum (heute + 6 Tage) und Uhrzeit wählen; „Jetzt“ setzt auf null zurück. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(initial: LocalDateTime?, onDismiss: () -> Unit, onPick: (LocalDateTime?) -> Unit) {
    val c = LocalColors.current
    val start = initial ?: LocalDateTime.now()
    val today = LocalDate.now()
    var dayOffset by remember {
        mutableIntStateOf((start.toLocalDate().toEpochDay() - today.toEpochDay()).toInt().coerceIn(0, 6))
    }
    val state = rememberTimePickerState(start.hour, start.minute, is24Hour = true)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(c.card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Wann?", style = ts(20, FontWeight.ExtraBold, c.ink), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                for (d in 0..2) {
                    val sel = d == dayOffset
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) c.inv else c.seg)
                            .clickable { dayOffset = d },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            dayText(today.plusDays(d.toLong()).atStartOfDay()),
                            style = ts(12, FontWeight.SemiBold, if (sel) c.invInk else c.ink),
                        )
                    }
                }
            }
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = c.seg,
                    selectorColor = BrandRed,
                    timeSelectorSelectedContainerColor = c.redBg,
                    timeSelectorSelectedContentColor = c.redInk,
                    timeSelectorUnselectedContainerColor = c.seg,
                    timeSelectorUnselectedContentColor = c.ink,
                    clockDialUnselectedContentColor = c.ink,
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogButton("Jetzt", c.seg, c.ink, Modifier.weight(1f)) { onPick(null) }
                DialogButton("Übernehmen", BrandRed, androidx.compose.ui.graphics.Color.White, Modifier.weight(1f)) {
                    onPick(today.plusDays(dayOffset.toLong()).atTime(state.hour, state.minute))
                }
            }
        }
    }
}

@Composable
private fun DialogButton(
    label: String, bg: androidx.compose.ui.graphics.Color, ink: androidx.compose.ui.graphics.Color,
    modifier: Modifier, onClick: () -> Unit,
) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = ts(15, FontWeight.Bold, ink)) }
}
