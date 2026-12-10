package com.sixseven.phone67

import android.app.Activity
import android.widget.Toast

/** The slot for a real sandbox engine (a VirtualApp-family library). */
interface SandboxEngine {
    val name: String
    /** Install a copy of [pkg] inside the sandbox if needed, then start it there. */
    fun launch(a: Activity, pkg: String)
}

object Engines {
    var current: SandboxEngine = StubEngine()
}

/** Placeholder until an engine is plugged in: opens the app normally, NOT isolated. */
class StubEngine : SandboxEngine {
    override val name = "no engine yet"
    override fun launch(a: Activity, pkg: String) {
        Toast.makeText(a, "No engine connected: opening outside the sandbox", Toast.LENGTH_SHORT).show()
        a.packageManager.getLaunchIntentForPackage(pkg)?.let { a.startActivity(it) }
    }
}
