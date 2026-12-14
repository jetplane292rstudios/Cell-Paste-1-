package com.harsh.cellpaste

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipFile

/** Minimal reader for the workbook's sheet1.xml. Keys are references such as "B2". */
object Xlsx {
    fun read(f: File): Map<String, String> = ZipFile(f).use { zip ->
        val shared = ArrayList<String>()
        val cells = HashMap<String, String>()
        fun parse(name: String, block: (XmlPullParser) -> Unit) {
            val e = zip.getEntry(name) ?: return
            zip.getInputStream(e).use {
                val x = Xml.newPullParser()
                x.setInput(it, "UTF-8")
                while (x.next() != XmlPullParser.END_DOCUMENT) block(x)
            }
        }
        val s = StringBuilder()
        var phonetic = false
        parse("xl/sharedStrings.xml") { x ->
            if (x.eventType == XmlPullParser.START_TAG) when (x.name) {
                "si" -> s.clear()
                "rPh" -> phonetic = true
                "t" -> { val t = x.nextText(); if (!phonetic) s.append(t) }
            } else if (x.eventType == XmlPullParser.END_TAG) when (x.name) {
                "rPh" -> phonetic = false
                "si" -> shared.add(s.toString())
            }
        }
        requireNotNull(zip.getEntry("xl/worksheets/sheet1.xml")) { "No worksheet found" }
        var ref = ""
        var type = ""
        parse("xl/worksheets/sheet1.xml") { x ->
            if (x.eventType == XmlPullParser.START_TAG) when (x.name) {
                "c" -> { ref = x.getAttributeValue(null, "r") ?: ""; type = x.getAttributeValue(null, "t") ?: "" }
                "v" -> { val v = x.nextText(); cells[ref] = if (type == "s") shared[v.toInt()] else v }
                "t" -> { val t = x.nextText(); cells[ref] = (cells[ref] ?: "") + t }
            }
        }
        cells
    }

    fun column(i: Int): String = if (i < 26) "${'A' + i}" else column(i / 26 - 1) + column(i % 26)
}
