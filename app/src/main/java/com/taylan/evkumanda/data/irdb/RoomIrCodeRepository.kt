package com.taylan.evkumanda.data.irdb

import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.repository.CodeButton
import com.taylan.evkumanda.domain.repository.DeviceGroup
import com.taylan.evkumanda.domain.repository.IrCodeRepository
import com.taylan.evkumanda.domain.repository.ScanCandidate
import com.taylan.evkumanda.ir.IrProtocolType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomIrCodeRepository @Inject constructor(
    private val db: IrdbDatabase,
) : IrCodeRepository {
    private val dao get() = db.dao()

    override suspend fun scanCount(group: DeviceGroup): Int = dao.scanCount(group.key)

    override suspend fun scanCodes(group: DeviceGroup, fromRank: Int, limit: Int): List<ScanCandidate> =
        dao.scanCodes(group.key, fromRank, limit).mapNotNull { r ->
            toCommand(r.type, r.protocol, r.address, r.command, r.frequency, r.rawData)?.let {
                ScanCandidate(r.rank, r.popularity, r.signalKey, it)
            }
        }

    override suspend fun buttonsForPowerSignal(signalKey: String): List<CodeButton> =
        dao.buttonsForPowerSignal(signalKey).mapNotNull { r ->
            toCommand(r.type, r.protocol, r.address, r.command, r.frequency, r.rawData)?.let {
                CodeButton(r.normalizedButton, r.buttonName, r.signalKey, it, r.support)
            }
        }

    override suspend fun sourceInfo(): String? = dao.meta("source_commit")

    companion object {
        fun toCommand(type: String, protocol: String?, address: Long?, command: Long?, frequency: Int?, raw: String?): Command? =
            when (type) {
                "parsed" -> {
                    val p = protocol?.let { IrProtocolType.fromFlipperName(it) } ?: return null
                    Command.IrProtocol(p, address ?: 0, command ?: 0)
                }
                "raw" -> {
                    val pattern = raw?.split(' ')?.mapNotNull { it.toIntOrNull() }?.toIntArray() ?: return null
                    if (pattern.isEmpty()) null else Command.IrRaw(frequency ?: 38_000, pattern)
                }
                else -> null
            }
    }
}
