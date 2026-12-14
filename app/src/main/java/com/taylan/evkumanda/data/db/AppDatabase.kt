package com.taylan.evkumanda.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [DeviceEntity::class, ActionEntity::class, SceneEntity::class, SceneStepEntity::class],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun sceneDao(): SceneDao

    companion object {
        const val VERSION = 1
        const val NAME = "evkumanda.db"

        /**
         * Kullanıcı verisi asla yıkıcı migration ile silinmez. Şema değiştiğinde VERSION artırılır ve buraya
         * bir Migration eklenir; app/schemas altındaki JSON'lar karşılaştırma için saklanır.
         */
        val MIGRATIONS: Array<Migration> = emptyArray()
    }
}
