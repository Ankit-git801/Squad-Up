package app.squadup.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoYellow

data class AvailabilitySlot(val day: Int, val slot: Int) // day 0..6 (Mon..Sun), slot 0..2

private val DAYS = listOf("M", "T", "W", "T", "F", "S", "S")
private val DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val SLOTS = listOf("AM", "PM", "EVE")
private val SLOT_NAMES = listOf("morning", "afternoon", "evening")

@Composable
fun AvailabilityGrid7x3(
    selectedSlots: List<AvailabilitySlot>,
    onSlotToggle: ((day: Int, slot: Int) -> Unit)? = null,
    isEditable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Neo.colors.surface, shape)
            .border(2.dp, Neo.colors.border, shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(40.dp))
            DAYS.forEach { d ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(d, style = MaterialTheme.typography.labelMedium, color = Neo.colors.muted)
                }
            }
        }
        SLOTS.forEachIndexed { slotIdx, slotName ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(slotName, style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted, modifier = Modifier.width(40.dp))
                DAYS.indices.forEach { dayIdx ->
                    val on = selectedSlots.any { it.day == dayIdx && it.slot == slotIdx }
                    val cell = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .height(32.dp)
                            .clip(cell)
                            .background(if (on) NeoYellow else Neo.colors.surfaceAlt, cell)
                            .border(1.5.dp, Neo.colors.border, cell)
                            .semantics {
                                contentDescription = "${DAY_NAMES[dayIdx]} ${SLOT_NAMES[slotIdx]}"
                                selected = on
                            }
                            .then(
                                if (isEditable && onSlotToggle != null) Modifier.clickable { onSlotToggle(dayIdx, slotIdx) }
                                else Modifier
                            )
                    )
                }
            }
        }
    }
}
