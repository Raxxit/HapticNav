package com.example.hapticnav.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

enum class NavigationMode {
    GPS, INDOOR, PATH
}

@Entity(tableName = "saved_locations")
data class SavedLocation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val mode: NavigationMode,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val compassBearing: Float = 0f,
    val pressureHpa: Float = 0f,
    val stepCount: Int = 0
)

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations")
    fun getAllLocations(): Flow<List<SavedLocation>>

    @Insert
    suspend fun insert(location: SavedLocation): Long

    @Delete
    suspend fun delete(location: SavedLocation)
}

@Entity(tableName = "saved_paths")
data class SavedPath(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val waypointCount: Int = 0
)

@Dao
interface SavedPathDao {
    @Query("SELECT * FROM saved_paths")
    fun getAllPaths(): Flow<List<SavedPath>>

    @Insert
    suspend fun insert(path: SavedPath): Long

    @Delete
    suspend fun delete(path: SavedPath)

    @Query("UPDATE saved_paths SET waypointCount = :count WHERE id = :pathId")
    suspend fun updateWaypointCount(pathId: Long, count: Int)
}

@Entity(tableName = "path_waypoints")
data class PathWaypoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pathId: Long,
    val sequenceIndex: Int,
    val latitude: Double,
    val longitude: Double
)

@Dao
interface PathWaypointDao {
    @Query("SELECT * FROM path_waypoints WHERE pathId = :pathId ORDER BY sequenceIndex ASC")
    fun getWaypointsForPath(pathId: Long): Flow<List<PathWaypoint>>

    @Insert
    suspend fun insert(waypoint: PathWaypoint): Long

    @Query("DELETE FROM path_waypoints WHERE pathId = :pathId")
    suspend fun deleteForPath(pathId: Long)
}

@Database(
    entities = [SavedLocation::class, SavedPath::class, PathWaypoint::class],
    version = 4
)
abstract class HapticNavDatabase : RoomDatabase() {
    abstract fun savedLocationDao(): SavedLocationDao
    abstract fun savedPathDao(): SavedPathDao
    abstract fun pathWaypointDao(): PathWaypointDao

    companion object {
        @Volatile
        private var INSTANCE: HapticNavDatabase? = null

        fun getInstance(context: Context): HapticNavDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HapticNavDatabase::class.java,
                    "haptic_nav_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}