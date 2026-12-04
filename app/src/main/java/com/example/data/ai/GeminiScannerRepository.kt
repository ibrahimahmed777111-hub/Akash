package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.image.ImageAndPdfHelper
import com.example.domain.DocumentParser
import com.example.domain.QueuedImage
import com.example.domain.SingleScanResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiScannerRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiScannerRepository {

    private val pass1Schema = Schema.obj(
        properties = mapOf(
            "document_type" to Schema.string(description = "Document type in Bengali such as জন্ম নিবন্ধন সনদ or জাতীয় পরিচয়পত্র"),
            "name_bn" to Schema.string(),
            "name_en" to Schema.string(),
            "father_name_bn" to Schema.string(),
            "father_name_en" to Schema.string(),
            "mother_name_bn" to Schema.string(),
            "mother_name_en" to Schema.string(),
            "dob_raw" to Schema.string(),
            "dob_en" to Schema.string(),
            "id_raw" to Schema.string(),
            "id_number_en" to Schema.string(),
            "brn_box" to Schema.array(
                items = Schema.integer(),
                description = "Bounding box [ymin, xmin, ymax, xmax] in 0-1000 scale for BRN or ID number"
            ),
            "dob_box" to Schema.array(
                items = Schema.integer(),
                description = "Bounding box [ymin, xmin, ymax, xmax] in 0-1000 scale for date of birth"
            ),
            "extra_fields" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "key" to Schema.string(),
                        "value" to Schema.string()
                    )
                )
            )
        ),
        optionalProperties = listOf(
            "name_bn", "name_en", "father_name_bn", "father_name_en",
            "mother_name_bn", "mother_name_en", "dob_raw", "dob_en",
            "id_raw", "id_number_en", "brn_box", "dob_box", "extra_fields"
        )
    )

    private val pass2Schema = Schema.obj(
        properties = mapOf(
            "id_raw" to Schema.string(),
            "id_number_en" to Schema.string(),
            "dob_raw" to Schema.string(),
            "dob_en" to Schema.string()
        ),
        optionalProperties = listOf("id_raw", "id_number_en", "dob_raw", "dob_en")
    )

    private fun buildConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val fastPass1Primary by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(pass1Schema, ThinkingLevel.LOW)
        )
    }

    private val deepPass1Primary by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(pass1Schema, ThinkingLevel.MEDIUM)
        )
    }

    private val pass1Fallback by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(pass1Schema, ThinkingLevel.MINIMAL)
        )
    }

    private val pass2Primary by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(pass2Schema, ThinkingLevel.LOW)
        )
    }

    private val pass2Fallback by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(pass2Schema, ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String {
        suspend fun execute(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { execute(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { execute(fallback) }
    }

    suspend fun scanSingleEntry(
        entry: QueuedImage,
        deep: Boolean,
        prefix: String,
        onStatus: (String) -> Unit,
        onPass1: ((SingleScanResult) -> Unit)? = null
    ): SingleScanResult {
        val pass1Prompt = content {
            text(PASS1_PROMPT)
            image(entry.displayBitmap)
        }

        val primary = if (deep) deepPass1Primary else fastPass1Primary
        val jsonText1 = streamWithFallback(primary, pass1Fallback, pass1Prompt)
        if (jsonText1.isBlank()) {
            throw IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি")
        }

        val p = JSONObject(jsonText1)
        val docType = p.optString("document_type").ifBlank { "ডকুমেন্ট" }
        val nameBn = p.optString("name_bn")
        val nameEn = p.optString("name_en")
        val fatherBn = p.optString("father_name_bn")
        val fatherEn = p.optString("father_name_en")
        val motherBn = p.optString("mother_name_bn")
        val motherEn = p.optString("mother_name_en")
        var bestDob = DocumentParser.pickDob(p.optString("dob_raw"), p.optString("dob_en"))
        var bestId = DocumentParser.pickId(p.optString("id_raw"), p.optString("id_number_en"))

        val extras = mutableListOf<Pair<String, String>>()
        val exArr = p.optJSONArray("extra_fields")
        if (exArr != null) {
            for (i in 0 until exArr.length()) {
                val obj = exArr.optJSONObject(i) ?: continue
                extras.add(obj.optString("key", "তথ্য") to obj.optString("value", ""))
            }
        }

        var fields = DocumentParser.orderFields(
            nameBn = nameBn,
            nameEn = nameEn,
            fatherBn = fatherBn,
            fatherEn = fatherEn,
            motherBn = motherBn,
            motherEn = motherEn,
            dob = bestDob,
            idNumber = bestId,
            extraFields = extras
        )
        var summary = fields.filter { it.value.isNotBlank() }.joinToString("\n") { "${it.key}: ${it.value}" }

        val brnBox = p.optJSONArray("brn_box")?.let { arr ->
            (0 until arr.length()).map { arr.optInt(it, 0) }
        }
        val dobBox = p.optJSONArray("dob_box")?.let { arr ->
            (0 until arr.length()).map { arr.optInt(it, 0) }
        }

        val brnStrip: Bitmap? = ImageAndPdfHelper.cropBoxFromRaw(entry.rawBitmap, brnBox)
        val dobStrip: Bitmap? = ImageAndPdfHelper.cropBoxFromRaw(entry.rawBitmap, dobBox)

        onPass1?.invoke(
            SingleScanResult(
                docType = docType,
                fields = fields,
                rawSummary = summary,
                brnStrip = brnStrip,
                dobStrip = dobStrip
            )
        )

        if (brnStrip != null || dobStrip != null) {
            val labelPrefix = if (prefix.isNotBlank()) "$prefix " else ""
            onStatus("${labelPrefix}🔍 ১০x ম্যাক্রো-জুমে নম্বর যাচাই হচ্ছে...")
            try {
                val p2PromptText = buildString {
                    appendLine("এই জুম করা স্ট্রিপ ছবিগুলো থেকে শুধু নির্ভুল নম্বর ও তারিখ পড়ুন।")
                    appendLine("সতর্কতা: বদ্ধ ঘরের খাড়া দাগ '|' কে ১ ধরবেন না। বাংলা '৪' দেখতে ইংরেজি '8'-এর মতো বদ্ধ দুই-গোল—বাংলা অঙ্কে সেটি অবশ্যই ৪ (=4), কখনোই 8 নয়! বাংলা '৮' হলো খোলা বাঁকা হুক। ১৭ ডিজিটের জন্ম নিবন্ধন নম্বর বাম থেকে ডানে একটি একটি করে গুনে লিখুন।")
                    if (brnStrip != null) appendLine("১ম ছবিতে জন্ম নিবন্ধন / আইডি নম্বর।")
                    if (dobStrip != null) appendLine("${if (brnStrip != null) "২য়" else "১ম"} ছবিতে জন্ম তারিখ।")
                }
                val p2Content = content {
                    text(p2PromptText)
                    if (brnStrip != null) image(brnStrip)
                    if (dobStrip != null) image(dobStrip)
                }

                val jsonText2 = streamWithFallback(pass2Primary, pass2Fallback, p2Content)
                if (jsonText2.isNotBlank()) {
                    val p2 = JSONObject(jsonText2)
                    val zId = DocumentParser.pickId(p2.optString("id_raw"), p2.optString("id_number_en"))
                    val zDob = DocumentParser.pickDob(p2.optString("dob_raw"), p2.optString("dob_en"))
                    if (zId.isNotBlank() && (zId.length == 17 || bestId.length != 17 || zId.length >= bestId.length)) {
                        bestId = zId
                    }
                    if (zDob.isNotBlank() && Regex("^\\d{2}/\\d{2}/\\d{4}$").matches(DocumentParser.fmtDate(zDob))) {
                        bestDob = zDob
                    }

                    fields = DocumentParser.orderFields(
                        nameBn = nameBn,
                        nameEn = nameEn,
                        fatherBn = fatherBn,
                        fatherEn = fatherEn,
                        motherBn = motherBn,
                        motherEn = motherEn,
                        dob = bestDob,
                        idNumber = bestId,
                        extraFields = extras
                    )
                    summary = fields.filter { it.value.isNotBlank() }.joinToString("\n") { "${it.key}: ${it.value}" }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Macro verify skipped", e)
            }
        }

        return SingleScanResult(
            docType = docType,
            fields = fields,
            rawSummary = summary,
            brnStrip = brnStrip,
            dobStrip = dobStrip
        )
    }

    companion object {
        private val PASS1_PROMPT = """
            বাংলাদেশি জন্ম নিবন্ধন সনদ ও NID-এর নিখুঁত OCR করুন।
            1. ইংরেজি নামের বানান (name_en, father_name_en, mother_name_en): ছবিতে ইংরেজি থাকলে হুবহু; শুধু বাংলা থাকলে প্রচলিত বাংলাদেশি ইংরেজি বানান (Md., Mst., Akter, Hossain, Rahman, Molla, Khatun, Begum) দিন। ইংরেজি থাকলে বাংলা নামও (লাইলি, নিলুফা, তাসিন) সঠিকভাবে দিন।
            2. বাংলা অঙ্ক: '8'-এর মতো বদ্ধ দুই-গোল = বাংলা ৪ (=4, কখনোই 8 নয়! ১৪=14, ২০০৪=2004)। খোলা বাঁকা হুক = ৮ (=8)। ৫=5, ৬=6।
            3. জন্ম নিবন্ধন / আইডি নম্বর ("id_raw", "id_number_en") এবং জন্ম তারিখ ("dob_raw", "dob_en" DD/MM/YYYY) দিন।
            4. পাশাপাশি নম্বর ও জন্ম তারিখ ছবির ঠিক কোন জায়গায় আছে তার [ymin, xmin, ymax, xmax] (0-1000 স্কেলে) যথাক্রমে "brn_box" এবং "dob_box" ঘরে দিন।
            5. "extra_fields"-এ ঠিকানা ও বাকি তথ্য দিন।
        """.trimIndent()
    }
}
