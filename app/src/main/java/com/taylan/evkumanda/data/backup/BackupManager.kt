package com.taylan.evkumanda.data.backup

import androidx.room.withTransaction
import com.taylan.evkumanda.data.db.AppDatabase
import com.taylan.evkumanda.data.db.SceneEntity
import com.taylan.evkumanda.data.db.SceneStepEntity
import com.taylan.evkumanda.data.db.toDomain
import com.taylan.evkumanda.data.db.toEntity
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Device
import javax.inject.Inject
import javax.inject.Singleton

data class ImportResult(val devices: Int, val actions: Int, val scenes: Int, val skippedSteps: Int)

/** Kullanıcı verisinin (cihazlar, eylemler, senaryolar) JSON yedeği. IR kod veritabanı dahil değildir. */
@Singleton
class BackupManager @Inject constructor(
    private val db: AppDatabase,
) {
    private val deviceDao get() = db.deviceDao()
    private val sceneDao get() = db.sceneDao()

    suspend fun export(): BackupFile = db.withTransaction {
        val actionsByDevice = deviceDao.getAllActions().map { it.toDomain() }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .groupBy { it.deviceId }
        val devices = deviceDao.getDevices().map { it.toDomain() }.sortedWith(compareBy({ it.sortOrder }, { it.id })).map { d ->
            BackupDevice(
                ref = d.id,
                name = d.name,
                room = d.room,
                icon = d.icon,
                transportId = d.transportId,
                requiresConfirmation = d.requiresConfirmation,
                actions = actionsByDevice[d.id].orEmpty().map { a ->
                    BackupAction(a.id, a.label, a.icon, a.command, a.repeatWhileHeld, a.pinned)
                },
            )
        }
        val steps = sceneDao.getAllSteps().groupBy { it.sceneId }
        val scenes = sceneDao.getScenes().map { s ->
            BackupScene(s.name, steps[s.id].orEmpty().sortedBy { it.position }.map { BackupStep(it.actionId, it.delayAfterMs) })
        }
        BackupFile(exportedAtMillis = System.currentTimeMillis(), devices = devices, scenes = scenes)
    }

    /**
     * İçe aktarır. [replace] true ise mevcut cihaz ve senaryolar önce silinir; değilse yedektekiler eklenir.
     * Hepsi tek bir veritabanı işleminde yapılır: hata olursa hiçbir şey değişmez.
     */
    suspend fun import(file: BackupFile, replace: Boolean): ImportResult = db.withTransaction {
        if (replace) {
            sceneDao.deleteAllScenes()
            deviceDao.deleteAllDevices()
        }
        val actionIdMap = HashMap<Long, Long>()
        var actionCount = 0
        var nextOrder = deviceDao.nextSortOrder()
        for (d in file.devices) {
            val deviceId = deviceDao.insertDevice(
                Device(
                    name = d.name,
                    room = d.room,
                    icon = d.icon,
                    transportId = d.transportId,
                    requiresConfirmation = d.requiresConfirmation,
                    sortOrder = nextOrder++,
                ).toEntity(),
            )
            d.actions.forEachIndexed { i, a ->
                val id = deviceDao.insertAction(
                    Action(
                        deviceId = deviceId,
                        label = a.label,
                        icon = a.icon,
                        command = a.command,
                        repeatWhileHeld = a.repeatWhileHeld,
                        sortOrder = i,
                        pinned = a.pinned,
                    ).toEntity(),
                )
                actionIdMap[a.ref] = id
                actionCount++
            }
        }
        var skipped = 0
        for (s in file.scenes) {
            val steps = s.steps.mapNotNull { step ->
                val id = actionIdMap[step.actionRef]
                if (id == null) skipped++
                id?.let { SceneStepEntity(sceneId = 0, actionId = it, delayAfterMs = step.delayAfterMs, position = 0) }
            }
            sceneDao.saveScene(SceneEntity(name = s.name), steps)
        }
        ImportResult(file.devices.size, actionCount, file.scenes.size, skipped)
    }
}
