package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import com.example.data.database.HistoryEntity
import com.example.data.database.WatchedEpisodeEntity
import com.example.data.model.*
import com.example.data.repository.StreamingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StreamViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: StreamingRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = StreamingRepository(database.streamingDao())
    }

    // --- Search and Filters ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow("home") // "home", "tv", "movies", "series", "favorites", "admin"
    val selectedTab = _selectedTab.asStateFlow()

    private val _tvCategory = MutableStateFlow("Todos")
    val tvCategory = _tvCategory.asStateFlow()

    // --- Dynamic Feeds mapped as StateFlow ---
    val banners: StateFlow<List<DirectBanner>> = repository.getBanners()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveChannels: StateFlow<List<LiveChannel>> = repository.getLiveChannels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<MovieItem>> = repository.getMovies()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val series: StateFlow<List<SeriesItem>> = repository.getSeries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteEntity>> = repository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackHistory: StateFlow<List<HistoryEntity>> = repository.playbackHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Custom Selected Content for Detail Views ---
    private val _selectedMovie = MutableStateFlow<MovieItem?>(null)
    val selectedMovie = _selectedMovie.asStateFlow()

    private val _selectedSeries = MutableStateFlow<SeriesItem?>(null)
    val selectedSeries = _selectedSeries.asStateFlow()

    val seriesEpisodes: StateFlow<List<EpisodeItem>> = _selectedSeries
        .flatMapLatest { series ->
            if (series == null) flowOf(emptyList())
            else repository.getEpisodes(series.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Admin state feeds ---
    private val _apiHost = MutableStateFlow(repository.getApiHost())
    val apiHost = _apiHost.asStateFlow()

    private val _isDemoMode = MutableStateFlow(repository.isDemoMode())
    val isDemoMode = _isDemoMode.asStateFlow()

    // --- Filter Categories ---
    val tvCategories: StateFlow<List<String>> = liveChannels.map { channels ->
        listOf("Todos") + channels.map { it.category }.distinct()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, listOf("Todos"))

    // --- Screen Navigation & Tab Selection ---
    fun selectTab(tab: String) {
        _selectedTab.value = tab
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun selectTvCategory(category: String) {
        _tvCategory.value = category
    }

    fun selectMovie(movie: MovieItem?) {
        _selectedMovie.value = movie
    }

    fun selectSeries(item: SeriesItem?) {
        _selectedSeries.value = item
    }

    // --- Favorites Control ---
    fun isFavorite(id: String, type: String): Flow<Boolean> = repository.isItemFavorite(id, type)

    fun toggleFavorite(id: String, type: String, isFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(id, type, isFav)
        }
    }

    // --- Watched Episodes Checking ---
    fun isEpisodeWatched(seriesId: String, season: Int, episode: Int): Flow<Boolean> =
        repository.isEpisodeWatched(seriesId, season, episode)

    fun toggleEpisodeWatched(seriesId: String, season: Int, episode: Int, watched: Boolean) {
        viewModelScope.launch {
            repository.toggleEpisodeWatched(seriesId, season, episode, watched)
        }
    }

    // --- Playback progress saving ---
    fun savePlaybackProgress(
        id: String,
        type: String,
        title: String,
        subtitle: String = "",
        posterUrl: String,
        progressSec: Long,
        durationSec: Long
    ) {
        viewModelScope.launch {
            repository.saveProgress(
                itemId = id,
                itemType = type,
                title = title,
                subtitle = subtitle,
                posterUrl = posterUrl,
                progressSeconds = progressSec,
                durationSeconds = durationSec
            )
        }
    }

    fun removeHistoryItem(itemId: String) {
        viewModelScope.launch {
            repository.removeHistoryItem(itemId)
        }
    }

    // --- Administrative Panel Updates ---
    fun setServerHost(host: String) {
        repository.updateApiHost(host)
        _apiHost.value = repository.getApiHost()
    }

    fun toggleDemoMode(enabled: Boolean) {
        repository.setDemoMode(enabled)
        _isDemoMode.value = repository.isDemoMode()
    }
}
