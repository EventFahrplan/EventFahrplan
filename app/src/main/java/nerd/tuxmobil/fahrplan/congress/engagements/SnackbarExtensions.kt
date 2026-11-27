package nerd.tuxmobil.fahrplan.congress.engagements

import android.widget.TextView
import com.google.android.material.R
import com.google.android.material.snackbar.Snackbar
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.extensions.requireViewByIdCompat
import nerd.tuxmobil.fahrplan.congress.utils.Font
import nerd.tuxmobil.fahrplan.congress.utils.TypefaceFactory

fun Snackbar.applyTypeface() = apply {
    @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
    val font = if (BuildConfig.FLAVOR == "ccc40c3") Font.Hack.Regular else Font.Roboto.Regular
    val typeface = TypefaceFactory.getNewInstance(view.context).getTypeface(font)
    view.requireViewByIdCompat<TextView>(R.id.snackbar_text).typeface = typeface
    view.requireViewByIdCompat<TextView>(R.id.snackbar_action).typeface = typeface
}