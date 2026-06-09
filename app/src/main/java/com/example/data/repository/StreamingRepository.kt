package com.example.data.repository

import com.example.data.database.*
import com.example.data.model.*
import com.example.data.network.StreamingApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class StreamingRepository(
    private val dao: StreamingDao
) {
    // Current server configurations
    private var apiServerHost: String = "https://api.clon-netflix-tv.com"
    private var demoMode: Boolean = true

    // Retrofit api client (recreated dynamically when server host changes)
    private var apiService: StreamingApi? = null

    init {
        updateApiHost(apiServerHost)
    }

    fun updateApiHost(newHost: String) {
        apiServerHost = newHost
        try {
            val retrofit = Retrofit.Builder()
                .baseUrl(if (newHost.endsWith("/")) newHost else "$newHost/")
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
            apiService = retrofit.create(StreamingApi::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            apiService = null
        }
    }

    fun setDemoMode(enabled: Boolean) {
        demoMode = enabled
    }

    fun isDemoMode(): Boolean = demoMode
    fun getApiHost(): String = apiServerHost

    // --- USER PROFILE & SESSION OPERATIONS (ROOM PERSISTED) ---
    val activeUserProfile: Flow<UserProfile?> = dao.getActiveProfile().map { entity ->
        entity?.let {
            UserProfile(
                id = it.id,
                name = it.name,
                avatarUrl = it.avatarUrl,
                email = it.email,
                subscriptionStatus = it.subscriptionStatus,
                expirationDate = it.expirationDate,
                userRole = it.userRole
            )
        }
    }

    suspend fun loginUser(email: String, name: String = "Usuario VIP"): UserProfile {
        // En modo real llamaríamos a la API, en modo demo mockeamos el perfil inmediatamente y guardamos en Room.
        val profile = UserProfile(
            id = "user_123",
            name = name,
            avatarUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=150&q=80",
            email = email,
            subscriptionStatus = "Activa",
            expirationDate = "2027-12-31",
            userRole = "Premium Administrator"
        )
        dao.saveProfile(
            UserProfileEntity(
                id = profile.id,
                name = profile.name,
                avatarUrl = profile.avatarUrl,
                email = profile.email,
                subscriptionStatus = profile.subscriptionStatus,
                expirationDate = profile.expirationDate,
                userRole = profile.userRole
            )
        )
        return profile
    }

    suspend fun logout() {
        dao.clearProfiles()
    }

    // --- FAVORITES OPERATIONS (ROOM PERSISTED) ---
    val allFavorites: Flow<List<FavoriteEntity>> = dao.getAllFavorites()

    fun isItemFavorite(id: String, type: String): Flow<Boolean> = dao.isFavorite(id, type)

    suspend fun toggleFavorite(id: String, type: String, isFav: Boolean) {
        if (isFav) {
            dao.addFavorite(FavoriteEntity(itemId = id, itemType = type))
        } else {
            dao.removeFavorite(id, type)
        }
    }

    // --- PLAYBACK HISTORY OPERATIONS (ROOM PERSISTED) ---
    val playbackHistory: Flow<List<HistoryEntity>> = dao.getPlaybackHistory()

    suspend fun saveProgress(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String = "",
        posterUrl: String,
        progressSeconds: Long,
        durationSeconds: Long
    ) {
        if (progressSeconds <= 0) return
        dao.savePlaybackHistory(
            HistoryEntity(
                itemId = itemId,
                itemType = itemType,
                title = title,
                subtitle = subtitle,
                posterUrl = posterUrl,
                progressSeconds = progressSeconds,
                durationSeconds = durationSeconds,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeHistoryItem(itemId: String) {
        dao.removeHistoryItem(itemId)
    }

    // --- WATCHED EPISODES OPERATIONS (ROOM PERSISTED) ---
    fun isEpisodeWatched(seriesId: String, season: Int, episode: Int): Flow<Boolean> =
        dao.isEpisodeWatched(seriesId, season, episode)

    fun getWatchedEpisodesForSeries(seriesId: String): Flow<List<WatchedEpisodeEntity>> =
        dao.getWatchedEpisodes(seriesId)

    suspend fun toggleEpisodeWatched(seriesId: String, season: Int, episode: Int, watched: Boolean) {
        if (watched) {
            dao.markEpisodeWatched(WatchedEpisodeEntity(seriesId, season, episode))
        } else {
            dao.removeEpisodeWatched(seriesId, season, episode)
        }
    }


    // --- CHANNELS / MOVIES / SERIES CATALOG FEEDS ---

    fun getBanners(): Flow<List<DirectBanner>> = flow {
        if (demoMode || apiService == null) {
            emit(mockBanners)
        } else {
            try {
                emit(apiService!!.getBanners())
            } catch (e: Exception) {
                emit(mockBanners) // Fallback on api error
            }
        }
    }

    fun getLiveChannels(): Flow<List<LiveChannel>> = flow {
        if (demoMode || apiService == null) {
            emit(mockChannels)
        } else {
            try {
                emit(apiService!!.getChannels())
            } catch (e: Exception) {
                emit(mockChannels)
            }
        }
    }

    fun getMovies(): Flow<List<MovieItem>> = flow {
        if (demoMode || apiService == null) {
            emit(mockMovies)
        } else {
            try {
                emit(apiService!!.getMovies())
            } catch (e: Exception) {
                emit(mockMovies)
            }
        }
    }

    fun getSeries(): Flow<List<SeriesItem>> = flow {
        if (demoMode || apiService == null) {
            emit(mockSeries)
        } else {
            try {
                emit(apiService!!.getSeries())
            } catch (e: Exception) {
                emit(mockSeries)
            }
        }
    }

    fun getEpisodes(seriesId: String): Flow<List<EpisodeItem>> = flow {
        if (demoMode || apiService == null) {
            emit(mockEpisodes.filter { it.seriesId == seriesId })
        } else {
            try {
                emit(apiService!!.getEpisodes(seriesId))
            } catch (e: Exception) {
                emit(mockEpisodes.filter { it.seriesId == seriesId })
            }
        }
    }


    // --- HIGH-FIDELITY CINEMATIC DEMO ASSETS ---

    private val mockBanners = listOf(
        DirectBanner(
            id = "b1",
            title = "Tears of Steel",
            description = "Un cortometraje de ciencia ficción apocalíptica que mezcla acción real con CGI en una distopía futurista espectacular.",
            imageUrl = "https://images.unsplash.com/photo-1478760329108-5c3ed9d495a0?auto=format&fit=crop&w=1200&q=80",
            type = "movie",
            contentId = "m_tears_of_steel"
        ),
        DirectBanner(
            id = "b2",
            title = "Sintel HD",
            description = "Acompaña a Sintel, una guerrera solitaria, en su épico viaje para rescatar a su pequeño dragón capturado por una bestia colosal.",
            imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=1200&q=80",
            type = "movie",
            contentId = "m_sintel"
        ),
        DirectBanner(
            id = "b3",
            title = "Big Buck Bunny",
            description = "Un simpático y gigante conejo decide vengarse de tres roedores rebeldes de una forma ingeniosa y divertida.",
            imageUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?auto=format&fit=crop&w=1200&q=80",
            type = "movie",
            contentId = "m_bunny"
        )
    )

    private val mockChannels = listOf(
        LiveChannel(
            id = "ch_nasatv",
            name = "NASA Media TV.hd",
            logoUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=150&q=80",
            streamUrl = "https://ntv1.nasatv.live/live/nasatv1/playlist.m3u8",
            category = "Noticias y Ciencia",
            description = "Canal oficial de la NASA. Transmisiones en vivo de lanzamientos espaciales, documentales y misiones fuera de la Tierra.",
            epgCurrent = "Espacio Profundo: Misiones de exploración robótica a Marte en curso",
            epgNext = "Lanzamiento SLS Live: Cohete Artemis rumbo a la órbita de pruebas lunar"
        ),
        LiveChannel(
            id = "ch_esp3",
            name = "Cinema Live Action",
            logoUrl = "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?auto=format&fit=crop&w=150&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            category = "Películas",
            description = "Transmisiones continuas de los mejores cortometrajes cinematográficos independientes las 24 horas del día.",
            epgCurrent = "Sintel: El viaje sagrado de la guerrera espiritual",
            epgNext = "Tears of Steel: Resurrección de la IA de Nueva York"
        ),
        LiveChannel(
            id = "ch_docu",
            name = "Eco Nature HD",
            logoUrl = "https://images.unsplash.com/photo-1500485035595-cbe6f645feb1?auto=format&fit=crop&w=150&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            category = "Documentales",
            description = "Explora la flora y fauna salvaje del planeta Tierra con tomas macro impresionantes y de alta definición.",
            epgCurrent = "Bosques Silvestres: El despertar del Conejo Buck",
            epgNext = "Micro-ecosistemas: La invasión de las ardillas del desierto"
        ),
        LiveChannel(
            id = "ch_deportes",
            name = "Extreme Sports Hub",
            logoUrl = "https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=150&q=80",
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
            category = "Deportes",
            description = "Adrenalina pura. Con carreras extremas de motocross, Rally todoterreno, saltos BASE y deportes olímpicos de aventura.",
            epgCurrent = "Offroad Rally Challenge: Pistas extremas de lodo en Colorado",
            epgNext = "X-Games: Competiciones de salto libre en patineta y snowboard"
        )
    )

    private val mockMovies = listOf(
        MovieItem(
            id = "m_tears_of_steel",
            title = "Tears of Steel",
            description = "En un laboratorio científico futurista, un grupo de valientes investigadores reconstruye recuerdos para detener el ataque inminente de un ejército de robots espaciales en la ciudad de Ámsterdam.",
            posterUrl = "https://images.unsplash.com/photo-1536440136628-849c177e76a1?auto=format&fit=crop&w=400&q=80",
            bannerUrl = "https://images.unsplash.com/photo-1478760329108-5c3ed9d495a0?auto=format&fit=crop&w=1200&q=80",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            durationMin = 12,
            category = "Ciencia Ficción",
            rating = "4.7",
            year = 2024,
            director = "Ian Hubert",
            cast = "Derek de Lint, Sergio Hasselbaink, Rogier Schippers",
            videoQuality = "4K Ultra HD",
            audioLanguages = listOf("Español Latino", "Inglés", "Portugués"),
            subtitleLanguages = listOf("Español", "Inglés", "Portugués", "Francés")
        ),
        MovieItem(
            id = "m_sintel",
            title = "Sintel: El Dragón Perdido",
            description = "La historia épica de Sintel, una guerrera solitaria. Su única compañía es un pequeño dragón llamado Scales, pero cuando este es cruelmente arrebatado por un dragón anciano, Sintel emprende una búsqueda implacable.",
            posterUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=400&q=80",
            bannerUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=1200&q=80",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            durationMin = 15,
            category = "Fantasía",
            rating = "4.9",
            year = 2025,
            director = "Colin Levy",
            cast = "Halina Reijn, Thom Hoffman",
            videoQuality = "1080p Full HD",
            audioLanguages = listOf("Español Latino", "Inglés"),
            subtitleLanguages = listOf("Español", "Inglés")
        ),
        MovieItem(
            id = "m_bunny",
            title = "Big Buck Bunny",
            description = "Un conejo con un corazón gigante vive pacíficamente en el bosque hasta que tres bromistas ardillas deciden acosarlo sin piedad. El conejo elaborará una impresionante serie de ingeniosas trampas físicas en el bosque.",
            posterUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?auto=format&fit=crop&w=400&q=80",
            bannerUrl = "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=1200&q=80",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            durationMin = 10,
            category = "Animación",
            rating = "4.5",
            year = 2023,
            director = "Sacha Goedegebure",
            cast = "Personajes Animados",
            videoQuality = "1080p HD",
            audioLanguages = listOf("Efectos de Sonido"),
            subtitleLanguages = emptyList()
        ),
        MovieItem(
            id = "m_elephant",
            title = "Elephant's Dream",
            description = "La retorcida aventura de dos personajes obsesivos en un entorno surrealista lleno de cables y compuertas automáticas gigantes conducidos por una extraña máquina computarizada.",
            posterUrl = "https://images.unsplash.com/photo-1533928298208-27ff66555d8d?auto=format&fit=crop&w=400&q=80",
            bannerUrl = "https://images.unsplash.com/photo-1501534159995-50aede90b6a2?auto=format&fit=crop&w=1200&q=80",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            durationMin = 11,
            category = "Drama Psicológico",
            rating = "4.2",
            year = 2022,
            director = "Bassam Kurdali",
            cast = "Cas Jansen, Tygo Gernandt",
            videoQuality = "720p HD",
            audioLanguages = listOf("Inglés"),
            subtitleLanguages = listOf("Español")
        )
    )

    private val mockSeries = listOf(
        SeriesItem(
            id = "s_space_odyssey",
            title = "Cosmos: Diseños Espaciales",
            description = "Explora el origen de nuestra galaxia y los misterios más profundos de los planetas exteriores y nebulosas estelares en este viaje visual.",
            posterUrl = "https://images.unsplash.com/photo-1462331940025-496dfbfc7564?auto=format&fit=crop&w=400&q=80",
            bannerUrl = "https://images.unsplash.com/photo-1454789548928-9efd52dc4031?auto=format&fit=crop&w=1200&q=80",
            category = "Documental / Suspenso",
            rating = "4.9",
            year = 2026,
            seasonsCount = 1,
            creator = "Ann Druyan",
            cast = "Neil deGrasse Tyson"
        ),
        SeriesItem(
            id = "s_cine_creators",
            title = "Directores de Culto",
            description = "Un análisis profundo de los mejores directores independientes de cine digital y el impacto de las tecnologías 3D en la cinematografía.",
            posterUrl = "https://images.unsplash.com/photo-1485846234645-a62644f84728?auto=format&fit=crop&w=400&q=80",
            bannerUrl = "https://images.unsplash.com/photo-1542204172-e7052809a936?auto=format&fit=crop&w=1200&q=80",
            category = "Cultura Pop",
            rating = "4.6",
            year = 2025,
            seasonsCount = 2,
            creator = "Alfonso Cuarón",
            cast = "Guillermo del Toro, Alejandro Iñárritu"
        )
    )

    private val mockEpisodes = listOf(
        EpisodeItem(
            id = "ep_space_01",
            seriesId = "s_space_odyssey",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "El Origen de la Nebulosa Subaru",
            description = "Analizaremos el polvo interestelar que da origen a nuevos soles y sistemas con una mirada de telescopio ultra de largo alcance.",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
            durationMin = 8,
            posterUrl = "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0?auto=format&fit=crop&w=400&q=80"
        ),
        EpisodeItem(
            id = "ep_space_02",
            seriesId = "s_space_odyssey",
            seasonNumber = 1,
            episodeNumber = 2,
            title = "El Gran Viaje Intergaláctico",
            description = "Viajaremos por encima de las órbitas solares usando simulaciones físicas asistidas de física de partículas espaciales.",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            durationMin = 11,
            posterUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=400&q=80"
        ),
        EpisodeItem(
            id = "ep_cine_01",
            seriesId = "s_cine_creators",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "Teorías de Animación Vectorial",
            description = "El auge del modelado 3D interactivo y cómo influye en la narrativa visual del conejo gigante.",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            durationMin = 10,
            posterUrl = "https://images.unsplash.com/photo-1485846234645-a62644f84728?auto=format&fit=crop&w=400&q=80"
        ),
        EpisodeItem(
            id = "ep_cine_02",
            seriesId = "s_cine_creators",
            seasonNumber = 1,
            episodeNumber = 2,
            title = "CGI y la Integración Humana",
            description = "Efectos especiales aplicados a entornos apocalípticos. Entrevistas exclusivas con el creador Ian Hubert.",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            durationMin = 12,
            posterUrl = "https://images.unsplash.com/photo-1478760329108-5c3ed9d495a0?auto=format&fit=crop&w=400&q=80"
        ),
        EpisodeItem(
            id = "ep_cine_03",
            seriesId = "s_cine_creators",
            seasonNumber = 2,
            episodeNumber = 1,
            title = "El Renacimiento Digital de la Fantasía",
            description = "Temporada 2: Cómo las texturas y el modelado de dragones en mundos abiertos eleva las producciones a obras de arte.",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            durationMin = 15,
            posterUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?auto=format&fit=crop&w=400&q=80"
        )
    )
}
