package com.smartpillbox.app.ui.screens

import com.smartpillbox.app.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.smartpillbox.app.ui.*
import kotlin.math.min

@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val scale = min(
        1f,
        min(
            configuration.screenWidthDp / 360f,
            configuration.screenHeightDp / 800f,
        ),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(235.dp.scaled(scale)))

            Image(
                painter = painterResource(R.drawable.ic_smart_pillbox),
                contentDescription = "SmartPillbox",
                modifier = Modifier
                    .width(157.dp.scaled(scale))
                    .height(157.dp.scaled(scale)),
                colorFilter = null,
            )

            Spacer(Modifier.height(25.dp.scaled(scale)))

            BrandName(scale)

            Spacer(Modifier.height(89.dp.scaled(scale)))

            Text(
                text = "Quản lý lịch uống thuốc thông minh, nhắc nhở đúng giờ\n" +
                        "và đồng hành cùng sức khỏe của bạn mỗi ngày.",
                modifier = Modifier.width(267.dp.scaled(scale)),
                color = Color(0xFF070707),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Light,
                fontSize = (10f * scale).sp,
                lineHeight = (18f * scale).sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp.scaled(scale)))

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp.scaled(scale)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WelcomeButton(
                    text = "Đăng nhập",
                    background = Brush.verticalGradient(listOf(CyanTop, CyanBottom)),
                    textColor = Color.White,
                    scale = scale,
                    elevated = true,
                    onClick = onLoginClick,
                )
                WelcomeButton(
                    text = "Đăng ký",
                    background = Brush.verticalGradient(
                        listOf(RegisterBackground, RegisterBackground),
                    ),
                    textColor = RegisterText,
                    scale = scale,
                    onClick = onRegisterClick,
                )
            }
        }
    }
}

@Composable
private fun BrandName(scale: Float) {
    val gradient = Brush.verticalGradient(listOf(CyanTop, CyanBottom))
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    brush = gradient,
                    fontWeight = FontWeight.Black,
                ),
            ) {
                append("Smart")
            }
            withStyle(
                SpanStyle(
                    brush = gradient,
                    fontWeight = FontWeight.SemiBold,
                ),
            ) {
                append("Pillbox")
            }
        },
        fontFamily = FontFamily.SansSerif,
        fontSize = (32f * scale).sp,
        lineHeight = (32f * scale).sp,
        letterSpacing = (-1.28f * scale).sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun WelcomeButton(
    text: String,
    background: Brush,
    textColor: Color,
    scale: Float,
    onClick: () -> Unit,
    elevated: Boolean = false,
) {
    val shape = RoundedCornerShape(30.dp.scaled(scale))
    val baseModifier = Modifier
        .width(207.dp.scaled(scale))
        .height(45.dp.scaled(scale))
        .then(
            if (elevated) {
                Modifier.shadow(
                    elevation = 9.dp.scaled(scale),
                    shape = shape,
                    ambientColor = Color(0x2E00BBD3),
                    spotColor = Color(0x2E00BBD3),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(background)
        .clickable(role = Role.Button, onClick = onClick)

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = (24f * scale).sp,
            lineHeight = (36f * scale).sp,
            textAlign = TextAlign.Center,
        )
    }
}

private fun Dp.scaled(scale: Float): Dp = this * scale

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    WelcomeScreen(
        onLoginClick = {},
        onRegisterClick = {},
    )
}
