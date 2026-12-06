package io.appfactory.ohmbench.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.platform.AppLocaleManager
import io.appfactory.ohmbench.platform.AuthProvider
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.screens.bench.DeleteAccountStep
import io.appfactory.ohmbench.ui.screens.bench.DeleteAccountUiState

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_logout_button"),
            ) {
                Text(stringResource(R.string.dialog_logout_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_logout_button")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearBenchDataDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_clear_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_clear_cache_button"),
            ) {
                Text(stringResource(R.string.dialog_clear_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_clear_cache_button")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun DeleteAccountHostDialog(
    deleteState: DeleteAccountUiState,
    onToggleClearLocal: (Boolean) -> Unit,
    onAdvanceFinal: () -> Unit,
    onConfirmDelete: () -> Unit,
    onReauthGoogle: () -> Unit,
    onReauthEmail: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    when (deleteState.step) {
        DeleteAccountStep.NONE -> Unit
        DeleteAccountStep.CONFIRM_FIRST ->
            DeleteStepOneDialog(
                clearLocal = deleteState.clearLocalData,
                onToggleClearLocal = onToggleClearLocal,
                onContinue = onAdvanceFinal,
                onDismiss = onDismiss,
            )
        DeleteAccountStep.CONFIRM_FINAL ->
            DeleteStepFinalDialog(
                deleteState = deleteState,
                onConfirm = onConfirmDelete,
                onDismiss = onDismiss,
            )
        DeleteAccountStep.REAUTH_REQUIRED ->
            DeleteReauthDialog(
                deleteState = deleteState,
                onReauthGoogle = onReauthGoogle,
                onReauthEmail = onReauthEmail,
                onDismiss = onDismiss,
            )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteStepOneDialog(
    clearLocal: Boolean,
    onToggleClearLocal: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_delete1_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete1_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = clearLocal,
                        onCheckedChange = onToggleClearLocal,
                        modifier = Modifier.testTag("delete_clear_local_checkbox"),
                    )
                    Text(
                        text = stringResource(R.string.dialog_delete1_checkbox),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (!DistributionInfo.IS_FOSS) {
                    val context = LocalContext.current
                    val deleteUrl = stringResource(R.string.delete_account_url)
                    TextButton(
                        onClick = { openExternalWebUrl(context, deleteUrl) },
                        modifier = Modifier.testTag("delete_account_web_link_button"),
                    ) {
                        Text(stringResource(R.string.settings_btn_delete_account))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("delete_step1_continue_button"),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("delete_step1_cancel_button")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteStepFinalDialog(deleteState: DeleteAccountUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!deleteState.isBusy) onDismiss() },
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_delete_final_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_final_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                deleteState.errorMessage?.let { err ->
                    Text(
                        err.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !deleteState.isBusy,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("delete_final_confirm_button"),
            ) {
                Text(
                    stringResource(
                        if (deleteState.isBusy) {
                            R.string.dialog_delete_final_busy
                        } else {
                            R.string.dialog_delete_final_confirm
                        },
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleteState.isBusy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteReauthDialog(
    deleteState: DeleteAccountUiState,
    onReauthGoogle: () -> Unit,
    onReauthEmail: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    val isGoogle = deleteState.reauthProvider == AuthProvider.GOOGLE_FIREBASE

    AlertDialog(
        onDismissRequest = { if (!deleteState.isBusy) onDismiss() },
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text =
                    deleteState.errorMessage?.asString()
                        ?: stringResource(R.string.dialog_reauth_prompt, deleteState.reauthEmail),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!isGoogle) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.dialog_reauth_password_label), maxLines = 1) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth().testTag("delete_reauth_password_input"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (isGoogle) onReauthGoogle() else onReauthEmail(password) },
                enabled = !deleteState.isBusy,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("delete_reauth_confirm_button"),
            ) {
                Text(
                    stringResource(
                        if (isGoogle) R.string.dialog_reauth_google else R.string.dialog_reauth_email,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleteState.isBusy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(docType: LegalDocumentType, isFoss: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val body =
        when (docType) {
            LegalDocumentType.PRIVACY_POLICY ->
                stringResource(if (isFoss) R.string.legal_privacy_body_foss else R.string.legal_privacy_body_play)
            LegalDocumentType.TERMS_OF_SERVICE -> stringResource(R.string.legal_terms_body)
            LegalDocumentType.OPEN_SOURCE_LICENSES -> stringResource(R.string.legal_licenses_body)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(docType.titleRes), modifier = Modifier.testTag("legal_dialog_title")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(body, style = MaterialTheme.typography.bodySmall)
                if (!isFoss && docType == LegalDocumentType.PRIVACY_POLICY) {
                    val privacyUrl = stringResource(R.string.privacy_policy_url)
                    val deleteUrl = stringResource(R.string.delete_account_url)
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = { openExternalWebUrl(context, privacyUrl) },
                        modifier = Modifier.testTag("legal_privacy_web_button"),
                    ) {
                        Text(stringResource(R.string.settings_privacy_title))
                    }
                    TextButton(
                        onClick = { openExternalWebUrl(context, deleteUrl) },
                        modifier = Modifier.testTag("legal_delete_account_web_button"),
                    ) {
                        Text(stringResource(R.string.settings_btn_delete_account))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("legal_dialog_close_button")) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    val safeTag = if (tag.isEmpty()) "system" else tag.lowercase()
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lang_option_$safeTag")
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("language_dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun openExternalWebUrl(context: Context, url: String) {
    runCatching {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(intent)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
