package com.smartpillbox.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.ui.screens.pillbox.*
import com.smartpillbox.app.viewmodel.PillboxViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.smartpillbox.app.reminder.MedicationReminderScheduler

/**
 * Tính thời điểm uống thuốc tiếp theo từ schedule1 và schedule2.
 *
 * Đầu vào: giờ dạng HH:mm hoặc --:--
 * Đầu ra: Unix timestamp milliseconds hoặc null nếu không có lịch.
 *
 * Sử dụng múi giờ địa phương của điện thoại.
 */

private enum class PillboxTab(
    val label: String,
    val icon: ImageVector
) {
    Overview("Tổng quan", Icons.Default.Home),
    Schedule("Lịch thuốc", Icons.Default.Schedule),
    Controls("Điều khiển", Icons.Default.Tune),
    Progress("Tiến độ", Icons.Default.DateRange)
}

@Composable
fun PillboxScreen(
    viewModel: PillboxViewModel,
    deviceId: String,
    onChangeDevice: () -> Unit,
    onSignOut: (() -> Unit)?
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val config = ui.config ?: PillboxConfig()

    val reminderContext = LocalContext.current.applicationContext

    LaunchedEffect(
        deviceId,
        ui.config?.schedule1,
        ui.config?.schedule2
    ) {
        val actualConfig = ui.config ?: return@LaunchedEffect

        MedicationReminderScheduler.sync(
            context = reminderContext,
            deviceId = deviceId,
            schedule1 = actualConfig.schedule1,
            schedule2 = actualConfig.schedule2
        )
    }

    var selectedName by rememberSaveable {
        mutableStateOf(PillboxTab.Overview.name)
    }

    val selected = PillboxTab.values()
        .firstOrNull { it.name == selectedName }
        ?: PillboxTab.Overview

    val overviewScroll = rememberScrollState()
    val scheduleScroll = rememberScrollState()
    val controlsScroll = rememberScrollState()
    val historyScroll = rememberScrollState()
    var showHistoryDetail by rememberSaveable { mutableStateOf(false) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }

    val scroll = when {
        selected == PillboxTab.Progress && showHistoryDetail -> historyScroll
        else -> when (selected) {
            PillboxTab.Overview -> overviewScroll
            PillboxTab.Schedule -> scheduleScroll
            PillboxTab.Controls -> controlsScroll
            PillboxTab.Progress -> historyScroll
        }
    }

    MaterialTheme(colorScheme = PillboxColors) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    PillboxTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = selected == tab,
                            onClick = {
                                selectedName = tab.name
                                showHistoryDetail = false
                                showCalendar = false
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SMART PILLBOX",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = when {
                                    selected == PillboxTab.Progress && showHistoryDetail -> "Lịch sử sự kiện"
                                    selected == PillboxTab.Progress && showCalendar -> "Lịch uống thuốc"
                                    else -> selected.label
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (selected == PillboxTab.Progress && (showHistoryDetail || showCalendar)) {
                                Text(
                                    text = "← Tiến độ",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .clickable {
                                            showHistoryDetail = false
                                            showCalendar = false
                                        }
                                        .padding(vertical = 2.dp, horizontal = 4.dp)
                                )
                            }
                            Text(
                                text = "Đổi thiết bị",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .clickable(onClick = onChangeDevice)
                                    .padding(vertical = 2.dp, horizontal = 4.dp)
                            )

                            if (onSignOut != null) {
                                Text(
                                    text = "Đăng xuất",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .clickable(onClick = onSignOut)
                                        .padding(vertical = 2.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }

                bannerText(ui)?.let { text ->
                    NoticeCard(
                        text = text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                ui.error?.let { message ->
                    ErrorCard(
                        message = message,
                        onDismiss = viewModel::clearError,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                key(selected, showHistoryDetail) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scroll)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selected) {
                            PillboxTab.Overview -> OverviewScreen(
                                ui = ui,
                                deviceId = deviceId,

                            )
                            PillboxTab.Schedule -> ScheduleScreen(
                                config = config,
                                vm = viewModel
                            )

                            PillboxTab.Controls -> ControlsScreen(
                                ui = ui,
                                config = config,
                                vm = viewModel
                            )

                            PillboxTab.Progress -> {
                                when {
                                    showHistoryDetail -> HistoryScreen(ui)
                                    showCalendar -> CalendarScreen(ui = ui)
                                    else -> ProgressScreen(
                                        ui = ui,
                                        onOpenHistory = { showHistoryDetail = true },
                                        onOpenCalendar = { showCalendar = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}