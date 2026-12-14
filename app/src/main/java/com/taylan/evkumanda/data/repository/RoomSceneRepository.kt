package com.taylan.evkumanda.data.repository

import com.taylan.evkumanda.data.db.AppDatabase
import com.taylan.evkumanda.data.db.SceneEntity
import com.taylan.evkumanda.data.db.SceneStepEntity
import com.taylan.evkumanda.data.db.toDomain
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.repository.SceneRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSceneRepository @Inject constructor(db: AppDatabase) : SceneRepository {
    private val dao = db.sceneDao()

    override fun observeScenes(): Flow<List<Scene>> =
        combine(dao.observeScenes(), dao.observeAllSteps()) { scenes, steps ->
            val byScene = steps.groupBy { it.sceneId }
            scenes.map { it.toDomain(byScene[it.id].orEmpty()) }
        }

    override suspend fun getScenes(): List<Scene> {
        val byScene = dao.getAllSteps().groupBy { it.sceneId }
        return dao.getScenes().map { it.toDomain(byScene[it.id].orEmpty()) }
    }

    override suspend fun getScene(id: Long): Scene? = dao.getScene(id)?.toDomain(dao.getSteps(id))

    override suspend fun saveScene(scene: Scene): Long = dao.saveScene(
        SceneEntity(id = scene.id, name = scene.name),
        scene.steps.map { SceneStepEntity(sceneId = scene.id, actionId = it.actionId, delayAfterMs = it.delayAfterMs, position = 0) },
    )

    override suspend fun deleteScene(id: Long) = dao.deleteScene(id)
}
