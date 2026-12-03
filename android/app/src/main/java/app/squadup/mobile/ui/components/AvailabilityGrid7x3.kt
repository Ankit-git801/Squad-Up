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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.squadup.mobile.ui.theme.NeoGray
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoYellow

data class AvailabilitySlot(val day: Int, val slot: Int) // day 0..6, slot 0..2

@Composable
fun AvailabilityGrid7x3(
    selectedSlots: List<AvailabilitySlot>,
    onSlotToggle: ((day: Int, slot: Int) -> Unit)? = null,
    isEditable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val slotLabels = listOf("Morn", "Aftn", "Eve")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, NeoInkBlack, RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Day Headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "", modifier = Modifier.size(36.dp, 20.dp))
            days.forEach { dayName ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    )
                }
            }
        }

        // 3 Slot Rows
        slotLabels.forEachIndexed { slotIdx, slotName ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = slotName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    modifier = Modifier.size(36.dp, 24.dp)
                )

                days.forEachIndexed { dayIdx, _ ->
                    val isSelected = selectedSlots.any { it.day == dayIdx && it.slot == slotIdx }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSelected) NeoYellow else NeoGray)
                            .border(1.5.dp, NeoInkBlack, RoundedCornerShape(4.dp))
                            .then(
                                if (isEditable && onSlotToggle != null) {
                                    Modifier.clickable { onSlotToggle(dayIdx, slotIdx) }
                                } else Modifier
                            )
                    )
                }
            }
        }
    }
}
