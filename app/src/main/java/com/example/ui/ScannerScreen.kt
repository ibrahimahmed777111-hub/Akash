package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.image.ImageAndPdfHelper
import com.example.ui.components.AiStatusDialog
import com.example.ui.components.CropZoomDialog
import com.example.ui.components.FamilyResultPanel
import com.example.ui.components.HistoryPanel
import com.example.ui.components.ScannerHeaderCard
import com.example.ui.components.SingleResultPanel
import com.example.ui.components.UploadAndScanPanel
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val ocrMode by viewModel.ocrMode.collectAsStateWithLifecycle()
    val scanType by viewModel.scanType.collectAsStateWithLifecycle()
    val queuedImages by viewModel.queuedImages.collectAsStateWithLifecycle()
    val scanUiState by viewModel.scanUiState.collectAsStateWithLifecycle()
    val singleResult by viewModel.singleResult.collectAsStateWithLifecycle()
    val familyMembers by viewModel.familyMembers.collectAsStateWithLifecycle()
    val activeFamilyIndex by viewModel.activeFamilyIndex.collectAsStateWithLifecycle()
    val allFamilyOpen by viewModel.allFamilyOpen.collectAsStateWithLifecycle()
    val showLineByLine by viewModel.showLineByLine.collectAsStateWithLifecycle()
    val cropTargetIndex by viewModel.cropTargetIndex.collectAsStateWithLifecycle()
    val showAiStatusDialog by viewModel.showAiStatusDialog.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingExportText by remember { mutableStateOf("") }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(1700)
            viewModel.clearToast()
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onFilesSelected(uris)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.onCameraPhotoCaptured(uri)
        }
    }

    fun launchCameraCapture() {
        val file = ImageAndPdfHelper.createCameraImageFile(context)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val permissionDeniedMsg = stringResource(R.string.camera_permission_denied)
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            viewModel.showToast(permissionDeniedMsg)
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && pendingExportText.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(pendingExportText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.showToast("ফাইল সেভ হয়েছে!")
            }.onFailure {
                viewModel.showToast("ফাইল সেভ করা যায়নি")
            }
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AkashScanner", text))
        viewModel.showToast("কপি হয়েছে!")
    }

    if (cropTargetIndex != null) {
        BackHandler { viewModel.closeCrop() }
    } else if (showAiStatusDialog) {
        BackHandler { viewModel.setShowAiStatusDialog(false) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .backgroundColorWithGlows()
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                ) {
                    item(key = "header") {
                        ScannerHeaderCard(
                            ocrMode = ocrMode,
                            onModeChange = viewModel::setOcrMode,
                            onOpenAiStatus = { viewModel.setShowAiStatusDialog(true) }
                        )
                    }

                    item(key = "upload_panel") {
                        UploadAndScanPanel(
                            scanType = scanType,
                            queuedImages = queuedImages,
                            scanUiState = scanUiState,
                            onScanTypeChange = viewModel::setScanType,
                            onPickFiles = {
                                filePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            },
                            onOpenCamera = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    launchCameraCapture()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            onOpenCrop = viewModel::openCrop,
                            onRemoveImage = viewModel::removeQueuedImage,
                            onFastScan = { viewModel.startScan(deep = false) },
                            onDeepScan = { viewModel.startScan(deep = true) },
                            onClearImages = viewModel::clearImages
                        )
                    }

                    if (familyMembers.isNotEmpty()) {
                        item(key = "family_results") {
                            FamilyResultPanel(
                                members = familyMembers,
                                activeIndex = activeFamilyIndex,
                                allOpen = allFamilyOpen,
                                onSelectMember = viewModel::selectFamilyMember,
                                onToggleAll = viewModel::toggleAllFamily,
                                onCopyAll = { copyToClipboard(viewModel.formatAllFamilyText()) },
                                onSaveTxt = {
                                    pendingExportText = viewModel.formatAllFamilyText()
                                    exportTxtLauncher.launch("family_scan_${familyMembers.size}.txt")
                                },
                                onClearFamily = viewModel::clearFamily,
                                onCopyOneMember = { idx -> copyToClipboard(viewModel.formatMemberText(idx)) },
                                onUpdateMemberField = viewModel::updateFamilyField,
                                onCopyField = ::copyToClipboard
                            )
                        }
                    }

                    val activeSingle = singleResult
                    if (activeSingle != null && familyMembers.isEmpty()) {
                        item(key = "single_results") {
                            SingleResultPanel(
                                result = activeSingle,
                                showLineByLine = showLineByLine,
                                onCopyAll = { copyToClipboard(viewModel.formatSingleText()) },
                                onSaveTxt = {
                                    pendingExportText = viewModel.formatSingleText()
                                    exportTxtLauncher.launch(viewModel.suggestedSingleFilename())
                                },
                                onAddField = viewModel::addSingleField,
                                onUpdateField = viewModel::updateSingleField,
                                onCopyField = ::copyToClipboard,
                                onUpdateRawSummary = viewModel::updateRawSummary,
                                onToggleLineByLine = viewModel::toggleLineByLine,
                                onCopyRaw = { copyToClipboard(activeSingle.rawSummary) }
                            )
                        }
                    }

                    item(key = "history") {
                        HistoryPanel(
                            history = history,
                            onOpenItem = viewModel::loadHistoryItem,
                            onClearHistory = viewModel::clearHistory
                        )
                    }

                    item(key = "footer") {
                        Text(
                            text = stringResource(R.string.app_footer),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 18.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0x6634D399)),
                modifier = Modifier
                    .backgroundColorPill(listOf(EmeraldAccent, TealAccent))
            ) {
                Text(
                    text = "✅ ${toastMessage.orEmpty()}",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        val targetIdx = cropTargetIndex
        if (targetIdx != null && targetIdx in queuedImages.indices) {
            CropZoomDialog(
                image = queuedImages[targetIdx],
                onApplyCrop = viewModel::applyCropAndScan,
                onClose = viewModel::closeCrop
            )
        }

        if (showAiStatusDialog) {
            AiStatusDialog(onDismiss = { viewModel.setShowAiStatusDialog(false) })
        }
    }
}

private fun Modifier.backgroundColorWithGlows(): Modifier = drawBehind {
    drawRect(color = MidnightBg)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(SkyAccent.copy(alpha = 0.18f), Color.Transparent),
            center = Offset(size.width * 0.1f, 0f),
            radius = size.maxDimension * 0.6f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(EmeraldAccent.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.9f, size.height * 0.05f),
            radius = size.maxDimension * 0.52f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x1F6366F1), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height),
            radius = size.maxDimension * 0.55f
        )
    )
}

private fun Modifier.backgroundColorPill(colors: List<Color>): Modifier = drawBehind {
    drawRoundRect(
        brush = Brush.linearGradient(colors),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(999f, 999f)
    )
}
