package com.taylan.evkumanda.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val room: String?,
    val icon: String,
    @ColumnInfo(name = "transport_id") val transportId: String,
    @ColumnInfo(name = "requires_confirmation") val requiresConfirmation: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

@Entity(
    tableName = "actions",
    foreignKeys = [
        ForeignKey(entity = DeviceEntity::class, parentColumns = ["id"], childColumns = ["device_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("device_id")],
)
data class ActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "device_id") val deviceId: Long,
    val label: String,
    val icon: String?,
    /** "ir_protocol" | "ir_raw" | "rf" | "relay" — sorgular ve okunabilirlik için */
    @ColumnInfo(name = "command_type") val commandType: String,
    /** kotlinx.serialization ile polimorfik JSON */
    @ColumnInfo(name = "command_json") val commandJson: String,
    @ColumnInfo(name = "repeat_while_held") val repeatWhileHeld: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    val pinned: Boolean,
)

@Entity(tableName = "scenes")
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)

@Entity(
    tableName = "scene_steps",
    foreignKeys = [
        ForeignKey(entity = SceneEntity::class, parentColumns = ["id"], childColumns = ["scene_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ActionEntity::class, parentColumns = ["id"], childColumns = ["action_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("scene_id"), Index("action_id")],
)
data class SceneStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "scene_id") val sceneId: Long,
    @ColumnInfo(name = "action_id") val actionId: Long,
    @ColumnInfo(name = "delay_after_ms") val delayAfterMs: Int,
    val position: Int,
)
