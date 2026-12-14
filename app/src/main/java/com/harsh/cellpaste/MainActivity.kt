package com.harsh.cellpaste

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private lateinit var store: Store
    private lateinit var status: TextView

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        store = Store(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 96, 48, 48) }
        fun label(t: String) = TextView(this).apply { text = t; setTextColor(NAVY); setPadding(16, 32, 16, 8); box.addView(this) }
        fun number(value: Int, save: (Int) -> Unit) = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(value.toString())
            box.addView(this)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable) { s.toString().toIntOrNull()?.let(save) }
                override fun beforeTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}
            })
        }
        status = label("")
        box.addView(softButton("Choose Excel file", CORAL) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"), 1)
        })
        label("Starting row")
        number(store.startRow) { store.startRow = it.coerceAtLeast(1); store.row = store.startRow; store.col = 1; store.clearHistory() }
        label("Delay between actions (ms)")
        number(store.delay) { store.delay = it.coerceIn(50, 10000) }
        label("Sound volume (0 = off)")
        box.addView(SeekBar(this).apply {
            max = 100; progress = store.volume
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, v: Int, user: Boolean) { store.volume = v }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
        })
        box.addView(softButton("Enable floating panel", ORANGE) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        box.addView(softButton("Delete tap points") { store.taps = emptyList(); refresh() })
        label("Long-press Settings on the panel to record tap points. Tap the bar at the top of the panel to collapse it.")
        for (i in 0 until box.childCount) box.getChildAt(i).apply {
            alpha = 0f; translationY = 120f
            animate().alpha(1f).translationY(0f).setStartDelay(i * 60L).setDuration(500)
                .setInterpolator(android.view.animation.OvershootInterpolator()).start()
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(BG)
            addView(Aurora(context), -1, -1)
            addView(ScrollView(context).apply { addView(box) }, -1, -1)
        })
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        status.text = store.name +
            "  •  Next cell: ${Xlsx.column(store.col)}${store.row}  •  Tap points: ${store.taps.size}"
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        val uri = data?.data ?: return
        if (result != RESULT_OK) return
        try {
            val temp = java.io.File(cacheDir, "new.xlsx")
            contentResolver.openInputStream(uri)!!.use { i -> temp.outputStream().use { i.copyTo(it) } }
            Xlsx.read(temp)
            temp.copyTo(store.file, overwrite = true)
            store.row = store.startRow; store.col = 1; store.clearHistory()
            store.name = contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Excel file"
            refresh()
        } catch (e: Exception) {
            Toast.makeText(this, "Invalid Excel file", Toast.LENGTH_LONG).show()
        }
    }
}
