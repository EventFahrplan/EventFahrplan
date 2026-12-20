package nerd.tuxmobil.fahrplan.congress.designsystem.buttons

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme

object ButtonDefaults {

    @Composable
    fun shape(
        cornerRadius: Dp = 6.dp,
    ) = if (cornerRadius == Dp.Unspecified)
        ButtonDefaults.shape
    else
        RoundedCornerShape(cornerRadius)

    @Immutable
    data class Colors(
        val containerColor: Color,
        val contentColor: Color,
        val disabledContainerColor: Color,
        val disabledContentColor: Color,
    )

    /**
     * The disabled colors default to a nearly unsaturated, translucent [containerColor]
     * with dimmed text so that a disabled button is clearly distinguishable from an
     * enabled one, in light and dark theme.
     */
    @Composable
    fun colors(
        containerColor: Color = EventFahrplanTheme.colorScheme.buttonContainer,
        contentColor: Color = EventFahrplanTheme.colorScheme.buttonContent,
        disabledContainerColor: Color = containerColor
            .desaturated(saturationFactor = 0.15f)
            .copy(alpha = 0.38f),
        disabledContentColor: Color = EventFahrplanTheme.colorScheme.onSurface
            .copy(alpha = 0.5f),
    ) = Colors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor,
    )

}

private fun Color.desaturated(saturationFactor: Float, valueFactor: Float = 1f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return Color.hsv(
        hue = hsv[0],
        saturation = (hsv[1] * saturationFactor).coerceIn(0f, 1f),
        value = (hsv[2] * valueFactor).coerceIn(0f, 1f),
        alpha = alpha,
    )
}

