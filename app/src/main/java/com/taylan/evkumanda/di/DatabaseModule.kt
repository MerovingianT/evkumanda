package com.taylan.evkumanda.di

import android.content.Context
import androidx.room.Room
import com.taylan.evkumanda.data.db.AppDatabase
import com.taylan.evkumanda.data.irdb.IrdbDatabase
import com.taylan.evkumanda.data.irdb.RoomIrCodeRepository
import com.taylan.evkumanda.data.repository.PrefsSettingsRepository
import com.taylan.evkumanda.data.repository.RoomDeviceRepository
import com.taylan.evkumanda.data.repository.RoomSceneRepository
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.IrCodeRepository
import com.taylan.evkumanda.domain.repository.SceneRepository
import com.taylan.evkumanda.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun appDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(*AppDatabase.MIGRATIONS)
            .build()

    /**
     * Salt okunur kod veritabanı. Sürüm değişince eski kopya atılır ve asset yeniden kopyalanır
     * (kullanıcı verisi bu veritabanında değildir).
     */
    @Provides
    @Singleton
    fun irdbDatabase(@ApplicationContext context: Context): IrdbDatabase =
        Room.databaseBuilder(context, IrdbDatabase::class.java, IrdbDatabase.DB_NAME)
            .createFromAsset(IrdbDatabase.ASSET_PATH)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun devices(r: RoomDeviceRepository): DeviceRepository
    @Binds abstract fun scenes(r: RoomSceneRepository): SceneRepository
    @Binds abstract fun irCodes(r: RoomIrCodeRepository): IrCodeRepository
    @Binds abstract fun settings(r: PrefsSettingsRepository): SettingsRepository
}
