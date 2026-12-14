package com.harsh.cellpaste

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.*
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.*
import kotlin.math.abs

class OverlayService : AccessibilityService() {
    private lateinit var store: Store
    private lateinit var sounds: Sounds
    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null
    private var recorder: View? = null
    private var cells: Map<String, String> = emptyMap()
    private var loaded = 0L
    private var running = false
    private var busy = false
    private var info: TextView? = null
    private val watcher = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in listOf("row", "col", "name", "cur", "last")) { handler.removeCallbacks(update); handler.post(update) }
    }
    private val update = Runnable { refresh() }

    private fun refresh() {
        val t = info ?: return
        try {
            if (store.file.exists() && loaded != store.file.lastModified()) {
                cells = Xlsx.read(store.file); loaded = store.file.lastModified()
            }
        } catch (e: Exception) { cells = emptyMap() }
        val ref = Xlsx.column(store.col) + store.row
        t.text = "📄 ${store.name}\nRow ${store.row}  •  Next column ${Xlsx.column(store.col)}\n" +
            "Last     ${store.last}\n▶ Now   ${store.current}\nNext    $ref: ${cells[ref]?.replace('\n', ' ') ?: "(empty)"}"
        t.translationX = 40f; t.alpha = .3f
        t.animate().translationX(0f).alpha(1f).setDuration(350).start()
    }

    override fun onServiceConnected() {
        store = Store(this)
        sounds = Sounds(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        store.p.registerOnSharedPreferenceChangeListener(watcher)
        show(panel())
    }

    private fun params(w: Int = -2, h: Int = -2) = WindowManager.LayoutParams(w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)

    private fun show(v: View) {
        view?.let { wm.removeView(it) }
        view = v
        wm.addView(v, params().apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; x = store.x; y = store.y })
        v.alpha = 0f; v.scaleX = .8f; v.scaleY = .8f
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start()
    }

    private fun drag(handle: View, onTap: () -> Unit) {
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        handle.setOnTouchListener { _, e ->
            val root = view ?: return@setOnTouchListener false
            val p = root.layoutParams as WindowManager.LayoutParams
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = p.x; oy = p.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    p.x = ox + (e.rawX - sx).toInt(); p.y = oy + (e.rawY - sy).toInt()
                    if (abs(e.rawX - sx) + abs(e.rawY - sy) > 16) moved = true
                    wm.updateViewLayout(root, p)
                }
                MotionEvent.ACTION_UP -> if (!moved) onTap() else {
                    val edge = (resources.displayMetrics.widthPixels - root.width) / 2
                    if (abs(edge - abs(p.x)) < 100) p.x = if (p.x < 0) -edge else edge
                    store.x = p.x; store.y = p.y
                    wm.updateViewLayout(root, p)
                }
            }
            true
        }
    }

    private fun panel(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = Soft(BG, resources.displayMetrics.density); setPadding(32, 24, 32, 32) }
        val handle = TextView(this).apply { text = "━━"; gravity = Gravity.CENTER; setTextColor(Color.GRAY); setPadding(0, 16, 0, 16) }
        root.addView(handle, -1, -2)
        val dp = resources.displayMetrics.density
        info = TextView(this).apply {
            setTextColor(NAVY); textSize = 12f; maxLines = 5; setPadding(24, 8, 24, 8)
            ellipsize = android.text.TextUtils.TruncateAt.END
            setHorizontallyScrolling(true)
        }
        root.addView(info, (300 * dp).toInt(), -2)
        refresh()
        drag(handle) { show(bubble()) }
        fun row(vararg b: View) = LinearLayout(this).also { r ->
            val d = resources.displayMetrics.density
            b.forEach { r.addView(it, (100 * d).toInt(), (58 * d).toInt()) }
            root.addView(r)
        }
        row(softButton("Start", CORAL) { start() }, softButton("Next") { next() },
            softButton("Stop") { stop() })
        val settings = softButton("Settings") {
            sounds.play(R.raw.click)
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        settings.setOnLongClickListener { record(); true }
        row(softButton("Next Row", ORANGE) { nextRow() },
            softButton(if (store.auto) "Auto: ON" else "Auto: OFF") {
                store.auto = !store.auto; it.text = if (store.auto) "Auto: ON" else "Auto: OFF"; sounds.play(R.raw.click)
            }, settings)
        return Aurora(this, true).apply {
            background = Soft(BG, dp)
            root.background = null
            addView(root, -2, -2)
        }
    }

    private fun bubble() = ImageView(this).apply {
        info = null
        android.animation.ObjectAnimator.ofFloat(this, "rotation", -10f, 10f).apply {
            duration = 900; repeatCount = -1; repeatMode = android.animation.ValueAnimator.REVERSE; start()
        }
        setImageResource(R.mipmap.ic_launcher)
        layoutParams = ViewGroup.LayoutParams(-2, -2)
        drag(this) { show(panel()) }
    }

    private fun say(t: String, sound: Int) { sounds.play(sound); Toast.makeText(this, t, Toast.LENGTH_SHORT).show() }

    private fun start() {
        try {
            cells = Xlsx.read(store.file); loaded = store.file.lastModified()
            store.row = store.startRow; store.col = 1; running = true; store.clearHistory()
            say("Started at B${store.row}", R.raw.ding)
        } catch (e: Exception) { say("Choose a valid Excel file", R.raw.error) }
    }

    private fun stop() { running = false; busy = false; handler.removeCallbacksAndMessages(null); say("Stopped", R.raw.click) }

    private fun nextRow() {
        if (busy) return
        store.row += 1; store.col = 1
        say("Row ${store.row}", R.raw.ding)
    }

    private fun next() {
        if (busy) return
        try {
            // Resume after a restart, or reload a newly chosen file.
            if (!running || loaded != store.file.lastModified()) {
                cells = Xlsx.read(store.file); loaded = store.file.lastModified(); running = true
            }
            val ref = Xlsx.column(store.col) + store.row
            val value = cells[ref]
            store.col += 1
            if (value.isNullOrEmpty()) return say("$ref is empty", R.raw.error)
            (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(ref, value))
            store.last = store.current; store.current = "$ref: ${value.replace('\n', ' ')}"
            say("Copied $ref", R.raw.click)
            if (store.auto) { busy = true; tap(store.taps, 0) }
        } catch (e: Exception) { say("Could not read or copy the cell", R.raw.error) }
    }

    private fun tap(points: List<Pair<Float, Float>>, i: Int) {
        handler.postDelayed({
            if (i == points.size) {
                val ok = findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.performAction(AccessibilityNodeInfo.ACTION_PASTE) == true
                busy = false
                say(if (ok) "Pasted" else "No text field to paste into", if (ok) R.raw.ding else R.raw.error)
            } else {
                val path = Path().apply { moveTo(points[i].first, points[i].second) }
                val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 60)).build()
                val sent = dispatchGesture(g, object : GestureResultCallback() {
                    override fun onCompleted(d: GestureDescription?) { tap(points, i + 1) }
                    override fun onCancelled(d: GestureDescription?) { busy = false; say("Tap cancelled", R.raw.error) }
                }, null)
                if (!sent) { busy = false; say("Tap failed", R.raw.error) }
            }
        }, store.delay.toLong())
    }

    private fun record() {
        if (recorder != null || busy) return
        val points = ArrayList<Pair<Float, Float>>()
        val layer = FrameLayout(this).apply { setBackgroundColor(0x551F2235) }
        fun close() { recorder?.let { wm.removeView(it) }; recorder = null; view?.visibility = View.VISIBLE }
        layer.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                points.add(e.rawX to e.rawY)
                val dot = TextView(this).apply { text = "● ${points.size}"; setTextColor(CORAL); textSize = 18f }
                layer.addView(dot, -2, -2); dot.x = e.x - 16; dot.y = e.y - 32
                sounds.play(R.raw.click)
            }
            true
        }
        layer.addView(softButton("Save taps") { store.taps = points; close(); say("Saved ${points.size} taps", R.raw.ding) },
            FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        view?.visibility = View.GONE
        recorder = layer
        wm.addView(layer, params(-1, -1))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (::store.isInitialized) store.p.unregisterOnSharedPreferenceChangeListener(watcher)
        recorder?.let { wm.removeView(it) }
        view?.let { wm.removeView(it) }
        if (::sounds.isInitialized) sounds.release()
        super.onDestroy()
    }
}
