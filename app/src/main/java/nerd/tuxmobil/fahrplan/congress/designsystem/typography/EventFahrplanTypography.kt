package nerd.tuxmobil.fahrplan.congress.designsystem.typography

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration.Companion.None
import androidx.compose.ui.unit.sp
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.designsystem.fonts.roboto
import nerd.tuxmobil.fahrplan.congress.designsystem.fonts.robotoCondensed
import nerd.tuxmobil.fahrplan.congress.designsystem.resources.floatResource
import nerd.tuxmobil.fahrplan.congress.extensions.toTextUnit
import androidx.compose.material3.Typography as Material3Typography

@Composable
internal fun createEventFahrplanTypography(typography: Material3Typography): Typography {
    return Typography(
        displayLarge = typography.displayLarge,
        displayMedium = typography.displayMedium,
        displaySmall = typography.displaySmall,
        headlineLarge = typography.headlineLarge,
        headlineMedium = typography.headlineMedium,
        headlineSmall = typography.headlineSmall,
        titleLarge = typography.titleLarge,
        titleMedium = typography.titleMedium,
        titleSmall = typography.titleSmall,
        bodyLarge = typography.bodyLarge,
        bodyMedium = typography.bodyMedium,
        bodySmall = typography.bodySmall,
        labelLarge = typography.labelLarge,
        labelMedium = typography.labelMedium,
        labelSmall = typography.labelSmall,

        alertDialogTitle = typography.headlineSmall,
        preferenceCategoryTitle = typography.titleSmall,
        preferenceTitle = typography.titleLarge.copy(
            fontSize = 16.sp,
        ),
        sessionCardTitle = typography.bodyLarge.copy(
            fontFamily = robotoCondensed,
            fontWeight = FontWeight.Medium,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_title).toTextUnit(),
            textDecoration = None,
        ),
        sessionCardSubtitle = typography.bodyLarge.copy(
            fontFamily = robotoCondensed,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_subtitle).toTextUnit(),
            textDecoration = None,
        ),
        sessionCardSpeakerNames = typography.bodyLarge.copy(
            fontFamily = robotoCondensed,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_speakers).toTextUnit(),
            textDecoration = None,
        ),
        sessionCardLanguages = typography.bodyLarge.copy(
            fontFamily = robotoCondensed,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_languages).toTextUnit(),
            textDecoration = None,
        ),
        sessionCardTrackNames = typography.bodyLarge.copy(
            fontFamily = robotoCondensed,
            fontWeight = FontWeight.Medium,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_drawable_track).toTextUnit(),
            textDecoration = None,
        ),
        sessionDetailsTitle = typography.bodyLarge.copy(
            fontFamily = roboto,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Normal,
            fontSize = dimensionResource(R.dimen.session_details_title).toTextUnit(),
            lineHeight = dimensionResource(R.dimen.session_details_title).toTextUnit()
                .times(floatResource(R.dimen.session_details_title_line_spacing_multiplier)),
            textDecoration = None,
        ),
        sessionDetailsHeadline1 = typography.displayLarge.copy(
            fontSize = 28.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline2 = typography.displayMedium.copy(
            fontSize = 26.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline3 = typography.displaySmall.copy(
            fontSize = 24.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline4 = typography.headlineMedium.copy(
            fontSize = 22.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline5 = typography.headlineSmall.copy(
            fontSize = 21.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Bold,
        ),
        sessionDetailsHeadline6 = typography.titleLarge.copy(
            fontSize = 20.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}
