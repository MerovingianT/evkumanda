package com.taylan.evkumanda.ui.common

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Ayarlardaki "Titreşim" seçeneği. MainActivity tarafından sağlanır. */
val LocalHapticsEnabled = compositionLocalOf { true }

fun interface Haptic {
    fun tick()
}

/** Her basışta kısa titreşim (ayarlarda kapatılabilir). */
@Composable
fun rememberHaptic(): Haptic {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) {
        Haptic { if (enabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    }
}
