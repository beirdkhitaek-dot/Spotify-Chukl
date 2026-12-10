package com.sixseven.phone67

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.recyclerview.widget.*

// Palette from 67client's ColorPalette / ThemeManager.
internal const val BG = 0xFF07050A.toInt()
internal const val P2 = 0xFF16111D.toInt()
internal const val P3 = 0xFF1D1727.toInt()
internal const val P4 = 0xFF272033.toInt()
internal const val TX = 0xFFF3EEF8.toInt()
internal const val TX2 = 0xFFA79FB8.toInt()
internal const val TX3 = 0xFF71697F.toInt()
internal val THEMES = listOf(
    "Pink" to 0xFFFF63B8.toInt(), "Purple" to 0xFFA85CFF.toInt(), "Blue" to 0xFF4D9FFF.toInt(),
    "Red" to 0xFFFF4D6D.toInt(), "Emerald" to 0xFF3EE690.toInt()
)
internal const val ROWS = 5

class AppEntry(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : Activity() {
    internal val phone by lazy { getSharedPreferences("app", MODE_PRIVATE).getInt("phone", 1) }
    internal val prefs by lazy { getSharedPreferences("ui$phone", MODE_PRIVATE) }
    internal lateinit var shade: View
    internal lateinit var lockv: View
    internal lateinit var recents: View
    internal var accent = THEMES[0].second
    internal var wall = 0; private var cols = 4; private var shape = 0
    internal lateinit var drawer: View
    internal lateinit var search: EditText
    internal lateinit var drawerAdapter: DrawerAdapter
    internal lateinit var batteryText: TextView
    internal lateinit var batteryBar: ProgressBar
    internal lateinit var dots: LinearLayout
    internal var all = listOf<AppEntry>()
    internal var sandbox = listOf<AppEntry>()

    internal fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    internal fun box(color: Int, r: Int, stroke: Boolean = true) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke) setStroke(dp(1), 0x14FFFFFF)
    }
    internal fun text(s: String, size: Float, color: Int) = TextView(this).apply { text = s; textSize = size; setTextColor(color) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accent = prefs.getInt("accent", accent); wall = prefs.getInt("wall", 0)
        cols = prefs.getInt("cols", 4); shape = prefs.getInt("shape", 0)
        window.statusBarColor = BG; window.navigationBarColor = BG
        all = loadApps()
        val ids = prefs.getStringSet("box", emptySet())!!
        sandbox = builtins() + all.filter { it.pkg in ids }
        val root = FrameLayout(this).apply {
            background = WallpaperDrawable(accent, wall, resources.displayMetrics.density, if (wall == 3) android.graphics.BitmapFactory.decodeFile(java.io.File(filesDir, "wall$phone.jpg").path) else null); fitsSystemWindows = true
        }
        root.addView(buildHome())
        drawer = buildDrawer().apply { visibility = View.GONE }
        root.addView(drawer)
        shade = buildShade().apply { visibility = View.GONE }; recents = buildRecents().apply { visibility = View.GONE }; lockv = buildLock().apply { visibility = View.GONE }
        root.addView(shade); root.addView(recents); root.addView(lockv)
        setContentView(root)
    }

    internal fun loadApps(): List<AppEntry> {
        val pm = packageManager
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .sortedBy { it.label.lowercase() }
    }

    // One icon cell, used on home pages and in the app library.
    internal fun cell(a: AppEntry): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(2), dp(4), dp(2), dp(4)) }
        val img = ImageView(this).apply {
            setImageDrawable(a.icon); setPadding(dp(6), dp(6), dp(6), dp(6)); background = box(P3, 0, false)
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, if (shape == 1) v.width / 2f else v.width * .28f) }
            }
        }
        col.addView(img, LinearLayout.LayoutParams(dp(54), dp(54)))
        col.addView(text(a.label, 10.5f, TX).apply { maxLines = 1; gravity = Gravity.CENTER; ellipsize = TextUtils.TruncateAt.END },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.setOnClickListener { launchApp(a.pkg); hideDrawer() }
        col.setOnLongClickListener { appMenu(it, a); true }
        return col
    }

    internal fun appMenu(v: View, a: AppEntry) {
        PopupMenu(this, v).apply {
            menu.add("App info"); menu.add("Remove from 67 Phone")
            setOnMenuItemClickListener {
                val uri = Uri.parse("package:${a.pkg}")
                if (it.title?.startsWith("Remove") == true) saveBox(sandbox.map { e -> e.pkg }.toSet() - a.pkg) else startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                true
            }
            show()
        }
    }

    internal fun buildHome(): View {
        val home = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(10)) }
        val head = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; isLongClickable = true; setOnLongClickListener { styleMenu(); true } }
        head.addView(text("67", 14f, 0xFF12060C.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD; background = box(accent, 8, false); setPadding(dp(9), dp(2), dp(9), dp(2))
        }, LinearLayout.LayoutParams(-2, -2))
        head.addView(TextClock(this).apply {
            format12Hour = "HH:mm"; format24Hour = "HH:mm"; textSize = 56f; setTextColor(TX)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        head.addView(TextClock(this).apply { format12Hour = "EEEE, d MMMM"; format24Hour = "EEEE, d MMMM"; textSize = 14f; setTextColor(TX2) })
        head.addView(text("Phone $phone  |  engine: ${Engines.current.name}  |  tap to add apps", 11.5f, TX2).apply { setPadding(0, dp(6), 0, 0); setOnClickListener { pickApps() } })
        home.addView(text("▾  Notifications and tools", 11.5f, TX3).apply { setPadding(dp(4), 0, 0, dp(4)); setOnClickListener { openShade() } })
        home.addView(head)

        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = box(0xE616111D.toInt(), 14); setPadding(dp(14), dp(10), dp(14), dp(12)) }
        batteryText = text("Battery", 12.5f, TX2)
        batteryBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progressTintList = ColorStateList.valueOf(accent); progressBackgroundTintList = ColorStateList.valueOf(P4)
        }
        panel.addView(batteryText); panel.addView(batteryBar, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(6) })
        home.addView(panel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12); bottomMargin = dp(6) })

        // iOS-style icon pages with snap paging.
        val pages = sandbox.drop(4).chunked(cols * ROWS)
        val lm = LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        val pager = RecyclerView(this).apply { layoutManager = lm; adapter = PageAdapter(pages) }
        PagerSnapHelper().attachToRecyclerView(pager)
        dots = LinearLayout(this).apply { gravity = Gravity.CENTER }
        fun setDots(sel: Int) {
            dots.removeAllViews()
            for (i in pages.indices) dots.addView(View(this).apply { background = box(if (i == sel) accent else P4, 4, false) },
                LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginStart = dp(4); marginEnd = dp(4) })
        }
        setDots(0)
        pager.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) { val p = lm.findFirstCompletelyVisibleItemPosition(); if (p >= 0) setDots(p) }
        })
        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 == null) return false
                val dy = e1.y - e2.y
                if (Math.abs(dy) > dp(90) && Math.abs(vy) > Math.abs(vx)) { showDrawer(dy < 0); return true }
                return false
            }
        })
        pager.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean { gd.onTouchEvent(e); return false }
        })
        home.addView(pager, LinearLayout.LayoutParams(-1, 0, 1f))
        home.addView(dots, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4); bottomMargin = dp(8) })
        home.addView(buildDock()); home.addView(buildNav())
        return home
    }

    internal fun buildDock(): View {
        val dock = LinearLayout(this).apply { gravity = Gravity.CENTER; background = box(0xCC16111D.toInt(), 24); setPadding(dp(8), dp(10), dp(8), dp(10)) }
        if (sandbox.isEmpty()) dock.addView(text("Tap the top of the screen to add apps", 12f, TX3).apply { setPadding(0, dp(18), 0, dp(18)) })
        for (e in sandbox.take(4)) {
            val c = cell(e) as LinearLayout; c.removeViewAt(1)
            dock.addView(c, LinearLayout.LayoutParams(0, -2, 1f))
        }
        return dock
    }

    internal fun saveBox(s: Set<String>) { prefs.edit().putStringSet("box", s).apply(); recreate() }
    internal fun pickApps() {
        val chosen = sandbox.map { it.pkg }.toMutableSet()
        AlertDialog.Builder(this).setTitle("Apps in 67 Phone")
            .setMultiChoiceItems(all.map { it.label }.toTypedArray(), BooleanArray(all.size) { all[it].pkg in chosen }) { _, i, on -> if (on) chosen.add(all[i].pkg) else chosen.remove(all[i].pkg) }
            .setPositiveButton("Save") { _, _ -> saveBox(chosen) }.setNegativeButton("Cancel", null).show()
    }

    internal fun buildDrawer(): View {
        val d = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xF007050A.toInt()); setPadding(dp(14), dp(16), dp(14), 0); isClickable = true }
        search = EditText(this).apply {
            hint = "Search apps"; setHintTextColor(TX3); setTextColor(TX); textSize = 14f; setSingleLine()
            background = box(P3, 14); setPadding(dp(14), dp(10), dp(14), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { drawerAdapter.items = sandbox.filter { it.label.contains(s.toString().trim(), true) }; drawerAdapter.notifyDataSetChanged() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        d.addView(search, LinearLayout.LayoutParams(-1, -2))
        drawerAdapter = DrawerAdapter(sandbox)
        d.addView(RecyclerView(this).apply { layoutManager = GridLayoutManager(this@MainActivity, cols); adapter = drawerAdapter; setPadding(0, dp(12), 0, dp(12)); clipToPadding = false },
            LinearLayout.LayoutParams(-1, 0, 1f))
        return d
    }

    internal fun showDrawer(focusSearch: Boolean) {
        drawer.visibility = View.VISIBLE; drawer.alpha = 0f; drawer.animate().alpha(1f).setDuration(140).start()
        if (focusSearch) { search.requestFocus(); (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(search, 0) }
    }
    internal fun hideDrawer() {
        if (drawer.visibility != View.VISIBLE) return
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(search.windowToken, 0)
        search.setText(""); drawer.visibility = View.GONE
    }

    // Long-press the clock to open this.
    internal fun pick(title: String, opts: List<String>, f: (Int) -> Unit) =
        AlertDialog.Builder(this).setTitle(title).setItems(opts.toTypedArray()) { _, i -> f(i) }.show()
    internal fun save(vararg kv: Pair<String, Int>) { prefs.edit().apply { kv.forEach { putInt(it.first, it.second) } }.apply(); recreate() }
    internal fun styleMenu() = pick("67UI style", listOf("Theme presets", "Accent colour", "Wallpaper", "Grid size", "Icon shape")) { i ->
        when (i) {
            0 -> pick("Theme presets", listOf("Hype: pink, 67 logo, squircle", "Night: blue, glow", "Toxic: emerald, 67 logo, circle")) { n ->
                when (n) {
                    0 -> save("accent" to THEMES[0].second, "wall" to 0, "shape" to 0)
                    1 -> save("accent" to THEMES[2].second, "wall" to 1, "shape" to 0)
                    else -> save("accent" to THEMES[4].second, "wall" to 0, "shape" to 1)
                }
            }
            1 -> pick("Accent colour", THEMES.map { it.first }) { save("accent" to THEMES[it].second) }
            2 -> pick("Wallpaper", listOf("67 logo", "Glow", "Plain")) { save("wall" to it) }
            3 -> pick("Grid size", listOf("4 columns", "5 columns")) { save("cols" to it + 4) }
            else -> pick("Icon shape", listOf("Squircle", "Circle")) { save("shape" to it) }
        }
    }

    override fun onResume() {
        super.onResume()
        val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val pct = (b?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0) * 100 / (b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100)
        batteryText.text = "Battery  $pct%"; batteryBar.progress = pct
    }
    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); hideDrawer() }
    @Deprecated("Deprecated in Java") override fun onBackPressed() { if (lockv.visibility == View.VISIBLE) return; shade.visibility = View.GONE; recents.visibility = View.GONE; hideDrawer() }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(r: Int, c: Int, d: Intent?) {
        super.onActivityResult(r, c, d)
        if (c == RESULT_OK) d?.data?.let { if (r == 7) importUri(it) else if (r == 8) setWallPhoto(it) }
    }

    inner class PageAdapter(private val pages: List<List<AppEntry>>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = object : RecyclerView.ViewHolder(GridLayout(p.context).apply {
            columnCount = cols; rowCount = ROWS; layoutParams = RecyclerView.LayoutParams(-1, -1)
        }) {}
        override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) {
            val g = h.itemView as GridLayout; g.removeAllViews()
            pages[i].forEachIndexed { k, a ->
                g.addView(cell(a), GridLayout.LayoutParams(GridLayout.spec(k / cols, 1f), GridLayout.spec(k % cols, 1f)).apply { width = 0; height = 0 })
            }
        }
        override fun getItemCount() = pages.size
    }

    inner class DrawerAdapter(var items: List<AppEntry>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = object : RecyclerView.ViewHolder(FrameLayout(p.context).apply {
            layoutParams = RecyclerView.LayoutParams(-1, -2)
        }) {}
        override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) { (h.itemView as FrameLayout).apply { removeAllViews(); addView(cell(items[i])) } }
        override fun getItemCount() = items.size
    }
}
