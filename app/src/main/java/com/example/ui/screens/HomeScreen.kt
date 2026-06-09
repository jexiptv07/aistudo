package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.database.HistoryEntity
import com.example.data.model.MovieItem
import com.example.data.model.SeriesItem
import com.example.ui.components.CinematicCard
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.GoldRating
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.StreamViewModel

@Composable
fun HomeScreen(
    streamViewModel: StreamViewModel,
    onPlayMovie: (MovieItem) -> Unit,
    onPlayEpisode: (String, Int, Int, String) -> Unit, // seriesId, season, episodeNum, streamUrl
    modifier: Modifier = Modifier
) {
    val banners by streamViewModel.banners.collectAsState()
    val liveChannels by streamViewModel.liveChannels.collectAsState()
    val movies by streamViewModel.movies.collectAsState()
    val series by streamViewModel.series.collectAsState()
    val history by streamViewModel.playbackHistory.collectAsState()

    // Dialog state controllers for details
    val selectedMovie by streamViewModel.selectedMovie.collectAsState()
    val selectedSeries by streamViewModel.selectedSeries.collectAsState()

    // Auto-cycling current index for the Netflix Hero banner
    var bannerIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(banners) {
        if (banners.isNotEmpty()) {
            while (true) {
                delay(8000)
                bannerIndex = (bannerIndex + 1) % banners.size
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // --- 1. PREMIUM ROTATING HERO BANNER ---
        if (banners.isNotEmpty()) {
            val activeBanner = banners[bannerIndex % banners.size]
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    // Panoramic Background Image
                    AsyncImage(
                        model = activeBanner.imageUrl,
                        contentDescription = activeBanner.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Cinematic shadow overlays for readability
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.5f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.95f)
                                    )
                                )
                            )
                    )

                    // Description text items aligned at the bottom
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(24.dp)
                            .fillMaxWidth(0.9f)
                    ) {
                        Surface(
                            color = NetflixRed,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = "RECOMENDADO HOY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = activeBanner.title,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 36.sp
                        )

                        Text(
                            text = activeBanner.description,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Play Trigger Clickable
                            Button(
                                onClick = {
                                    if (activeBanner.type == "movie") {
                                        val match = movies.find { it.id == activeBanner.contentId }
                                        if (match != null) onPlayMovie(match)
                                    }
                                    // Handles launch easily
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NetflixRed),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.tvFocusHighlight {
                                    if (activeBanner.type == "movie") {
                                        val match = movies.find { it.id == activeBanner.contentId }
                                        if (match != null) onPlayMovie(match)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reproducir", color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            // Information detail popup
                            OutlinedButton(
                                onClick = {
                                    if (activeBanner.type == "movie") {
                                        val match = movies.find { it.id == activeBanner.contentId }
                                        streamViewModel.selectMovie(match)
                                    } else {
                                        val match = series.find { it.id == activeBanner.contentId }
                                        streamViewModel.selectSeries(match)
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, Color.White),
                                modifier = Modifier.tvFocusHighlight {
                                    if (activeBanner.type == "movie") {
                                        val match = movies.find { it.id == activeBanner.contentId }
                                        streamViewModel.selectMovie(match)
                                    } else {
                                        val match = series.find { it.id == activeBanner.contentId }
                                        streamViewModel.selectSeries(match)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Más Información", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // --- 2. CONTINUE WATCHING PROGRESS ROW (FAVORITES CACHE DB RUN) ---
        if (history.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Continuar Viendo",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(history) { historyItem ->
                            ContinueWatchingCard(
                                historyItem = historyItem,
                                onClick = {
                                    if (historyItem.itemType == "movie") {
                                        val match = movies.find { it.id == historyItem.itemId }
                                        if (match != null) onPlayMovie(match)
                                    } else {
                                        // Episodes played can fetch URL dynamically
                                        onPlayEpisode(
                                            historyItem.itemId, 1, 1,
                                            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
                                        )
                                    }
                                },
                                onDelete = { streamViewModel.removeHistoryItem(historyItem.itemId) }
                            )
                        }
                    }
                }
            }
        }

        // --- 3. LIVE IPTV QUICKROW ---
        if (liveChannels.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Televisión en Vivo",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(liveChannels) { channel ->
                            CinematicCard(
                                title = channel.name,
                                imageUrl = channel.logoUrl,
                                quality = "LIVE",
                                onClick = {
                                    // Switches view tab to LIVE TV page
                                    streamViewModel.selectTab("tv")
                                }
                            )
                        }
                    }
                }
            }
        }

        // --- 4. FEATURED MOVIES ROW ---
        if (movies.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Películas Destacadas",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            text = "Ver todo",
                            color = NetflixRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { streamViewModel.selectTab("movies") }
                                .padding(bottom = 12.dp)
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(movies) { movie ->
                            CinematicCard(
                                title = movie.title,
                                imageUrl = movie.posterUrl,
                                rating = movie.rating,
                                quality = movie.videoQuality,
                                onClick = { streamViewModel.selectMovie(movie) }
                            )
                        }
                    }
                }
            }
        }

        // --- 5. POPULAR RETURNING SERIES ROW ---
        if (series.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Series Populares",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            text = "Ver todo",
                            color = NetflixRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { streamViewModel.selectTab("series") }
                                .padding(bottom = 12.dp)
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(series) { show ->
                            CinematicCard(
                                title = show.title,
                                imageUrl = show.posterUrl,
                                rating = show.rating,
                                quality = "${show.seasonsCount} Temp",
                                onClick = { streamViewModel.selectSeries(show) }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- OVERLAY GATES: MOVIE DETAILS BOX POPUP ---
    if (selectedMovie != null) {
        val movie = selectedMovie!!
        val isFav by streamViewModel.isFavorite(movie.id, "movie").collectAsState(initial = false)

        AlertDialog(
            onDismissRequest = { streamViewModel.selectMovie(null) },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { streamViewModel.selectMovie(null) }) { Text("Cerrar", color = Color.White) }
            },
            modifier = Modifier.fillMaxWidth(0.95f),
            shape = RoundedCornerShape(12.dp),
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        // Poster image header inside dialog
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            AsyncImage(
                                model = movie.bannerUrl,
                                contentDescription = movie.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    item {
                        Text(text = movie.title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Icon(Icons.Default.Star, contentDescription = "", tint = GoldRating, modifier = Modifier.size(16.dp))
                            Text(text = movie.rating, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = "${movie.year}  |  ${movie.durationMin} min  |  ${movie.videoQuality}", color = TextSecondary, fontSize = 13.sp)
                        }
                    }

                    item {
                        Text(
                            text = movie.description,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    item {
                        Divider(color = Color.White.copy(alpha = 0.1f))
                        Text(text = "Director: ${movie.director}", color = TextSecondary, fontSize = 12.sp)
                        Text(text = "Elenco: ${movie.cast}", color = TextSecondary, fontSize = 12.sp)
                    }

                    item {
                        // Action triggers
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    streamViewModel.selectMovie(null)
                                    onPlayMovie(movie)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NetflixRed),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("REPRODUCIR", fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            // Favorite Toggle Button
                            IconButton(
                                onClick = { streamViewModel.toggleFavorite(movie.id, "movie", !isFav) },
                                modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favoritos",
                                    tint = if (isFav) NetflixRed else Color.White
                                )
                            }
                        }
                    }
                }
            }
        )
    }

    // --- OVERLAY GATES: SERIES DETAILS & EPISODE SYSTEM (SEASON DROPDOWN & WATCH REGISTER) ---
    if (selectedSeries != null) {
        val show = selectedSeries!!
        val isFav by streamViewModel.isFavorite(show.id, "series").collectAsState(initial = false)
        val episodes by streamViewModel.seriesEpisodes.collectAsState()

        var currentSelectedSeason by remember { mutableIntStateOf(1) }

        AlertDialog(
            onDismissRequest = { streamViewModel.selectSeries(null) },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { streamViewModel.selectSeries(null) }) { Text("Cerrar", color = Color.White) }
            },
            modifier = Modifier.fillMaxWidth(0.95f),
            shape = RoundedCornerShape(12.dp),
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            AsyncImage(
                                model = show.bannerUrl,
                                contentDescription = show.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text = show.title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.fillMaxWidth(0.8f))
                            IconButton(
                                onClick = { streamViewModel.toggleFavorite(show.id, "series", !isFav) },
                                modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favoritos",
                                    tint = if (isFav) NetflixRed else Color.White
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Icon(Icons.Default.Star, contentDescription = "", tint = GoldRating, modifier = Modifier.size(16.dp))
                            Text(text = show.rating, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = "Año ${show.year}  |  ${show.category}", color = TextSecondary, fontSize = 12.sp)
                        }
                        Text(text = show.description, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
                    }

                    // Season selector pills
                    item {
                        Divider(color = Color.White.copy(alpha = 0.1f))
                        Text(
                            text = "Temporadas",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (s in 1..show.seasonsCount) {
                                FilterChip(
                                    selected = currentSelectedSeason == s,
                                    onClick = { currentSelectedSeason = s },
                                    label = { Text("Temporada $s") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixRed,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.05f),
                                        labelColor = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                            }
                        }
                    }

                    // Episodes listed inside the season
                    val filteredEpisodes = episodes.filter { it.seasonNumber == currentSelectedSeason }
                    if (filteredEpisodes.isEmpty()) {
                        item {
                            Text(
                                "No hay episodios disponibles para esta temporada.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(filteredEpisodes) { episode ->
                            val isWatched by streamViewModel.isEpisodeWatched(show.id, episode.seasonNumber, episode.episodeNumber).collectAsState(initial = false)

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Episode picture thumb
                                    Box(
                                        modifier = Modifier
                                            .size(80.dp, 50.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Gray.copy(alpha = 0.2f))
                                    ) {
                                        if (episode.posterUrl.isNotEmpty()) {
                                            AsyncImage(
                                                model = episode.posterUrl,
                                                contentDescription = "",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                                .padding(4.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${episode.episodeNumber}. ${episode.title}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${episode.durationMin} min",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }

                                    // Episode "Check Box" to toggle watched state
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            onClick = {
                                                // Plays episode stream URL
                                                streamViewModel.selectSeries(null)
                                                onPlayEpisode(show.id, episode.seasonNumber, episode.episodeNumber, episode.videoUrl)
                                            }
                                        ) {
                                            Icon(Icons.Default.PlayCircle, contentDescription = "Play", tint = NetflixRed)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = isWatched,
                                                onCheckedChange = { checked ->
                                                    streamViewModel.toggleEpisodeWatched(show.id, episode.seasonNumber, episode.episodeNumber, checked)
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = NetflixRed)
                                            )
                                            Text("Visto", fontSize = 9.sp, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

// Continue watching card with visual metrics tracking progress percent
@Composable
private fun ContinueWatchingCard(
    historyItem: HistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(180.dp)
            .height(115.dp)
            .tvFocusHighlight(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = historyItem.posterUrl,
                contentDescription = historyItem.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Blur shadow bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Trash delete button to clean item
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .size(24.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = Color.White, modifier = Modifier.size(14.dp))
            }

            // Info and progress values bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = historyItem.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (historyItem.subtitle.isNotEmpty()) {
                    Text(
                        text = historyItem.subtitle,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Progress line
                val percent = if (historyItem.durationSeconds > 0) {
                    historyItem.progressSeconds.toFloat() / historyItem.durationSeconds.toFloat()
                } else 0f

                LinearProgressIndicator(
                    progress = { percent.coerceIn(0f, 1f) },
                    color = NetflixRed,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}
