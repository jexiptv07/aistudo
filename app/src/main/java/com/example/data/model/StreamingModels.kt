package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserProfile(
    val id: String,
    val name: String,
    val avatarUrl: String,
    val email: String,
    val subscriptionStatus: String, // "Active", "Expired", "Trial"
    val expirationDate: String,     // "2027-12-31"
    val userRole: String            // "Admin", "User", "Kids"
)

@JsonClass(generateAdapter = true)
data class LiveChannel(
    val id: String,
    val name: String,
    val logoUrl: String,
    val streamUrl: String,
    val category: String,
    val description: String = "",
    val epgCurrent: String = "Cargando guía de programación...",
    val epgNext: String = "Guía futura no disponible"
)

@JsonClass(generateAdapter = true)
data class MovieItem(
    val id: String,
    val title: String,
    val description: String,
    val posterUrl: String,
    val bannerUrl: String,
    val videoUrl: String,
    val durationMin: Int,
    val category: String,
    val rating: String, // e.g. "4.8"
    val year: Int,
    val director: String = "Desconocido",
    val cast: String = "",
    val videoQuality: String = "1080p",
    val audioLanguages: List<String> = listOf("Español Latino", "Inglés"),
    val subtitleLanguages: List<String> = listOf("Español", "Inglés")
)

@JsonClass(generateAdapter = true)
data class SeriesItem(
    val id: String,
    val title: String,
    val description: String,
    val posterUrl: String,
    val bannerUrl: String,
    val category: String,
    val rating: String,
    val year: Int,
    val seasonsCount: Int,
    val creator: String = "Desconocido",
    val cast: String = ""
)

@JsonClass(generateAdapter = true)
data class EpisodeItem(
    val id: String,
    val seriesId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val description: String,
    val videoUrl: String,
    val durationMin: Int,
    val posterUrl: String = "",
    val videoQuality: String = "1080p",
    val audioLanguages: List<String> = listOf("Español Latino", "Inglés"),
    val subtitleLanguages: List<String> = listOf("Español", "Inglés")
)

@JsonClass(generateAdapter = true)
data class DirectBanner(
    val id: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val type: String, // "movie", "series", "channel"
    val contentId: String
)

@JsonClass(generateAdapter = true)
data class ServerConfig(
    val apiHost: String = "https://api.clon-netflix-tv.com",
    val isDemoMode: Boolean = true
)
