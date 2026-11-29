package com.celta.launcher.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Histórico limitado de amostras reais; jamais é usado como leitura ao vivo. */
class TelemetryHistory(context: Context) : SQLiteOpenHelper(context, "telemetry_history.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE readings (id INTEGER PRIMARY KEY, received_at INTEGER NOT NULL, source TEXT NOT NULL, payload TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    suspend fun save(reading: VehicleTelemetry) = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            fun putReading(key: String, value: Any?) { put(key, value ?: JSONObject.NULL) }
            putReading("rpm", reading.rpm); putReading("speed", reading.speed)
            putReading("coolant", reading.coolant); putReading("tps", reading.tps)
            putReading("timing", reading.timing); putReading("iat", reading.iat)
            putReading("volt", reading.volt); putReading("stft", reading.stft)
            putReading("ltft", reading.ltft); putReading("afr", reading.afr)
            putReading("gear", reading.gear)
        }
        val db = writableDatabase
        db.insertOrThrow("readings", null, ContentValues().apply {
            put("received_at", reading.ts); put("source", "USB_SERIAL"); put("payload", payload.toString())
        })
        db.execSQL("DELETE FROM readings WHERE id NOT IN (SELECT id FROM readings ORDER BY id DESC LIMIT 1000)")
        Unit
    }
}
