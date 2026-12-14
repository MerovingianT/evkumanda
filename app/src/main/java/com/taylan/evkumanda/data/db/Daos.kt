package com.taylan.evkumanda.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY sort_order, id")
    fun observeDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices ORDER BY sort_order, id")
    suspend fun getDevices(): List<DeviceEntity>

    @Query("SELECT * FROM devices WHERE id = :id")
    fun observeDevice(id: Long): Flow<DeviceEntity?>

    @Query("SELECT * FROM devices WHERE id = :id")
    suspend fun getDevice(id: Long): DeviceEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM devices")
    suspend fun nextSortOrder(): Int

    @Insert
    suspend fun insertDevice(device: DeviceEntity): Long

    @Update
    suspend fun updateDevice(device: DeviceEntity)

    @Query("DELETE FROM devices WHERE id = :id")
    suspend fun deleteDevice(id: Long)

    @Query("DELETE FROM devices")
    suspend fun deleteAllDevices()

    @Query("SELECT * FROM actions ORDER BY device_id, sort_order, id")
    fun observeAllActions(): Flow<List<ActionEntity>>

    @Query("SELECT * FROM actions ORDER BY device_id, sort_order, id")
    suspend fun getAllActions(): List<ActionEntity>

    @Query("SELECT * FROM actions WHERE device_id = :deviceId ORDER BY sort_order, id")
    fun observeActions(deviceId: Long): Flow<List<ActionEntity>>

    @Query("SELECT * FROM actions WHERE id = :id")
    suspend fun getAction(id: Long): ActionEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM actions WHERE device_id = :deviceId")
    suspend fun nextActionSortOrder(deviceId: Long): Int

    @Insert
    suspend fun insertAction(action: ActionEntity): Long

    @Insert
    suspend fun insertActions(actions: List<ActionEntity>): List<Long>

    @Update
    suspend fun updateAction(action: ActionEntity)

    @Update
    suspend fun updateActions(actions: List<ActionEntity>)

    @Query("DELETE FROM actions WHERE id = :id")
    suspend fun deleteAction(id: Long)

    @Transaction
    suspend fun insertDeviceWithActions(device: DeviceEntity, actions: List<ActionEntity>): Long {
        val id = insertDevice(device)
        insertActions(actions.map { it.copy(id = 0, deviceId = id) })
        return id
    }
}

@Dao
interface SceneDao {
    @Query("SELECT * FROM scenes ORDER BY sort_order, id")
    fun observeScenes(): Flow<List<SceneEntity>>

    @Query("SELECT * FROM scenes ORDER BY sort_order, id")
    suspend fun getScenes(): List<SceneEntity>

    @Query("SELECT * FROM scene_steps ORDER BY scene_id, position")
    fun observeAllSteps(): Flow<List<SceneStepEntity>>

    @Query("SELECT * FROM scene_steps ORDER BY scene_id, position")
    suspend fun getAllSteps(): List<SceneStepEntity>

    @Query("SELECT * FROM scenes WHERE id = :id")
    suspend fun getScene(id: Long): SceneEntity?

    @Query("SELECT * FROM scene_steps WHERE scene_id = :sceneId ORDER BY position")
    suspend fun getSteps(sceneId: Long): List<SceneStepEntity>

    @Insert
    suspend fun insertScene(scene: SceneEntity): Long

    @Update
    suspend fun updateScene(scene: SceneEntity)

    @Insert
    suspend fun insertSteps(steps: List<SceneStepEntity>)

    @Query("DELETE FROM scene_steps WHERE scene_id = :sceneId")
    suspend fun deleteSteps(sceneId: Long)

    @Query("DELETE FROM scenes WHERE id = :id")
    suspend fun deleteScene(id: Long)

    @Query("DELETE FROM scenes")
    suspend fun deleteAllScenes()

    @Transaction
    suspend fun saveScene(scene: SceneEntity, steps: List<SceneStepEntity>): Long {
        val id = if (scene.id == 0L) insertScene(scene) else scene.id.also { updateScene(scene) }
        deleteSteps(id)
        insertSteps(steps.mapIndexed { i, s -> s.copy(id = 0, sceneId = id, position = i) })
        return id
    }
}
