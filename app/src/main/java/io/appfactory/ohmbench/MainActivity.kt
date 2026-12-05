package io.appfactory.ohmbench

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.data.local.UserPrefs
import io.appfactory.ohmbench.platform.AppLocaleManager
import io.appfactory.ohmbench.ui.AppRoot
import io.appfactory.ohmbench.ui.theme.OhmBenchTheme

class MainActivity : ComponentActivity() {
    private val container: AppContainer by lazy {
        (application as? OhmBenchApplication)?.container ?: AppContainer(applicationContext)
    }
    private val activeRoute = mutableStateOf(ROUTE_RESISTOR)
    private val routeEventNonce = mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        activeRoute.value = extractRoute(intent)
        routeEventNonce.intValue = savedInstanceState?.getInt(STATE_ROUTE_NONCE) ?: 1

        setContent {
            val prefs by container.userPrefsRepository.prefs.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val darkTheme =
                when (prefs.themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }
            LaunchedEffect(darkTheme) {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            OhmBenchTheme(darkTheme = darkTheme, dynamicColor = prefs.dynamicColor) {
                AppRoot(
                    container = container,
                    initialRoute = activeRoute.value,
                    routeNonce = routeEventNonce.intValue,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_ROUTE_NONCE, routeEventNonce.intValue)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeRoute.value = extractRoute(intent)
        routeEventNonce.intValue += 1
    }

    private fun extractRoute(intent: Intent?): String = intent?.getStringExtra(EXTRA_ROUTE) ?: ROUTE_RESISTOR

    companion object {
        private const val STATE_ROUTE_NONCE = "io.appfactory.ohmbench.STATE_ROUTE_NONCE"
        const val EXTRA_ROUTE = "io.appfactory.ohmbench.EXTRA_ROUTE"
        const val ROUTE_RESISTOR = "resistor"
        const val ROUTE_SMD = "smd"
        const val ROUTE_CALC = "calc"
        const val ROUTE_LED = "led"
        const val ROUTE_LAB = "lab"
        const val ROUTE_BENCH = "bench"
    }
}
