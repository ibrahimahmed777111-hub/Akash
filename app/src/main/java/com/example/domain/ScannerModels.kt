package com.example.domain

import android.graphics.Bitmap
import java.util.UUID

enum class OcrMode { AI, OFFLINE }

enum class ScanType { SINGLE, FAMILY }

enum class FieldRowType { PRIMARY, ENGLISH, DEFAULT }

data class ScanField(
    val id: String = UUID.randomUUID().toString(),
    val key: String,
    val value: String,
    val rowType: FieldRowType = FieldRowType.DEFAULT,
    val isDob: Boolean = false,
    val isId: Boolean = false
)

data class QueuedImage(
    val id: String = UUID.randomUUID().toString(),
    val displayBitmap: Bitmap,
    val rawBitmap: Bitmap
)

data class SingleScanResult(
    val docType: String,
    val fields: List<ScanField>,
    val rawSummary: String,
    val brnStrip: Bitmap? = null,
    val dobStrip: Bitmap? = null
)

data class FamilyMemberResult(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val dob: String,
    val idNo: String,
    val docType: String,
    val fields: List<ScanField>,
    val brnStrip: Bitmap? = null,
    val dobStrip: Bitmap? = null
)

data class DigitVerificationInfo(
    val statusText: String,
    val isValid: Boolean,
    val groupPreview: String? = null
)

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Loading(val message: String) : ScanUiState
    data class Success(val message: String) : ScanUiState
    data class Error(val message: String) : ScanUiState
}
