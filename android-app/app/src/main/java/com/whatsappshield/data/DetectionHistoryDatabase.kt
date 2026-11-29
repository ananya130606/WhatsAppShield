
package com.whatsappshield.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class DetectionRecord(
    val id: Long,
    val sender: String,
    val message: String,
    val classification: String,
    val isScam: Boolean,
    val decisionScore: Double,
    val recommendation: String,
    val timestamp: Long,
    val source: String,
    val threatCategory: String = "NONE",
    val urlVerdict: String = "NOT_CHECKED",
    val urlChecksJson: String = "[]"
)

data class DashboardStats(
    val totalDetections: Int,
    val scamCount: Int,
    val safeCount: Int,
    val scamPercentage: Double
)

class DetectionHistoryDatabase(context: Context) :
    SQLiteOpenHelper(context, "whatsapp_shield.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE detection_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                source_id TEXT UNIQUE,
                sender TEXT NOT NULL,
                message TEXT NOT NULL,
                classification TEXT NOT NULL,
                is_scam INTEGER NOT NULL,
                decision_score REAL NOT NULL,
                recommendation TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                source TEXT NOT NULL,
                threat_category TEXT NOT NULL DEFAULT 'NONE',
                url_verdict TEXT NOT NULL DEFAULT 'NOT_CHECKED',
                url_checks_json TEXT NOT NULL DEFAULT '[]'
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            db.execSQL(
                """
                ALTER TABLE detection_history
                ADD COLUMN threat_category TEXT NOT NULL DEFAULT 'NONE'
                """.trimIndent()
            )
        }

        if (oldVersion < 3) {
            db.execSQL(
                """
                ALTER TABLE detection_history
                ADD COLUMN url_verdict TEXT NOT NULL DEFAULT 'NOT_CHECKED'
                """.trimIndent()
            )

            db.execSQL(
                """
                ALTER TABLE detection_history
                ADD COLUMN url_checks_json TEXT NOT NULL DEFAULT '[]'
                """.trimIndent()
            )
        }
    }

    fun saveDetection(
        sender: String,
        message: String,
        classification: String,
        isScam: Boolean,
        decisionScore: Double,
        recommendation: String,
        timestamp: Long,
        source: String,
        sourceId: String? = null,
        threatCategory: String = "NONE",
        urlVerdict: String = "NOT_CHECKED",
        urlChecksJson: String = "[]"
    ) {
        val values = ContentValues().apply {
            put("source_id", sourceId)
            put("sender", sender)
            put("message", message)
            put("classification", classification)
            put("is_scam", if (isScam) 1 else 0)
            put("decision_score", decisionScore)
            put("recommendation", recommendation)
            put("timestamp", timestamp)
            put("source", source)
            put("threat_category", threatCategory)
            put("url_verdict", urlVerdict)
            put("url_checks_json", urlChecksJson)
        }

        writableDatabase.insertWithOnConflict(
            "detection_history",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllDetections(): List<DetectionRecord> {
        return getDetections(null)
    }

    fun getRecentDetections(limit: Int = 5): List<DetectionRecord> {
        return getDetections(limit)
    }

    private fun getDetections(limit: Int?): List<DetectionRecord> {
        val records = mutableListOf<DetectionRecord>()

        val cursor = readableDatabase.query(
            "detection_history",
            null,
            null,
            null,
            null,
            null,
            "timestamp DESC",
            limit?.toString()
        )

        cursor.use {
            while (it.moveToNext()) {
                records.add(
                    DetectionRecord(
                        id = it.getLong(it.getColumnIndexOrThrow("id")),
                        sender = it.getString(it.getColumnIndexOrThrow("sender")),
                        message = it.getString(it.getColumnIndexOrThrow("message")),
                        classification = it.getString(it.getColumnIndexOrThrow("classification")),
                        isScam = it.getInt(it.getColumnIndexOrThrow("is_scam")) == 1,
                        decisionScore = it.getDouble(it.getColumnIndexOrThrow("decision_score")),
                        recommendation = it.getString(it.getColumnIndexOrThrow("recommendation")),
                        timestamp = it.getLong(it.getColumnIndexOrThrow("timestamp")),
                        source = it.getString(it.getColumnIndexOrThrow("source")),
                        threatCategory = it.getString(it.getColumnIndexOrThrow("threat_category")),
                        urlVerdict = it.getString(it.getColumnIndexOrThrow("url_verdict")),
                        urlChecksJson = it.getString(it.getColumnIndexOrThrow("url_checks_json"))
                    )
                )
            }
        }

        return records
    }

    fun getDashboardStats(): DashboardStats {
        val cursor = readableDatabase.rawQuery(
            """
            SELECT
                COUNT(*) AS total,
                SUM(CASE WHEN is_scam = 1 THEN 1 ELSE 0 END) AS scams,
                SUM(CASE WHEN is_scam = 0 THEN 1 ELSE 0 END) AS safe
            FROM detection_history
            """.trimIndent(),
            null
        )

        cursor.use {
            if (it.moveToFirst()) {
                val total = it.getInt(it.getColumnIndexOrThrow("total"))
                val scams = it.getInt(it.getColumnIndexOrThrow("scams"))
                val safe = it.getInt(it.getColumnIndexOrThrow("safe"))

                val percentage = if (total > 0) {
                    scams.toDouble() / total * 100
                } else {
                    0.0
                }

                return DashboardStats(
                    totalDetections = total,
                    scamCount = scams,
                    safeCount = safe,
                    scamPercentage = percentage
                )
            }
        }

        return DashboardStats(0, 0, 0, 0.0)
    }

    fun clearHistory() {
        writableDatabase.delete("detection_history", null, null)
    }
}
