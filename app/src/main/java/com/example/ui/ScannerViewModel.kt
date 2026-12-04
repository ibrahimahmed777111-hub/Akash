package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiScannerRepository
import com.example.data.image.ImageAndPdfHelper
import com.example.data.local.AppDatabase
import com.example.data.local.ScanHistoryItem
import com.example.data.local.ScanHistoryRepository
import com.example.data.offline.OfflineOcrRepository
import com.example.domain.DocumentParser
import com.example.domain.FamilyMemberResult
import com.example.domain.OcrMode
import com.example.domain.QueuedImage
import com.example.domain.ScanField
import com.example.domain.ScanType
import com.example.domain.ScanUiState
import com.example.domain.SingleScanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ScannerViewModel"

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val geminiRepo = GeminiScannerRepository()
    private val offlineRepo = OfflineOcrRepository()
    private val historyRepo = ScanHistoryRepository(AppDatabase.getInstance(application).scanHistoryDao())

    private val _ocrMode = MutableStateFlow(OcrMode.AI)
    val ocrMode: StateFlow<OcrMode> = _ocrMode.asStateFlow()

    private val _scanType = MutableStateFlow(ScanType.SINGLE)
    val scanType: StateFlow<ScanType> = _scanType.asStateFlow()

    private val _queuedImages = MutableStateFlow<List<QueuedImage>>(emptyList())
    val queuedImages: StateFlow<List<QueuedImage>> = _queuedImages.asStateFlow()

    private val _scanUiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanUiState: StateFlow<ScanUiState> = _scanUiState.asStateFlow()

    private val _singleResult = MutableStateFlow<SingleScanResult?>(null)
    val singleResult: StateFlow<SingleScanResult?> = _singleResult.asStateFlow()

    private val _familyMembers = MutableStateFlow<List<FamilyMemberResult>>(emptyList())
    val familyMembers: StateFlow<List<FamilyMemberResult>> = _familyMembers.asStateFlow()

    private val _activeFamilyIndex = MutableStateFlow(0)
    val activeFamilyIndex: StateFlow<Int> = _activeFamilyIndex.asStateFlow()

    private val _allFamilyOpen = MutableStateFlow(false)
    val allFamilyOpen: StateFlow<Boolean> = _allFamilyOpen.asStateFlow()

    private val _showLineByLine = MutableStateFlow(false)
    val showLineByLine: StateFlow<Boolean> = _showLineByLine.asStateFlow()

    private val _cropTargetIndex = MutableStateFlow<Int?>(null)
    val cropTargetIndex: StateFlow<Int?> = _cropTargetIndex.asStateFlow()

    private val _showAiStatusDialog = MutableStateFlow(false)
    val showAiStatusDialog: StateFlow<Boolean> = _showAiStatusDialog.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val history: StateFlow<List<ScanHistoryItem>> = historyRepo.recentHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setOcrMode(mode: OcrMode) {
        _ocrMode.value = mode
    }

    fun setScanType(type: ScanType) {
        _scanType.value = type
    }

    fun setShowAiStatusDialog(show: Boolean) {
        _showAiStatusDialog.value = show
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun onFilesSelected(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _scanUiState.value = ScanUiState.Loading("🖼️ ছবি প্রস্তুত হচ্ছে...")
            try {
                val maxPdfPages = if (_scanType.value == ScanType.FAMILY) 10 else 1
                val batch = ImageAndPdfHelper.loadUris(getApplication(), uris, maxPdfPages)
                if (batch.isEmpty()) {
                    _scanUiState.value = ScanUiState.Idle
                    return@launch
                }
                if (_scanType.value == ScanType.FAMILY) {
                    _queuedImages.value = _queuedImages.value + batch
                    scanFamilyBatch(batch, deep = false)
                } else {
                    _queuedImages.value = listOf(batch.first())
                    scanSingleEntry(batch.first(), deep = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load selected files", e)
                _scanUiState.value = ScanUiState.Error("❌ সমস্যা: ${e.localizedMessage ?: "ফাইল পড়া যায়নি"}")
            }
        }
    }

    fun onCameraPhotoCaptured(uri: Uri) {
        viewModelScope.launch {
            _scanUiState.value = ScanUiState.Loading("🖼️ ছবি প্রস্তুত হচ্ছে...")
            try {
                val entry = ImageAndPdfHelper.loadSingleUri(getApplication(), uri)
                if (entry == null) {
                    _scanUiState.value = ScanUiState.Idle
                    return@launch
                }
                if (_scanType.value == ScanType.FAMILY) {
                    _queuedImages.value = _queuedImages.value + entry
                    scanFamilyBatch(listOf(entry), deep = false)
                } else {
                    _queuedImages.value = listOf(entry)
                    scanSingleEntry(entry, deep = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load captured camera image", e)
                _scanUiState.value = ScanUiState.Error("❌ সমস্যা: ${e.localizedMessage ?: "ক্যামেরা ছবি লোড হয়নি"}")
            }
        }
    }

    fun removeQueuedImage(index: Int) {
        val list = _queuedImages.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _queuedImages.value = list
            if (list.isEmpty()) {
                _scanUiState.value = ScanUiState.Idle
            }
        }
    }

    fun clearImages() {
        _queuedImages.value = emptyList()
        _scanUiState.value = ScanUiState.Idle
    }

    fun openCrop(index: Int) {
        if (index in _queuedImages.value.indices) {
            _cropTargetIndex.value = index
        }
    }

    fun closeCrop() {
        _cropTargetIndex.value = null
    }

    fun applyCropAndScan(normLeft: Float?, normTop: Float?, normRight: Float?, normBottom: Float?) {
        val idx = _cropTargetIndex.value ?: return
        val currentList = _queuedImages.value.toMutableList()
        if (idx !in currentList.indices) {
            _cropTargetIndex.value = null
            return
        }

        val entry = if (normLeft != null && normTop != null && normRight != null && normBottom != null) {
            val cropped = ImageAndPdfHelper.cropManualRect(
                currentList[idx].rawBitmap,
                normLeft,
                normTop,
                normRight,
                normBottom
            )
            currentList[idx] = cropped
            _queuedImages.value = currentList
            cropped
        } else {
            currentList[idx]
        }

        _cropTargetIndex.value = null
        viewModelScope.launch {
            if (_scanType.value == ScanType.FAMILY) {
                scanFamilyBatch(listOf(entry), deep = true)
            } else {
                scanSingleEntry(entry, deep = true)
            }
        }
    }

    fun startScan(deep: Boolean) {
        val current = _queuedImages.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            if (_scanType.value == ScanType.FAMILY) {
                _familyMembers.value = emptyList()
                scanFamilyBatch(current, deep = deep)
            } else {
                scanSingleEntry(current.first(), deep = deep)
            }
        }
    }

    private suspend fun scanSingleEntry(entry: QueuedImage, deep: Boolean) {
        val t0 = System.currentTimeMillis()
        try {
            val res = if (_ocrMode.value == OcrMode.AI) {
                _scanUiState.value = ScanUiState.Loading("⚡ ধাপ ১/২: তথ্য ও লোকেশন পড়া হচ্ছে...")
                geminiRepo.scanSingleEntry(
                    entry = entry,
                    deep = deep,
                    prefix = "",
                    onStatus = { status -> _scanUiState.value = ScanUiState.Loading(status) },
                    onPass1 = { pass1 ->
                        _familyMembers.value = emptyList()
                        _singleResult.value = pass1
                    }
                )
            } else {
                _scanUiState.value = ScanUiState.Loading("📴 অফলাইন স্ক্যান (১/১)...")
                offlineRepo.scanOffline(entry)
            }

            _familyMembers.value = emptyList()
            _singleResult.value = res
            historyRepo.saveScan(res.docType, res.fields, res.rawSummary)

            val sec = String.format("%.1f", (System.currentTimeMillis() - t0) / 1000.0)
            _scanUiState.value = ScanUiState.Success("✅ সম্পন্ন! ($sec সেকেন্ড)")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scan timed out", e)
            _scanUiState.value = ScanUiState.Error("❌ সময় শেষ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Single scan failed", e)
            _scanUiState.value = ScanUiState.Error("❌ সমস্যা: ${e.localizedMessage ?: "স্ক্যান ব্যর্থ হয়েছে"}")
        }
    }

    private suspend fun scanFamilyBatch(batch: List<QueuedImage>, deep: Boolean) {
        val t0 = System.currentTimeMillis()
        _singleResult.value = null
        for ((i, item) in batch.withIndex()) {
            val idxNum = _familyMembers.value.size + 1
            val lbl = "সদস্য ${DocumentParser.toBn(idxNum)} (${DocumentParser.toBn(i + 1)}/${DocumentParser.toBn(batch.size)})"
            _scanUiState.value = ScanUiState.Loading("👨‍👩‍👧‍👦 $lbl স্ক্যান হচ্ছে...")
            try {
                val res = if (_ocrMode.value == OcrMode.AI) {
                    geminiRepo.scanSingleEntry(
                        entry = item,
                        deep = deep,
                        prefix = lbl,
                        onStatus = { status -> _scanUiState.value = ScanUiState.Loading(status) }
                    )
                } else {
                    _scanUiState.value = ScanUiState.Loading("📴 অফলাইন স্ক্যান (${DocumentParser.toBn(i + 1)}/${DocumentParser.toBn(batch.size)})...")
                    offlineRepo.scanOffline(item)
                }

                val nmEn = res.fields.firstOrNull { it.key.contains("২.") }?.value.orEmpty()
                val nmBn = res.fields.firstOrNull { it.key.contains("১.") }?.value.orEmpty()
                val title = nmBn.ifBlank { nmEn }.ifBlank { "সদস্য ${DocumentParser.toBn(idxNum)}" }
                val subtitle = if (nmEn.isNotBlank() && nmBn.isNotBlank()) nmEn else ""
                val dob = res.fields.firstOrNull { it.isDob }?.value.orEmpty()
                val idNo = res.fields.firstOrNull { it.isId }?.value.orEmpty()

                val member = FamilyMemberResult(
                    title = title,
                    subtitle = subtitle,
                    dob = dob,
                    idNo = idNo,
                    docType = res.docType,
                    fields = res.fields,
                    brnStrip = res.brnStrip,
                    dobStrip = res.dobStrip
                )
                val updated = _familyMembers.value + member
                _familyMembers.value = updated
                _activeFamilyIndex.value = updated.lastIndex
                historyRepo.saveScan("ফ্যামিলি #${DocumentParser.toBn(idxNum)}: $title", res.fields, res.rawSummary)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Family member timed out", e)
                showToast("$lbl স্ক্যান ব্যর্থ: সময় শেষ")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Family member scan failed", e)
                showToast("$lbl স্ক্যান ব্যর্থ: ${e.localizedMessage ?: "ত্রুটি"}")
            }
        }
        val sec = String.format("%.1f", (System.currentTimeMillis() - t0) / 1000.0)
        val countBn = DocumentParser.toBn(_familyMembers.value.size)
        _scanUiState.value = ScanUiState.Success("✅ $countBn জন সদস্য সিরিয়াল অনুযায়ী সাজানো হয়েছে! ($sec সেকেন্ড)")
    }

    fun updateSingleField(fieldId: String, newKey: String? = null, newValue: String? = null) {
        val current = _singleResult.value ?: return
        val updatedFields = current.fields.map { field ->
            if (field.id == fieldId) {
                field.copy(
                    key = newKey ?: field.key,
                    value = newValue ?: field.value
                )
            } else {
                field
            }
        }
        _singleResult.value = current.copy(fields = updatedFields)
    }

    fun addSingleField() {
        val current = _singleResult.value ?: return
        val updatedFields = current.fields + ScanField(key = "নতুন ক্যাটাগরি", value = "")
        _singleResult.value = current.copy(fields = updatedFields)
    }

    fun updateRawSummary(newSummary: String) {
        val current = _singleResult.value ?: return
        _singleResult.value = current.copy(rawSummary = newSummary)
    }

    fun toggleLineByLine() {
        _showLineByLine.value = !_showLineByLine.value
    }

    fun selectFamilyMember(index: Int) {
        _activeFamilyIndex.value = index
        _allFamilyOpen.value = false
    }

    fun toggleAllFamily() {
        _allFamilyOpen.value = !_allFamilyOpen.value
    }

    fun updateFamilyField(memberId: String, fieldId: String, newKey: String? = null, newValue: String? = null) {
        _familyMembers.value = _familyMembers.value.map { member ->
            if (member.id == memberId) {
                val updatedFields = member.fields.map { f ->
                    if (f.id == fieldId) {
                        f.copy(key = newKey ?: f.key, value = newValue ?: f.value)
                    } else {
                        f
                    }
                }
                member.copy(fields = updatedFields)
            } else {
                member
            }
        }
    }

    fun clearFamily() {
        _familyMembers.value = emptyList()
        _activeFamilyIndex.value = 0
        clearImages()
    }

    fun loadHistoryItem(item: ScanHistoryItem) {
        _familyMembers.value = emptyList()
        _singleResult.value = SingleScanResult(
            docType = item.docType,
            fields = item.fields,
            rawSummary = item.rawSummary,
            brnStrip = null,
            dobStrip = null
        )
        showToast("পূর্বের স্ক্যান লোড হয়েছে!")
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepo.clearAll()
            showToast("হিস্ট্রি মুছে ফেলা হয়েছে!")
        }
    }

    fun formatSingleText(): String {
        val current = _singleResult.value ?: return ""
        return current.fields
            .filter { it.value.isNotBlank() }
            .joinToString("\n") { "${it.key}: ${it.value}" }
    }

    fun suggestedSingleFilename(): String {
        val current = _singleResult.value ?: return "scan.txt"
        val rawName = current.fields.getOrNull(1)?.value?.takeIf { it.isNotBlank() }
            ?: current.fields.firstOrNull()?.value?.takeIf { it.isNotBlank() }
            ?: "scan"
        val safe = rawName.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        return "$safe.txt"
    }

    fun formatMemberText(memberIndex: Int): String {
        val m = _familyMembers.value.getOrNull(memberIndex) ?: return ""
        val body = m.fields
            .filter { it.value.isNotBlank() }
            .joinToString("\n") { "${it.key}: ${it.value}" }
        return "=== ${memberIndex + 1}. ${m.title} ===\n$body"
    }

    fun formatAllFamilyText(): String {
        return _familyMembers.value.mapIndexed { idx, m ->
            val body = m.fields
                .filter { it.value.isNotBlank() }
                .joinToString("\n") { "${it.key}: ${it.value}" }
            "=== ${idx + 1}. ${m.title} (${m.docType}) ===\n$body"
        }.joinToString("\n\n")
    }
}
