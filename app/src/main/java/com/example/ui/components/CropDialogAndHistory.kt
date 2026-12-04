package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.ScanHistoryItem
import com.example.domain.QueuedImage
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropZoomDialog(
    image: QueuedImage,
    onApplyCrop: (normLeft: Float?, normTop: Float?, normRight: Float?, normBottom: Float?) -> Unit,
    onClose: () -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var selection by remember { mutableStateOf<Rect?>(null) }

    val aspectRatio = remember(image.rawBitmap) {
        val w = image.rawBitmap.width.toFloat().coerceAtLeast(1f)
        val h = image.rawBitmap.height.toFloat().coerceAtLeast(1f)
        w / h
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xEB030712))
                .padding(14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = stringResource(R.string.crop_instruction),
                    color = Color(0xFFE2E8F0),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                        .border(1.dp, BorderGlow, RoundedCornerShape(12.dp))
                        .aspectRatio(aspectRatio, matchHeightConstraintsFirst = false)
                        .onSizeChanged { boxSize = it }
                        .pointerInput(boxSize) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val clamped = Offset(
                                        start.x.coerceIn(0f, boxSize.width.toFloat()),
                                        start.y.coerceIn(0f, boxSize.height.toFloat())
                                    )
                                    dragStart = clamped
                                    selection = Rect(clamped, Size.Zero)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val s = dragStart ?: return@detectDragGestures
                                    val cur = Offset(
                                        change.position.x.coerceIn(0f, boxSize.width.toFloat()),
                                        change.position.y.coerceIn(0f, boxSize.height.toFloat())
                                    )
                                    selection = Rect(
                                        left = min(s.x, cur.x),
                                        top = min(s.y, cur.y),
                                        right = max(s.x, cur.x),
                                        bottom = max(s.y, cur.y)
                                    )
                                },
                                onDragEnd = { dragStart = null },
                                onDragCancel = { dragStart = null }
                            )
                        }
                ) {
                    Image(
                        bitmap = image.rawBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.crop_zoom_badge),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sel = selection
                        if (sel != null && sel.width > 12f && sel.height > 12f) {
                            val shade = Color.Black.copy(alpha = 0.52f)
                            drawRect(shade, Offset.Zero, Size(size.width, sel.top))
                            drawRect(
                                shade,
                                Offset(0f, sel.bottom),
                                Size(size.width, size.height - sel.bottom)
                            )
                            drawRect(
                                shade,
                                Offset(0f, sel.top),
                                Size(sel.left, sel.height)
                            )
                            drawRect(
                                shade,
                                Offset(sel.right, sel.top),
                                Size(size.width - sel.right, sel.height)
                            )
                            drawRect(
                                color = EmeraldAccent,
                                topLeft = Offset(sel.left, sel.top),
                                size = Size(sel.width, sel.height),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallActionChip(
                        label = stringResource(R.string.btn_apply_crop),
                        icon = Icons.Default.CheckCircle,
                        gradient = listOf(EmeraldAccent, EmeraldDark),
                        onClick = {
                            val sel = selection
                            if (sel != null && sel.width > 18f && sel.height > 18f && boxSize.width > 0 && boxSize.height > 0) {
                                onApplyCrop(
                                    sel.left / boxSize.width.toFloat(),
                                    sel.top / boxSize.height.toFloat(),
                                    sel.right / boxSize.width.toFloat(),
                                    sel.bottom / boxSize.height.toFloat()
                                )
                            } else {
                                onApplyCrop(null, null, null, null)
                            }
                        },
                        testTag = "apply_crop_button"
                    )
                    SmallActionChip(
                        label = stringResource(R.string.btn_reset_crop),
                        icon = Icons.Default.Refresh,
                        onClick = { selection = null },
                        testTag = "reset_crop_button"
                    )
                    SmallActionChip(
                        label = stringResource(R.string.btn_close),
                        icon = Icons.Default.Close,
                        onClick = onClose,
                        testTag = "close_crop_button"
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryPanel(
    history: List<ScanHistoryItem>,
    onOpenItem: (ScanHistoryItem) -> Unit,
    onClearHistory: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassPanel,
        border = BorderStroke(1.dp, BorderSubtle),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                SmallActionChip(
                    label = stringResource(R.string.btn_clear_history),
                    icon = Icons.Default.Delete,
                    onClick = onClearHistory,
                    testTag = "clear_history_button"
                )
            }

            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_empty),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    history.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "(${item.docType})",
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                SmallActionChip(
                                    label = stringResource(R.string.btn_open_history),
                                    icon = Icons.Default.FolderOpen,
                                    gradient = listOf(SkyAccent, BlueAccent),
                                    onClick = { onOpenItem(item) },
                                    testTag = "open_history_${item.id}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiStatusDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightBg,
        titleContentColor = TextPrimary,
        textContentColor = TextMuted,
        icon = {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = EmeraldAccent
            )
        },
        title = {
            Text(
                text = stringResource(R.string.ai_status_title),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.ai_status_ready),
                    color = EmeraldTint,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(R.string.ai_status_desc),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SkyAccent)
            ) {
                Text(stringResource(R.string.btn_close), color = TextPrimary)
            }
        }
    )
}
