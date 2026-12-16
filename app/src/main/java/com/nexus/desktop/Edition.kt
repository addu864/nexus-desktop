package com.nexus.desktop

/** Build edition. Lite leaves out the four special-access permissions (see app/src/lite). */
object Edition {
    val lite: Boolean get() = BuildConfig.LITE
    val name: String get() = if (lite) "Lite" else "Full"
    const val LITE_NOTE = "Not included in the Lite edition (it leaves out this permission so installers are less likely to flag it). Install the full edition to use it."
}
