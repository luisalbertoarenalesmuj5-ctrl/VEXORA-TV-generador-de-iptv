package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "imported_playlists")
data class ImportedPlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sourceUrl: String,
    val countryName: String,
    val channelCount: Int,
    val rawContent: String,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_channels")
data class FavoriteChannelEntity(
    @PrimaryKey val url: String,
    val name: String,
    val formatBadge: String,
    val countryName: String,
    val categoryLabel: String,
    val quality: String?,
    val logoUrl: String?,
    val userAgent: String?,
    val referrer: String?,
    val isPlaylist: Boolean,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val url: String,
    val title: String,
    val subtitle: String,
    val logoUrl: String?,
    val userAgent: String?,
    val referrer: String?,
    val quality: String?,
    val watchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Dao
interface VexoraDao {
    @Query("SELECT * FROM imported_playlists ORDER BY importedAt DESC")
    fun observeImportedPlaylists(): Flow<List<ImportedPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: ImportedPlaylistEntity)

    @Query("DELETE FROM imported_playlists WHERE id = :id")
    suspend fun deletePlaylistById(id: String)

    @Query("SELECT * FROM favorite_channels ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteChannelEntity)

    @Query("DELETE FROM favorite_channels WHERE url = :url")
    suspend fun deleteFavoriteByUrl(url: String)

    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC LIMIT 20")
    fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchHistory(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history")
    suspend fun clearWatchHistory()

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 10")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}

@Database(
    entities = [
        ImportedPlaylistEntity::class,
        FavoriteChannelEntity::class,
        WatchHistoryEntity::class,
        SearchHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VexoraDatabase : RoomDatabase() {
    abstract fun vexoraDao(): VexoraDao

    companion object {
        @Volatile
        private var instance: VexoraDatabase? = null

        fun getInstance(context: Context): VexoraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VexoraDatabase::class.java,
                    "vexora_tv_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
