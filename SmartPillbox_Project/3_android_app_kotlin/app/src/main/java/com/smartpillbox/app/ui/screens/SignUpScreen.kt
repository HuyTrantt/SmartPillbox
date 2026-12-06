package com.smartpillbox.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.smartpillbox.app.ui.*

@Composable
fun SignUpScreen(
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.SansSerif,
    onBack: () -> Unit,
    onSignUp: (email: String, password: String) -> Unit = { _, _ -> },
    onLogin: () -> Unit = {},
) {
    var fullName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        SignUpHeader(fontFamily = fontFamily, onBack = onBack)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 622.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 31.dp)
                    .padding(top = 28.dp, bottom = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(27.dp),
                ) {
                    SignUpField(
                        label = "Họ và tên",
                        value = fullName,
                        placeholder = "Nguyễn Văn A",
                        fontFamily = fontFamily,
                        onValueChange = { fullName = it },
                    )
                    PasswordField(
                        value = password,
                        visible = passwordVisible,
                        fontFamily = fontFamily,
                        onValueChange = { password = it },
                        onToggleVisibility = { passwordVisible = !passwordVisible },
                    )
                    SignUpField(
                        label = "Email",
                        value = email,
                        placeholder = "example@example.com",
                        fontFamily = fontFamily,
                        onValueChange = { email = it },
                    )
                    SignUpField(
                        label = "Số điện thoại",
                        value = phone,
                        placeholder = "0912345678",
                        fontFamily = fontFamily,
                        onValueChange = { phone = it },
                    )
                    SignUpField(
                        label = "Ngày Sinh",
                        value = birthDate,
                        placeholder = "DD / MM / YYYY",
                        startPadding = 42.dp,
                        fontFamily = fontFamily,
                        onValueChange = { birthDate = formatBirthDate(it) },
                    )
                }

                Spacer(Modifier.height(23.dp))
                SubmitButton(
                    submitted = submitted,
                    fontFamily = fontFamily,
                    onClick = {
                        focusManager.clearFocus()
                        if (email.isNotBlank() && password.isNotEmpty()) {
                            submitted = true
                            onSignUp(email.trim(), password)
                        }
                    },
                )
                Spacer(Modifier.height(13.dp))
                LoginPrompt(fontFamily = fontFamily) {
                    submitted = false
                    onLogin()
                }
            }
        }
    }
}

@Composable
private fun SignUpHeader(
    fontFamily: FontFamily,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(AquaTop, AquaBottom)))
            .statusBarsPadding()
            .height(70.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 15.dp)
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Quay lại" },
            contentAlignment = Alignment.Center,
        ) {
            BackIcon()
        }

        Text(
            text = "Tài khoản mới",
            modifier = Modifier.align(Alignment.Center),
            color = Color.White,
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 29.sp, // <-- Khớp với Header của LoginScreen
        )
    }
}

@Composable
private fun SignUpField(
    label: String,
    value: String,
    placeholder: String,
    fontFamily: FontFamily,
    startPadding: Dp = 15.dp, // <-- Đổi từ 12.dp thành 15.dp cho khớp padding LoginTextField
    onValueChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        FieldLabel(text = label, fontFamily = fontFamily)
        InputSurface(
            value = value,
            placeholder = placeholder,
            fontFamily = fontFamily,
            startPadding = startPadding,
            onValueChange = onValueChange,
        )
    }
}

@Composable
private fun PasswordField(
    value: String,
    visible: Boolean,
    fontFamily: FontFamily,
    onValueChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        FieldLabel(text = "Password", fontFamily = fontFamily)
        InputSurface(
            value = value,
            placeholder = "*************",
            fontFamily = fontFamily,
            endPadding = 0.dp,
            visualTransformation = if (visible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation(mask = '*') // <-- Khớp dấu * với LoginScreen
            },
            onValueChange = onValueChange,
            trailingContent = {
                Box(
                    modifier = Modifier
                        .size(45.dp)
                        .clickable(role = Role.Button, onClick = onToggleVisibility)
                        .semantics {
                            contentDescription = if (visible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    VisibilityOffIcon(Modifier.size(width = 21.dp, height = 17.dp))
                }
            },
        )
    }
}

@Composable
private fun FieldLabel(
    text: String,
    fontFamily: FontFamily,
) {
    Text(
        text = text,
        color = TextPrimary, // <-- Dùng chung màu chữ với LoginScreen
        fontFamily = fontFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium, // <-- Khớp độ đậm với FieldLabel của LoginScreen (đổi thành FontWeight.Bold nếu muốn in đậm hơn)
        lineHeight = 24.sp, // <-- Khớp lineHeight 24.sp với LoginScreen
    )
}

@Composable
private fun InputSurface(
    value: String,
    placeholder: String,
    fontFamily: FontFamily,
    onValueChange: (String) -> Unit,
    startPadding: Dp = 15.dp,
    endPadding: Dp = 10.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(45.dp),
        singleLine = true,
        visualTransformation = visualTransformation,
        textStyle = TextStyle(
            color = Aqua, // <-- Khớp màu chữ nhập với LoginScreen
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 24.sp,
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(13.dp))
                    .background(FieldBackground)
                    .padding(start = startPadding, end = endPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = Aqua.copy(alpha = 0.5f),
                            fontFamily = fontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 24.sp,
                        )
                    }
                    innerTextField()
                }
                trailingContent?.invoke()
            }
        },
    )
}

@Composable
private fun SubmitButton(
    submitted: Boolean,
    fontFamily: FontFamily,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(100.dp)
    Box(
        modifier = Modifier
            .width(191.dp)
            .height(45.dp)
            .clip(shape)
            .background(
                if (submitted) {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                } else {
                    Brush.verticalGradient(listOf(AquaTop, AquaBottom))
                },
            )
            .then(if (submitted) Modifier.border(1.dp, AquaTop, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Đăng ký",
            color = if (submitted) TextPrimary else Color.White,
            fontFamily = fontFamily,
            fontSize = if (submitted) 17.sp else 24.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (submitted) (-0.085).sp else (-0.12).sp,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun LoginPrompt(
    fontFamily: FontFamily,
    onLogin: () -> Unit,
) {
    Row(
        modifier = Modifier.clickable(onClick = onLogin),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Bạn đã có tài khoản? ",
            color = TextPrimary,
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Light,
            lineHeight = 15.sp,
        )
        Text(
            text = "Đăng nhập",
            color = Aqua,
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun BackIcon() {
    Canvas(Modifier.size(width = 10.dp, height = 16.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.9f, size.height * 0.06f)
            lineTo(size.width * 0.1f, size.height * 0.5f)
            lineTo(size.width * 0.9f, size.height * 0.94f)
        }
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun VisibilityOffIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
        val brush = Brush.verticalGradient(listOf(AquaTop, AquaBottom))
        drawOval(
            brush = brush,
            topLeft = Offset(1.dp.toPx(), 4.dp.toPx()),
            size = Size(size.width - 2.dp.toPx(), 10.dp.toPx()),
            style = stroke,
        )
        drawCircle(
            brush = brush,
            radius = 3.2.dp.toPx(),
            center = center,
            style = stroke,
        )
        drawLine(
            brush = brush,
            start = Offset(size.width - 2.dp.toPx(), 0f),
            end = Offset(2.dp.toPx(), size.height),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun formatBirthDate(input: String): String {
    val digits = input.filter(Char::isDigit).take(8)
    return buildList {
        if (digits.isNotEmpty()) add(digits.take(2))
        if (digits.length > 2) add(digits.substring(2).take(2))
        if (digits.length > 4) add(digits.substring(4))
    }.joinToString(" / ")
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun SignUpScreenPreview() {
    SignUpScreen(onBack = {})
}