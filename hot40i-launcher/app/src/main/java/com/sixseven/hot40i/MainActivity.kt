package com.sixseven.hot40i

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

// Palette taken from 67client's ColorPalette / ThemeManager.
private const val BG = 0xFF07050A.toInt()
private const val P1 = 0xFF0D0A12.toInt()
private const val P2 = 0xFF16111D.toInt()
private const val P3 = 0xFF1D1727.toInt()
private const val P4 = 0xFF272033.toInt()
private const val TX = 0xFFF3EEF8.toInt()
private const val TX2 = 0xFFA79FB8.toInt()
private const val TX3 = 0xFF71697F.toInt()
private const val LINE = 0x14FFFFFF
private val THEMES = listOf(
    "Pink" to 0xFFFF63B8.toInt(), "Purple" to 0xFFA85CFF.toInt(), "Blue" to 0xFF4D9FFF.toInt(),
    "Red" to 0xFFFF4D6D.toInt(), "Emerald" to 0xFF3EE690.toInt()
)

class AppEntry(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : Activity() {
    private var accent = THEMES[0].second
    private lateinit var drawer: View
    private lateinit var search: EditText
    private lateinit var adapter: AppAdapter
    private lateinit var batteryText: TextView
    private lateinit var batteryBar: ProgressBar
    private var all = listOf<AppEntry>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun box(color: Int, r: Int, stroke: Boolean = true) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke) setStroke(dp(1), LINE)
    }

    private fun text(s: String, size: Float, color: Int) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accent = getSharedPreferences("ui", MODE_PRIVATE).getInt("accent", accent)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        all = loadApps()

        val root = FrameLayout(this).apply { setBackgroundColor(BG); fitsSystemWindows = true }
        root.addView(buildHome())
        drawer = buildDrawer().apply { visibility = View.GONE }
        root.addView(drawer)
        setContentView(root)
    }

    private fun loadApps(): List<AppEntry> {
        val pm = packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .sortedBy { it.label.lowercase() }
    }

    private fun buildHome(): View {
        val home = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(28), dp(16), dp(12))
            isClickable = true
        }
        val fmt = "HH:mm"
        home.addView(TextClock(this).apply {
            format12Hour = fmt; format24Hour = fmt; textSize = 64f; setTextColor(TX)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        val dfmt = "EEEE, d MMMM"
        home.addView(TextClock(this).apply {
            format12Hour = dfmt; format24Hour = dfmt; textSize = 14f; setTextColor(TX2)
        })

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = box(P2, 14); setPadding(dp(14), dp(12), dp(14), dp(14))
        }
        batteryText = text("Battery", 12.5f, TX2)
        batteryBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(P4)
        }
        panel.addView(batteryText)
        panel.addView(batteryBar, LinearLayout.LayoutParams(-1, dp(10)).apply { topMargin = dp(8) })
        home.addView(panel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(28) })

        home.addView(text("Swipe up for apps. Long-press to change accent.", 12f, TX3).apply { setPadding(dp(4), dp(14), 0, 0) })
        home.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
        home.addView(buildDock())

        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 != null && e1.y - e2.y > dp(80) && vy < -600) { showDrawer(); return true }
                return false
            }
            override fun onLongPress(e: MotionEvent) { pickAccent() }
        })
        home.setOnTouchListener { _, e -> gd.onTouchEvent(e) }
        return home
    }

    private fun buildDock(): View {
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = box(P2, 22); setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        )
        for (it in intents) {
            val icon = packageManager.resolveActivity(it, 0)?.loadIcon(packageManager) ?: continue
            val v = ImageView(this).apply {
                setImageDrawable(icon); setPadding(dp(8), dp(8), dp(8), dp(8)); background = box(P3, 15)
                setOnClickListener { _ -> try { startActivity(it) } catch (_: Exception) {} }
            }
            dock.addView(v, LinearLayout.LayoutParams(0, dp(56), 1f).apply { marginStart = dp(6); marginEnd = dp(6) })
        }
        return dock
    }

    private fun buildDrawer(): View {
        val d = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(BG); setPadding(dp(14), dp(16), dp(14), 0)
            isClickable = true
        }
        search = EditText(this).apply {
            hint = "Search apps"; setHintTextColor(TX3); setTextColor(TX); textSize = 14f
            background = box(P3, 12); setPadding(dp(14), dp(10), dp(14), dp(10)); setSingleLine()
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        d.addView(search, LinearLayout.LayoutParams(-1, -2))
        adapter = AppAdapter(all)
        val rv = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 4); adapter = this@MainActivity.adapter
            setPadding(0, dp(14), 0, dp(14)); clipToPadding = false
        }
        d.addView(rv, LinearLayout.LayoutParams(-1, 0, 1f))
        return d
    }

    private fun filter(q: String) {
        adapter.items = all.filter { it.label.contains(q.trim(), ignoreCase = true) }
        adapter.notifyDataSetChanged()
    }

    private fun showDrawer() { drawer.visibility = View.VISIBLE; drawer.alpha = 0f; drawer.animate().alpha(1f).setDuration(140).start() }
    private fun hideDrawer() {
        if (drawer.visibility != View.VISIBLE) return
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(search.windowToken, 0)
        search.setText(""); drawer.visibility = View.GONE
    }

    private fun pickAccent() {
        AlertDialog.Builder(this).setTitle("Accent colour")
            .setItems(THEMES.map { it.first }.toTypedArray()) { _, i ->
                getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("accent", THEMES[i].second).apply()
                recreate()
            }.show()
    }

    override fun onResume() {
        super.onResume()
        val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = level * 100 / scale
        batteryText.text = "Battery  $pct%"
        batteryBar.progress = pct
    }

    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); hideDrawer() }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { hideDrawer() } // a launcher never exits

    inner class AppAdapter(var items: List<AppEntry>) : RecyclerView.Adapter<AppAdapter.VH>() {
        inner class VH(val col: LinearLayout, val img: ImageView, val label: TextView) : RecyclerView.ViewHolder(col)
        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val col = LinearLayout(p.context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(2), dp(8), dp(2), dp(8))
                layoutParams = RecyclerView.LayoutParams(-1, -2)
            }
            val img = ImageView(p.context).apply { setPadding(dp(7), dp(7), dp(7), dp(7)); background = box(P3, 15) }
            val lbl = text("", 11f, TX).apply { maxLines = 1; gravity = Gravity.CENTER; ellipsize = android.text.TextUtils.TruncateAt.END }
            col.addView(img, LinearLayout.LayoutParams(dp(52), dp(52)))
            col.addView(lbl, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
            return VH(col, img, lbl)
        }
        override fun onBindViewHolder(h: VH, i: Int) {
            val a = items[i]
            h.img.setImageDrawable(a.icon); h.label.text = a.label
            h.col.setOnClickListener {
                packageManager.getLaunchIntentForPackage(a.pkg)?.let { startActivity(it) }
                hideDrawer()
            }
        }
        override fun getItemCount() = items.size
    }
}
