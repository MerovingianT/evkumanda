package com.taylan.evkumanda.ui.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taylan.evkumanda.domain.model.Action
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Kumanda tuşu. Dokununca bir kez gönderir. [Action.repeatWhileHeld] ise basılı tutuldukça tekrarlar.
 * [requiresHold] (onay gerektiren cihazlar) ise yalnızca ~1 sn basılı tutulunca gönderir.
 */
@Composable
fun ActionButton(
    action: Action,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    requiresHold: Boolean = false,
    onHoldHint: () -> Unit = {},
) {
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val send by rememberUpdatedState(onSend)
    val hint by rememberUpdatedState(onHoldHint)
    var pressed by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .semantics {
                role = Role.Button
                onClick { send(); true }
            }
            .pointerInput(action.id, action.repeatWhileHeld, requiresHold) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    var job: Job? = null
                    var fired = false
                    if (requiresHold) {
                        job = scope.launch {
                            delay(HOLD_TO_CONFIRM_MS)
                            haptic.tick(); send(); fired = true
                        }
                    } else {
                        haptic.tick(); send()
                        if (action.repeatWhileHeld) {
                            job = scope.launch {
                                delay(REPEAT_INITIAL_DELAY_MS)
                                while (isActive) {
                                    send()
                                    delay(REPEAT_INTERVAL_MS)
                                }
                            }
                        }
                    }
                    waitForUpOrCancellation()
                    job?.cancel()
                    if (requiresHold && !fired) hint()
                    pressed = false
                }
            },
        shape = MaterialTheme.shapes.large,
        color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (pressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
        tonalElevation = 2.dp,
    ) {
        Column(
            Modifier.fillMaxSize().padding(if (compact) 6.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            actionIcon(action.icon)?.let { Icon(it, null, Modifier.size(if (compact) 22.dp else 32.dp)) }
            Text(
                action.label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

const val HOLD_TO_CONFIRM_MS = 1000L
private const val REPEAT_INITIAL_DELAY_MS = 400L
private const val REPEAT_INTERVAL_MS = 150L
