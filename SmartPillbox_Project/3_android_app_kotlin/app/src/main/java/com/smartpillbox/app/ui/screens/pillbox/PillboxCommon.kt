package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartpillbox.app.ui.formatDateTime
import com.smartpillbox.app.viewmodel.PillboxUiState

internal val PillboxColors = lightColorScheme(
    primary = Color(0xFF007D89),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F3EF),
    onPrimaryContainer = Color(0xFF004F57),
    secondary = Color(0xFF007D89),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F6F5),
    onSecondaryContainer = Color(0xFF004F57),
    tertiary = Color(0xFF00BCCF),
    onTertiary = Color(0xFF00383E),
    background = Color(0xFFF4FBFD),
    onBackground = Color(0xFF19383D),
    surface = Color.White,
    onSurface = Color(0xFF19383D),
    surfaceVariant = Color(0xFFE8F7FC),
    onSurfaceVariant = Color(0xFF4D6870),
    outline = Color(0xFF6F9199),
    outlineVariant = Color(0xFFC7E5EA),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFCE9E7),
    onErrorContainer = Color(0xFF7D211B),
    surfaceTint = Color(0xFF007D89)
)

internal val ToneOk = Color(0xFF167447)
internal val ToneWarn = Color(0xFF8B5700)
internal val ToneBad = Color(0xFFB3261E)
internal val ToneNone = Color(0xFF586F78)

internal fun bannerText(ui: PillboxUiState): String? = when {
    !ui.connected ->
        "Mất kết nối Firebase. Đang hiển thị dữ liệu đã lưu, có thể đã cũ."

    !ui.loading && ui.telemetry == null ->
        "Chưa có dữ liệu từ thiết bị. Hãy bật hộp thuốc và kiểm tra Wi-Fi."

    ui.telemetry != null && !ui.deviceOnline ->
        "Hộp thuốc đang offline, dữ liệu bên dưới có thể đã cũ."

    else -> null
}

@Composable
internal fun SectionCard(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
internal fun Chip(
    text: String,
    dot: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
internal fun NoticeCard(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
internal fun ErrorCard(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Đóng",
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
internal fun LastTakenCard(ui: PillboxUiState) {
    val last = ui.telemetry?.lastTakenAt

    SectionCard("Lần lấy thuốc") {
        Text(
            text = "Lần lấy gần nhất",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (last != null) formatDateTime(last) else "Chưa có dữ liệu",
            fontWeight = FontWeight.SemiBold
        )
    }
}
