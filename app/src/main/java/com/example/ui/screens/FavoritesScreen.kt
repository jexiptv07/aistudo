package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import com.example.ui.components.CinematicCard
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.StreamViewModel

@Composable
fun FavoritesScreen(
    streamViewModel: StreamViewModel,
    modifier: Modifier = Modifier
) {
    val favorites by streamViewModel.favorites.collectAsState()
    val channels by streamViewModel.liveChannels.collectAsState()
    val movies by streamViewModel.movies.collectAsState()
    val series by streamViewModel.series.collectAsState()

    // Map Room entities back to catalog objects
    val favoriteMovies = remember(favorites, movies) {
        val favIds = favorites.filter { it.itemType == "movie" }.map { it.itemId }
        movies.filter { it.id in favIds }
    }

    val favoriteSeries = remember(favorites, series) {
        val favIds = favorites.filter { it.itemType == "series" }.map { it.itemId }
        series.filter { it.id in favIds }
    }

    val favoriteChannels = remember(favorites, channels) {
        val favIds = favorites.filter { it.itemType == "channel" }.map { it.itemId }
        channels.filter { it.id in favIds }
    }

    val totalFavoritesCount = favoriteMovies.size + favoriteSeries.size + favoriteChannels.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 80.dp)
    ) {
        Text(
            text = "Mis Favoritos",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
        )
        Text(
            text = "Tienes $totalFavoritesCount contenidos guardados en tu perfil local.",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (totalFavoritesCount == 0) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color.Gray.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tu lista de favoritos está vacía.",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Presiona el icono de corazón en detalles para agregar títulos.",
                        color = Color.Gray.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(130.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // TV channels
                if (favoriteChannels.isNotEmpty()) {
                    items(favoriteChannels) { channel ->
                        CinematicCard(
                            title = channel.name,
                            imageUrl = channel.logoUrl,
                            quality = "LIVE TV",
                            onClick = { streamViewModel.selectTab("tv") }
                        )
                    }
                }

                // Movies
                if (favoriteMovies.isNotEmpty()) {
                    items(favoriteMovies) { movie ->
                        CinematicCard(
                            title = movie.title,
                            imageUrl = movie.posterUrl,
                            rating = movie.rating,
                            quality = movie.videoQuality,
                            onClick = { streamViewModel.selectMovie(movie) }
                        )
                    }
                }

                // Series
                if (favoriteSeries.isNotEmpty()) {
                    items(favoriteSeries) { show ->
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
