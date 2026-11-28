package tech.darkx.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tech.darkx.remote.ui.DarkXTheme
import tech.darkx.remote.ui.DashboardScreen
import tech.darkx.remote.ui.OnboardingScreen
import tech.darkx.remote.ui.PairingScreen
import tech.darkx.remote.ui.SplashScreen
import tech.darkx.remote.ui.TroubleshootScreen
import tech.darkx.remote.vm.MainViewModel

enum class Screen { SPLASH, ONBOARDING, DASHBOARD, HELP }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { DarkXTheme { App() } }
    }
}

@Composable
fun App(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.SPLASH) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }
    BackHandler(enabled = state.pairing != null) { vm.cancelPairing() }
    BackHandler(enabled = state.pairing == null && screen == Screen.HELP) { screen = Screen.DASHBOARD }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { _ ->
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(300)) },
                label = "screen",
            ) { s ->
                when (s) {
                    Screen.SPLASH -> SplashScreen {
                        screen = if (vm.onboardingDone) Screen.DASHBOARD else Screen.ONBOARDING
                    }
                    Screen.ONBOARDING -> OnboardingScreen { vm.completeOnboarding(); screen = Screen.DASHBOARD }
                    Screen.DASHBOARD -> DashboardScreen(state, vm) { screen = Screen.HELP }
                    Screen.HELP -> TroubleshootScreen { screen = Screen.DASHBOARD }
                }
            }
            state.pairing?.let { PairingScreen(it, vm) }
        }
    }
}
