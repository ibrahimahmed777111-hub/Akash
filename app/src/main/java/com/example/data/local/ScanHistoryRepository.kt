package com.example.data.local

import com.example.domain.ScanField
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class ScanHistoryItem(
    val id: Long,
    val docType: String,
    val title: String,
    val fields: List<ScanField>,
    val rawSummary: String,
    val createdAt: Long
)

class ScanHistoryRepository(private val dao: ScanHistoryDao) {
    val recentHistory: Flow<List<ScanHistoryItem>> = dao.getRecentHistory().map { list ->
        list.map { entity ->
            ScanHistoryItem(
                id = entity.id,
                docType = entity.docType,
                title = entity.title,
                fields = decodeFields(entity.fieldsJson),
                rawSummary = entity.rawSummary,
                createdAt = entity.createdAt
            )
        }
    }

    suspend fun saveScan(docType: String, fields: List<ScanField>, rawSummary: String) {
        val title = fields.firstOrNull {
            it.value.isNotBlank() && (it.key.contains("নাম") || it.key.contains("name", ignoreCase = true))
        }?.value ?: docType
        dao.insertHistory(
            ScanHistoryEntity(
                docType = docType,
                title = title,
                fieldsJson = encodeFields(fields),
                rawSummary = rawSummary
            )
        )
        dao.trimOldHistory()
    }

    suspend fun clearAll() {
        dao.clearAllHistory()
    }

    private fun encodeFields(fields: List<ScanField>): String {
        val arr = JSONArray()
        for (f in fields) {
            val obj = JSONObject()
            obj.put("key", f.key)
            obj.put("value", f.value)
            obj.put("rowType", f.rowType.name)
            obj.put("isDob", f.isDob)
            obj.put("isId", f.isId)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeFields(json: String): List<ScanField> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val rowTypeStr = obj.optString("rowType", "DEFAULT")
                val rowType = runCatching { com.example.domain.FieldRowType.valueOf(rowTypeStr) }
                    .getOrDefault(com.example.domain.FieldRowType.DEFAULT)
                ScanField(
                    key = obj.optString("key", ""),
                    value = obj.optString("value", ""),
                    rowType = rowType,
                    isDob = obj.optBoolean("isDob", false),
                    isId = obj.optBoolean("isId", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
