package io.appfactory.ohmbench.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.platform.AuthProvider
import io.appfactory.ohmbench.ui.screens.bench.DeleteAccountStep
import io.appfactory.ohmbench.ui.screens.bench.DeleteAccountUiState

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Log Out of Cloud Sync?") },
        text = {
            Text(
                text =
                "Your saved bench calculations and BOM items stay safely on this device. " +
                    "Cloud sync will pause until you sign in again.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_logout_button"),
            ) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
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
        title = { Text("Clear Local Bench Data?") },
        text = {
            Text(
                text =
                "This permanently deletes all saved calculations and BOM parts stored locally on this " +
                    "device. Export a JSON backup first if you want to keep a copy.",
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
                Text("Clear Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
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
        title = { Text("Delete OhmBench Account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text =
                    "Deleting your account permanently removes your sign-in credentials and all synced " +
                        "cloud backups and preferences from OhmBench servers.",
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
                        text = "Also erase saved calculations & BOMs on this device",
                        style = MaterialTheme.typography.bodySmall,
                    )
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
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteStepFinalDialog(
    deleteState: DeleteAccountUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!deleteState.isBusy) onDismiss() },
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Confirm Permanent Deletion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text =
                    "This action cannot be undone. Your cloud account and synced backups will be " +
                        "permanently erased and you will return to offline mode.",
                    style = MaterialTheme.typography.bodySmall,
                )
                deleteState.errorMessage?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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
                Text(if (deleteState.isBusy) "Deleting..." else "Permanently Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleteState.isBusy) {
                Text("Cancel")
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
        title = { Text("Verify Sign-In to Delete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text =
                    deleteState.errorMessage
                        ?: "For security, verify your account (${deleteState.reauthEmail}) before deletion.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!isGoogle) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password", maxLines = 1) },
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
                Text(if (isGoogle) "Verify with Google" else "Verify & Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleteState.isBusy) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(
    docType: LegalDocumentType,
    isFoss: Boolean,
    onDismiss: () -> Unit,
) {
    val body =
        when (docType) {
            LegalDocumentType.PRIVACY_POLICY -> buildPrivacyBody(isFoss)
            LegalDocumentType.TERMS_OF_SERVICE -> buildTermsBody()
            LegalDocumentType.OPEN_SOURCE_LICENSES -> buildLicensesBody()
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(docType.title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(body, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("legal_dialog_close_button")) {
                Text("Close")
            }
        },
    )
}

private fun buildPrivacyBody(isFoss: Boolean): String = if (isFoss) {
    "OhmBench FOSS operates 100% offline with zero internet permissions, zero analytics, and zero ads. " +
        "All resistor decodes, saved calculations, and BOM items are stored strictly in local Room & " +
        "DataStore files on your device. Exports (JSON, CSV, PDF) occur only when you initiate sharing."
} else {
    "OhmBench is offline-first and ad-free. Core calculators work without an account or internet connection.\n\n" +
        "Optional Cloud Sync: If you sign in with Google or Email, your saved calculations, BOM items, and " +
        "preferences are stored in an isolated OhmBench database scoped strictly to your user ID. AI Circuit " +
        "Advisor prompts are sent to Firebase AI Logic only when you tap Analyze.\n\n" +
        "Data Deletion: You may export a local JSON backup, sign out, or permanently delete your account " +
        "and cloud data anytime from Settings -> Account & Cloud Sync."
}

private fun buildTermsBody(): String =
    "OhmBench is provided as an engineering reference and calculation aid under the Apache 2.0 License. " +
        "Always verify critical circuit tolerances, thermal dissipation, creepage/clearance, and IPC-2221 " +
        "PCB trace ratings before manufacturing hardware.\n\n" +
        "Optional subscriptions and Pro licenses are managed via Google Play. You can restore or cancel " +
        "active subscriptions anytime through your Google Play account."

private fun buildLicensesBody(): String =
    "OhmBench is open-source software licensed under Apache License 2.0.\n\n" +
        "• Jetpack Compose, Material 3, Room, DataStore & Glance (Apache 2.0)\n" +
        "• Kotlin & Kotlinx Serialization / Coroutines (Apache 2.0)\n" +
        "• Space Grotesk, IBM Plex Sans & IBM Plex Mono fonts (SIL Open Font License 1.1)"
