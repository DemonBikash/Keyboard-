package com.example.colourboard.ui.studio

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.ime.ColourBoardKeyboardRoot
import com.example.ui.theme.MintCanvasBg
import com.example.ui.theme.MintHairline
import com.example.ui.theme.MintInkPrimary
import com.example.ui.theme.MintInkSecondary
import com.example.ui.theme.MintSoftTile
import com.example.ui.theme.MintSurfaceWhite
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PlusJakartaFontFamily

private data class MintNavItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

/**
 * Main ColourBoard Studio Shell matching the minimalist daylight mint-white & deep pine-teal mockup:
 * - Home top bar with teal circular keyboard badge + "ColourBoard" + sparkle quick-action button
 * - Centered back-header on Superuser tools, Settings, and Themes & Sound Studio sub-screen
 * - Floating crisp white 3-tab pill bottom bar: [Home] · [Superuser] · [Settings]
 * - Docked live ColourBoardKeyboardRoot deck toggled via "Try your keyboard"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColourBoardStudioScreen(
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val analysisStatus by viewModel.analysisStatus.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isCheckingRoot by viewModel.isCheckingRoot.collectAsStateWithLifecycle()
    val isRunningOcr by viewModel.isRunningOcr.collectAsStateWithLifecycle()
    val ocrOverlayResult by viewModel.ocrOverlayResult.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showThemesStudio by remember { mutableStateOf(false) }
    var showInAppDeck by remember { mutableStateOf(false) }
    var pickingCategory by remember { mutableStateOf<KeyCategory?>(null) }
    var photoOcrWantsOverlay by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Hardware/gesture back support for sub-screen and secondary tabs
    BackHandler(enabled = showThemesStudio) {
        showThemesStudio = false
    }
    BackHandler(enabled = !showThemesStudio && showInAppDeck) {
        showInAppDeck = false
    }
    BackHandler(enabled = !showThemesStudio && !showInAppDeck && selectedTab != 0) {
        selectedTab = 0
    }

    val playgroundController = remember {
        InteractivePlaygroundController(
            context = context,
            scope = scope,
            prefs = viewModel.prefs,
            soundHaptic = viewModel.soundHaptic,
            clipboardStore = viewModel.clipboardStore,
            typingAnalyzer = viewModel.typingAnalyzer
        )
    }

    LaunchedEffect(showThemesStudio, selectedTab, showInAppDeck) {
        playgroundController.isActive = !showThemesStudio && selectedTab == 0 && showInAppDeck
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pickingCategory
        if (uri != null && target != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importCategoryCustomSound(target, uri)
        }
        pickingCategory = null
    }

    val photoOcrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.runNonRootPhotoOcr(uri, openOverlay = photoOcrWantsOverlay)
        }
    }

    val navItems = remember {
        listOf(
            MintNavItem("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
            MintNavItem("Superuser", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_tab_root"),
            MintNavItem("Settings", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_tab_nonroot")
        )
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val openInputSettings = {
        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }
    val showInputPicker = {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MintCanvasBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Context-aware Minimalist Header matching Screens 2, 3, and 4
            if (!showThemesStudio && selectedTab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(PineTeal)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "ColourBoard logo",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = "ColourBoard",
                            color = MintInkPrimary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }

                    // Top-right subtle sparkle circular button -> opens Themes & Sound Studio
                    Surface(
                        onClick = {
                            showInAppDeck = false
                            showThemesStudio = true
                        },
                        shape = CircleShape,
                        color = MintSurfaceWhite,
                        border = BorderStroke(1.dp, MintHairline),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("topbar_themes_studio_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Open Themes and Sound Studio",
                                tint = MintInkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            } else {
                // Centered Back-Navigation Header (Superuser tools / Settings / Themes & Sound)
                val headerTitle = when {
                    showThemesStudio -> "Themes & Sound"
                    selectedTab == 1 -> "Superuser tools"
                    else -> "Settings"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (showThemesStudio) {
                                showThemesStudio = false
                            } else {
                                selectedTab = 0
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(44.dp)
                            .testTag("topbar_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = MintInkPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = headerTitle,
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            // Active Content Area (Home / Superuser / Settings / Themes & Sound sub-screen)
            val routeKey = if (showThemesStudio) -1 else selectedTab
            AnimatedContent(
                targetState = routeKey,
                transitionSpec = { fadeIn(tween(190)).togetherWith(fadeOut(tween(130))) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "studio_tab_content"
            ) { route ->
                when (route) {
                    -1 -> ThemesAndSoundTab(
                        settings = settings,
                        onThemeSelect = viewModel::setThemeMode,
                        onDynamicColorToggle = viewModel::setDynamicColorEnabled,
                        onApplyGboardSoundAll = viewModel::applyGboardSoundToAll,
                        onGlowChange = viewModel::setTouchGlowIntensity,
                        onHapticStrengthChange = viewModel::setMasterHapticStrength,
                        onSoundVolumeChange = viewModel::setSoundVolume,
                        onNumberRowToggle = viewModel::setShowNumberRow,
                        onSoundToggle = viewModel::setMasterSoundEnabled,
                        onHapticToggle = viewModel::setMasterHapticsEnabled,
                        onSelectPreset = viewModel::selectCategorySoundPreset,
                        onPickCustomAudio = { category ->
                            pickingCategory = category
                            audioPickerLauncher.launch(arrayOf("audio/*"))
                        },
                        onSelectHapticPattern = viewModel::selectCategoryHapticPattern,
                        onCategoryHapticStrength = viewModel::setCategoryHapticStrength,
                        onPreviewCategory = viewModel::previewCategory,
                        onResetCategory = viewModel::resetCategory
                    )

                    0 -> StudioHomeTab(
                        imeStatus = imeStatus,
                        analysisStatus = analysisStatus,
                        settings = settings,
                        isRunningOcr = isRunningOcr,
                        clipboardCount = clipboardEntries.size,
                        playground = playgroundController,
                        showInAppDeck = showInAppDeck,
                        onToggleInAppDeck = { showInAppDeck = it },
                        onMiniKeyFeedback = { cat -> viewModel.soundHaptic.playKeyFeedback(cat) },
                        onSelectTheme = viewModel::setThemeMode,
                        onOpenInputSettings = openInputSettings,
                        onShowInputPicker = showInputPicker,
                        onRootScreenOcr = { openOverlay -> viewModel.runRootScreenOcrTest(openOverlay) },
                        onPhotoOcr = { openOverlay ->
                            photoOcrWantsOverlay = openOverlay
                            photoOcrLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onCopySample = {
                            viewModel.copySampleToClipboard("ColourBoard feels crisp and effortless ✨")
                        },
                        onTriggerScreenshotChip = viewModel::triggerSampleScreenshotChip,
                        onOpenThemesStudio = {
                            showInAppDeck = false
                            showThemesStudio = true
                        },
                        onNavigateTab = { target ->
                            showInAppDeck = false
                            selectedTab = target
                        }
                    )

                    1 -> RootSettingsTab(
                        settings = settings,
                        imeIsDefault = imeStatus.isSelectedAsDefault,
                        isCheckingRoot = isCheckingRoot,
                        isRunningOcr = isRunningOcr,
                        onToggleRoot = viewModel::toggleRootFeaturesInStudio,
                        onVerifyRoot = viewModel::verifyRootConnection,
                        onShowInputPicker = showInputPicker,
                        onReopenRootChoice = viewModel::reopenRootChoicePage,
                        onRootAutoSwitchIme = viewModel::rootEnableAndSwitchIme,
                        onRootScreenOcrInstant = { viewModel.runRootScreenOcrTest(openOverlay = false) },
                        onRootScreenOcrOverlay = { viewModel.runRootScreenOcrTest(openOverlay = true) }
                    )

                    else -> NonRootSettingsTab(
                        imeStatus = imeStatus,
                        settings = settings,
                        analysisStatus = analysisStatus,
                        isRunningOcr = isRunningOcr,
                        clipboardEntries = clipboardEntries,
                        onOpenInputSettings = openInputSettings,
                        onShowInputPicker = showInputPicker,
                        onOpenThemesStudio = {
                            showInAppDeck = false
                            showThemesStudio = true
                        },
                        onDynamicColorToggle = viewModel::setDynamicColorEnabled,
                        onApplyGboardSoundAll = viewModel::applyGboardSoundToAll,
                        onNumberRowToggle = viewModel::setShowNumberRow,
                        onHapticToggle = viewModel::setMasterHapticsEnabled,
                        onSoundToggle = viewModel::setMasterSoundEnabled,
                        onPhotoOcr = {
                            photoOcrWantsOverlay = true
                            photoOcrLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSelectAnalysisWindow = viewModel::setAnalysisWindow,
                        onResetAnalysis = viewModel::resetAnalysisTimer,
                        onAutoClearSelect = viewModel::setClipboardAutoClear,
                        onClearUnpinnedClips = {
                            viewModel.clipboardStore.clearUnpinned()
                            viewModel.soundHaptic.playKeyFeedback(KeyCategory.BACKSPACE)
                        },
                        onCopySample = {
                            viewModel.copySampleToClipboard("ColourBoard feels crisp and effortless ✨")
                        },
                        onReplayIntro = viewModel::replayBootSequence,
                        onReopenRootChoice = viewModel::reopenRootChoicePage
                    )
                }
            }

            // Docked Interactive ColourBoard Deck (shown on Home when "Try your keyboard" is active)
            AnimatedVisibility(
                visible = !showThemesStudio && selectedTab == 0 && showInAppDeck,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(140)) + slideOutVertically { it / 2 }
            ) {
                val kbUiState by playgroundController.uiState.collectAsStateWithLifecycle()
                Surface(
                    shadowElevation = 12.dp,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColourBoardKeyboardRoot(
                        uiState = kbUiState,
                        settings = settings,
                        clipboardEntries = clipboardEntries,
                        onSelectAutoClear = viewModel::setClipboardAutoClear,
                        listener = playgroundController,
                        applyNavBarInsets = true
                    )
                }
            }
        }

        // Floating Crisp White 3-Tab Pill Bottom Navigation Bar (Home · Superuser · Settings)
        AnimatedVisibility(
            visible = !showThemesStudio && !(selectedTab == 0 && showInAppDeck),
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            FloatingMintNavBar(
                items = navItems,
                selectedIndex = selectedTab,
                onSelect = { idx ->
                    selectedTab = idx
                    if (idx != 0) showInAppDeck = false
                }
            )
        }

        // Snackbar feedback cleanly positioned above the floating white nav dock
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showThemesStudio || (selectedTab == 0 && showInAppDeck)) 12.dp else 94.dp)
        )
    }

    // Interactive OCR Text Block Selection Overlay Sheet (Screen & Photo OCR)
    ocrOverlayResult?.let { ocr ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissOcrOverlay() },
            containerColor = MintSurfaceWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DocumentScanner,
                            contentDescription = "OCR text overlay",
                            tint = PineTeal
                        )
                        Text(
                            text = "Extracted Text (${ocr.textBlocks.size})",
                            color = MintInkPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.copySampleToClipboard(ocr.extractedText)
                                viewModel.dismissOcrOverlay()
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MintHairline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("studio_ocr_sheet_copy_all")
                        ) {
                            Text("Copy All", color = MintInkPrimary, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                playgroundController.pasteDirectText(ocr.extractedText)
                                viewModel.dismissOcrOverlay()
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PineTeal,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("studio_ocr_sheet_paste_all")
                        ) {
                            Text("Paste All", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Text(
                    text = "Tap any block to paste it into the Playground, or copy individual blocks.",
                    color = MintInkSecondary,
                    fontSize = 13.sp
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    items(ocr.textBlocks) { block ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintSoftTile,
                            border = BorderStroke(1.dp, MintHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playgroundController.pasteDirectText(block)
                                    viewModel.dismissOcrOverlay()
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                            ) {
                                Text(
                                    text = block,
                                    color = MintInkPrimary,
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.copySampleToClipboard(block) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy block",
                                        tint = PineTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        playgroundController.pasteDirectText(block)
                                        viewModel.dismissOcrOverlay()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = "Paste block",
                                        tint = MintInkPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating Crisp White 3-Tab Pill Bottom Navigation Bar matching Screens 2, 3, and 4 of the mockup:
 * Home · Superuser · Settings with pine-teal active icon & label.
 */
@Composable
private fun FloatingMintNavBar(
    items: List<MintNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MintSurfaceWhite,
        border = BorderStroke(1.dp, MintHairline),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val contentTint by animateColorAsState(
                    targetValue = if (selected) PineTeal else MintInkSecondary,
                    animationSpec = tween(180),
                    label = "mint_nav_tint_$index"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onSelect(index) }
                        .testTag(item.tag)
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.title,
                        tint = contentTint,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.title,
                        color = contentTint,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
