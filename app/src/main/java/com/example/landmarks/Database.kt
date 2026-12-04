package com.example.landmarks

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// A landmark saved on the phone (the offline copy)
@Entity
data class LandmarkEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val lat: Double,
    val lon: Double,
    val image: String?,
    val score: Double,
    val visitCount: Int
)

// A visit. It is BOTH the visit history and the offline queue.
// status: QUEUED (not sent yet) -> PENDING (server is working) -> DONE or FAILED
@Entity
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val landmarkId: Int,
    val landmarkTitle: String,
    val userLat: Double,
    val userLon: Double,
    val time: Long,
    val status: String = "QUEUED",
    val jobId: Int? = null,
    val distance: Double? = null,
    val note: String? = null
)

@Dao
abstract class AppDao {
    @Query("SELECT * FROM LandmarkEntity")
    abstract fun landmarks(): Flow<List<LandmarkEntity>>

    @Query("DELETE FROM LandmarkEntity")
    abstract suspend fun clearLandmarks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertLandmarks(list: List<LandmarkEntity>)

    // Replace everything with the fresh server list (this also removes soft-deleted ones)
    @Transaction
    open suspend fun replaceLandmarks(list: List<LandmarkEntity>) {
        clearLandmarks()
        insertLandmarks(list)
    }

    @Query("SELECT * FROM VisitEntity ORDER BY time DESC")
    abstract fun visits(): Flow<List<VisitEntity>>

    @Query("SELECT * FROM VisitEntity WHERE status IN ('QUEUED', 'PENDING')")
    abstract suspend fun openVisits(): List<VisitEntity>

    @Insert
    abstract suspend fun insertVisit(visit: VisitEntity)

    @Update
    abstract suspend fun updateVisit(visit: VisitEntity)
}

@Database(entities = [LandmarkEntity::class, VisitEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao
}
