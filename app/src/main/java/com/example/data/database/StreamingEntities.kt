package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatarUrl: String,
    val email: String,
    val subscriptionStatus: String,
    val expirationDate: String,
    val userRole: String
)

@Entity(tableName = "favorites", primaryKeys = ["itemId", "itemType"])
data class FavoriteEntity(
    val itemId: String,
    val itemType: String, // "channel", "movie", "series"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_history")
data class HistoryEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // "channel", "movie", "episode"
    val title: String,
    val subtitle: String = "", // e.g. "S2:E4 - El Comienzo"
    val posterUrl: String,
    val progressSeconds: Long,
    val durationSeconds: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "watched_episodes", primaryKeys = ["seriesId", "seasonNumber", "episodeNumber"])
data class WatchedEpisodeEntity(
    val seriesId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val timestamp: Long = System.currentTimeMillis()
)
