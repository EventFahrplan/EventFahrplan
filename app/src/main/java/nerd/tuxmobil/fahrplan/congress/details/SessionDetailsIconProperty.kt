package nerd.tuxmobil.fahrplan.congress.details

import androidx.annotation.DrawableRes

/**
 * Like [SessionDetailsProperty] but shown with a leading [icon].
 */
data class SessionDetailsIconProperty<T>(
    val value: T,
    val contentDescription: String,
    @DrawableRes val icon: Int,
)
