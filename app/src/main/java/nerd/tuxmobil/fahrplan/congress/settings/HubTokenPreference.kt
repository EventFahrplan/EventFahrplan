package nerd.tuxmobil.fahrplan.congress.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.hub.HubTokenStore
import nerd.tuxmobil.fahrplan.congress.hub.requireHubHttpsUrl
import nerd.tuxmobil.fahrplan.congress.settings.widgets.ClickPreference
import nerd.tuxmobil.fahrplan.congress.settings.widgets.PreferenceCategory

@Composable
internal fun HubTokenPreference() {
    val context = LocalContext.current
    val tokenStore = remember(context) { HubTokenStore(context) }
    val tokenManagementUrl = remember { requireHubHttpsUrl(BuildConfig.HUB_TOKEN_MANAGEMENT_URL).toString() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var configured by remember { mutableStateOf(tokenStore.isConfigured()) }
    var dialogOpen by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    PreferenceCategory(stringResource(R.string.hub_favorites_title)) {
        ClickPreference(
            title = stringResource(R.string.hub_favorites_token_title),
            subtitle = stringResource(
                if (configured) R.string.hub_favorites_token_configured else R.string.hub_favorites_token_not_configured
            ),
            onClick = { error = false; dialogOpen = true },
        )
    }

    if (dialogOpen) {
        AlertDialog(
            onDismissRequest = {
                if (!busy) {
                    token = ""
                    dialogOpen = false
                }
            },
            title = { Text(stringResource(R.string.hub_favorites_token_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.hub_favorites_token_instructions))
                    TextButton(onClick = {
                        uriHandler.openUri(tokenManagementUrl)
                    }) {
                        Text(stringResource(R.string.hub_favorites_token_open_hub))
                    }
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it; error = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.hub_favorites_token_title)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    if (error) Text(stringResource(R.string.hub_favorites_token_storage_failed))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && token.trim().matches(Regex("c3hub_[A-Za-z0-9_-]+")),
                    onClick = {
                        val value = token.trim()
                        busy = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { tokenStore.write(value) }
                                configured = true
                                token = ""
                                dialogOpen = false
                            } catch (_: IOException) {
                                error = true
                            } catch (_: GeneralSecurityException) {
                                error = true
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                if (configured) {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { tokenStore.clear() }
                                configured = false
                                token = ""
                                dialogOpen = false
                            } catch (_: IOException) {
                                error = true
                            } finally {
                                busy = false
                            }
                        }
                    }) { Text(stringResource(R.string.hub_favorites_token_remove)) }
                }
                TextButton(enabled = !busy, onClick = {
                    token = ""
                    dialogOpen = false
                }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}
