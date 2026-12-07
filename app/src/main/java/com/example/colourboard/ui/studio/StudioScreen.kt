package com.example.colourboard.ui.studio

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.colourboard.data.AnalysisWindow
import com.example.colourboard.data.AutoClearTimer
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.data.HapticPattern
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.data.KeyboardThemeMode
import com.example.colourboard.data.SoundPreset
import com.example.colourboard.engine.AnalysisStatus
import com.example.colourboard.ime.ColourBoardKeyboardRoot
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismMint
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet
import kotlin.math.roundToInt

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
    var pickingCategory by remember { mutableStateOf<KeyCategory?>(null) }
    var photoOcrWantsOverlay by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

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

    // Zero-permission Android Photo Picker for Non-Root Photo OCR fallback (tap or long-press overlay)
    val photoOcrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.runNonRootPhotoOcr(uri, openOverlay = photoOcrWantsOverlay)
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "ColourBoard",
                            style = TextStyle(
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                brush = Brush.horizontalGradient(
                                    listOf(PrismCyan, PrismBlue, PrismViolet, PrismPink)
                                )
                            )
                        )
                        Text(
                            text = "ColorOS 17 Glass · Gboard Ergonomics",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.replayBootSequence() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("studio_replay_intro_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Replay 4-step ColorOS 17 intro",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "Intro", fontSize = 12.5.sp)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Keyboard, contentDescription = "Setup and Playground") },
                    label = { Text("Setup & Test") },
                    modifier = Modifier.testTag("nav_tab_setup")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Palette, contentDescription = "Visuals and Themes") },
                    label = { Text("Themes & Feel") },
                    modifier = Modifier.testTag("nav_tab_themes")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.GraphicEq, contentDescription = "Sound and Haptics") },
                    label = { Text("Sound Studio") },
                    modifier = Modifier.testTag("nav_tab_audio")
                )
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(150))) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            label = "studio_tab_content"
        ) { tab ->
            when (tab) {
                0 -> SetupAndPlaygroundTab(
                    imeStatus = imeStatus,
                    analysisStatus = analysisStatus,
                    settings = settings,
                    isRunningOcr = isRunningOcr,
                    clipboardEntries = clipboardEntries,
                    playground = playgroundController,
                    onOpenInputSettings = {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onShowInputPicker = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showInputMethodPicker()
                    },
                    onRootAutoSwitchIme = viewModel::rootEnableAndSwitchIme,
                    onRootScreenOcr = { openOverlay -> viewModel.runRootScreenOcrTest(openOverlay) },
                    onPhotoOcr = { openOverlay ->
                        photoOcrWantsOverlay = openOverlay
                        photoOcrLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSelectAnalysisWindow = viewModel::setAnalysisWindow,
                    onResetAnalysis = viewModel::resetAnalysisTimer,
                    onSelectAutoClear = viewModel::setClipboardAutoClear,
                    onCopySample = {
                        viewModel.copySampleToClipboard("ColourBoard prism glass feels effortless ✨")
                    },
                    onTriggerScreenshotChip = viewModel::triggerSampleScreenshotChip
                )
                1 -> ThemesAndFeelTab(
                    settings = settings,
                    analysisStatus = analysisStatus,
                    isCheckingRoot = isCheckingRoot,
                    isRunningOcr = isRunningOcr,
                    onThemeSelect = viewModel::setThemeMode,
                    onGlowChange = viewModel::setTouchGlowIntensity,
                    onHapticStrengthChange = viewModel::setMasterHapticStrength,
                    onSoundToggle = viewModel::setMasterSoundEnabled,
                    onHapticToggle = viewModel::setMasterHapticsEnabled,
                    onSoundVolumeChange = viewModel::setSoundVolume,
                    onNumberRowToggle = viewModel::setShowNumberRow,
                    onAutoClearSelect = viewModel::setClipboardAutoClear,
                    onSelectAnalysisWindow = viewModel::setAnalysisWindow,
                    onResetAnalysis = viewModel::resetAnalysisTimer,
                    onToggleRoot = viewModel::toggleRootFeaturesInStudio,
                    onReopenRootChoice = viewModel::reopenRootChoicePage,
                    onRootAutoSwitchIme = viewModel::rootEnableAndSwitchIme,
                    onRootScreenOcr = { viewModel.runRootScreenOcrTest(openOverlay = true) }
                )
                2 -> SoundHapticStudioTab(
                    settings = settings,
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
            }
        }
    }

    // Interactive OCR Text Block Selection Overlay Sheet (Screen & Photo Long-Press OCR)
    ocrOverlayResult?.let { ocr ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissOcrOverlay() },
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
                            tint = PrismViolet
                        )
                        Text(
                            text = "Extracted Text (${ocr.textBlocks.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.copySampleToClipboard(ocr.extractedText)
                                viewModel.dismissOcrOverlay()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("studio_ocr_sheet_copy_all")
                        ) {
                            Text("Copy All", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                playgroundController.pasteDirectText(ocr.extractedText)
                                viewModel.dismissOcrOverlay()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("studio_ocr_sheet_paste_all")
                        ) {
                            Text("Paste All", fontSize = 12.sp)
                        }
                    }
                }

                Text(
                    text = "Tap any block to paste it into the Playground, or copy individual blocks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, PrismViolet.copy(alpha = 0.35f)),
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.copySampleToClipboard(block) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy block",
                                        tint = PrismCyan,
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
                                        tint = PrismViolet,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SetupAndPlaygroundTab(
    imeStatus: ImeActivationStatus,
    analysisStatus: AnalysisStatus,
    settings: ColourBoardSettings,
    isRunningOcr: Boolean,
    clipboardEntries: List<com.example.colourboard.data.ClipboardEntry>,
    playground: InteractivePlaygroundController,
    onOpenInputSettings: () -> Unit,
    onShowInputPicker: () -> Unit,
    onRootAutoSwitchIme: () -> Unit,
    onRootScreenOcr: (openOverlay: Boolean) -> Unit,
    onPhotoOcr: (openOverlay: Boolean) -> Unit,
    onSelectAnalysisWindow: (AnalysisWindow) -> Unit,
    onResetAnalysis: () -> Unit,
    onSelectAutoClear: (AutoClearTimer) -> Unit,
    onCopySample: () -> Unit,
    onTriggerScreenshotChip: () -> Unit
) {
    val textFieldValue by playground.textField.collectAsStateWithLifecycle()
    val kbUiState by playground.uiState.collectAsStateWithLifecycle()
    var showInAppDeck by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Optional Root-Assisted One-Tap IME Switcher (only shown when Root is enabled & granted)
            if (settings.rootFeaturesEnabled && settings.rootGranted) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                        border = BorderStroke(1.dp, PrismViolet.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = "Root quick setup",
                                    tint = PrismViolet,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Root Quick Setup (${settings.rootProviderLabel})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Enable & activate ColourBoard in one tap via su.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = onRootAutoSwitchIme,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrismViolet,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("setup_root_auto_ime_button")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Root Auto-Enable & Switch IME", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Step 1: Enable ColourBoard
            item {
                SetupActionCard(
                    stepNumber = "1",
                    title = "Enable ColourBoard",
                    description = "Turn on ColourBoard in Android System Input settings.",
                    buttonLabel = if (imeStatus.isEnabledInSystem) "Enabled · Open Settings" else "Open Input Settings",
                    isComplete = imeStatus.isEnabledInSystem,
                    icon = Icons.Filled.Settings,
                    onClick = onOpenInputSettings,
                    tag = "setup_enable_ime_button"
                )
            }

            // Step 2: Switch to ColourBoard
            item {
                SetupActionCard(
                    stepNumber = "2",
                    title = "Switch Keyboard",
                    description = "Open the system input method picker and select ColourBoard.",
                    buttonLabel = if (imeStatus.isSelectedAsDefault) "Active · Switch IME" else "Choose Input Method",
                    isComplete = imeStatus.isSelectedAsDefault,
                    icon = Icons.Filled.SwapHoriz,
                    onClick = onShowInputPicker,
                    tag = "setup_switch_ime_button"
                )
            }

            // Analysis-First Suggestion Bar Status & 1h / 5h Selector
            item {
                AnalysisDelaySettingsCard(
                    status = analysisStatus,
                    selectedWindow = settings.analysisWindow,
                    onSelectWindow = onSelectAnalysisWindow,
                    onResetAnalysis = onResetAnalysis
                )
            }

            // Step 3: Live Typing Playground
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StepBadge("3", isComplete = false)
                                Column {
                                    Text(
                                        text = "Live Typing Playground",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Swipe-type words, try \"25+75=\", spacebar slide, or backspace left-swipe",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = textFieldValue,
                            onValueChange = { playground.onExternalTextChange(it) },
                            placeholder = {
                                Text("Tap or swipe across letters (try gliding \"hello\" or 25+75=)…")
                            },
                            shape = RoundedCornerShape(16.dp),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_playground_input")
                        )

                        // Quick live demo triggers for Copy, Screenshot, Root Screen OCR (tap / hold), & Photo OCR (tap / hold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (settings.rootFeaturesEnabled && settings.rootGranted) {
                                Surface(
                                    shape = CircleShape,
                                    color = PrismViolet.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, PrismViolet.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            enabled = !isRunningOcr,
                                            onClick = { onRootScreenOcr(false) },
                                            onLongClick = { onRootScreenOcr(true) }
                                        )
                                        .testTag("playground_root_ocr_btn")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = PrismViolet, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = if (isRunningOcr) "Scanning…" else "Root OCR (Hold: Select)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        enabled = !isRunningOcr,
                                        onClick = { onPhotoOcr(true) },
                                        onLongClick = { onPhotoOcr(true) }
                                    )
                                    .testTag("playground_photo_ocr_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("Photo OCR", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            FilledTonalButton(
                                onClick = onCopySample,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("playground_copy_sample_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Copy Chip", fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                onClick = onTriggerScreenshotChip,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("playground_screenshot_chip_btn")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Screenshot Chip", fontSize = 12.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Built-in Interactive ColourBoard Deck",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = showInAppDeck,
                                onCheckedChange = { showInAppDeck = it },
                                modifier = Modifier.testTag("playground_deck_toggle")
                            )
                        }
                    }
                }
            }
        }

        // Docked Live Interactive ColourBoard Preview right inside Setup & Playground
        AnimatedVisibility(visible = showInAppDeck) {
            Surface(
                shadowElevation = 10.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ColourBoardKeyboardRoot(
                    uiState = kbUiState,
                    settings = settings,
                    clipboardEntries = clipboardEntries,
                    onSelectAutoClear = onSelectAutoClear,
                    listener = playground,
                    applyNavBarInsets = false
                )
            }
        }
    }
}

@Composable
private fun SetupActionCard(
    stepNumber: String,
    title: String,
    description: String,
    buttonLabel: String,
    isComplete: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isComplete) PrismMint.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepBadge(stepNumber, isComplete = isComplete)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isComplete) PrismMint.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary,
                    contentColor = if (isComplete) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(tag)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = buttonLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StepBadge(number: String, isComplete: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (isComplete) {
                    Brush.linearGradient(listOf(PrismMint, PrismCyan))
                } else {
                    Brush.linearGradient(listOf(PrismCyan, PrismViolet))
                }
            )
    ) {
        if (isComplete) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = number,
                color = Color.White,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun AnalysisDelaySettingsCard(
    status: AnalysisStatus,
    selectedWindow: AnalysisWindow,
    onSelectWindow: (AnalysisWindow) -> Unit,
    onResetAnalysis: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (status.isPredictionsUnlocked) PrismMint.copy(alpha = 0.65f) else PrismCyan.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Typing pattern analysis delay",
                        tint = if (status.isPredictionsUnlocked) PrismMint else PrismCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Analysis-First Prediction Gate",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (status.isPredictionsUnlocked) {
                                "Predictions unlocked · ${status.wordsAnalyzed} words learned"
                            } else {
                                "Analyzing typing pattern (${selectedWindow.shortLabel}) · ${status.formatRemainingCompact()}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status.isPredictionsUnlocked) PrismMint else PrismBlue
                        )
                    }
                }
            }

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(status.progressFraction.coerceIn(0.03f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                if (status.isPredictionsUnlocked) listOf(PrismMint, PrismCyan)
                                else listOf(PrismCyan, PrismViolet, PrismPink)
                            )
                        )
                )
            }

            Text(
                text = "Predictions stay hidden while ColourBoard studies your local typing patterns for the selected window (persists across restarts).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnalysisWindow.entries.forEach { window ->
                    FilterChip(
                        selected = selectedWindow == window,
                        onClick = { onSelectWindow(window) },
                        label = { Text(window.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrismCyan.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.testTag("analysis_window_${window.id}")
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onResetAnalysis,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("analysis_reset_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset analysis timer", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
private fun RootExtensionControlCard(
    settings: ColourBoardSettings,
    isCheckingRoot: Boolean,
    isRunningOcr: Boolean,
    onToggleRoot: (Boolean) -> Unit,
    onReopenRootChoice: () -> Unit,
    onRootAutoSwitchIme: () -> Unit,
    onRootScreenOcr: () -> Unit
) {
    val active = settings.rootFeaturesEnabled && settings.rootGranted
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) PrismViolet.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = "Root extension settings",
                        tint = if (active) PrismViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Root (su) Extension Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isCheckingRoot -> "Checking su access…"
                                active -> "Active · ${settings.rootProviderLabel} (screencap OCR + IME switch)"
                                else -> "No Root Mode · Full standard fallback active"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) PrismViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = active,
                    enabled = !isCheckingRoot,
                    onCheckedChange = onToggleRoot,
                    modifier = Modifier.testTag("studio_root_opt_in_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReopenRootChoice,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("studio_reopen_root_choice_btn")
                ) {
                    Text("Change Root / No Root", fontSize = 12.sp)
                }
                if (active) {
                    FilledTonalButton(
                        onClick = onRootAutoSwitchIme,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("studio_root_ime_btn")
                    ) {
                        Text("Root Switch IME", fontSize = 12.sp)
                    }
                    FilledTonalButton(
                        onClick = onRootScreenOcr,
                        enabled = !isRunningOcr,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("studio_root_ocr_test_btn")
                    ) {
                        Text(if (isRunningOcr) "Scanning…" else "Test Screen OCR", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemesAndFeelTab(
    settings: ColourBoardSettings,
    analysisStatus: AnalysisStatus,
    isCheckingRoot: Boolean,
    isRunningOcr: Boolean,
    onThemeSelect: (KeyboardThemeMode) -> Unit,
    onGlowChange: (Float) -> Unit,
    onHapticStrengthChange: (Float) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onNumberRowToggle: (Boolean) -> Unit,
    onAutoClearSelect: (AutoClearTimer) -> Unit,
    onSelectAnalysisWindow: (AnalysisWindow) -> Unit,
    onResetAnalysis: () -> Unit,
    onToggleRoot: (Boolean) -> Unit,
    onReopenRootChoice: () -> Unit,
    onRootAutoSwitchIme: () -> Unit,
    onRootScreenOcr: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RootExtensionControlCard(
                settings = settings,
                isCheckingRoot = isCheckingRoot,
                isRunningOcr = isRunningOcr,
                onToggleRoot = onToggleRoot,
                onReopenRootChoice = onReopenRootChoice,
                onRootAutoSwitchIme = onRootAutoSwitchIme,
                onRootScreenOcr = onRootScreenOcr
            )
        }
        item {
            AnalysisDelaySettingsCard(
                status = analysisStatus,
                selectedWindow = settings.analysisWindow,
                onSelectWindow = onSelectAnalysisWindow,
                onResetAnalysis = onResetAnalysis
            )
        }
        item {
            Text(
                text = "Surface Theme",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyboardThemeMode.entries.forEach { mode ->
                    val selected = settings.themeMode == mode
                    val previewBrush = when (mode) {
                        KeyboardThemeMode.LIGHT -> Brush.linearGradient(listOf(Color(0xFFF6F9FF), Color(0xFFDDE7F7)))
                        KeyboardThemeMode.DARK -> Brush.linearGradient(listOf(Color(0xFF141B2D), Color(0xFF0A0E19)))
                        KeyboardThemeMode.GLASS -> Brush.linearGradient(listOf(Color(0xFF1A294B), Color(0xFF2B1E4E), Color(0xFF3A1D4B)))
                    }
                    Surface(
                        onClick = { onThemeSelect(mode) },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) PrismCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                            .testTag("theme_option_${mode.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(previewBrush)
                                .padding(10.dp)
                        ) {
                            // Mini decorative keycap dots
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.align(Alignment.TopStart)
                            ) {
                                repeat(3) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 14.dp, height = 10.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (mode == KeyboardThemeMode.LIGHT) Color.White
                                                else Color.White.copy(alpha = 0.22f + idx * 0.08f)
                                            )
                                    )
                                }
                            }
                            Text(
                                text = mode.label,
                                color = if (mode == KeyboardThemeMode.LIGHT) Color(0xFF111827) else Color.White,
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
            }
        }

        // Touch Glow & Master Haptics Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SliderSettingRow(
                        title = "Touch Glow Intensity",
                        valuePercent = (settings.touchGlowIntensity * 100).roundToInt(),
                        value = settings.touchGlowIntensity,
                        onValueChange = onGlowChange,
                        accent = PrismCyan,
                        tag = "slider_touch_glow"
                    )

                    SliderSettingRow(
                        title = "Master Haptic Strength",
                        valuePercent = (settings.masterHapticStrength * 100).roundToInt(),
                        value = settings.masterHapticStrength,
                        onValueChange = onHapticStrengthChange,
                        accent = PrismViolet,
                        tag = "slider_haptic_strength"
                    )

                    SliderSettingRow(
                        title = "Key Sound Volume",
                        valuePercent = (settings.soundVolume * 100).roundToInt(),
                        value = settings.soundVolume,
                        onValueChange = onSoundVolumeChange,
                        accent = PrismPink,
                        tag = "slider_sound_volume"
                    )
                }
            }
        }

        // Ergonomics & Toggles Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToggleSettingRow(
                        title = "Dedicated Number Row (1–0)",
                        subtitle = "Show quick digits directly above Q–P",
                        checked = settings.showNumberRow,
                        onCheckedChange = onNumberRowToggle,
                        tag = "toggle_number_row"
                    )
                    ToggleSettingRow(
                        title = "Master Key Tap Sounds",
                        subtitle = "Enable built-in & custom per-category key audio",
                        checked = settings.masterSoundEnabled,
                        onCheckedChange = onSoundToggle,
                        tag = "toggle_master_sound"
                    )
                    ToggleSettingRow(
                        title = "Master Haptic Vibration",
                        subtitle = "Enable tactile pulses across keys & gestures",
                        checked = settings.masterHapticsEnabled,
                        onCheckedChange = onHapticToggle,
                        tag = "toggle_master_haptic"
                    )
                }
            }
        }

        // Clipboard Auto-Clear Policy Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Clipboard Auto-Clear Timer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Automatically expire unpinned sensitive clips while keeping pinned items forever.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoClearTimer.entries.forEach { timer ->
                            FilterChip(
                                selected = settings.clipboardAutoClear == timer,
                                onClick = { onAutoClearSelect(timer) },
                                label = { Text(timer.label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundHapticStudioTab(
    settings: ColourBoardSettings,
    onSoundToggle: (Boolean) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onSelectPreset: (KeyCategory, SoundPreset) -> Unit,
    onPickCustomAudio: (KeyCategory) -> Unit,
    onSelectHapticPattern: (KeyCategory, HapticPattern) -> Unit,
    onCategoryHapticStrength: (KeyCategory, Float) -> Unit,
    onPreviewCategory: (KeyCategory) -> Unit,
    onResetCategory: (KeyCategory) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master Sound & Haptic Quick Controls
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = PrismBlue)
                        Text("Sound", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Switch(
                            checked = settings.masterSoundEnabled,
                            onCheckedChange = onSoundToggle,
                            modifier = Modifier.testTag("audio_master_sound_switch")
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Vibration, contentDescription = null, tint = PrismViolet)
                        Text("Haptics", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Switch(
                            checked = settings.masterHapticsEnabled,
                            onCheckedChange = onHapticToggle,
                            modifier = Modifier.testTag("audio_master_haptic_switch")
                        )
                    }
                }
            }
        }

        // All 5 Per-Category Custom Sound & Haptic Cards
        items(KeyCategory.entries, key = { it.id }) { category ->
            val cfg = settings.categoryConfigs[category] ?: return@items
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header + Preview + Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = category.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onPreviewCategory(category) },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(PrismCyan.copy(alpha = 0.16f))
                                .testTag("preview_cat_${category.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Preview ${category.title} sound and haptic",
                                tint = PrismBlue
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { onResetCategory(category) },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("reset_cat_${category.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = "Reset ${category.title} to default",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Active Custom Audio File Badge (if user selected a WAV/MP3/OGG)
                    if (!cfg.customSoundName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrismMint.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, PrismMint.copy(alpha = 0.6f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.AudioFile, contentDescription = null, tint = PrismMint, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Custom audio: ${cfg.customSoundName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Built-in Sound Presets Row
                    Text(
                        text = "Built-in Sound Preset",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoundPreset.entries.forEach { preset ->
                            val selected = cfg.customSoundPath == null && cfg.soundPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(category, preset) },
                                label = { Text(preset.displayName, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrismCyan.copy(alpha = 0.22f)
                                )
                            )
                        }
                    }

                    // Pick Custom Audio File from Storage (WAV/MP3/OGG via SAF)
                    OutlinedButton(
                        onClick = { onPickCustomAudio(category) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("pick_audio_${category.id}")
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pick Custom Sound (WAV / MP3 / OGG)", fontSize = 13.sp)
                    }

                    // Haptic Pattern Selector
                    Text(
                        text = "Tapping / Haptic Pattern",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HapticPattern.entries.forEach { pattern ->
                            FilterChip(
                                selected = cfg.hapticPattern == pattern,
                                onClick = { onSelectHapticPattern(category, pattern) },
                                label = { Text(pattern.displayName, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrismViolet.copy(alpha = 0.24f)
                                )
                            )
                        }
                    }

                    // Per-Category Haptic Strength Slider
                    SliderSettingRow(
                        title = "Category Haptic Strength",
                        valuePercent = (cfg.hapticStrength * 100).roundToInt(),
                        value = cfg.hapticStrength,
                        onValueChange = { onCategoryHapticStrength(category, it) },
                        accent = PrismViolet,
                        tag = "haptic_slider_${category.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valuePercent: Int,
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = "$valuePercent%",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
