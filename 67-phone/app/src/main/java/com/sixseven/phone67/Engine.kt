package com.sixseven.phone67

import android.app.Activity
import android.widget.Toast

data class DeviceProfile(val model: String = "", val brand: String = "", val imei: String = "", val androidId: String = "")

/** Slot for a real sandbox engine (VirtualApp family). `phone` is the virtual phone number, 1 to 3. */
interface SandboxEngine {
    val name: String
    fun launch(a: Activity, phone: Int, pkg: String)
    fun clearData(phone: Int, pkg: String) {}
    fun applyProfile(phone: Int, p: DeviceProfile) {}
    fun setLocation(phone: Int, lat: Double, lon: Double, on: Boolean) {}
}

object Engines { var current: SandboxEngine = StubEngine() }

/** Sandboxed apps call this (via the engine's notification hook) to show up in the 67 shade. */
object NotifStore {
    val items = mutableListOf<Triple<String, String, String>>() // pkg, title, text
    fun post(pkg: String, title: String, text: String) { items.add(0, Triple(pkg, title, text)) }
    fun clear() = items.clear()
}

class StubEngine : SandboxEngine {
    override val name = "no engine yet"
    override fun launch(a: Activity, phone: Int, pkg: String) {
        Toast.makeText(a, "No engine connected: opening outside the sandbox", Toast.LENGTH_SHORT).show()
        a.packageManager.getLaunchIntentForPackage(pkg)?.let { a.startActivity(it) }
    }
}
