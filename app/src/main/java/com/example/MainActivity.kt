package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.colourboard.ime.ColourBoardBridge
import com.example.colourboard.ui.boot.ColorOsBootSequenceScreen
import com.example.colourboard.ui.boot.RootModeChoiceScreen
import com.example.colourboard.ui.studio.ColourBoardStudioScreen
import com.example.colourboard.ui.studio.OnboardingStage
import com.example.colourboard.ui.studio.StudioViewModel
import com.example.ui.theme.ColourBoardTheme

class MainActivity : ComponentActivity() {

    private val studioViewModel: StudioViewModel by viewModels()

    // Non-root Android 14+ screenshot callback (requires zero storage permissions)
    private val screenCaptureCallback: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ScreenCaptureCallback {
            ColourBoardBridge.notifyScreenshotCaptured(label = "Screenshot captured · Action")
        }
    } else {
        null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val stage by studioViewModel.onboardingStage.collectAsStateWithLifecycle()
            val isCheckingRoot by studioViewModel.isCheckingRoot.collectAsStateWithLifecycle()
            val lastRootCheck by studioViewModel.lastRootCheck.collectAsStateWithLifecycle()
            val view = LocalView.current

            // Entire ColourBoard Studio & onboarding uses the crisp daylight mint-white palette
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
            }

            ColourBoardTheme(darkTheme = false) {
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = { fadeIn(tween(340)).togetherWith(fadeOut(tween(220))) },
                    label = "colourboard_root_boot_studio"
                ) { currentStage ->
                    when (currentStage) {
                        OnboardingStage.ROOT_CHOICE -> {
                            RootModeChoiceScreen(
                                isCheckingRoot = isCheckingRoot,
                                lastRootResult = lastRootCheck,
                                onChooseRoot = { studioViewModel.requestRootAndContinue() },
                                onChooseNoRoot = { studioViewModel.selectNoRootAndContinue() }
                            )
                        }
                        OnboardingStage.BOOT_SEQUENCE -> {
                            ColorOsBootSequenceScreen(
                                onGetStarted = { studioViewModel.completeBootSequence() }
                            )
                        }
                        OnboardingStage.STUDIO -> {
                            ColourBoardStudioScreen(viewModel = studioViewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val cb = screenCaptureCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && cb is ScreenCaptureCallback) {
            runCatching { registerScreenCaptureCallback(mainExecutor, cb) }
        }
    }

    override fun onResume() {
        super.onResume()
        studioViewModel.refreshImeStatus()
    }

    override fun onStop() {
        val cb = screenCaptureCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && cb is ScreenCaptureCallback) {
            runCatching { unregisterScreenCaptureCallback(cb) }
        }
        super.onStop()
    }
}
