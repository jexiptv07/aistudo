package com.example.ui.screens

import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.model.LiveChannel
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.StreamViewModel

@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun LiveTvScreen(
    streamViewModel: StreamViewModel,
    onPlayChannelFull: (LiveChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val channels by streamViewModel.liveChannels.collectAsState()
    val categories by streamViewModel.tvCategories.collectAsState()
    val selectedCategory by streamViewModel.tvCategory.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedChannel by remember { mutableStateOf<LiveChannel?>(null) }

    // Re-initialize active channel immediately to ensure content triggers
    LaunchedEffect(channels) {
        if (channels.isNotEmpty() && selectedChannel == null) {
            selectedChannel = channels.first()
        }
    }

    // Filter list according to search query and category
    val filteredChannels = channels.filter {
        (selectedCategory == "Todos" || it.category == selectedCategory) &&
        (searchQuery.isEmpty() || it.name.contains(searchQuery, ignoreCase = true))
    }

    // Mini preview Player instance
    val miniPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    // Reload stream inside mini player whenever selected channel updates
    LaunchedEffect(selectedChannel) {
        selectedChannel?.let {
            miniPlayer.stop()
            val mediaItem = MediaItem.Builder()
                .setUri(it.streamUrl)
                .build()
            miniPlayer.setMediaItem(mediaItem)
            miniPlayer.prepare()
            miniPlayer.play()
        }
    }

    DisposableEffect(miniPlayer) {
        onDispose {
            miniPlayer.release()
        }
    }

    // Responsive split layout: Check if screen width is landscape (typical for TVs or rotated tablets)
    val config = LocalConfiguration.current
    val isTabletOrTv = config.screenWidthDp >= 640

    if (isTabletOrTv) {
        // --- TV LANDSCAPE SPLIT SCREEN STYLE ---
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = 80.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A. Categories Left Bar Panel
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(180.dp),
                color = Color.White.copy(alpha = 0.03f),
                shape = RoundedCornerShape(12.dp)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "Categorías",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = NetflixRed,
                            modifier = Modifier.padding(bottom = 8.dp, start = 8.dp)
                        )
                    }
                    items(categories) { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { streamViewModel.selectTvCategory(cat) },
                            color = if (isSelected) NetflixRed else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // B. Channels Grid Center View
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Inline TV Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar canal por nombre...", fontSize = 13.sp, color = Color.Gray) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NetflixRed) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NetflixRed,
                        cursorColor = NetflixRed,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )

                if (filteredChannels.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No se encontraron canales.", color = Color.Gray, fontSize = 14.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredChannels) { channel ->
                            val isSelected = selectedChannel?.id == channel.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .tvFocusHighlight { selectedChannel = channel },
                                color = if (isSelected) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                                shape = RoundedCornerShape(8.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, NetflixRed) else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    AsyncImage(
                                        model = channel.logoUrl,
                                        contentDescription = "",
                                        modifier = Modifier
                                            .size(54.dp, 30.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = channel.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // C. Right Pane: Mini Preview Player! (Leanback feel)
            selectedChannel?.let { channel ->
                val isFav by streamViewModel.isFavorite(channel.id, "channel").collectAsState(initial = false)

                Card(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            // Mini Video Player Screen Box
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            player = miniPlayer
                                            useController = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Click target to toggle fullscreen directly
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { onPlayChannelFull(channel) }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = channel.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "IPTV HD  •  ${channel.category}",
                                fontSize = 11.sp,
                                color = NetflixRed,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Technical Info Box with EPG readout
                            Surface(
                                color = Color.Black.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.LiveTv,
                                            contentDescription = null,
                                            tint = Color.Green,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Ahora: ${channel.epgCurrent}", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Siguiente: ${channel.epgNext}", fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        // Toolbar controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onPlayChannelFull(channel) },
                                colors = ButtonDefaults.buttonColors(containerColor = NetflixRed),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Default.Fullscreen, contentDescription = "", tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Completa", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = { streamViewModel.toggleFavorite(channel.id, "channel", !isFav) },
                                modifier = Modifier.background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "",
                                    tint = if (isFav) NetflixRed else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // --- MOBILE PORTRAIT ADAPTIVE GRID ---
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 80.dp)
        ) {
            // Horizontal categories row for mobile
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories.size) { index ->
                    val cat = categories[index]
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { streamViewModel.selectTvCategory(cat) },
                        label = { Text(cat, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NetflixRed,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Mobile Search
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canal...", fontSize = 12.sp, color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NetflixRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            // Dynamic list layout showing quick play and info buttons
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredChannels) { channel ->
                    val isFav by streamViewModel.isFavorite(channel.id, "channel").collectAsState(initial = false)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayChannelFull(channel) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = channel.logoUrl,
                                contentDescription = "",
                                modifier = Modifier
                                    .size(70.dp, 44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.05f)),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(channel.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(channel.category, color = NetflixRed, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                Text("EPG: ${channel.epgCurrent}", color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            Row {
                                IconButton(onClick = { onPlayChannelFull(channel) }) {
                                    Icon(Icons.Default.PlayCircleFilled, contentDescription = "", tint = NetflixRed)
                                }
                                IconButton(onClick = { streamViewModel.toggleFavorite(channel.id, "channel", !isFav) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "",
                                        tint = if (isFav) NetflixRed else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
