package io.appfactory.ohmbench.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.ohmbench.AppContainer
import io.appfactory.ohmbench.MainActivity
import io.appfactory.ohmbench.OhmBenchApplication
import io.appfactory.ohmbench.platform.AppTier
import io.appfactory.ohmbench.ui.components.ProBadgeChip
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
import io.appfactory.ohmbench.ui.screens.smd.SmdScreen
import io.appfactory.ohmbench.ui.screens.smd.SmdViewModel
import kotlinx.coroutines.launch

private enum class OhmBenchDestination(val route: String, val label: String, val icon: ImageVector) {
    RESISTOR(MainActivity.ROUTE_RESISTOR, "Resistor", Icons.Outlined.Tune),
    SMD(MainActivity.ROUTE_SMD, "SMD", Icons.Outlined.Memory),
    CALC(MainActivity.ROUTE_CALC, "Calc", Icons.Outlined.Calculate),
    LAB(MainActivity.ROUTE_LAB, "Lab", Icons.Outlined.Science),
    BENCH(MainActivity.ROUTE_BENCH, "Bench", Icons.Outlined.BookmarkBorder),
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
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        ResistorViewModel::class.java ->
            ResistorViewModel(container.benchRepository, container.userPrefsRepository) as T
        SmdViewModel::class.java -> SmdViewModel(container.benchRepository) as T
        CalcViewModel::class.java -> CalcViewModel(container.benchRepository) as T
        LabViewModel::class.java -> LabViewModel(container.aiAdvisorRepository, container.benchRepository) as T
        BenchViewModel::class.java ->
            BenchViewModel(
                benchRepository = container.benchRepository,
                userPrefsRepository = container.userPrefsRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
            ) as T
        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    container: AppContainer? = null,
    initialRoute: String = MainActivity.ROUTE_RESISTOR,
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

    var currentRoute by rememberSaveable {
        mutableStateOf(if (initialRoute == MainActivity.ROUTE_LED) MainActivity.ROUTE_CALC else initialRoute)
    }

    LaunchedEffect(initialRoute) {
        if (initialRoute == MainActivity.ROUTE_LED) {
            vms.calc.selectTool(CalcTool.LED_RESISTOR)
            currentRoute = MainActivity.ROUTE_CALC
        } else if (OhmBenchDestination.entries.any { it.route == initialRoute }) {
            currentRoute = initialRoute
        }
    }

    val benchState by vms.bench.uiState.collectAsStateWithLifecycle()
    val isProUnlocked = benchState.tier == AppTier.PRO

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        topBar = { OhmBenchTopBar(isProUnlocked = isProUnlocked) },
        bottomBar = { OhmBenchBottomBar(currentRoute = currentRoute, onSelectRoute = { currentRoute = it }) },
    ) { innerPadding ->
        OhmBenchTabContent(
            currentRoute = currentRoute,
            vms = vms,
            benchState = benchState,
            isProUnlocked = isProUnlocked,
            onDismissOnboarding = { scope.launch { resolved.userPrefsRepository.dismissOnboarding() } },
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OhmBenchTopBar(isProUnlocked: Boolean) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "OhmBench",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isProUnlocked) {
                    ProBadgeChip(isProUnlocked = true)
                }
            }
        },
    )
}

@Composable
private fun OhmBenchBottomBar(currentRoute: String, onSelectRoute: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        OhmBenchDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick = { onSelectRoute(dest.route) },
                modifier = Modifier.testTag("nav_${dest.route}"),
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
            )
        MainActivity.ROUTE_LAB ->
            LabScreen(
                uiState = labState,
                isProUnlocked = isProUnlocked,
                onEnableProPreview = { vms.bench.setProPreview(true) },
                viewModel = vms.lab,
                modifier = modifier,
            )
        MainActivity.ROUTE_BENCH ->
            BenchScreen(
                uiState = benchState,
                viewModel = vms.bench,
                modifier = modifier,
            )
        else ->
            ResistorScreen(
                uiState = resistorState,
                showOnboardingTip = !benchState.userPrefs.onboardingDismissed,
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
