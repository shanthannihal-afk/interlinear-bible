package org.openinterlinear.bible.debug

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent

/**
 * Two fingers for testing, which adb does not have: it starts by itself in debug builds and moves fingers over the
 * screen when told to with
 * adb shell am broadcast -a FINGERS --es from "300,900;700,900" --es to "200,900;800,900" --ei ms 400 --ei twice 1
 */
class Fingers : ContentProvider() {
    private var front: Activity? = null

    override fun onCreate(): Boolean {
        val app = requireNotNull(context).applicationContext as Application
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) { front = a }
            override fun onActivityPaused(a: Activity) { if (front == a) front = null }
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityStarted(a: Activity) = Unit
            override fun onActivityStopped(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) = Unit
        })
        val told = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val from = points(i.getStringExtra("from"))
                val go = { move(from, points(i.getStringExtra("to")), i.getIntExtra("ms", 400)) }
                // A tap before it makes a tap a double tap.
                if (i.getIntExtra("twice", 0) == 0) go() else { move(from, from, 40); Handler(Looper.getMainLooper()).postDelayed({ go() }, 160) }
            }
        }
        app.registerReceiver(told, IntentFilter("FINGERS"), Context.RECEIVER_EXPORTED)
        return true
    }

    private fun points(s: String?) = s.orEmpty().split(';').map { p -> p.split(',').map { it.toFloat() } }

    private fun move(from: List<List<Float>>, to: List<List<Float>>, ms: Int) {
        val view = front?.window?.decorView ?: return
        val hand = Handler(Looper.getMainLooper())
        val start = SystemClock.uptimeMillis()
        val n = from.size
        fun send(action: Int, count: Int, t: Float, at: Long) {
            val ids = Array(count) { MotionEvent.PointerProperties().apply { id = it; toolType = MotionEvent.TOOL_TYPE_FINGER } }
            val where = Array(count) { k -> MotionEvent.PointerCoords().apply { x = from[k][0] + (to[k][0] - from[k][0]) * t; y = from[k][1] + (to[k][1] - from[k][1]) * t; pressure = 1f; size = 1f } }
            val e = MotionEvent.obtain(start, at, action, count, ids, where, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
            view.dispatchTouchEvent(e)
            e.recycle()
        }
        fun of(k: Int) = k shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        send(MotionEvent.ACTION_DOWN, 1, 0f, start)
        for (k in 1 until n) send(MotionEvent.ACTION_POINTER_DOWN or of(k), k + 1, 0f, start)
        fun step() {
            val now = SystemClock.uptimeMillis()
            val t = ((now - start) / ms.toFloat()).coerceAtMost(1f)
            if (from != to) send(MotionEvent.ACTION_MOVE, n, t, now)
            if (t < 1f) hand.postDelayed(::step, 8) else {
                for (k in n - 1 downTo 1) send(MotionEvent.ACTION_POINTER_UP or of(k), k + 1, 1f, now)
                send(MotionEvent.ACTION_UP, 1, 1f, now)
            }
        }
        hand.postDelayed(::step, 8)
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun getType(u: Uri) = null
    override fun insert(u: Uri, v: ContentValues?) = null
    override fun delete(u: Uri, s: String?, a: Array<String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}
