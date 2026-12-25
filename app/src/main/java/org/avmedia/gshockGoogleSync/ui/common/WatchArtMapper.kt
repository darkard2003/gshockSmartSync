package org.avmedia.gshockGoogleSync.ui.common

import androidx.annotation.DrawableRes
import org.avmedia.gshockGoogleSync.R

@DrawableRes
fun resolveWatchDrawable(watchName: String): Int = when {
    // Keep ABL first so the more specific model check always wins.
    "ABL" in watchName -> R.drawable.abl_100we
    "GA" in watchName || "GMA" in watchName -> R.drawable.ga_b2100
    "GW" in watchName || "GMW" in watchName -> R.drawable.gw_b5600
    "DW-H5600" in watchName -> R.drawable.dw_h5600
    "DW" in watchName || "DMW" in watchName -> R.drawable.dw_b5600
    "ECB" in watchName -> R.drawable.ecb_30d
    else -> R.drawable.gw_b5600
}

fun isAlwaysConnectedWatch(watchName: String): Boolean =
    "DW-H5600" in watchName || "ECB" in watchName

fun formatWatchModelTitle(watchName: String): Pair<String, String> {
    val trimmed = watchName.trim()
    if (trimmed.isEmpty()) return "" to ""
    return if (trimmed.startsWith("CASIO", ignoreCase = true)) {
        val model = trimmed.substring(5).trim()
        "CASIO" to model.ifEmpty { "G-SHOCK" }
    } else {
        "" to trimmed
    }
}
