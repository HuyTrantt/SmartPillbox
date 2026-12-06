package com.smartpillbox.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartpillbox.app.ui.*

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.SansSerif,
    onBack: () -> Unit = {},
    onLogin: (email: String, password: String) -> Unit = { _, _ -> },
    onForgotPassword: () -> Unit = {},
    onRegister: () -> Unit = {},
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState()),
    ) {
        Header(fontFamily = fontFamily, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 31.dp),
        ) {
            Spacer(Modifier.height(33.dp))
            Text(
                text = "Đăng nhập để theo dõi lịch uống thuốc và quản lý hộp thuốc\nthông minh của bạn.",
                color = TextPrimary,
                fontFamily = fontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 15.sp,
                letterSpacing = (-0.06).sp,
            )

            Spacer(Modifier.height(70.dp))
            FieldLabel(text = "Email", fontFamily = fontFamily)
            Spacer(Modifier.height(7.dp))
            LoginTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "example@example.com",
                fontFamily = fontFamily,
                keyboardType = KeyboardType.Email,
            )

            Spacer(Modifier.height(27.dp))
            FieldLabel(text = "Password", fontFamily = fontFamily)
            Spacer(Modifier.height(7.dp))
            LoginTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "*************",
                fontFamily = fontFamily,
                keyboardType = KeyboardType.Password,
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation(mask = '*')
                },
                trailingContent = {
                    PasswordVisibilityIcon(
                        visible = passwordVisible,
                        onClick = { passwordVisible = !passwordVisible },
                    )
                },
            )

            Text(
                text = "Quên mật khẩu",
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(onClick = onForgotPassword)
                    .padding(top = 8.dp),
                color = Aqua,
                fontFamily = fontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp,
            )

            Spacer(Modifier.height(37.dp))
            LoginButton(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                fontFamily = fontFamily,
                onClick = { onLogin(email, password) },
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = buildAnnotatedString {
                    append("Bạn chưa có tài khoản? ")
                    withStyle(
                        SpanStyle(
                            color = Aqua,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.None,
                        ),
                    ) {
                        append("Đăng ký")
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onRegister),
                color = TextPrimary,
                fontFamily = fontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Header(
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
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 27.dp)
                .size(24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onBack,
                ),
        ) {
            val arrow = Path().apply {
                moveTo(size.width * 0.65f, size.height * 0.21f)
                lineTo(size.width * 0.32f, size.height * 0.50f)
                lineTo(size.width * 0.65f, size.height * 0.79f)
            }
            drawPath(
                path = arrow,
                color = Color.White,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        Text(
            text = "Hello!",
            modifier = Modifier.align(Alignment.Center),
            color = Color.White,
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 29.sp,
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
        color = TextPrimary,
        fontFamily = fontFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 24.sp,
    )
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    fontFamily: FontFamily,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(45.dp),
        textStyle = androidx.compose.ui.text.TextStyle(
            color = Aqua,
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 24.sp,
        ),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = keyboardType,
        ),
        singleLine = true,
        visualTransformation = visualTransformation,
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FieldBackground, RoundedCornerShape(13.dp))
                    .padding(start = 15.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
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
                if (trailingContent != null) {
                    Spacer(Modifier.width(8.dp))
                    trailingContent()
                }
            }
        },
    )
}

@Composable
private fun PasswordVisibilityIcon(
    visible: Boolean,
    onClick: () -> Unit,
) {
    Canvas(
        modifier = Modifier
            .size(24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        val stroke = 1.dp.toPx()
        val eye = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.50f)
            cubicTo(
                size.width * 0.26f,
                size.height * 0.20f,
                size.width * 0.74f,
                size.height * 0.20f,
                size.width * 0.92f,
                size.height * 0.50f,
            )
            cubicTo(
                size.width * 0.74f,
                size.height * 0.80f,
                size.width * 0.26f,
                size.height * 0.80f,
                size.width * 0.08f,
                size.height * 0.50f,
            )
        }
        drawPath(eye, Color.Black, style = Stroke(width = stroke))
        drawCircle(
            color = Color.Black,
            radius = size.minDimension * 0.13f,
            center = center,
            style = Stroke(width = stroke),
        )
        if (!visible) {
            drawLine(
                color = Color.Black,
                start = Offset(size.width * 0.86f, size.height * 0.12f),
                end = Offset(size.width * 0.14f, size.height * 0.88f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun LoginButton(
    modifier: Modifier = Modifier,
    fontFamily: FontFamily,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .width(191.dp)
            .height(45.dp)
            .background(
                brush = Brush.verticalGradient(listOf(AquaTop, AquaBottom)),
                shape = RoundedCornerShape(100.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Đăng nhập",
            color = Color.White,
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
            letterSpacing = (-0.12).sp,
        )
    }
}
