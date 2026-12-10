package com.sixseven.phone67

import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.File

class LetterDrawable(private val ch: String, private val accent: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(c: Canvas) {
        val b = bounds; p.color = 0xFF1D1727.toInt(); c.drawRect(b, p)
        p.color = accent; p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER; p.textSize = b.height() * .5f
        c.drawText(ch, b.exactCenterX(), b.exactCenterY() + p.textSize * .35f, p)
    }
    override fun setAlpha(a: Int) {}
    override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

object Calc {
    private var t = ""; private var i = 0
    fun eval(s: String): Double? = try { t = s.replace(" ", ""); i = 0; val v = ex(); if (i == t.length) v else null } catch (e: Exception) { null }
    private fun ex(): Double { var v = tm(); while (i < t.length && (t[i] == '+' || t[i] == '-')) { val o = t[i++]; val r = tm(); v = if (o == '+') v + r else v - r }; return v }
    private fun tm(): Double { var v = pr(); while (i < t.length && (t[i] == '*' || t[i] == '/')) { val o = t[i++]; val r = pr(); v = if (o == '*') v * r else v / r }; return v }
    private fun pr(): Double {
        if (i < t.length && t[i] == '(') { i++; val v = ex(); if (t[i++] != ')') throw Exception(); return v }
        val st = i; if (i < t.length && t[i] == '-') i++
        while (i < t.length && (t[i].isDigit() || t[i] == '.')) i++
        return t.substring(st, i).toDouble()
    }
}

private val KEYS = setOf("box", "accent", "wall", "cols", "shape", "notes", "model", "brand", "lat", "lon")
fun MainActivity.toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
fun MainActivity.builtins() = listOf("67:notes" to ("Notes" to "N"), "67:calc" to ("Calculator" to "="), "67:files" to ("Files" to "F"), "67:settings" to ("Settings" to "S"))
    .map { AppEntry(it.second.first, it.first, LetterDrawable(it.second.second, accent)) }

fun MainActivity.launchApp(pkg: String) {
    if (pkg.startsWith("67:")) { openBuiltin(pkg); return }
    val r = (listOf(pkg) + prefs.getString("recent", "")!!.split(",").filter { it.isNotEmpty() && it != pkg }).take(8)
    prefs.edit().putString("recent", r.joinToString(",")).apply()
    Engines.current.launch(this, phone, pkg)
}

fun MainActivity.openBuiltin(id: String) {
    when (id) {
        "67:notes" -> {
            val e = EditText(this).apply { setText(prefs.getString("notes", "")); minLines = 8; gravity = Gravity.TOP }
            AlertDialog.Builder(this).setTitle("Notes").setView(e).setPositiveButton("Save") { _, _ -> prefs.edit().putString("notes", e.text.toString()).apply() }.show()
        }
        "67:calc" -> calc()
        "67:files" -> files()
        else -> settings()
    }
}

private fun MainActivity.calc() {
    val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
    val r = text("=", 28f, TX)
    val e = EditText(this).apply {
        hint = "12*(3+4)"
        addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                r.text = Calc.eval(s.toString())?.let { "= " + (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) } ?: "="
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }
    lay.addView(e); lay.addView(r)
    AlertDialog.Builder(this).setTitle("Calculator").setView(lay).setNegativeButton("Close", null).show()
}

private fun MainActivity.files() {
    val names = getExternalFilesDir("shared")!!.list()?.sorted() ?: emptyList()
    AlertDialog.Builder(this).setTitle("Shared folder").setItems(names.toTypedArray(), null)
        .setPositiveButton("Import file") { _, _ -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 7) }
        .setNegativeButton("Close", null).show()
}

fun MainActivity.importUri(u: Uri) {
    val n = u.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "file"
    contentResolver.openInputStream(u)?.use { i -> File(getExternalFilesDir("shared"), n).outputStream().use { i.copyTo(it) } }
    toast("Imported $n")
}

fun MainActivity.setWallPhoto(u: Uri) {
    contentResolver.openInputStream(u)?.use { i -> File(filesDir, "wall$phone.jpg").outputStream().use { i.copyTo(it) } }
    save("wall" to 3)
}

fun MainActivity.gps(on: Boolean) {
    val la = prefs.getString("lat", "")!!.toDoubleOrNull(); val lo = prefs.getString("lon", "")!!.toDoubleOrNull()
    if (on && (la == null || lo == null)) { toast("Set a location in Settings first"); return }
    prefs.edit().putBoolean("gps", on).apply()
    Engines.current.setLocation(phone, la ?: 0.0, lo ?: 0.0, on)
    toast(if (on) "Fake location on" else "Fake location off")
}

private fun MainActivity.form(title: String, fields: List<Pair<String, String>>, done: () -> Unit) {
    val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
    val eds = fields.map { (l, k) -> EditText(this).apply { hint = l; setText(prefs.getString(k, "")) }.also { lay.addView(it) } }
    AlertDialog.Builder(this).setTitle(title).setView(lay).setPositiveButton("Save") { _, _ ->
        prefs.edit().apply { fields.forEachIndexed { i, f -> putString(f.second, eds[i].text.toString()) } }.apply(); done()
    }.setNegativeButton("Cancel", null).show()
}

private fun MainActivity.settings() {
    pick("67 Settings", listOf("Style and themes", "Wallpaper photo", "Device profile", "Fake location", "Switch phone (now $phone of 3)", "Backup", "Restore")) {
        when (it) {
            0 -> styleMenu()
            1 -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 8)
            2 -> form("Device profile", listOf("Model" to "model", "Brand" to "brand")) {
                Engines.current.applyProfile(phone, DeviceProfile(prefs.getString("model", "")!!, prefs.getString("brand", "")!!))
            }
            3 -> form("Fake location", listOf("Latitude" to "lat", "Longitude" to "lon")) { gps(true) }
            4 -> { getSharedPreferences("app", 0).edit().putInt("phone", phone % 3 + 1).apply(); recreate() }
            5 -> backup()
            else -> restore()
        }
    }
}

private fun MainActivity.backup() {
    val f = File(getExternalFilesDir("shared"), "backup-phone$phone.txt")
    f.writeText(prefs.all.filterKeys { it in KEYS }.entries.joinToString("\n") { (k, v) -> "$k=" + (if (v is Set<*>) v.joinToString(",") else v.toString().replace("\n", "\\n")) })
    toast("Saved ${f.name} in Files")
}

private fun MainActivity.restore() {
    val f = File(getExternalFilesDir("shared"), "backup-phone$phone.txt")
    if (!f.exists()) { toast("No backup found"); return }
    val e = prefs.edit()
    f.readLines().forEach { l ->
        val k = l.substringBefore("="); val v = l.substringAfter("=")
        when (k) {
            "box" -> e.putStringSet(k, v.split(",").filter { it.isNotEmpty() }.toSet())
            "accent", "wall", "cols", "shape" -> e.putInt(k, v.toInt())
            else -> e.putString(k, v.replace("\\n", "\n"))
        }
    }
    e.apply(); recreate()
}

fun MainActivity.buildNav(): View = LinearLayout(this).apply {
    gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0)
    listOf<Pair<String, () -> Unit>>("◁" to { onBackPressed() }, "○" to { shade.visibility = View.GONE; recents.visibility = View.GONE; hideDrawer() }, "□" to { openRecents() }).forEach { (g, f) ->
        addView(text(g, 18f, TX3).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(6)); setOnClickListener { f() } }, LinearLayout.LayoutParams(0, -2, 1f))
    }
}

fun MainActivity.buildShade(): View {
    val v = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xF507050A.toInt()); setPadding(dp(16), dp(24), dp(16), dp(12)); isClickable = true }
    v.addView(text("Notifications", 18f, TX))
    val tiles = LinearLayout(this).apply { setPadding(0, dp(12), 0, dp(12)) }
    fun tile(l: String, f: () -> Unit) = tiles.addView(text(l, 13f, TX).apply { gravity = Gravity.CENTER; background = box(P3, 12); setPadding(0, dp(14), 0, dp(14)); setOnClickListener { f() } },
        LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
    tile("Lock") { v.visibility = View.GONE; lockv.visibility = View.VISIBLE }
    tile("Fake GPS") { gps(!prefs.getBoolean("gps", false)) }
    tile("Files") { openBuiltin("67:files") }
    tile("Close") { v.visibility = View.GONE }
    v.addView(tiles)
    v.addView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "list" })
    v.addView(text("Clear all", 13f, accent).apply { setPadding(0, dp(10), 0, 0); setOnClickListener { NotifStore.clear(); fillShade() } })
    return v
}

fun MainActivity.fillShade() {
    val l = shade.findViewWithTag<LinearLayout>("list"); l.removeAllViews()
    if (NotifStore.items.isEmpty()) l.addView(text("No notifications", 13f, TX3))
    NotifStore.items.forEach { l.addView(text("${it.second}\n${it.third}", 13f, TX).apply { background = box(P3, 12); setPadding(dp(12), dp(10), dp(12), dp(10)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }) }
}
fun MainActivity.openShade() { fillShade(); shade.visibility = View.VISIBLE }

fun MainActivity.buildLock(): View = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFA07050A.toInt()); isClickable = true
    addView(TextClock(context).apply { format12Hour = "HH:mm"; format24Hour = "HH:mm"; textSize = 72f; setTextColor(TX) })
    addView(TextClock(context).apply { format12Hour = "EEEE, d MMMM"; format24Hour = "EEEE, d MMMM"; textSize = 15f; setTextColor(TX2) })
    addView(text("Tap to unlock", 13f, accent).apply { setPadding(0, dp(40), 0, 0) })
    setOnClickListener { visibility = View.GONE }
}

fun MainActivity.buildRecents(): View = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xF507050A.toInt()); setPadding(dp(16), dp(28), dp(16), dp(12)); isClickable = true }

fun MainActivity.openRecents() {
    val v = recents as LinearLayout; v.removeAllViews(); v.addView(text("Recent apps", 18f, TX))
    val r = prefs.getString("recent", "")!!.split(",").filter { it.isNotEmpty() }
    if (r.isEmpty()) v.addView(text("Nothing open yet", 13f, TX3).apply { setPadding(0, dp(12), 0, 0) })
    r.forEach { pkg ->
        val a = sandbox.firstOrNull { it.pkg == pkg } ?: return@forEach
        v.addView(text(a.label, 15f, TX).apply { background = box(P3, 14); setPadding(dp(14), dp(14), dp(14), dp(14)); setOnClickListener { recents.visibility = View.GONE; launchApp(pkg) } },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
    v.addView(text("Close", 13f, accent).apply { setPadding(0, dp(14), 0, 0); setOnClickListener { recents.visibility = View.GONE } })
    recents.visibility = View.VISIBLE
}
