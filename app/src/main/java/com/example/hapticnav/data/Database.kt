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
    val longitude: Double = 0.0
)

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations")
    fun getAll(): Flow<List<SavedLocation>>

    @Insert
    suspend fun insert(location: SavedLocation)
}

// Stubs for other tables mentioned in build.gradle.kts comments
@Entity(tableName = "saved_paths")
data class SavedPath(@PrimaryKey val id: Long = 0)

@Dao
interface SavedPathDao {
    @Query("SELECT * FROM saved_paths")
    fun getAll(): Flow<List<SavedPath>>
}

@Entity(tableName = "path_waypoints")
data class PathWaypoint(@PrimaryKey val id: Long = 0)

@Dao
interface PathWaypointDao {
    @Query("SELECT * FROM path_waypoints")
    fun getAll(): Flow<List<PathWaypoint>>
}

@Database(entities = [SavedLocation::class, SavedPath::class, PathWaypoint::class], version = 1)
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
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
