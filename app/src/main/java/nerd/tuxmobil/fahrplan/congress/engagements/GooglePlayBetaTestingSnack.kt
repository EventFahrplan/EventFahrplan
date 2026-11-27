package nerd.tuxmobil.fahrplan.congress.engagements

import android.content.Context
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import nerd.tuxmobil.fahrplan.congress.R
import org.ligi.snackengage.SnackContext
import org.ligi.snackengage.conditions.AfterNumberOfOpportunities
import org.ligi.snackengage.conditions.NeverAgainWhenClickedOnce
import org.ligi.snackengage.conditions.connectivity.IsConnectedViaWiFiOrUnknown
import org.ligi.snackengage.snacks.GooglePlayOpenBetaTestSnack

class GooglePlayBetaTestingSnack(val context: Context) : GooglePlayOpenBetaTestSnack() {

    init {
        overrideTitleText(context.getString(R.string.snack_engage_google_play_beta_testing_title))
        overrideActionText(context.getString(R.string.snack_engage_google_play_beta_testing_action))
        setBackgroundColor(ContextCompat.getColor(context, R.color.engagement_snack_background))
        setActionColor(ContextCompat.getColor(context, R.color.engagement_snack_action))
        setTitleColor(ContextCompat.getColor(context, R.color.engagement_snack_title))
        withConditions(
                NeverAgainWhenClickedOnce(),
                AfterNumberOfOpportunities(21),
                IsConnectedViaWiFiOrUnknown(),
                IsInstalledViaGooglePlay(), // Prevents the snack from being shown for local installs, too!
        )
    }

    override fun createSnackBar(snackContext: SnackContext): Snackbar =
        super.createSnackBar(snackContext).applyTypeface()

}
