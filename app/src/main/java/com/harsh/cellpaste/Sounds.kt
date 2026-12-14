package com.harsh.cellpaste

import android.content.Context
import android.media.SoundPool

class Sounds(c: Context) {
    private val store = Store(c)
    private val pool = SoundPool.Builder().setMaxStreams(3).build()
    private val ids = listOf(R.raw.click, R.raw.ding, R.raw.error).associateWith { pool.load(c, it, 1) }
    fun play(res: Int) {
        val v = store.volume / 100f
        ids[res]?.let { pool.play(it, v, v, 1, 0, 1f) }
    }
    fun release() = pool.release()
}
