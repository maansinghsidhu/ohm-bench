package io.appfactory.ohmbench.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.ohmbench.AppContainer
import io.appfactory.ohmbench.MainActivity
import io.appfactory.ohmbench.OhmBenchApplication
import io.appfactory.ohmbench.R
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.platform.DistributionInfo
import io.appfactory.ohmbench.ui.components.ProBadgeChip
import io.appfactory.ohmbench.ui.screens.auth.AuthScreen
import io.appfactory.ohmbench.ui.screens.bench.BenchScreen
import io.appfactory.ohmbench.ui.screens.bench.BenchUiState
import io.appfactory.ohmbench.ui.screens.bench.BenchViewModel
import io.appfactory.ohmbench.ui.screens.calc.CalcScreen
import io.appfactory.ohmbench.ui.screens.calc.CalcTool
import io.appfactory.ohmbench.ui.screens.calc.CalcViewModel
import io.appfactory.ohmbench.ui.screens.lab.LabScreen
import io.appfactory.ohmbench.ui.screens.lab.LabViewModel
import io.appfactory.ohmbench.ui.screens.resistor.ResistorScreen
import io.appfactory.ohmbench.ui.screens.resistor.ResistorViewModel
import io.appfactory.ohmbench.ui.screens.settings.LegalDocumentDialog
import io.appfactory.ohmbench.ui.screens.settings.LegalDocumentType
import io.appfactory.ohmbench.ui.screens.settings.SettingsScreen
import io.appfactory.ohmbench.ui.screens.smd.SmdScreen
import io.appfactory.ohmbench.ui.screens.smd.SmdViewModel
import io.appfactory.ohmbench.ui.screens.subscription.SubscriptionScreen
import kotlinx.coroutines.launch

private enum class OhmBenchDestination(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    RESISTOR(MainActivity.ROUTE_RESISTOR, R.string.nav_resistor, Icons.Outlined.Tune),
    SMD(MainActivity.ROUTE_SMD, R.string.nav_smd, Icons.Outlined.Memory),
    CALC(MainActivity.ROUTE_CALC, R.string.nav_calc, Icons.Outlined.Calculate),
    LAB(MainActivity.ROUTE_LAB, R.string.nav_lab, Icons.Outlined.Science),
    BENCH(MainActivity.ROUTE_BENCH, R.string.nav_bench, Icons.Outlined.BookmarkBorder),
}

private enum class OverlayScreen {
    NONE,
    SETTINGS,
    AUTH,
    SUBSCRIPTION,
}

private class RootViewModels(
    val resistor: ResistorViewModel,
    val smd: SmdViewModel,
    val calc: CalcViewModel,
    val lab: LabViewModel,
    val bench: BenchViewModel,
)

private class OhmBenchViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val savedStateHandle =
            runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() }
        return when (modelClass) {
            ResistorViewModel::class.java ->
                ResistorViewModel(container.benchRepository, container.userPrefsRepository, savedStateHandle) as T
            SmdViewModel::class.java -> SmdViewModel(container.benchRepository, savedStateHandle) as T
            CalcViewModel::class.java -> CalcViewModel(container.benchRepository, savedStateHandle) as T
            LabViewModel::class.java ->
                LabViewModel(container.aiAdvisorRepository, container.benchRepository, savedStateHandle) as T
            BenchViewModel::class.java ->
                BenchViewModel(
                    benchRepository = container.benchRepository,
                    userPrefsRepository = container.userPrefsRepository,
                    entitlementRepository = container.entitlementRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudSyncRepository = container.cloudSyncRepository,
                    savedStateHandle = savedStateHandle,
                ) as T
            else -> error("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    container: AppContainer? = null,
    initialRoute: String = MainActivity.ROUTE_RESISTOR,
    routeNonce: Int = 0,
) {
    val context = LocalContext.current
    val resolved =
        remember(context, container) {
            container ?: (context.applicationContext as? OhmBenchApplication)?.container ?: AppContainer(context)
        }
    val factory = remember(resolved) { OhmBenchViewModelFactory(resolved) }
    val vms =
        RootViewModels(
            resistor = viewModel(factory = factory),
            smd = viewModel(factory = factory),
            calc = viewModel(factory = factory),
            lab = viewModel(factory = factory),
            bench = viewModel(factory = factory),
        )
    val scope = rememberCoroutineScope()
    val benchState by vms.bench.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, vms.bench) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    vms.bench.refreshEntitlements()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentRoute by rememberSaveable {
        mutableStateOf(if (initialRoute == MainActivity.ROUTE_LED) MainActivity.ROUTE_CALC else initialRoute)
    }
    var overlayScreen by rememberSaveable { mutableStateOf(OverlayScreen.NONE) }
    var returnToSettings by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }

    SyncRouteAndPrefEffects(
        initialRoute = initialRoute,
        routeNonce = routeNonce,
        benchState = benchState,
        vms = vms,
        onRouteResolved = { resolvedRoute ->
            currentRoute = resolvedRoute
            overlayScreen = OverlayScreen.NONE
        },
    )

    val popOverlay: () -> Unit = {
        overlayScreen =
            when (overlayScreen) {
                OverlayScreen.AUTH, OverlayScreen.SUBSCRIPTION ->
                    if (returnToSettings) OverlayScreen.SETTINGS else OverlayScreen.NONE
                else -> OverlayScreen.NONE
            }
    }
    BackHandler(enabled = overlayScreen != OverlayScreen.NONE) { popOverlay() }

    Box(modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        AppRootContent(
            overlayScreen = overlayScreen,
            currentRoute = currentRoute,
            vms = vms,
            benchState = benchState,
            onSelectRoute = { currentRoute = it },
            onDismissOnboarding = { scope.launch { resolved.userPrefsRepository.dismissOnboarding() } },
            onNavigateOverlay = { next, fromSettings ->
                returnToSettings = fromSettings
                if (next == OverlayScreen.AUTH) vms.bench.clearAuthMessages()
                overlayScreen = next
            },
            onOpenLegal = { activeLegalDoc = it },
            onPopOverlay = popOverlay,
        )
        activeLegalDoc?.let { doc ->
            LegalDocumentDialog(
                docType = doc,
                isFoss = DistributionInfo.IS_FOSS,
                onDismiss = { activeLegalDoc = null },
            )
        }
    }
}

@Composable
private fun SyncRouteAndPrefEffects(
    initialRoute: String,
    routeNonce: Int,
    benchState: BenchUiState,
    vms: RootViewModels,
    onRouteResolved: (String) -> Unit,
) {
    var lastHandledRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var lastHandledNonce by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(initialRoute, routeNonce) {
        if (routeNonce != lastHandledNonce || initialRoute != lastHandledRoute) {
            lastHandledNonce = routeNonce
            lastHandledRoute = initialRoute
            if (initialRoute == MainActivity.ROUTE_LED) {
                vms.calc.selectTool(CalcTool.LED_RESISTOR)
                onRouteResolved(MainActivity.ROUTE_CALC)
            } else if (OhmBenchDestination.entries.any { it.route == initialRoute }) {
                onRouteResolved(initialRoute)
            }
        }
    }

    var lastLoadedBandCount by rememberSaveable { mutableStateOf<BandCount?>(null) }
    LaunchedEffect(benchState.prefsLoaded, benchState.userPrefs.defaultBandCount) {
        if (benchState.prefsLoaded) {
            val prefBandCount = benchState.userPrefs.defaultBandCount
            if (lastLoadedBandCount == null) {
                lastLoadedBandCount = prefBandCount
                vms.resistor.applyDefaultBandCount(prefBandCount)
            } else if (prefBandCount != lastLoadedBandCount) {
                lastLoadedBandCount = prefBandCount
                vms.resistor.selectBandCount(prefBandCount)
            }
        }
    }

    var lastLoadedESeries by rememberSaveable { mutableStateOf<ESeries?>(null) }
    LaunchedEffect(benchState.prefsLoaded, benchState.userPrefs.defaultESeries) {
        if (benchState.prefsLoaded) {
            val prefESeries = benchState.userPrefs.defaultESeries
            if (lastLoadedESeries == null) {
                lastLoadedESeries = prefESeries
                vms.calc.applyDefaultESeries(prefESeries)
            } else if (prefESeries != lastLoadedESeries) {
                lastLoadedESeries = prefESeries
                val calcState = vms.calc.uiState.value
                vms.calc.updateDividerInputs(calcState.divVinInput, calcState.divVoutInput, prefESeries)
            }
        }
    }
}

@Composable
private fun AppRootContent(
    overlayScreen: OverlayScreen,
    currentRoute: String,
    vms: RootViewModels,
    benchState: BenchUiState,
    onSelectRoute: (String) -> Unit,
    onDismissOnboarding: () -> Unit,
    onNavigateOverlay: (OverlayScreen, Boolean) -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onPopOverlay: () -> Unit,
) {
    val context = LocalContext.current
    val isProUnlocked = benchState.tier == AppTier.PRO

    when (overlayScreen) {
        OverlayScreen.SETTINGS ->
            SettingsScreen(
                uiState = benchState,
                viewModel = vms.bench,
                onOpenAuth = { onNavigateOverlay(OverlayScreen.AUTH, true) },
                onOpenSubscription = { onNavigateOverlay(OverlayScreen.SUBSCRIPTION, true) },
                onOpenLegal = onOpenLegal,
                onBack = { onNavigateOverlay(OverlayScreen.NONE, false) },
            )
        OverlayScreen.AUTH ->
            AuthScreen(
                capabilities = benchState.authCapabilities,
                authStatus = benchState.authStatus,
                onGoogleSignIn = { vms.bench.signInWithGoogle(context) { onPopOverlay() } },
                onEmailSignIn = { email, pass -> vms.bench.signInWithEmail(email, pass) { onPopOverlay() } },
                onCreateAccount = { name, email, pass ->
                    vms.bench.createAccountWithEmail(name, email, pass) { onPopOverlay() }
                },
                onSendPasswordReset = vms.bench::sendPasswordReset,
                onClearMessages = vms.bench::clearAuthMessages,
                onContinueOffline = onPopOverlay,
            )
        OverlayScreen.SUBSCRIPTION ->
            SubscriptionScreen(
                currentTier = benchState.tier,
                selectedPlan = benchState.selectedBillingPlan,
                billingCatalog = benchState.billingCatalog,
                isBillingLive = benchState.isBillingLive,
                statusMessage = benchState.statusMessage,
                onSelectPlan = vms.bench::selectBillingPlan,
                onActivatePlan = vms.bench::activateProPlan,
                onRestorePurchases = vms.bench::restorePurchases,
                onOpenPrivacy = { onOpenLegal(LegalDocumentType.PRIVACY_POLICY) },
                onOpenTerms = { onOpenLegal(LegalDocumentType.TERMS_OF_SERVICE) },
                onBack = onPopOverlay,
                onClearStatusMessage = vms.bench::clearStatusMessage,
            )
        OverlayScreen.NONE ->
            MainTabbedScaffold(
                currentRoute = currentRoute,
                onSelectRoute = onSelectRoute,
                vms = vms,
                benchState = benchState,
                isProUnlocked = isProUnlocked,
                onDismissOnboarding = onDismissOnboarding,
                onOpenSettings = { onNavigateOverlay(OverlayScreen.SETTINGS, false) },
                onOpenSubscription = { onNavigateOverlay(OverlayScreen.SUBSCRIPTION, false) },
            )
    }
}

@Composable
private fun MainTabbedScaffold(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    vms: RootViewModels,
    benchState: BenchUiState,
    isProUnlocked: Boolean,
    onDismissOnboarding: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            OhmBenchTopBar(
                isProUnlocked = isProUnlocked,
                onOpenSubscription = onOpenSubscription,
                onOpenSettings = onOpenSettings,
            )
        },
        bottomBar = { OhmBenchBottomBar(currentRoute = currentRoute, onSelectRoute = onSelectRoute) },
    ) { innerPadding ->
        OhmBenchTabContent(
            currentRoute = currentRoute,
            vms = vms,
            benchState = benchState,
            isProUnlocked = isProUnlocked,
            onDismissOnboarding = onDismissOnboarding,
            onOpenSettings = onOpenSettings,
            onOpenSubscription = onOpenSubscription,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OhmBenchTopBar(isProUnlocked: Boolean, onOpenSubscription: () -> Unit, onOpenSettings: () -> Unit) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isProUnlocked) {
                    ProBadgeChip(
                        isProUnlocked = true,
                        modifier = Modifier.testTag("top_bar_pro_badge").clickable(onClick = onOpenSubscription),
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("top_bar_settings_button"),
            ) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_settings_and_account),
                )
            }
        },
    )
}

@Composable
private fun OhmBenchBottomBar(currentRoute: String, onSelectRoute: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        OhmBenchDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick = { onSelectRoute(dest.route) },
                modifier = Modifier.testTag("nav_${dest.route}"),
                icon = { Icon(dest.icon, contentDescription = label) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun OhmBenchTabContent(
    currentRoute: String,
    vms: RootViewModels,
    benchState: BenchUiState,
    isProUnlocked: Boolean,
    onDismissOnboarding: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resistorState by vms.resistor.uiState.collectAsStateWithLifecycle()
    val smdState by vms.smd.uiState.collectAsStateWithLifecycle()
    val calcState by vms.calc.uiState.collectAsStateWithLifecycle()
    val labState by vms.lab.uiState.collectAsStateWithLifecycle()

    when (currentRoute) {
        MainActivity.ROUTE_SMD ->
            SmdScreen(
                uiState = smdState,
                onCodeChange = vms.smd::updateCode,
                onSaveToBench = vms.smd::saveToBench,
                modifier = modifier,
            )
        MainActivity.ROUTE_CALC ->
            CalcScreen(
                uiState = calcState,
                isProUnlocked = isProUnlocked,
                onEnableProPreview = { vms.bench.setProPreview(true) },
                viewModel = vms.calc,
                modifier = modifier,
                onViewPlans = onOpenSubscription,
            )
        MainActivity.ROUTE_LAB ->
            LabScreen(
                uiState = labState,
                isProUnlocked = isProUnlocked,
                onEnableProPreview = { vms.bench.setProPreview(true) },
                viewModel = vms.lab,
                modifier = modifier,
                onViewPlans = onOpenSubscription,
            )
        MainActivity.ROUTE_BENCH ->
            BenchScreen(
                uiState = benchState,
                viewModel = vms.bench,
                onOpenSettings = onOpenSettings,
                onOpenSubscription = onOpenSubscription,
                modifier = modifier,
            )
        else ->
            ResistorScreen(
                uiState = resistorState,
                showOnboardingTip = !benchState.userPrefs.onboardingDismissed,
                hapticsEnabled = benchState.userPrefs.hapticsEnabled,
                onDismissOnboarding = onDismissOnboarding,
                onSelectBandCount = vms.resistor::selectBandCount,
                onSelectBandIndex = vms.resistor::selectBandIndex,
                onSelectColor = vms.resistor::selectColorForActiveBand,
                onReverseInputChange = vms.resistor::updateReverseInput,
                onApplyReverse = vms.resistor::applyReverseLookup,
                onSaveToBench = vms.resistor::saveCurrentToBench,
                modifier = modifier,
            )
    }
}
