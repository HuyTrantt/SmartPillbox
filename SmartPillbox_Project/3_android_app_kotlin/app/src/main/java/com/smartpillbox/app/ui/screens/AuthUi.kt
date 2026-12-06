package com.smartpillbox.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartpillbox.app.ui.*

@Composable
internal fun GradientHeader(
    title: String,
    fontFamily: FontFamily,
    onBack: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .background(CyanGradient),
    ) {
        if (onBack != null) {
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
        }

        Text(
            text = title,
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
internal fun InputLabel(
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
internal fun GradientActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
            .width(269.dp)
            .height(44.dp)
            .background(CyanGradient, RoundedCornerShape(100.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.72f),
                fontFamily = fontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                letterSpacing = (-0.12).sp,
                textAlign = TextAlign.Center,
            )
        }
    }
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
