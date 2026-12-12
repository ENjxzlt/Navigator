package app.navigator.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Tab { Search, Saved, Live, Tickets }

/** Klickbar mit Ripple-freiem Feedback-Verzicht wie im Design; Rolle für TalkBack. */
fun Modifier.tap(label: String? = null, role: Role = Role.Button, onClick: () -> Unit): Modifier =
    this
        .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
        .clickable(role = role, onClick = onClick)

/** Weicher Kartenschatten wie `0 8px 24px rgba(19,24,33,.06)`. */
fun Modifier.softShadow(shape: Shape, elevation: Dp = 6.dp): Modifier =
    shadow(elevation, shape, ambientColor = Color(0x22131821), spotColor = Color(0x22131821))

/** Gestrichelter Rahmen (`1.5px dashed`). */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.5.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = w,
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.5f * w / 1.5f, 3f * w / 1.5f)),
        ),
    )
}

@Composable
fun CircleButton(
    icon: LineIcon,
    label: String,
    bg: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2f,
    iconSize: Dp = 20.dp,
    onClick: () -> Unit = {},
) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
            .tap(label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LineIconView(icon, iconSize, ink, strokeWidth) }
}

/** Zugnummer-Badge (`ICE 945`). */
@Composable
fun TrainBadge(text: String, bg: Color, ink: Color) {
    Text(
        text,
        style = ts(12, FontWeight.ExtraBold, ink),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/** Segment-Umschalter mit grauer Schiene (`seg`) und aktivem Segment (`segOn`). */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fill: Boolean = false,
) {
    val c = LocalColors.current
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.seg)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val bg by animateColorAsState(if (i == selected) c.segOn else Color.Transparent, label = "seg")
            Box(
                Modifier
                    .then(if (fill) Modifier.weight(1f) else Modifier)
                    .height(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = ts(13, FontWeight.SemiBold, c.ink)) }
        }
    }
}

/** Glocken-Schalter 52×32 aus „Gespeichert“. */
@Composable
fun BellSwitch(on: Boolean, label: String, onToggle: () -> Unit) {
    val c = LocalColors.current
    val track by animateColorAsState(if (on) BrandRed else c.line2, label = "track")
    val knob by animateDpAsState(if (on) 23.dp else 3.dp, label = "knob")
    Box(
        Modifier
            .size(52.dp, 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(track)
            .semantics { contentDescription = label }
            .clickable(role = Role.Switch, onClick = onToggle),
    ) {
        Box(
            Modifier
                .offset(x = knob, y = 3.dp)
                .size(26.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(c.card),
            contentAlignment = Alignment.Center,
        ) { LineIconView(Icons.Bell, 13.dp, if (on) BrandRed else c.faint, 2.4f) }
    }
}

@Composable
fun StatusChip(text: String, bg: Color, ink: Color, size: Int = 12, weight: FontWeight = FontWeight.Bold) {
    Text(
        text,
        style = ts(size, weight, ink),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
fun BottomNav(current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalColors.current
    Column(modifier.fillMaxWidth().background(c.nav)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.seg))
        Row(
            Modifier
                .fillMaxWidth()
                .height(65.dp),
        ) {
            NavItem(Tab.Search, "Suche", Icons.Search, Icons.Search, current, onSelect)
            NavItem(Tab.Saved, "Gespeichert", Icons.Bookmark, Icons.BookmarkFilled, current, onSelect)
            NavItem(Tab.Live, "Live", Icons.Live, Icons.LiveActive, current, onSelect)
            NavItem(Tab.Tickets, "Tickets", Icons.Ticket, Icons.Ticket, current, onSelect)
        }
        Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars))
    }
}

@Composable
private fun RowScope.NavItem(
    tab: Tab, label: String, icon: LineIcon, activeIcon: LineIcon, current: Tab, onSelect: (Tab) -> Unit,
) {
    val c = LocalColors.current
    val active = tab == current
    val color = if (active) BrandRed else c.muted
    Column(
        Modifier
            .weight(1f)
            .height(65.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
            ) { onSelect(tab) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        LineIconView(if (active) activeIcon else icon, 22.dp, color, if (active && tab == Tab.Search || active && tab == Tab.Live) 2.2f else 2f)
        Text(label, style = ts(11, if (active) FontWeight.Bold else FontWeight.SemiBold, color))
    }
}
