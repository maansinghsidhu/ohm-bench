package io.appfactory.ohmbench.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.platform.AuthCapabilities
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.screens.bench.AuthUiStatus
import io.appfactory.ohmbench.ui.theme.EnigGoldDark
import io.appfactory.ohmbench.ui.theme.LogicProbeCyanDark
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.OscilloscopeGraticuleBg
import io.appfactory.ohmbench.ui.theme.PhosphorTraceDark
import io.appfactory.ohmbench.ui.theme.SilkscreenOutlineDark
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    capabilities: AuthCapabilities,
    authStatus: AuthUiStatus,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onClearMessages: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("auth_screen"),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onContinueOffline,
                        modifier = Modifier.testTag("auth_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(
                            if (capabilities.isSignInSupported) {
                                R.string.auth_title_cloud
                            } else {
                                R.string.auth_title_offline
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AuthHeroCard(isSignInSupported = capabilities.isSignInSupported)

            if (capabilities.isSignInSupported) {
                PlayAuthFormCard(
                    capabilities = capabilities,
                    authStatus = authStatus,
                    onGoogleSignIn = onGoogleSignIn,
                    onEmailSignIn = onEmailSignIn,
                    onCreateAccount = onCreateAccount,
                    onSendPasswordReset = onSendPasswordReset,
                    onClearMessages = onClearMessages,
                )
            } else {
                FossOfflinePrivacyCard()
            }

            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().testTag("auth_continue_offline_button"),
            ) {
                Text(
                    text = stringResource(
                        if (capabilities.isSignInSupported) {
                            R.string.auth_btn_continue_offline
                        } else {
                            R.string.auth_btn_return_workbench
                        },
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AuthHeroCard(isSignInSupported: Boolean) {
    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AuthHeroCanvas()
            Text(
                text = stringResource(
                    if (isSignInSupported) {
                        R.string.auth_hero_title_cloud
                    } else {
                        R.string.auth_hero_title_offline
                    },
                ),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (isSignInSupported) {
                        R.string.auth_hero_desc_cloud
                    } else {
                        R.string.auth_hero_desc_offline
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuthHeroCanvas() {
    Canvas(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(OscilloscopeGraticuleBg)
            .border(1.dp, SilkscreenOutlineDark, RoundedCornerShape(14.dp)),
    ) {
        val w = size.width
        val h = size.height
        val padRadius = 5.dp.toPx()
        val padOffset = 14.dp.toPx()
        // ENIG gold PCB corner mounting pads
        listOf(
            Offset(padOffset, padOffset),
            Offset(w - padOffset, padOffset),
            Offset(padOffset, h - padOffset),
            Offset(w - padOffset, h - padOffset),
        ).forEach { center ->
            drawCircle(color = EnigGoldDark, radius = padRadius, center = center)
            drawCircle(color = OscilloscopeGraticuleBg, radius = padRadius * 0.45f, center = center)
        }
        // Copper PCB traces feeding the center waveform
        drawLine(
            color = EnigGoldDark.copy(alpha = 0.45f),
            start = Offset(padOffset + padRadius, h * 0.5f),
            end = Offset(w * 0.16f, h * 0.5f),
            strokeWidth = 2.dp.toPx(),
        )
        drawLine(
            color = EnigGoldDark.copy(alpha = 0.45f),
            start = Offset(w * 0.84f, h * 0.5f),
            end = Offset(w - padOffset - padRadius, h * 0.5f),
            strokeWidth = 2.dp.toPx(),
        )
        // Phosphor oscilloscope sine wave + cyan reference harmonic
        val primaryWave = Path()
        val secondaryWave = Path()
        val steps = 64
        val startX = w * 0.16f
        val spanW = w * 0.68f
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = startX + frac * spanW
            val y1 = h * 0.5f - sin(frac * Math.PI * 4.0).toFloat() * (h * 0.26f)
            val y2 = h * 0.5f - sin(frac * Math.PI * 2.0 + 0.8).toFloat() * (h * 0.16f)
            if (i == 0) {
                primaryWave.moveTo(x, y1)
                secondaryWave.moveTo(x, y2)
            } else {
                primaryWave.lineTo(x, y1)
                secondaryWave.lineTo(x, y2)
            }
        }
        drawPath(
            path = secondaryWave,
            color = LogicProbeCyanDark.copy(alpha = 0.65f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            path = primaryWave,
            color = PhosphorTraceDark,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun PlayAuthFormCard(
    capabilities: AuthCapabilities,
    authStatus: AuthUiStatus,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onClearMessages: () -> Unit,
) {
    var isCreateMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GoogleSignInButton(isBusy = authStatus.isBusy, onClick = onGoogleSignIn)
            OrEmailDivider()
            AuthModeSegmentedRow(
                isCreateMode = isCreateMode,
                onSelectMode = { create ->
                    isCreateMode = create
                    onClearMessages()
                },
            )
            PlayAuthEmailFields(
                isCreateMode = isCreateMode,
                displayName = displayName,
                email = email,
                password = password,
                onNameChange = { displayName = it },
                onEmailChange = {
                    email = it
                    onClearMessages()
                },
                onPasswordChange = {
                    password = it
                    onClearMessages()
                },
                onForgotPassword = { showResetDialog = true },
            )
            AuthFeedbackBanner(authStatus = authStatus, capabilities = capabilities)
            Button(
                onClick = {
                    if (isCreateMode) {
                        onCreateAccount(displayName, email, password)
                    } else {
                        onEmailSignIn(email, password)
                    }
                },
                enabled = !authStatus.isBusy,
                modifier = Modifier.fillMaxWidth().testTag("auth_submit_button"),
            ) {
                Text(
                    text = stringResource(
                        if (isCreateMode) R.string.auth_btn_create_cloud else R.string.auth_btn_sign_in_email,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (showResetDialog) {
        PasswordResetDialog(
            initialEmail = email,
            onDismiss = { showResetDialog = false },
            onSend = { targetEmail ->
                onSendPasswordReset(targetEmail)
                showResetDialog = false
            },
        )
    }
}

@Composable
private fun GoogleSignInButton(isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("auth_google_button"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.size(8.dp))
        } else {
            Icon(Icons.Outlined.Shield, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
        }
        Text(stringResource(R.string.auth_btn_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OrEmailDivider() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.auth_divider_or_email),
            style = MonoCaptionStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PlayAuthEmailFields(
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onForgotPassword: () -> Unit,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    if (isCreateMode) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onNameChange,
            label = {
                Text(
                    stringResource(R.string.auth_label_name),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
        )
    }
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = {
            Text(
                stringResource(R.string.auth_label_email),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
    )
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = {
            Text(
                text = stringResource(
                    if (isCreateMode) R.string.auth_label_password_create else R.string.auth_label_password,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.testTag("auth_password_visibility_toggle"),
            ) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(
                        if (passwordVisible) R.string.auth_cd_hide_password else R.string.auth_cd_show_password,
                    ),
                )
            }
        },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
    )
    if (!isCreateMode) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onForgotPassword,
                modifier = Modifier.testTag("auth_forgot_password_button"),
            ) {
                Text(stringResource(R.string.auth_btn_forgot_password), maxLines = 1)
            }
        }
    }
}

@Composable
private fun AuthModeSegmentedRow(isCreateMode: Boolean, onSelectMode: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !isCreateMode,
            onClick = { onSelectMode(false) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            modifier = Modifier.testTag("auth_mode_signin"),
        ) {
            Text(stringResource(R.string.auth_tab_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SegmentedButton(
            selected = isCreateMode,
            onClick = { onSelectMode(true) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            modifier = Modifier.testTag("auth_mode_signup"),
        ) {
            Text(stringResource(R.string.auth_tab_create_account), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AuthFeedbackBanner(authStatus: AuthUiStatus, capabilities: AuthCapabilities) {
    authStatus.errorMessage?.let { err ->
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("auth_error_banner"),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        ) {
            Text(
                text = err.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
    authStatus.infoMessage?.let { info ->
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("auth_info_banner"),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
        ) {
            Text(
                text = info.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
    if (!capabilities.isLiveFirebaseConfigured) {
        Text(
            text = stringResource(R.string.auth_preview_env_note),
            style = MonoCaptionStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FossOfflinePrivacyCard() {
    SilkscreenCard(modifier = Modifier.testTag("foss_offline_account_card")) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.auth_foss_card_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.auth_foss_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PasswordResetDialog(initialEmail: String, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_label_email), maxLines = 1) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("auth_reset_email_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(resetEmail) },
                modifier = Modifier.testTag("auth_reset_confirm_button"),
            ) {
                Text(stringResource(R.string.auth_reset_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
