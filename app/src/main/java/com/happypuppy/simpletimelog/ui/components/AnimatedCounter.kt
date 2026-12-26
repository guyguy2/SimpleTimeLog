package com.happypuppy.simpletimelog.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import kotlin.math.roundToInt

@Composable
fun AnimatedCounter(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    durationMillis: Int = 450,
) {
    val reducedMotion = LocalReducedMotion.current
    val animatable = remember { Animatable(value.toFloat()) }
    LaunchedEffect(value, reducedMotion) {
        if (reducedMotion) {
            animatable.snapTo(value.toFloat())
        } else {
            animatable.animateTo(value.toFloat(), tween(durationMillis = durationMillis))
        }
    }
    Text(
        text = animatable.value.roundToInt().toString(),
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
    )
}
