package nerd.tuxmobil.fahrplan.congress.designsystem.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.designsystem.texts.Text

@Composable
fun AlertDialogTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
    Text(
        text = if (BuildConfig.FLAVOR == "ccc40c3") text.uppercase() else text,
        modifier = modifier,
    )
}
