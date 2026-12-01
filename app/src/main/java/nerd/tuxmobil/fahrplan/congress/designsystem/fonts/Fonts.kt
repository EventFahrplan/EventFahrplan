package nerd.tuxmobil.fahrplan.congress.designsystem.fonts

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import nerd.tuxmobil.fahrplan.congress.R

internal val roboto = FontFamily(
    Font(R.font.roboto_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(R.font.roboto_light, weight = FontWeight.Light, style = FontStyle.Normal),
    Font(R.font.roboto_bold, weight = FontWeight.Bold, style = FontStyle.Normal),
    Font(R.font.roboto_black, weight = FontWeight.Black, style = FontStyle.Normal),
)

internal val robotoCondensed = FontFamily(
    Font(R.font.roboto_condensed_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(R.font.roboto_condensed_medium, weight = FontWeight.Medium, style = FontStyle.Normal),
    Font(R.font.roboto_condensed_bold, weight = FontWeight.Bold, style = FontStyle.Normal),
)

internal val hack = FontFamily(
    Font(R.font.hack_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(R.font.hack_italic, weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(R.font.hack_bold, weight = FontWeight.Bold, style = FontStyle.Normal),
    Font(R.font.hack_bold_italic, weight = FontWeight.Bold, style = FontStyle.Italic),
)

internal val jersey = FontFamily(
    Font(R.font.jersey_10_latin_400_normal, weight = FontWeight.Normal, style = FontStyle.Normal),
)
