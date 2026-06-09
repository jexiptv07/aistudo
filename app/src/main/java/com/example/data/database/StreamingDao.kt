package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StreamingDao {

    // User Profile / Sessions
    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun getActiveProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles")
    suspend fun clearProfiles()

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY timestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE itemId = :id AND itemType = :type)")
    fun isFavorite(id: String, type: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(fav: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE itemId = :id AND itemType = :type")
    suspend fun removeFavorite(id: String, type: String)

    // Playback History ("Continuar Viendo")
    @Query("SELECT * FROM playback_history ORDER BY timestamp DESC")
    fun getPlaybackHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlaybackHistory(history: HistoryEntity)

    @Query("DELETE FROM playback_history WHERE itemId = :id")
    suspend fun removeHistoryItem(id: String)

    // Watched Episodes
    @Query("SELECT * FROM watched_episodes WHERE seriesId = :seriesId")
    fun getWatchedEpisodes(seriesId: String): Flow<List<WatchedEpisodeEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watched_episodes WHERE seriesId = :seriesId AND seasonNumber = :season AND episodeNumber = :episode)")
    fun isEpisodeWatched(seriesId: String, season: Int, episode: Int): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markEpisodeWatched(watched: WatchedEpisodeEntity)

    @Query("DELETE FROM watched_episodes WHERE seriesId = :seriesId AND seasonNumber = :season AND episodeNumber = :episode")
    suspend fun removeEpisodeWatched(seriesId: String, season: Int, episode: Int)
}
