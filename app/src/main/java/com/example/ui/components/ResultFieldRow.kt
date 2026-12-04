package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DocumentParser
import com.example.domain.FieldRowType
import com.example.domain.ScanField
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.InputSurface
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyPale
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultFieldRow(
    field: ScanField,
    macroStrip: Bitmap?,
    onKeyChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    var justCopied by remember { mutableStateOf(false) }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1100)
            justCopied = false
        }
    }

    val accentStripeColor = when (field.rowType) {
        FieldRowType.PRIMARY -> EmeraldAccent
        FieldRowType.ENGLISH -> SkyAccent
        FieldRowType.DEFAULT -> BorderSubtle
    }
    val keyColor = when (field.rowType) {
        FieldRowType.ENGLISH -> SkyLight
        else -> EmeraldTint
    }

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    when (field.rowType) {
                        FieldRowType.PRIMARY -> Brush.horizontalGradient(
                            listOf(EmeraldAccent.copy(alpha = 0.12f), Color.Transparent)
                        )
                        FieldRowType.ENGLISH -> Brush.horizontalGradient(
                            listOf(SkyAccent.copy(alpha = 0.12f), Color.Transparent)
                        )
                        FieldRowType.DEFAULT -> Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                )
                .drawBehind {
                    drawRect(
                        color = accentStripeColor,
                        size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height)
                    )
                }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BasicTextField(
                        value = field.key,
                        onValueChange = onKeyChange,
                        textStyle = TextStyle(
                            fontFamily = HindSiliguriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = keyColor
                        ),
                        cursorBrush = SolidColor(SkyAccent),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )

                    Button(
                        onClick = {
                            onCopy(field.value)
                            justCopied = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .background(
                                if (justCopied) Brush.linearGradient(listOf(EmeraldAccent, EmeraldDark))
                                else Brush.linearGradient(listOf(SkyAccent, BlueAccent)),
                                RoundedCornerShape(9.dp)
                            )
                            .testTag("copy_field_${field.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = if (justCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(if (justCopied) R.string.btn_copied else R.string.btn_copy),
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (macroStrip != null) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.5f))
                    ) {
                        Image(
                            bitmap = macroStrip.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_macro_strip),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 52.dp)
                                .padding(2.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(InputSurface)
                        .border(1.dp, Color(0x99475569), RoundedCornerShape(9.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    BasicTextField(
                        value = field.value,
                        onValueChange = onValueChange,
                        textStyle = TextStyle(
                            fontFamily = HindSiliguriFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        ),
                        cursorBrush = SolidColor(SkyAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (field.isId) {
                    val digitInfo = remember(field.value) { DocumentParser.analyzeDigits(field.value) }
                    if (digitInfo != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = digitInfo.statusText,
                                color = if (digitInfo.isValid) Color(0xFF34D399) else AmberWarn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (digitInfo.groupPreview != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SkyAccent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = digitInfo.groupPreview,
                                        color = SkyPale,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
