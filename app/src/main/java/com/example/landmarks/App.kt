package com.example.landmarks

import android.app.Application
import androidx.room.Room
import org.osmdroid.config.Configuration
import java.io.File

// Gets data from the server and saves it in the phone database
class Repo(val api: Api, val dao: AppDao) {
    suspend fun refreshLandmarks() {
        val list = api.getLandmarks().map {
            LandmarkEntity(
                id = it.id,
                title = it.title ?: "(no title)",
                lat = it.lat ?: 0.0,
                lon = it.lon ?: 0.0,
                image = it.image,
                score = it.score ?: 0.0,
                visitCount = it.visitCount ?: 0
            )
        }
        dao.replaceLandmarks(list)
    }
}

class App : Application() {
    lateinit var dao: AppDao
    lateinit var repo: Repo

    override fun onCreate() {
        super.onCreate()
        dao = Room.databaseBuilder(this, AppDatabase::class.java, "landmarks.db").build().dao()
        repo = Repo(createApi(), dao)

        // Map settings (needed so the map tiles can download)
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = "22301052"
        cfg.osmdroidBasePath = File(cacheDir, "osmdroid")
        cfg.osmdroidTileCache = File(cacheDir, "osmdroid/tiles")

        // If the app was closed with unsent visits, continue sending them
        scheduleVisitWork(this)
    }
}
