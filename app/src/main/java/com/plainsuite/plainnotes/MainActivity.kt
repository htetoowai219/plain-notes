package com.plainsuite.plainnotes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.data.preferences.ThemeMode
import com.plainsuite.plainnotes.ui.components.LocalPlainSheetHost
import com.plainsuite.plainnotes.ui.components.PlainBottomSheetHost
import com.plainsuite.plainnotes.ui.components.PlainSheetHostState
import com.plainsuite.plainnotes.ui.navigation.PlainNavHost
import com.plainsuite.plainnotes.ui.navigation.PlainRoutes
import com.plainsuite.plainnotes.ui.theme.PlainMotion
import com.plainsuite.plainnotes.ui.theme.PlainNotesTheme
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val requestedTabState = mutableStateOf<String?>(null)
    private val quickAddSignalState = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchIntent(intent)

        val appContainer = (application as PlainNotesApplication).container

        setContent {
            val themeMode by appContainer.preferencesRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val systemInDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemInDark
            }
            var showBootSplash by remember { mutableStateOf(true) }
            val sheetHostState = remember { PlainSheetHostState() }

            LaunchedEffect(Unit) {
                delay(220L)
                showBootSplash = false
            }

            PlainNotesTheme(darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalPlainSheetHost provides sheetHostState) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PlainNavHost(
                            container = appContainer,
                            requestedTab = requestedTabState.value,
                            onConsumeRequestedTab = { requestedTabState.value = null },
                            quickAddSignal = quickAddSignalState.intValue,
                            onConsumeQuickAddSignal = { quickAddSignalState.intValue = 0 }
                        )

                        PlainBottomSheetHost(hostState = sheetHostState)

                        AnimatedVisibility(
                            visible = showBootSplash,
                            exit = fadeOut(animationSpec = tween(PlainMotion.SURFACE_EXIT_MS))
                        ) {
                            BootSplashOverlay(isDarkTheme = isDarkTheme)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getStringExtra(EXTRA_OPEN_TAB)
        if (tab != null) {
            requestedTabState.value = when (tab) {
                TAB_NOTES -> PlainRoutes.NOTES
                TAB_REMINDERS -> PlainRoutes.REMINDERS
                else -> PlainRoutes.TASKS
            }
        }
        if (intent.getBooleanExtra(EXTRA_QUICK_ADD_TASK, false)) {
            requestedTabState.value = PlainRoutes.TASKS
            quickAddSignalState.intValue += 1
            intent.removeExtra(EXTRA_QUICK_ADD_TASK)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_QUICK_ADD_TASK = "extra_quick_add_task"
        const val TAB_TASKS = "tasks"
        const val TAB_NOTES = "notes"
        const val TAB_REMINDERS = "reminders"
    }
}

@Composable
private fun BootSplashOverlay(isDarkTheme: Boolean) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = PlainSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.padding(top = 48.dp))

        Image(
            painter = painterResource(
                id = if (isDarkTheme) R.drawable.ic_boot_splash_dark else R.drawable.ic_boot_splash_light
            ),
            contentDescription = "Plain Notes mark",
            modifier = Modifier.size(88.dp)
        )

        Column(
            modifier = Modifier.padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
        ) {
            Text(
                text = "Plain Notes",
                style = typography.titleMd,
                color = colors.onBackground
            )
            Text(
                text = "Plain Suite",
                style = typography.labelMd,
                color = colors.mutedText
            )
        }
    }
}
