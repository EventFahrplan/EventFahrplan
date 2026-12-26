package nerd.tuxmobil.fahrplan.congress.favorites

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import info.metadude.android.eventfahrplan.commons.flow.observe
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.ResourceResolver
import nerd.tuxmobil.fahrplan.congress.designsystem.dialogs.ConfirmationDialog
import nerd.tuxmobil.fahrplan.congress.extensions.showToast
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesDestination.ConfirmDeleteAll
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesDestination.Favorites
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.NavigateTo
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.NavigateToSession
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.ShareJson
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesEffect.ShareSimple
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesUiState.Success
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.Multiselect.OnSelectionModeDismiss
import nerd.tuxmobil.fahrplan.congress.favorites.FavoritesViewEvent.OnDeleteAllClick
import nerd.tuxmobil.fahrplan.congress.search.SearchResultParameter.SearchResult
import nerd.tuxmobil.fahrplan.congress.sharing.SessionSharer

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    showInSidePane: Boolean,
    onBack: () -> Unit,
    onNavigateToSession: (String) -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current

    val headerTitle = remember { mutableStateOf("") }
    val multiSelectState = remember(context) {
        MultiSelectState(
            resourceResolving = ResourceResolver(context),
            onUpdateTitleText = { text ->
                headerTitle.value = text
            },
            multiSelectTitle = R.string.choose_to_delete,
            defaultTitle = R.string.favorites_screen_default_title,
            sessionsCountPlurals = R.plurals.favorites_screen_title,
        )
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effects.observe(lifecycleOwner) { effect ->
            when (effect) {
                is NavigateTo -> navController.navigate(effect.destination.route)
                is NavigateToSession -> onNavigateToSession(effect.sessionId)
                is ShareSimple -> SessionSharer.shareSimple(context, effect.formattedSessions)
                is ShareJson -> if (!SessionSharer.shareJson(context, effect.formattedSessions)) {
                    context.showActivityNotFoundError()
                }
                FavoritesEffect.HubAuthenticationFailed ->
                    context.showToast(R.string.hub_favorites_auth_failed, showShort = false)
                FavoritesEffect.HubImportFailed ->
                    context.showToast(R.string.hub_favorites_import_failed, showShort = false)
                is FavoritesEffect.HubImported -> context.showToast(
                    context.getString(R.string.hub_favorites_import_result, effect.result.added, effect.result.unavailable),
                    showShort = false,
                )
            }
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()

    BackHandler(enabled = selectedIds.isNotEmpty()) {
        viewModel.onViewEvent(OnSelectionModeDismiss)
    }

    LaunchedEffect(state, selectedIds) {
        if (state is Success && selectedIds.isEmpty()) {
            multiSelectState.updateTitleText((state as Success).parameters.filterIsInstance<SearchResult>().size)
        }
    }
    LaunchedEffect(selectedIds) {
        multiSelectState.onMultiSelectChanged(selectedIds.size)
    }

    NavHost(
        navController = navController,
        startDestination = Favorites.route,
    ) {
        composable(Favorites.route) {
            FavoritesContent(
                headerTitle = headerTitle.value,
                uiState = state,
                selectedIds = selectedIds,
                showInSidePane = showInSidePane,
                onBack = onBack,
                onViewEvent = viewModel::onViewEvent,
            )
        }
        dialog(ConfirmDeleteAll.route) {
            ConfirmationDialog(
                title = stringResource(R.string.dlg_delete_all_favorites),
                confirmationButtonText = stringResource(R.string.dlg_delete_all_favorites_delete_all),
                onConfirm = {
                    viewModel.onViewEvent(OnDeleteAllClick)
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() },
            )
        }
    }
}

private fun Context.showActivityNotFoundError() {
    showToast(R.string.share_error_activity_not_found, showShort = true)
}
