package io.appfactory.ohmbench.ui.screens.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.components.SilkscreenCard
import io.appfactory.ohmbench.ui.screens.bench.ShareHelper
import io.appfactory.ohmbench.ui.theme.MonoCaptionStyle
import io.appfactory.ohmbench.ui.theme.MonoMetricStyle

private enum class BillingPlanOption(
    val id: String,
    val title: String,
    val price: String,
    val subtitle: String,
    val badge: String? = null,
) {
    MONTHLY("monthly", "Monthly Lab", "$2.99 / mo", "Flexible month-to-month access"),
    YEARLY("yearly", "Annual Workbench", "$19.99 / yr", "Full Pro suite billed yearly", "SAVE 44%"),
    LIFETIME("lifetime", "Lifetime License", "$39.99 once", "Permanent unlock, zero recurring fees", "BEST VALUE"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    currentTier: AppTier,
    statusMessage: String?,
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
            snackbarHostState.showSnackbar(msg)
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
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
        },
        title = { Text("OhmBench Plans", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        tint = if (isPro) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (isPro) "OhmBench Pro Active" else "OhmBench Free",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ProBadgeChip(isProUnlocked = isPro)
            }
            Text(
                text =
                if (isPro) {
                    "All Pro calculators, 555/Bode oscilloscope simulators, BOM CSV/PDF exports, and AI " +
                        "Circuit Advisor are unlocked."
                } else {
                    "Core resistor, SMD/EIA-96, Ohm's law, LED, and pinout tools are free forever with zero ads. " +
                        "Upgrade for precision engineering simulators & BOM export."
                },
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
            "4, 5 & 6-band axial resistor decoder + reverse lookup",
            "SMD 3/4-digit, R-notation & 96-entry EIA-96 decoder",
            "Ohm's Law, Series/Parallel R-C & LED resistor solver",
            "Offline pinout reference cards (555, LM317, MOSFET, ESP32)",
        )
    val proFeatures =
        listOf(
            "Voltage Divider optimal E12/E24/E96 resistor pair finder",
            "555 Timer astable/monostable & RC/RL/LC Bode oscilloscope",
            "IPC-2221 PCB trace width, via & battery runtime estimator",
            "Project BOM notebook with CSV & printable Schematic PDF export",
            "AI Circuit & Component Advisor (Gemini in Play / heuristic in FOSS)",
        )

    SilkscreenCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Free vs OhmBench Pro", style = MaterialTheme.typography.titleMedium)
            Text("FREE CORE (ALWAYS AD-FREE)", style = MonoCaptionStyle, color = MaterialTheme.colorScheme.primary)
            freeFeatures.forEach { FeatureBulletRow(text = it, isProFeature = false) }
            HorizontalDivider()
            Text("OHMBENCH PRO", style = MonoCaptionStyle, color = MaterialTheme.colorScheme.secondary)
            proFeatures.forEach { FeatureBulletRow(text = it, isProFeature = true) }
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
        Text("Choose Your Plan", style = MaterialTheme.typography.titleMedium)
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
                        text = option.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    option.badge?.let { badge ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = option.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = option.price,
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
                onClick = { onActivatePlan(selectedPlan.title) },
                modifier = Modifier.fillMaxWidth().testTag("subscription_upgrade_button"),
            ) {
                Text(
                    text = if (isPro) "OhmBench Pro Unlocked" else "Continue with ${selectedPlan.title}",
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
                    Text("Restore Purchases", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!DistributionInfo.IS_FOSS) {
                    OutlinedButton(
                        onClick = onManagePlaySubscription,
                        modifier = Modifier.weight(1f).testTag("subscription_manage_button"),
                    ) {
                        Text("Manage in Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalFooterLinksRow(onOpenTerms: () -> Unit, onOpenPrivacy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("subscription_terms_button")) {
            Text("Terms of Service", maxLines = 1)
        }
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("subscription_privacy_button")) {
            Text("Privacy Policy", maxLines = 1)
        }
    }
}
