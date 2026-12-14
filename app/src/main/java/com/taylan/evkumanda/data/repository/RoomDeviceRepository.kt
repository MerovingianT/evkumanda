package com.taylan.evkumanda.data.repository

import androidx.room.withTransaction
import com.taylan.evkumanda.data.db.AppDatabase
import com.taylan.evkumanda.data.db.toDomain
import com.taylan.evkumanda.data.db.toEntity
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.repository.DeviceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomDeviceRepository @Inject constructor(
    private val db: AppDatabase,
) : DeviceRepository {
    private val dao = db.deviceDao()

    override fun observeDevices(): Flow<List<DeviceWithActions>> =
        combine(dao.observeDevices(), dao.observeAllActions()) { devices, actions ->
            val byDevice = actions.groupBy { it.deviceId }
            devices.map { d -> DeviceWithActions(d.toDomain(), byDevice[d.id].orEmpty().map { it.toDomain() }) }
        }

    override fun observeDevice(id: Long): Flow<DeviceWithActions?> =
        combine(dao.observeDevice(id), dao.observeActions(id)) { device, actions ->
            device?.let { DeviceWithActions(it.toDomain(), actions.map { a -> a.toDomain() }) }
        }

    override suspend fun getDevices(): List<DeviceWithActions> {
        val byDevice = dao.getAllActions().groupBy { it.deviceId }
        return dao.getDevices().map { d -> DeviceWithActions(d.toDomain(), byDevice[d.id].orEmpty().map { it.toDomain() }) }
    }

    override suspend fun getDevice(id: Long): Device? = dao.getDevice(id)?.toDomain()

    override suspend fun getAction(id: Long): Action? = dao.getAction(id)?.toDomain()

    override suspend fun addDevice(device: Device, actions: List<Action>): Long = db.withTransaction {
        val entity = device.copy(id = 0, sortOrder = dao.nextSortOrder()).toEntity()
        dao.insertDeviceWithActions(entity, actions.mapIndexed { i, a -> a.copy(sortOrder = i).toEntity() })
    }

    override suspend fun updateDevice(device: Device) = dao.updateDevice(device.toEntity())

    override suspend fun deleteDevice(id: Long) = dao.deleteDevice(id)

    override suspend fun addAction(action: Action): Long =
        dao.insertAction(action.copy(id = 0, sortOrder = dao.nextActionSortOrder(action.deviceId)).toEntity())

    override suspend fun updateAction(action: Action) = dao.updateAction(action.toEntity())

    override suspend fun deleteAction(id: Long) = dao.deleteAction(id)

    override suspend fun reorderActions(deviceId: Long, orderedActionIds: List<Long>) = db.withTransaction {
        orderedActionIds.forEachIndexed { index, id ->
            dao.getAction(id)?.takeIf { it.deviceId == deviceId }?.let { dao.updateAction(it.copy(sortOrder = index)) }
        }
    }

    override suspend fun reorderDevices(orderedDeviceIds: List<Long>) = db.withTransaction {
        orderedDeviceIds.forEachIndexed { index, id ->
            dao.getDevice(id)?.let { dao.updateDevice(it.copy(sortOrder = index)) }
        }
    }
}
