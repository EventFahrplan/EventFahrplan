package nerd.tuxmobil.fahrplan.congress.designsystem.buttons

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewLightDark
import nerd.tuxmobil.fahrplan.congress.designsystem.buttons.ButtonDefaults.Colors
import nerd.tuxmobil.fahrplan.congress.designsystem.buttons.ButtonDefaults.colors
import nerd.tuxmobil.fahrplan.congress.designsystem.buttons.ButtonDefaults.shape
import nerd.tuxmobil.fahrplan.congress.designsystem.texts.Text
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme
import androidx.compose.material3.Button as Material3Button
import androidx.compose.material3.ButtonDefaults as Material3ButtonDefaults

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = shape(),
    colors: Colors = colors(),
    content: @Composable RowScope.() -> Unit,
) {
    Material3Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors.toMaterial3ButtonColors(),
        content = content,
    )
}

@Composable
private fun Colors.toMaterial3ButtonColors() = Material3ButtonDefaults.buttonColors(
    containerColor = containerColor,
    contentColor = contentColor,
    disabledContainerColor = disabledContainerColor,
    disabledContentColor = disabledContentColor,
)

@PreviewLightDark
@Composable
private fun ButtonEnabledPreview() {
    Button(enabled = true)
}

@PreviewLightDark
@Composable
private fun ButtonDisabledPreview() {
    Button(enabled = false)
}

@Composable
private fun Button(enabled: Boolean) {
    EventFahrplanTheme {
        Button(
            enabled = enabled,
            onClick = {},
        ) {
            Text("Some button text")
        }
    }
}
