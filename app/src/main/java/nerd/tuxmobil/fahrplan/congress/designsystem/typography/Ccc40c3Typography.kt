package nerd.tuxmobil.fahrplan.congress.designsystem.typography

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration.Companion.None
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.designsystem.fonts.jersey
import nerd.tuxmobil.fahrplan.congress.extensions.toTextUnit
import androidx.compose.material3.Typography as Material3Typography

@Composable
internal fun createCcc40c3Typography(
    typography: Material3Typography,
    fontFamily: FontFamily,
): Typography {
    val base = typography.withFontFamily(fontFamily)
    val sessionDetailsTitleColor = if (isSystemInDarkTheme()) Color(0xFFEB6F83) else Color(0xFFF28931)
    return Typography(
        displayLarge = base.displayLarge,
        displayMedium = base.displayMedium,
        displaySmall = base.displaySmall,
        headlineLarge = base.headlineLarge,
        headlineMedium = base.headlineMedium,
        headlineSmall = base.headlineSmall,
        titleLarge = base.titleLarge,
        titleMedium = base.titleMedium,
        titleSmall = base.titleSmall,
        bodyLarge = base.bodyLarge.copy(
            fontSize = 15.sp,
        ),
        bodyMedium = base.bodyMedium,
        bodySmall = base.bodySmall,
        labelLarge = base.labelLarge,
        labelMedium = base.labelMedium,
        labelSmall = base.labelSmall,

        alertDialogTitle = TextStyle(
            fontFamily = jersey,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = 34.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.025.em,
            textDecoration = None,
        ),
        preferenceCategoryTitle = TextStyle(
            fontFamily = jersey,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = 24.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.025.em,
            textDecoration = None,
        ),
        preferenceTitle = base.titleLarge.copy(
            fontSize = 16.sp,
        ),
        sessionCardTitle = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_title).toTextUnit(),
            lineHeight = 20.sp,
            letterSpacing = 0.em,
            textDecoration = None,
        ),
        sessionCardSubtitle = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_subtitle).toTextUnit(),
            letterSpacing = 0.em,
            textDecoration = None,
        ),
        sessionCardSpeakerNames = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_speakers).toTextUnit(),
            lineHeight = 28.sp,
            letterSpacing = 0.em,
            textDecoration = None,
        ),
        sessionCardLanguages = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_languages).toTextUnit(),
            letterSpacing = 0.em,
            textDecoration = None,
        ),
        sessionCardTrackNames = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_track).toTextUnit(),
            letterSpacing = 0.em,
            textDecoration = None,
        ),
        sessionDetailsTitle = TextStyle(
            color = sessionDetailsTitleColor,
            fontFamily = jersey,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = 34.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.025.em,
            textDecoration = None,
        ),
        sessionDetailsHeadline1 = base.displayLarge.copy(
            fontSize = 24.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline2 = base.displayMedium.copy(
            fontSize = 22.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline3 = base.displaySmall.copy(
            fontSize = 20.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline4 = base.headlineMedium.copy(
            fontSize = 18.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline5 = base.headlineSmall.copy(
            fontSize = 17.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline6 = base.titleLarge.copy(
            fontSize = 16.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
        )
    )
}
