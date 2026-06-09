package com.example.data.network

import com.example.data.model.*
import retrofit2.http.GET
import retrofit2.http.Query

interface StreamingApi {

    @GET("profile")
    suspend fun getUserProfile(): UserProfile

    @GET("channels")
    suspend fun getChannels(): List<LiveChannel>

    @GET("movies")
    suspend fun getMovies(): List<MovieItem>

    @GET("series")
    suspend fun getSeries(): List<SeriesItem>

    @GET("episodes")
    suspend fun getEpisodes(
        @Query("seriesId") seriesId: String
    ): List<EpisodeItem>

    @GET("banners")
    suspend fun getBanners(): List<DirectBanner>
}
