package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MovieItem
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StreamViewModel

class MainActivity : ComponentActivity() {

    // ViewModel instances
    private val authViewModel: AuthViewModel by viewModels()
    private val streamViewModel: StreamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge to edge immersive mode setup
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                // Monitor user active session profile
                val userProfile by authViewModel.activeUserProfile.collectAsState()

                if (userProfile == null) {
                    // Profile/Login gateway
                    LoginScreen(authViewModel = authViewModel)
                } else {
                    // Main layout controller
                    AppContentLayout(
                        authViewModel = authViewModel,
                        streamViewModel = streamViewModel,
                        onScreenOrientationChange = { isLandscape ->
                            // Dynamically rotate orientation on mobile devices during fullscreen playbacks
                            requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppContentLayout(
    authViewModel: AuthViewModel,
    streamViewModel: StreamViewModel,
    onScreenOrientationChange: (Boolean) -> Unit
) {
    val activeTab by streamViewModel.selectedTab.collectAsState()
    val username = authViewModel.activeUserProfile.collectAsState().value?.name ?: "Usuario"

    // Multi-player State tracker
    var activePlayerItem by remember { mutableStateOf<PlayerMetadata?>(null) }

    if (activePlayerItem != null) {
        // --- IMMERSIVE EXOPLAYER OVERLAY ---
        // Side benefit: Forces device landscape orientation during media view
        DisposableEffect(Unit) {
            onScreenOrientationChange(true)
            onDispose {
                onScreenOrientationChange(false)
            }
        }

        val media = activePlayerItem!!
        VideoPlayerScreen(
            title = media.title,
            streamUrl = media.url,
            onBack = { progressSeconds ->
                // Calculate progress percentages out of total estimated mins, and save in DB
                val totalEstSeconds = (media.durationMin * 60L).coerceAtLeast(1L)
                streamViewModel.savePlaybackProgress(
                    id = media.id,
                    type = media.type,
                    title = media.title,
                    subtitle = media.subtitle,
                    posterUrl = media.posterUrl,
                    progressSec = progressSeconds.coerceAtMost(totalEstSeconds),
                    durationSec = totalEstSeconds
                )
                activePlayerItem = null // exit player
            }
        )
    } else {
        // --- NORMAL APP LOBBY GRAPHICAL FRAME (COMPACT VS EXPANDED) ---
        val config = LocalConfiguration.current
        val isTabletOrTv = config.screenWidthDp >= 640

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            containerColor = ObsidianBlack,
            bottomBar = {
                if (!isTabletOrTv) {
                    // Render interactive horizontal Bottom bar for standard compact Mobile cellular layout sizers
                    BottomNavigationBarWidget(
                        activeTab = activeTab,
                        onTabClick = { streamViewModel.selectTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        // Handle notch padding on mobile screens appropriately
                        top = innerPadding.calculateTopPadding(),
                        bottom = if (isTabletOrTv) 0.dp else innerPadding.calculateBottomPadding()
                    )
            ) {
                if (isTabletOrTv) {
                    // Render Left Vertical Leanback Navigation Rail for TV remote directional dpad cursors
                    SideNavigationRailWidget(
                        activeTab = activeTab,
                        username = username,
                        onTabClick = { streamViewModel.selectTab(it) }
                    )
                }

                // Master Screen Router switcher
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (activeTab) {
                        "home" -> HomeScreen(
                            streamViewModel = streamViewModel,
                            onPlayMovie = { movie ->
                                activePlayerItem = PlayerMetadata(
                                    id = movie.id,
                                    title = movie.title,
                                    subtitle = movie.director,
                                    url = movie.videoUrl,
                                    posterUrl = movie.posterUrl,
                                    durationMin = movie.durationMin,
                                    type = "movie"
                                )
                            },
                            onPlayEpisode = { seriesId, season, epNumber, streamUrl ->
                                activePlayerItem = PlayerMetadata(
                                    id = seriesId,
                                    title = "S${season}:E${epNumber}",
                                    subtitle = "Episodio $epNumber - Serie de TV",
                                    url = streamUrl,
                                    posterUrl = "https://images.unsplash.com/photo-1454789548928-9efd52dc4031?auto=format&fit=crop&w=400&q=80",
                                    durationMin = 15,
                                    type = "series"
                                )
                            }
                        )
                        "tv" -> LiveTvScreen(
                            streamViewModel = streamViewModel,
                            onPlayChannelFull = { channel ->
                                activePlayerItem = PlayerMetadata(
                                    id = channel.id,
                                    title = channel.name,
                                    subtitle = channel.epgCurrent,
                                    url = channel.streamUrl,
                                    posterUrl = channel.logoUrl,
                                    durationMin = 240, // standard TV block representation
                                    type = "channel"
                                )
                            }
                        )
                        "movies" -> MoviesScreen(streamViewModel = streamViewModel)
                        "series" -> SeriesScreen(streamViewModel = streamViewModel)
                        "favorites" -> FavoritesScreen(streamViewModel = streamViewModel)
                        "admin" -> AdminScreen(
                            authViewModel = authViewModel,
                            streamViewModel = streamViewModel
                        )
                    }
                }
            }
        }
    }
}

// Bottom bar navigation items
private val navigationItems = listOf(
    NavTab("home", "Inicio", Icons.Default.Home),
    NavTab("tv", "TV Vivo", Icons.Default.LiveTv),
    NavTab("movies", "Películas", Icons.Default.Movie),
    NavTab("series", "Series", Icons.Default.Tv),
    NavTab("favorites", "Favoritos", Icons.Default.Favorite),
    NavTab("admin", "Ajustes", Icons.Default.Settings)
)

@Composable
fun BottomNavigationBarWidget(
    activeTab: String,
    onTabClick: (String) -> Unit
) {
    NavigationBar(
        containerColor = Color.Black.copy(alpha = 0.95f),
        contentColor = Color.White
    ) {
        navigationItems.forEach { item ->
            val isSelected = activeTab == item.id
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabClick(item.id) },
                icon = { Icon(item.icon, contentDescription = item.label, tint = if (isSelected) NetflixRed else Color.White) },
                label = { Text(item.label, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.White.copy(alpha = 0.08f)
                )
            )
        }
    }
}

@Composable
fun SideNavigationRailWidget(
    activeTab: String,
    username: String,
    onTabClick: (String) -> Unit
) {
    NavigationRail(
        containerColor = Color.Black.copy(alpha = 0.95f),
        modifier = Modifier
            .fillMaxHeight()
            .width(100.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Small Brand Header
        Text(
            text = "SPlay",
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = NetflixRed,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        navigationItems.forEach { item ->
            val isSelected = activeTab == item.id
            NavigationRailItem(
                selected = isSelected,
                onClick = { onTabClick(item.id) },
                icon = { Icon(item.icon, contentDescription = item.label, tint = if (isSelected) NetflixRed else Color.White) },
                label = { Text(item.label, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationRailItemDefaults.colors(
                    indicatorColor = Color.White.copy(alpha = 0.08f)
                )
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Account tag under rail
        Text(
            text = username.take(6) + "..",
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

data class NavTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

data class PlayerMetadata(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val posterUrl: String,
    val durationMin: Int,
    val type: String
)
