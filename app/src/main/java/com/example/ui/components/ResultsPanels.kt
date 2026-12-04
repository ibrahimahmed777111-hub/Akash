package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DocumentParser
import com.example.domain.FamilyMemberResult
import com.example.domain.SingleScanResult
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.InputSurface
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyPale
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SingleResultPanel(
    result: SingleScanResult,
    showLineByLine: Boolean,
    onCopyAll: () -> Unit,
    onSaveTxt: () -> Unit,
    onAddField: () -> Unit,
    onUpdateField: (fieldId: String, key: String?, value: String?) -> Unit,
    onCopyField: (String) -> Unit,
    onUpdateRawSummary: (String) -> Unit,
    onToggleLineByLine: () -> Unit,
    onCopyRaw: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassPanel,
        border = BorderStroke(1.dp, BorderSubtle),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.single_results_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = SkyAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = result.docType,
                            color = SkyLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallActionChip(
                    label = stringResource(R.string.btn_copy_all),
                    icon = Icons.Default.ContentCopy,
                    gradient = listOf(SkyAccent, BlueAccent),
                    onClick = onCopyAll,
                    testTag = "copy_all_single_button"
                )
                SmallActionChip(
                    label = stringResource(R.string.btn_save_txt),
                    icon = Icons.Default.Download,
                    onClick = onSaveTxt,
                    testTag = "save_txt_single_button"
                )
                SmallActionChip(
                    label = stringResource(R.string.btn_add_field),
                    icon = Icons.Default.Add,
                    onClick = onAddField,
                    testTag = "add_field_button"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                result.fields.forEach { field ->
                    val strip = when {
                        field.isId -> result.brnStrip
                        field.isDob -> result.dobStrip
                        else -> null
                    }
                    ResultFieldRow(
                        field = field,
                        macroStrip = strip,
                        onKeyChange = { newK -> onUpdateField(field.id, newK, null) },
                        onValueChange = { newV -> onUpdateField(field.id, null, newV) },
                        onCopy = onCopyField
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.raw_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    SmallActionChip(
                        label = stringResource(R.string.btn_line_by_line),
                        icon = Icons.Default.FormatListBulleted,
                        onClick = onToggleLineByLine,
                        testTag = "toggle_line_by_line_button"
                    )
                    SmallActionChip(
                        label = stringResource(R.string.btn_copy_raw),
                        icon = Icons.Default.ContentCopy,
                        onClick = onCopyRaw,
                        testTag = "copy_raw_button"
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(InputSurface)
                        .border(1.dp, Color(0x99475569), RoundedCornerShape(10.dp))
                        .padding(11.dp)
                ) {
                    if (result.rawSummary.isEmpty()) {
                        Text(
                            text = stringResource(R.string.raw_summary_hint),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    BasicTextField(
                        value = result.rawSummary,
                        onValueChange = onUpdateRawSummary,
                        textStyle = TextStyle(
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 14.sp,
                            color = TextPrimary
                        ),
                        cursorBrush = SolidColor(SkyAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                AnimatedVisibility(visible = showLineByLine) {
                    val lines = remember(result.rawSummary) {
                        result.rawSummary.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lines.forEach { line ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InputSurface,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = line,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    SmallActionChip(
                                        label = "Copy",
                                        icon = Icons.Default.ContentCopy,
                                        gradient = listOf(SkyAccent, BlueAccent),
                                        onClick = { onCopyField(line) },
                                        testTag = "copy_line_${line.hashCode()}"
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyResultPanel(
    members: List<FamilyMemberResult>,
    activeIndex: Int,
    allOpen: Boolean,
    onSelectMember: (Int) -> Unit,
    onToggleAll: () -> Unit,
    onCopyAll: () -> Unit,
    onSaveTxt: () -> Unit,
    onClearFamily: () -> Unit,
    onCopyOneMember: (Int) -> Unit,
    onUpdateMemberField: (memberId: String, fieldId: String, key: String?, value: String?) -> Unit,
    onCopyField: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassPanel,
        border = BorderStroke(1.dp, BorderSubtle),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.family_list_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = SkyAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${DocumentParser.toBn(members.size)} জন",
                        color = SkyLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallActionChip(
                    label = stringResource(R.string.btn_copy_all_family),
                    icon = Icons.Default.ContentCopy,
                    gradient = listOf(EmeraldAccent, EmeraldDark),
                    onClick = onCopyAll,
                    testTag = "copy_all_family_button"
                )
                SmallActionChip(
                    label = stringResource(R.string.btn_toggle_all),
                    icon = Icons.Default.UnfoldMore,
                    onClick = onToggleAll,
                    testTag = "toggle_all_family_button"
                )
                SmallActionChip(
                    label = stringResource(R.string.btn_save_txt),
                    icon = Icons.Default.Download,
                    onClick = onSaveTxt,
                    testTag = "save_family_txt_button"
                )
                SmallActionChip(
                    label = stringResource(R.string.btn_clear_family),
                    icon = Icons.Default.DeleteSweep,
                    isDanger = true,
                    onClick = onClearFamily,
                    testTag = "clear_family_button"
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(members, key = { _, m -> m.id }) { idx, member ->
                    val isOn = idx == activeIndex
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isOn) Color(0xFF34D399) else SkyAccent.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (isOn) Brush.linearGradient(listOf(EmeraldAccent, TealAccent))
                                else Brush.linearGradient(listOf(Color(0xD90F172A), Color(0xD90F172A)))
                            )
                            .clickable { onSelectMember(idx) }
                            .testTag("family_tab_$idx")
                    ) {
                        Text(
                            text = "${DocumentParser.toBn(idx + 1)}. ${member.title}",
                            color = if (isOn) TextPrimary else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                members.forEachIndexed { idx, member ->
                    val isOpen = allOpen || idx == activeIndex
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xC20A1020),
                        border = BorderStroke(1.dp, BorderGlow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                SkyAccent.copy(alpha = 0.14f),
                                                EmeraldAccent.copy(alpha = 0.10f)
                                            )
                                        )
                                    )
                                    .clickable { onSelectMember(idx) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    Brush.linearGradient(listOf(EmeraldAccent, EmeraldDark))
                                                )
                                        ) {
                                            Text(
                                                text = DocumentParser.toBn(idx + 1),
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = member.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                    }
                                    if (member.subtitle.isNotBlank()) {
                                        Text(
                                            text = "(${member.subtitle})",
                                            color = TextMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (member.dob.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.CalendarMonth,
                                                    contentDescription = null,
                                                    tint = SkyPale,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(member.dob, color = SkyPale, fontSize = 12.sp)
                                            }
                                        }
                                        if (member.idNo.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Badge,
                                                    contentDescription = null,
                                                    tint = SkyPale,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(member.idNo, color = SkyPale, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                SmallActionChip(
                                    label = "📑 কপি",
                                    icon = Icons.Default.ContentCopy,
                                    onClick = { onCopyOneMember(idx) },
                                    testTag = "copy_member_$idx"
                                )
                            }

                            AnimatedVisibility(visible = isOpen) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, BorderSubtle)
                                        .padding(12.dp)
                                ) {
                                    member.fields.forEach { field ->
                                        val strip = when {
                                            field.isId -> member.brnStrip
                                            field.isDob -> member.dobStrip
                                            else -> null
                                        }
                                        ResultFieldRow(
                                            field = field,
                                            macroStrip = strip,
                                            onKeyChange = { newK ->
                                                onUpdateMemberField(member.id, field.id, newK, null)
                                            },
                                            onValueChange = { newV ->
                                                onUpdateMemberField(member.id, field.id, null, newV)
                                            },
                                            onCopy = onCopyField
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
}

@Composable
fun SmallActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    gradient: List<Color>? = null,
    isDanger: Boolean = false
) {
    if (gradient != null) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .background(Brush.linearGradient(gradient), RoundedCornerShape(9.dp))
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Icon(icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, color = TextPrimary)
            }
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            border = BorderStroke(
                1.dp,
                if (isDanger) DangerRed.copy(alpha = 0.4f) else BorderSubtle
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isDanger) DangerRed.copy(alpha = 0.14f) else Color(0xAD1E293B),
                contentColor = if (isDanger) DangerLight else TextSecondary
            ),
            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontSize = 12.sp)
        }
    }
}
