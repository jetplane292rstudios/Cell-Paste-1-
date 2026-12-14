package com.harsh.cellpaste

import android.content.Context
import java.io.File

class Store(c: Context) {
    val p = c.getSharedPreferences("s", Context.MODE_PRIVATE)
    val file = File(c.filesDir, "book.xlsx")
    var startRow get() = p.getInt("start", 1); set(v) = p.edit().putInt("start", v).apply()
    var row get() = p.getInt("row", 1); set(v) = p.edit().putInt("row", v).apply()
    var col get() = p.getInt("col", 1); set(v) = p.edit().putInt("col", v).apply()
    var auto get() = p.getBoolean("auto", false); set(v) = p.edit().putBoolean("auto", v).apply()
    var volume get() = p.getInt("vol", 60); set(v) = p.edit().putInt("vol", v).apply()
    var delay get() = p.getInt("delay", 400); set(v) = p.edit().putInt("delay", v).apply()
    var x get() = p.getInt("x", 0); set(v) = p.edit().putInt("x", v).apply()
    var y get() = p.getInt("y", 80); set(v) = p.edit().putInt("y", v).apply()
    var name get() = p.getString("name", "No file")!!; set(v) = p.edit().putString("name", v).apply()
    var current get() = p.getString("cur", "—")!!; set(v) = p.edit().putString("cur", v).apply()
    var last get() = p.getString("last", "—")!!; set(v) = p.edit().putString("last", v).apply()
    fun clearHistory() { current = "—"; last = "—" }
    var taps: List<Pair<Float, Float>>
        get() = p.getString("taps", "")!!.split(";").filter { it.isNotEmpty() }
            .map { s -> s.split(",").let { it[0].toFloat() to it[1].toFloat() } }
        set(v) = p.edit().putString("taps", v.joinToString(";") { "${it.first},${it.second}" }).apply()
}
