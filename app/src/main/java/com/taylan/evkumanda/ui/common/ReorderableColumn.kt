package com.taylan.evkumanda.ui.common

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

/**
 * LazyColumn için basit sürükle-bırak sıralama. Öğe anahtarları Long olmalıdır.
 * Sürükleme sırasında liste yerel olarak güncellenir; bırakınca [onCommit] çağrılır.
 */
class ReorderState<T>(
    private val listState: LazyListState,
    private val keyOf: (T) -> Long,
    internal var onCommit: (List<T>) -> Unit,
) {
    var items by mutableStateOf<List<T>>(emptyList())
        internal set
    var draggingKey by mutableStateOf<Long?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(key: Long) {
        draggingKey = key
        offset = 0f
    }

    fun drag(dy: Float) {
        val key = draggingKey ?: return
        offset += dy
        val visible = listState.layoutInfo.visibleItemsInfo
        val info = visible.firstOrNull { it.key == key } ?: return
        val center = info.offset + offset + info.size / 2f
        val target = visible.firstOrNull { it.key != key && it.key is Long && center > it.offset && center < it.offset + it.size }
            ?: return
        val from = items.indexOfFirst { keyOf(it) == key }
        val to = items.indexOfFirst { keyOf(it) == target.key }
        if (from < 0 || to < 0) return
        items = items.toMutableList().apply { add(to, removeAt(from)) }
        offset -= (target.offset - info.offset)
    }

    /** Bırakıldıktan sonra veritabanı yeni sırayı yansıtana kadar dış listeyi yok say (titremeyi önler). */
    internal var awaitingSync = false

    fun end() {
        if (draggingKey != null) {
            awaitingSync = true
            onCommit(items)
        }
        draggingKey = null
        offset = 0f
    }

    /** Sürüklenen öğenin görsel kaydırması. */
    fun Modifier.draggableItem(key: Long): Modifier =
        if (key == draggingKey) zIndex(1f).graphicsLayer { translationY = offset; shadowElevation = 12f } else this

    /** Tutma kolu: hemen sürüklenir. */
    fun Modifier.dragHandle(key: Long): Modifier = pointerInput(key) {
        detectDragGestures(
            onDragStart = { start(key) },
            onDrag = { change, amount -> change.consume(); drag(amount.y) },
            onDragEnd = { end() },
            onDragCancel = { end() },
        )
    }

    /** Satırın tamamı: uzun basınca sürüklenir. */
    fun Modifier.longPressDrag(key: Long): Modifier = pointerInput(key) {
        detectDragGesturesAfterLongPress(
            onDragStart = { start(key) },
            onDrag = { change, amount -> change.consume(); drag(amount.y) },
            onDragEnd = { end() },
            onDragCancel = { end() },
        )
    }
}

@Composable
fun <T> rememberReorderState(
    items: List<T>,
    listState: LazyListState,
    keyOf: (T) -> Long,
    onCommit: (List<T>) -> Unit,
): ReorderState<T> {
    val state = remember(listState) { ReorderState(listState, keyOf, onCommit) }
    state.onCommit = onCommit
    // Dışarıdan gelen liste değişince (ve sürükleme yokken) güncelle
    if (state.draggingKey == null && state.items != items) {
        val sameOrder = state.items.map(keyOf) == items.map(keyOf)
        val sameKeys = state.items.map(keyOf).toSet() == items.map(keyOf).toSet()
        if (!state.awaitingSync || sameOrder || !sameKeys) {
            state.items = items
            state.awaitingSync = false
        }
    }
    return state
}
