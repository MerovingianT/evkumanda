package com.taylan.evkumanda.domain.usecase

import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.repository.CodeButton
import com.taylan.evkumanda.domain.repository.DeviceGroup
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.IrCodeRepository
import com.taylan.evkumanda.domain.repository.ScanCandidate
import com.taylan.evkumanda.ir.ButtonNormalizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import kotlin.math.ceil

/** Bir standart tuş için denenebilecek kod seçenekleri (en güvenilir önce). */
data class ButtonOptions(
    val normalizedButton: String,
    val originalName: String,
    val options: List<CodeButton>,
)

/**
 * "Cihaz Bul" akışının iş mantığı. UI'dan bağımsızdır; ViewModel yalnızca durumu tutar.
 */
class ScanForDeviceUseCase @Inject constructor(
    private val irCodes: IrCodeRepository,
    private val sendCommand: SendCommandUseCase,
    private val devices: DeviceRepository,
) {

    /** Seçilen tür için güç kodları, popülerlik sırasıyla. */
    suspend fun candidates(group: DeviceGroup): List<ScanCandidate> =
        irCodes.scanCodes(group, fromRank = 0, limit = Int.MAX_VALUE)

    /**
     * [fromIndex]'ten başlayarak kodları sırayla gönderir. Her gönderimden sonra gönderilen indeksi yayar.
     * Gönderim hatası (ör. IR verici yok) akışı hatayla sonlandırır. İptal edildiğinde (DUR) durur.
     */
    fun scan(transportId: String, candidates: List<ScanCandidate>, fromIndex: Int, intervalMs: Long): Flow<Int> = flow {
        for (i in fromIndex until candidates.size) {
            sendCommand(transportId, candidates[i].command).getOrThrow()
            emit(i)
            delay(intervalMs)
        }
    }

    /**
     * DUR'a basıldığında, kullanıcının tepki süresi boyunca gönderilmiş kodlar aday olur.
     * En son gönderilenden geriye doğru [reactionMs] kadar + güvenlik payı. Sıra: eskiden yeniye.
     */
    fun narrowingCandidates(
        candidates: List<ScanCandidate>,
        lastSentIndex: Int,
        intervalMs: Long,
        reactionMs: Long = REACTION_MS,
    ): List<ScanCandidate> {
        if (lastSentIndex < 0 || candidates.isEmpty()) return emptyList()
        val n = ceil(reactionMs.toDouble() / intervalMs).toInt() + EXTRA_CANDIDATES
        val from = (lastSentIndex - n + 1).coerceAtLeast(0)
        return candidates.subList(from, lastSentIndex + 1).toList()
    }

    suspend fun send(transportId: String, command: Command): Result<Unit> = sendCommand(transportId, command)

    /**
     * Eşleşen güç kodunun geçtiği kumanda dosyalarındaki tuşlar; aynı standart tuş için farklı kodlar
     * seçenek olarak gruplanır. Önemli tuşlar (güç, ses...) önce gelir.
     */
    suspend fun buttonsFor(powerSignalKey: String): List<ButtonOptions> {
        val rows = irCodes.buttonsForPowerSignal(powerSignalKey)
        return rows.groupBy { it.normalizedButton }
            .map { (button, options) ->
                // Güç tuşunda eşleşen kod her zaman ilk seçenektir
                val sorted = options.sortedWith(
                    compareByDescending<CodeButton> { it.signalKey == powerSignalKey }.thenByDescending { it.support },
                )
                ButtonOptions(button, sorted.first().name, sorted.take(MAX_OPTIONS_PER_BUTTON))
            }
            .sortedWith(
                compareBy<ButtonOptions> { PRIORITY.indexOf(it.normalizedButton).let { i -> if (i < 0) Int.MAX_VALUE else i } }
                    .thenByDescending { it.options.first().support }
                    .thenBy { it.normalizedButton },
            )
            .take(MAX_BUTTONS)
    }

    /** Cihazı, çalıştığı işaretlenen tuşlarla kaydeder. İlk üç önemli tuş ana ekranda gösterilir. */
    suspend fun saveDevice(device: Device, buttons: List<SavedButton>): Long {
        val actions = buttons.map { b ->
            Action(
                deviceId = 0,
                label = b.label,
                icon = b.normalizedButton.lowercase(),
                command = b.command,
                repeatWhileHeld = b.normalizedButton in REPEATABLE,
            )
        }
        val pinnedOrder = buttons.withIndex()
            .filter { it.value.normalizedButton in PIN_CANDIDATES }
            .sortedBy { PIN_CANDIDATES.indexOf(it.value.normalizedButton) }
            .take(3).map { it.index }.toSet()
        return devices.addDevice(device, actions.mapIndexed { i, a -> a.copy(pinned = i in pinnedOrder) })
    }

    data class SavedButton(val normalizedButton: String, val label: String, val command: Command)

    companion object {
        /** Kullanıcının cihazdaki değişikliği görüp DUR'a basma süresi. */
        const val REACTION_MS = 1500L
        const val EXTRA_CANDIDATES = 2
        const val MAX_OPTIONS_PER_BUTTON = 5
        const val MAX_BUTTONS = 48

        val PRIORITY = listOf(
            ButtonNormalizer.POWER, ButtonNormalizer.POWER_ON, ButtonNormalizer.POWER_OFF,
            ButtonNormalizer.VOL_UP, ButtonNormalizer.VOL_DOWN, ButtonNormalizer.MUTE,
            ButtonNormalizer.TEMP_UP, ButtonNormalizer.TEMP_DOWN, ButtonNormalizer.FAN,
            ButtonNormalizer.FAN_UP, ButtonNormalizer.FAN_DOWN, ButtonNormalizer.OSC,
            ButtonNormalizer.MODE, ButtonNormalizer.TIMER, ButtonNormalizer.INPUT,
            ButtonNormalizer.BLUETOOTH, ButtonNormalizer.PLAY_PAUSE, ButtonNormalizer.PLAY,
            ButtonNormalizer.PAUSE, ButtonNormalizer.NEXT, ButtonNormalizer.PREV,
            ButtonNormalizer.BRIGHT_UP, ButtonNormalizer.BRIGHT_DOWN,
            ButtonNormalizer.CH_UP, ButtonNormalizer.CH_DOWN,
        )

        val REPEATABLE = setOf(
            ButtonNormalizer.VOL_UP, ButtonNormalizer.VOL_DOWN, ButtonNormalizer.TEMP_UP, ButtonNormalizer.TEMP_DOWN,
            ButtonNormalizer.BRIGHT_UP, ButtonNormalizer.BRIGHT_DOWN, ButtonNormalizer.CH_UP, ButtonNormalizer.CH_DOWN,
            ButtonNormalizer.BASS_UP, ButtonNormalizer.BASS_DOWN, ButtonNormalizer.FAN_UP, ButtonNormalizer.FAN_DOWN,
            ButtonNormalizer.UP, ButtonNormalizer.DOWN, ButtonNormalizer.LEFT, ButtonNormalizer.RIGHT,
        )

        private val PIN_CANDIDATES = listOf(
            ButtonNormalizer.POWER, ButtonNormalizer.POWER_ON, ButtonNormalizer.VOL_UP, ButtonNormalizer.VOL_DOWN,
            ButtonNormalizer.TEMP_UP, ButtonNormalizer.TEMP_DOWN, ButtonNormalizer.FAN, ButtonNormalizer.OSC,
            ButtonNormalizer.MUTE, ButtonNormalizer.POWER_OFF,
        )
    }
}
