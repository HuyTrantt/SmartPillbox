package com.smartpillbox.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartpillbox.app.model.DeviceInfo

private val CyanStart = Color(0xFF2BD7D7)
private val CyanEnd = Color(0xFF08B7C7)
private val CyanText = Color(0xFF09B8C3)
private val BodyText = Color(0xFF163746)
private val MutedText = Color(0xFF708690)
private val FieldBackground = Color(0xFFEEF9FF)
private val IconBackground = Color(0xFFD9F5F8)
private val DividerColor = Color(0xFFE6EEF1)
private val ErrorColor = Color(0xFFD84444)

@Composable
fun DevicePairScreen(
    devices: List<DeviceInfo>,
    isCreating: Boolean,
    errorMessage: String?,
    onSelectDevice: (String) -> Unit,
    onCreateDevice: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.SansSerif
) {
    var deviceName by rememberSaveable { mutableStateOf("") }
    var showCreateForm by rememberSaveable { mutableStateOf(false) }
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        DeviceHeader(
            title = "Quản lý thiết bị",
            fontFamily = fontFamily
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 24.dp,
                end = 20.dp,
                bottom = 20.dp
            )
        ) {
            item {
                Text(
                    text = "SMART PILLBOX",
                    color = CyanText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = fontFamily,
                    letterSpacing = 1.4.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Chọn hộp thuốc",
                    color = BodyText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    lineHeight = 31.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Chọn một thiết bị đã liên kết với tài khoản hoặc tạo thiết bị mới.",
                    color = MutedText,
                    fontSize = 14.sp,
                    fontFamily = fontFamily,
                    lineHeight = 21.sp
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "THIẾT BỊ CỦA BẠN",
                        color = MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = fontFamily,
                        letterSpacing = 1.1.sp
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE6F9FB)
                    ) {
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = devices.size.toString(),
                                color = CyanText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            if (devices.isEmpty()) {
                item {
                    EmptyDeviceCard(fontFamily = fontFamily)
                }
            } else {
                items(
                    items = devices,
                    key = { device -> device.id }
                ) { device ->
                    DeviceItem(
                        device = device,
                        selected = selectedDeviceId == device.id,
                        fontFamily = fontFamily,
                        onClick = {
                            selectedDeviceId = device.id
                            onSelectDevice(device.id)
                        }
                    )

                    Spacer(Modifier.height(10.dp))
                }
            }

            item {
                Spacer(Modifier.height(12.dp))

                AnimatedVisibility(
                    visible = !showCreateForm,
                    modifier = Modifier.fillMaxWidth(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    GradientActionButton(
                        text = "Tạo thiết bị mới",
                        enabled = !isCreating,
                        onClick = {
                            showCreateForm = true
                        },
                        fontFamily = fontFamily
                    )
                }

                AnimatedVisibility(
                    visible = showCreateForm,
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut() + slideOutVertically { it / 3 }
                ) {
                    CreateDeviceForm(
                        deviceName = deviceName,
                        isCreating = isCreating,
                        fontFamily = fontFamily,
                        onDeviceNameChange = { value ->
                            if (value.length <= 40) {
                                deviceName = value
                            }
                        },
                        onCancel = {
                            focusManager.clearFocus()
                            showCreateForm = false
                            deviceName = ""
                        },
                        onCreate = {
                            val trimmedName = deviceName.trim()

                            if (trimmedName.isNotEmpty() && !isCreating) {
                                focusManager.clearFocus()
                                onCreateDevice(trimmedName)
                            }
                        }
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorColor.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = errorMessage,
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 11.dp
                            ),
                            color = ErrorColor,
                            fontSize = 13.sp,
                            fontFamily = fontFamily,
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                TextButton(
                    onClick = onSignOut,
                    enabled = !isCreating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = "Đăng xuất",
                        color = CyanText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceHeader(
    title: String,
    fontFamily: FontFamily
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(CyanStart, CyanEnd)
                )
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily
        )
    }
}

@Composable
private fun DeviceItem(
    device: DeviceInfo,
    selected: Boolean,
    fontFamily: FontFamily,
    onClick: () -> Unit
) {
    val borderColor = if (selected) CyanStart else Color.Transparent
    val backgroundColor = if (selected) {
        Color(0xFFEDFCFC)
    } else {
        FieldBackground
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(13.dp),
            color = IconBackground
        ) {
            Box(contentAlignment = Alignment.Center) {
                PillboxIcon(
                    modifier = Modifier.size(26.dp),
                    color = CyanText
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = device.name,
                color = BodyText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
                maxLines = 1
            )
        }

        Text(
            text = "›",
            color = CyanText,
            fontSize = 28.sp,
            fontWeight = FontWeight.Normal,
            fontFamily = fontFamily
        )
    }
}

@Composable
private fun EmptyDeviceCard(
    fontFamily: FontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FieldBackground)
            .padding(horizontal = 22.dp, vertical = 25.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(14.dp),
            color = IconBackground
        ) {
            Box(contentAlignment = Alignment.Center) {
                PillboxIcon(
                    modifier = Modifier.size(28.dp),
                    color = CyanText
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Chưa có thiết bị",
            color = BodyText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = "Bạn có thể tạo một thiết bị mới để bắt đầu sử dụng ứng dụng.",
            color = MutedText,
            fontSize = 13.sp,
            fontFamily = fontFamily,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun CreateDeviceForm(
    deviceName: String,
    isCreating: Boolean,
    fontFamily: FontFamily,
    onDeviceNameChange: (String) -> Unit,
    onCancel: () -> Unit,
    onCreate: () -> Unit
) {
    Column {
        HorizontalDivider(color = DividerColor)

        Spacer(Modifier.height(18.dp))

        Text(
            text = "TẠO THIẾT BỊ MỚI",
            color = MutedText,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = fontFamily,
            letterSpacing = 1.1.sp
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = deviceName,
            onValueChange = onDeviceNameChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !isCreating,
            singleLine = true,
            label = {
                Text(
                    text = "Tên thiết bị",
                    fontFamily = fontFamily
                )
            },
            placeholder = {
                Text(
                    text = "Ví dụ: Hộp thuốc phòng ngủ",
                    fontFamily = fontFamily
                )
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = FieldBackground,
                unfocusedContainerColor = FieldBackground,
                disabledContainerColor = FieldBackground,

                focusedBorderColor = CyanStart,
                unfocusedBorderColor = Color.Transparent,

                focusedTextColor = CyanText,
                unfocusedTextColor = CyanText,
                disabledTextColor = MutedText,

                cursorColor = CyanText,

                focusedLabelColor = CyanText,
                unfocusedLabelColor = MutedText,

                focusedPlaceholderColor = MutedText,
                unfocusedPlaceholderColor = MutedText
            ),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onCreate() }
            )
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isCreating,
                modifier = Modifier
                    .weight(0.8f)
                    .height(48.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = CyanText
                )
            ) {
                Text(
                    text = "Hủy",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            GradientActionButton(
                text = if (isCreating) "Đang tạo..." else "Tạo thiết bị",
                enabled = deviceName.isNotBlank() && !isCreating,
                loading = isCreating,
                onClick = onCreate,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

@Composable
private fun GradientActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier.fillMaxWidth(),
    loading: Boolean = false
) {
    val shape = RoundedCornerShape(50)

    val gradient = if (enabled) {
        Brush.verticalGradient(colors = listOf(CyanStart, CyanEnd))
    } else {
        Brush.verticalGradient(
            colors = listOf(
                CyanStart.copy(alpha = 0.45f),
                CyanEnd.copy(alpha = 0.45f)
            )
        )
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(48.dp)
            .background(brush = gradient, shape = shape),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.8f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(17.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        }

        Text(
            text = text,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily
        )
    }
}

@Composable
private fun PillboxIcon(
    modifier: Modifier = Modifier,
    color: Color
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.8.dp.toPx()
        val cornerRadius = 4.dp.toPx()

        drawRoundRect(
            color = color,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                cornerRadius,
                cornerRadius
            ),
            style = Stroke(width = strokeWidth)
        )

        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(
                x = 0f,
                y = size.height * 0.38f
            ),
            end = androidx.compose.ui.geometry.Offset(
                x = size.width,
                y = size.height * 0.38f
            ),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(
                x = size.width * 0.5f,
                y = size.height * 0.38f
            ),
            end = androidx.compose.ui.geometry.Offset(
                x = size.width * 0.5f,
                y = size.height
            ),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Preview(
    name = "Device Pair Screen",
    showBackground = true,
    backgroundColor = 0xFFFFFFFF
)
@Composable
private fun DevicePairScreenPreview() {
    MaterialTheme {
        DevicePairScreen(
            devices = listOf(
                DeviceInfo(
                    id = "pillbox_001",
                    name = "Hộp thuốc ESP32",
                    connectionType = "ESP32"
                ),
                DeviceInfo(
                    id = "app_demo",
                    name = "Hộp thuốc phòng ngủ",
                    connectionType = "APP_ONLY"
                )
            ),
            isCreating = false,
            errorMessage = null,
            onSelectDevice = {},
            onCreateDevice = {},
            onSignOut = {}
        )
    }
}