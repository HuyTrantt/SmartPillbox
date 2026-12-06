package com.smartpillbox.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartpillbox.app.ui.*

@Composable
fun SetPasswordScreen(
    onBack: () -> Unit,
    onPasswordCreated: (password: String) -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.SansSerif,
    initialPassword: String = "",
    initialConfirmation: String = "",
) {
    var password by remember { mutableStateOf(initialPassword) }
    var confirmation by remember { mutableStateOf(initialConfirmation) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmationVisible by remember { mutableStateOf(false) }

    val canSubmit = password.isNotEmpty() && password == confirmation
    val statusBarHeight = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarHeight)
                .background(StatusBarBackground),
        )

        SetPasswordHeader(
            onBack = onBack,
            fontFamily = fontFamily,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 31.dp)
                .padding(top = 61.dp),
        ) {
            PasswordLabel(
                text = "Password",
                fontFamily = fontFamily,
            )
            Spacer(Modifier.height(9.dp))
            PasswordField(
                value = password,
                onValueChange = { password = it },
                visible = passwordVisible,
                onVisibilityChange = { passwordVisible = !passwordVisible },
                fontFamily = fontFamily,
            )

            Spacer(Modifier.height(42.dp))

            PasswordLabel(
                text = "Confirm Password",
                fontFamily = fontFamily,
            )
            Spacer(Modifier.height(9.dp))
            PasswordField(
                value = confirmation,
                onValueChange = { confirmation = it },
                visible = confirmationVisible,
                onVisibilityChange = { confirmationVisible = !confirmationVisible },
                fontFamily = fontFamily,
            )

            Spacer(Modifier.height(55.dp))

            GradientActionButton(
                text = "Tạo mật khẩu mới",
                enabled = canSubmit,
                onClick = { onPasswordCreated(password) },
                fontFamily = fontFamily,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun SetPasswordHeader(
    onBack: () -> Unit,
    fontFamily: FontFamily,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .background(CyanGradient),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
                .size(38.dp)
                .clip(RoundedCornerShape(50))
                .clickable(
                    role = Role.Button,
                    onClick = onBack,
                ),
        ) {
            BackIcon()
        }

        Text(
            text = "Set Password",
            color = Color.White,
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun PasswordLabel(
    text: String,
    fontFamily: FontFamily,
) {
    Text(
        text = text,
        color = BodyText,
        fontFamily = fontFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onVisibilityChange: () -> Unit,
    fontFamily: FontFamily,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation(mask = '*')
        },
        cursorBrush = SolidColor(CyanText),
        textStyle = TextStyle(
            color = CyanText,
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Normal,
        ),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 11.dp, end = 14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    innerTextField()
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            role = Role.Button,
                            onClick = onVisibilityChange,
                        ),
                ) {
                    VisibilityOffIcon()
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(45.dp)
            .background(
                color = FieldBackground,
                shape = RoundedCornerShape(13.dp),
            ),
    )
}


@Composable
private fun BackIcon() {
    val path = remember {
        PathParser()
            .parsePathString("M9 1L1 8L9 15")
            .toPath()
    }

    Canvas(Modifier.size(width = 10.dp, height = 16.dp)) {
        withTransform({
            scale(size.width / 10f, size.height / 16f, pivot = Offset.Zero)
        }) {
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(
                    width = 2f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
private fun VisibilityOffIcon() {
    val path = remember {
        PathParser().parsePathString(
            "M17.2949 5.17235C19.2613 6.5357 20.5 8.12848 20.5 8.80975" +
                    "C20.5 10.1112 16.3904 13.9876 10.5 13.9876" +
                    "C9.69558 13.9876 8.92437 13.9153 8.19231 13.7872" +
                    "M14.9872 3.87524C13.6341 3.27891 12.1084 2.88017 10.5 2.88017" +
                    "C5.02055 2.88017 0.5 7.50826 0.5 8.80975" +
                    "C0.5 9.74597 2.62656 12.0146 6.01282 13.2142" +
                    "M10.3279 11.4909C11.008 11.5554 11.7134 11.4119 12.3499 11.0343" +
                    "C13.3121 10.4636 13.9024 9.48506 14.0333 8.43388" +
                    "M8.44872 10.6913C8.14727 10.4333 7.88422 10.1172 7.6766 9.74775" +
                    "C6.73189 8.06656 7.29252 5.91683 8.92882 4.9462" +
                    "C10.3584 4.0982 12.136 4.43071 13.1923 5.64932" +
                    "M18.3205 0.5L2.80769 16.5",
        ).toPath()
    }

    Canvas(Modifier.size(width = 21.dp, height = 17.dp)) {
        withTransform({
            scale(size.width / 21f, size.height / 17f, pivot = Offset.Zero)
        }) {
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(CyanTop, CyanBottom),
                    startY = 0.5f,
                    endY = 16.5f,
                ),
                style = Stroke(
                    width = 1f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Preview(
    name = "Set password",
    widthDp = 360,
    heightDp = 800,
    showBackground = true,
)
@Composable
private fun SetPasswordScreenPreview() {
    MaterialTheme {
        SetPasswordScreen(
            onBack = {},
            onPasswordCreated = {},
            initialPassword = "FigmaPassword",
            initialConfirmation = "FigmaPassword",
        )
    }
}
