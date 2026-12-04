package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.OcrMode
import com.example.domain.QueuedImage
import com.example.domain.ScanType
import com.example.domain.ScanUiState
import com.example.ui.theme.AmberText
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepNavyHeader
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.InputSurface
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyPale
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerHeaderCard(
    ocrMode: OcrMode,
    onModeChange: (OcrMode) -> Unit,
    onOpenAiStatus: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, BorderGlow),
        color = DeepNavyHeader,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_header_banner),
                contentDescription = stringResource(R.string.cd_header_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.38f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x6B060A16),
                                Color(0xD9060A16)
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.linearGradient(listOf(SkyAccent, EmeraldAccent)))
                    ) {
                        Icon(
                            imageVector = Icons.Default.DocumentScanner,
                            contentDescription = stringResource(R.string.cd_scanner_logo),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.app_title_full),
                        style = TextStyle(
                            fontFamily = HindSiliguriFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            brush = Brush.linearGradient(
                                listOf(Color.White, SkyPale, EmeraldTint)
                            )
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xB80F172A),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.app_credit),
                        color = GoldLight,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xC7050914),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(5.dp)
                    ) {
                        ModeChipButton(
                            selected = ocrMode == OcrMode.AI,
                            label = stringResource(R.string.mode_gemini_ai),
                            icon = Icons.Default.AutoAwesome,
                            onClick = { onModeChange(OcrMode.AI) },
                            testTag = "mode_ai_button"
                        )
                        ModeChipButton(
                            selected = ocrMode == OcrMode.OFFLINE,
                            label = stringResource(R.string.mode_offline),
                            icon = Icons.Default.CloudOff,
                            onClick = { onModeChange(OcrMode.OFFLINE) },
                            testTag = "mode_offline_button"
                        )
                        ModeChipButton(
                            selected = false,
                            isPill = true,
                            label = stringResource(R.string.mode_ai_status),
                            icon = Icons.Default.VerifiedUser,
                            onClick = onOpenAiStatus,
                            testTag = "ai_status_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChipButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    isPill: Boolean = false
) {
    val bgBrush = when {
        selected -> Brush.linearGradient(listOf(SkyAccent, BlueAccent))
        isPill -> Brush.linearGradient(listOf(Color(0xAD1E293B), Color(0xAD1E293B)))
        else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val borderColor = when {
        selected -> Color.Transparent
        isPill -> BorderSubtle
        else -> Color.Transparent
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) TextPrimary else if (isPill) TextSecondary else TextMuted,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 13.sp,
                color = if (selected) TextPrimary else if (isPill) TextSecondary else TextMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadAndScanPanel(
    scanType: ScanType,
    queuedImages: List<QueuedImage>,
    scanUiState: ScanUiState,
    onScanTypeChange: (ScanType) -> Unit,
    onPickFiles: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenCrop: (Int) -> Unit,
    onRemoveImage: (Int) -> Unit,
    onFastScan: () -> Unit,
    onDeepScan: () -> Unit,
    onClearImages: () -> Unit
) {
    val isBusy = scanUiState is ScanUiState.Loading

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassPanel,
        border = BorderStroke(1.dp, BorderSubtle),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                SkyAccent.copy(alpha = 0.14f),
                                Color(0xB3080D1C)
                            )
                        )
                    )
                    .border(1.5.dp, SkyAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 18.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.upload_prompt_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (scanType == ScanType.SINGLE) {
                            stringResource(R.string.upload_desc_single)
                        } else {
                            stringResource(R.string.upload_desc_family)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TealSoft,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = InputSurface,
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.28f))
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(5.dp)
                        ) {
                            val singleActive = scanType == ScanType.SINGLE
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (singleActive) Brush.linearGradient(listOf(SkyAccent, BlueAccent))
                                        else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable { onScanTypeChange(ScanType.SINGLE) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("scan_type_single")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (singleActive) TextPrimary else TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.scan_type_single),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 13.sp,
                                        color = if (singleActive) TextPrimary else TextMuted
                                    )
                                }
                            }

                            val familyActive = scanType == ScanType.FAMILY
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (familyActive) Brush.linearGradient(listOf(EmeraldAccent, TealAccent))
                                        else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable { onScanTypeChange(ScanType.FAMILY) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("scan_type_family")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FamilyRestroom,
                                        contentDescription = null,
                                        tint = if (familyActive) TextPrimary else TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.scan_type_family),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 13.sp,
                                        color = if (familyActive) TextPrimary else TextMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onPickFiles,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(0.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(
                                    Brush.linearGradient(listOf(EmeraldAccent, TealAccent)),
                                    RoundedCornerShape(12.dp)
                                )
                                .border(1.dp, EmeraldTint.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .testTag("upload_file_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_upload_file),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                        }

                        Button(
                            onClick = onOpenCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(0.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(
                                    Brush.linearGradient(listOf(SkyAccent, IndigoAccent)),
                                    RoundedCornerShape(12.dp)
                                )
                                .border(1.dp, SkyLight.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .testTag("camera_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_camera),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = queuedImages.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            itemsIndexed(queuedImages, key = { _, item -> item.id }) { idx, item ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 118.dp, height = 80.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MidnightBg)
                                        .border(1.dp, BorderGlow, RoundedCornerShape(11.dp))
                                        .clickable { onOpenCrop(idx) }
                                        .testTag("preview_item_$idx")
                                ) {
                                    Image(
                                        bitmap = item.displayBitmap.asImageBitmap(),
                                        contentDescription = stringResource(R.string.crop_zoom_badge),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xE0060B19),
                                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.crop_zoom_badge),
                                            color = SkyLight,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(DangerRed.copy(alpha = 0.92f))
                                            .clickable { onRemoveImage(idx) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.cd_remove_image),
                                            tint = TextPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = queuedImages.isNotEmpty() || scanUiState !is ScanUiState.Idle) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = BorderSubtle)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (isBusy) {
                        LinearProgressIndicator(
                            color = EmeraldAccent,
                            trackColor = Color(0x8C334155),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val statusText = when (scanUiState) {
                        is ScanUiState.Loading -> scanUiState.message
                        is ScanUiState.Success -> scanUiState.message
                        is ScanUiState.Error -> scanUiState.message
                        ScanUiState.Idle -> ""
                    }
                    val statusColor = when (scanUiState) {
                        is ScanUiState.Error -> Color(0xFFFCA5A5)
                        is ScanUiState.Success -> EmeraldTint
                        else -> AmberText
                    }
                    if (statusText.isNotBlank()) {
                        Text(
                            text = statusText,
                            color = statusColor,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (queuedImages.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onFastScan,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = SkyAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("fast_scan_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(stringResource(R.string.btn_fast_scan), style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = onDeepScan,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CardSurface,
                                    contentColor = TextSecondary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("deep_scan_button")
                            ) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(stringResource(R.string.btn_deep_scan), style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = onClearImages,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CardSurface,
                                    contentColor = TextSecondary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_images_button")
                            ) {
                                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(stringResource(R.string.btn_clear), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
