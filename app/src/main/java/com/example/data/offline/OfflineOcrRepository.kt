package com.example.data.offline

import com.example.domain.DocumentParser
import com.example.domain.QueuedImage
import com.example.domain.SingleScanResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OfflineOcrRepository {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun scanOffline(entry: QueuedImage): SingleScanResult {
        val rawText = recognizeText(entry)
        val parsed = DocumentParser.parseOff(rawText)
        val fields = DocumentParser.orderFields(
            nameBn = parsed.nameBn,
            nameEn = parsed.nameEn,
            fatherBn = parsed.fatherBn,
            fatherEn = parsed.fatherEn,
            motherBn = parsed.motherBn,
            motherEn = parsed.motherEn,
            dob = parsed.dob,
            idNumber = parsed.idNumber,
            extraFields = parsed.extraFields
        )
        val docType = if (parsed.isBirthCert) {
            "জন্ম নিবন্ধন (অফলাইন)"
        } else {
            "ডকুমেন্ট (অফলাইন)"
        }
        return SingleScanResult(
            docType = docType,
            fields = fields,
            rawSummary = rawText.trim(),
            brnStrip = null,
            dobStrip = null
        )
    }

    private suspend fun recognizeText(entry: QueuedImage): String =
        suspendCancellableCoroutine { cont ->
            val inputImage = InputImage.fromBitmap(entry.displayBitmap, 0)
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    if (cont.isActive) {
                        cont.resume(visionText.text)
                    }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }
        }
}
