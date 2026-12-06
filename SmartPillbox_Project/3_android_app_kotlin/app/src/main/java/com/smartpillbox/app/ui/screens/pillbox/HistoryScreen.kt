package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartpillbox.app.ui.eventTypeLabel
import com.smartpillbox.app.ui.formatDateTime
import com.smartpillbox.app.viewmodel.PillboxUiState

@Composable
fun HistoryScreen(ui: PillboxUiState) {
    LastTakenCard(ui)
    EventsCard(ui)
}

@Composable
private fun EventsCard(ui: PillboxUiState) {
    SectionCard("Lịch sử sự kiện") {
        if (ui.events.isEmpty()) {
            Text(
                text = "Chưa có sự kiện",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            ui.events.take(20).forEachIndexed { index, event ->
                if (index > 0) {
                    HorizontalDivider()
                }

                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = eventTypeLabel(event.type),
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = formatDateTime(event.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (event.message.isNotEmpty()) {
                        Text(
                            text = event.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}