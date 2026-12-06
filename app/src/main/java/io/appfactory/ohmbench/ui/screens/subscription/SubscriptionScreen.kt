package io.appfactory.ohmbench.ui.screens.subscription

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.UiText
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.screens.bench.ShareHelper
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoMetricStyle

private enum class BillingPlanOption(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val priceRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val badgeRes: Int? = null,
) {
    MONTHLY(
        "monthly",
        R.string.sub_plan_monthly_title,
        R.string.sub_plan_monthly_price,
        R.string.sub_plan_monthly_sub,
    ),
    YEARLY(
        "yearly",
        R.string.sub_plan_yearly_title,
        R.string.sub_plan_yearly_price,
        R.string.sub_plan_yearly_sub,
        R.string.sub_plan_yearly_badge,
    ),
    LIFETIME(
        "lifetime",
        R.string.sub_plan_lifetime_title,
        R.string.sub_plan_lifetime_price,
        R.string.sub_plan_lifetime_sub,
        R.string.sub_plan_lifetime_badge,
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    currentTier: AppTier,
    statusMessage: UiText?,
    onActivatePlan: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onClearStatusMessage: () -> Unit = {},
) {
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }
    val snackbarHostState = remember { SnackbarHostState() }
    val isPro = currentTier == AppTier.PRO

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg.resolve(context))
            onClearStatusMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("subscription_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { SubscriptionTopBar(onBack = onBack) },
        bottomBar = {
            SubscriptionBottomActionBar(
                isPro = isPro,
                selectedPlan = selectedPlan,
                onActivatePlan = onActivatePlan,
                onRestorePurchases = onRestorePurchases,
                onManagePlaySubscription = {
                    ShareHelper.openExternalUrl(context, context.getString(R.string.play_subscriptions_url))
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CurrentPlanStatusCard(isPro = isPro)
            PlanComparisonCard()
            PricingOptionsCard(
                selectedPlan = selectedPlan,
                onSelectPlan = { selectedPlan = it },
            )
            LegalFooterLinksRow(
                onOpenTerms = onOpenTerms,
                onOpenPrivacy = onOpenPrivacy,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("subscription_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
        },
        title = { Text(stringResource(R.string.sub_screen_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

@Composable
private fun CurrentPlanStatusCard(isPro: Boolean) {
    SilkscreenCard(modifier = Modifier.testTag("subscription_status_card")) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        tint = if (isPro) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(if (isPro) R.string.sub_status_pro else R.string.sub_status_free),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ProBadgeChip(isProUnlocked = isPro)
            }
            Text(
                text = stringResource(if (isPro) R.string.sub_status_pro_desc else R.string.sub_status_free_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlanComparisonCard() {
    val freeFeatures =
        listOf(
            R.string.sub_free_f1,
            R.string.sub_free_f2,
            R.string.sub_free_f3,
            R.string.sub_free_f4,
        )
    val proFeatures =
        listOf(
            R.string.sub_pro_f1,
            R.string.sub_pro_f2,
            R.string.sub_pro_f3,
            R.string.sub_pro_f4,
            R.string.sub_pro_f5,
        )

    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.sub_compare_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.sub_compare_free_header),
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            freeFeatures.forEach { FeatureBulletRow(text = stringResource(it), isProFeature = false) }
            HorizontalDivider()
            Text(
                stringResource(R.string.sub_compare_pro_header),
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.secondary,
            )
            proFeatures.forEach { FeatureBulletRow(text = stringResource(it), isProFeature = true) }
        }
    }
}

@Composable
private fun FeatureBulletRow(text: String, isProFeature: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (isProFeature) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PricingOptionsCard(selectedPlan: BillingPlanOption, onSelectPlan: (BillingPlanOption) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { option ->
            PricingOptionRow(
                option = option,
                selected = option == selectedPlan,
                onClick = { onSelectPlan(option) },
            )
        }
    }
}

@Composable
private fun PricingOptionRow(option: BillingPlanOption, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .testTag("plan_card_${option.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color =
        if (selected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border =
        BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color =
            if (selected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(option.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    option.badgeRes?.let { badgeRes ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(option.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(option.priceRes),
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SubscriptionBottomActionBar(
    isPro: Boolean,
    selectedPlan: BillingPlanOption,
    onActivatePlan: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onManagePlaySubscription: () -> Unit,
) {
    val selectedTitle = stringResource(selectedPlan.titleRes)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onActivatePlan(selectedTitle) },
                modifier = Modifier.fillMaxWidth().testTag("subscription_upgrade_button"),
            ) {
                Text(
                    text =
                    if (isPro) {
                        stringResource(R.string.sub_btn_unlocked)
                    } else {
                        stringResource(R.string.sub_btn_continue_with, selectedTitle)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.weight(1f).testTag("subscription_restore_button"),
                ) {
                    Text(stringResource(R.string.sub_btn_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!DistributionInfo.IS_FOSS) {
                    OutlinedButton(
                        onClick = onManagePlaySubscription,
                        modifier = Modifier.weight(1f).testTag("subscription_manage_button"),
                    ) {
                        Text(
                            stringResource(R.string.sub_btn_manage_play),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegalFooterLinksRow(onOpenTerms: () -> Unit, onOpenPrivacy: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("subscription_terms_button")) {
            Text(stringResource(R.string.legal_terms_of_service), maxLines = 1)
        }
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("subscription_privacy_button")) {
            Text(stringResource(R.string.legal_privacy_policy), maxLines = 1)
        }
    }
}
