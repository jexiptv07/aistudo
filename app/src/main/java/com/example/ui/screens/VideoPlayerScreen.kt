package com.example.ui.screens

import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.ui.theme.NetflixRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    title: String,
    streamUrl: String,
    onBack: (Long) -> Unit // returns total watched seconds before returning
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Primary Playback Engine State Management
    var isPlaying by remember { mutableStateOf(true) }
    var currentProgressSeconds by remember { mutableLongStateOf(0L) }
    var totalDurationSeconds by remember { mutableLongStateOf(1L) }
    var isBuffering by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var retryCount by remember { mutableIntStateOf(0) }

    // Subtitle & Multi-Audio States
    var selectedQuality by remember { mutableStateOf("1080p") }
    var selectedAudio by remember { mutableStateOf("Español Latino") }
    var selectedSubtitle by remember { mutableStateOf("Apagado") }

    // Dialog Sheets
    var showQualityDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }

    // ExoPlayer Instance
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    // Load active stream
    LaunchedEffect(streamUrl) {
        hasError = false
        isBuffering = true
        val mediaItem = MediaItem.Builder()
            .setUri(streamUrl)
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.play()
    }

    // Monitoring State & Timeline Progress looping
    LaunchedEffect(exoPlayer) {
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    totalDurationSeconds = (exoPlayer.duration / 1000).coerceAtLeast(1)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasError = true
                coroutineScope.launch {
                    retryCount++
                    delay(3000) // Delay to auto-recover/retry
                    if (retryCount <= 5) {
                        hasError = false
                        isBuffering = true
                        exoPlayer.prepare()
                        exoPlayer.play()
                    } else {
                        Toast.makeText(context, "Fallo en reproducción. Reintenta más tarde.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })

        while (true) {
            delay(1000)
            currentProgressSeconds = (exoPlayer.currentPosition / 1000).coerceAtLeast(0)
            isPlaying = exoPlayer.isPlaying
        }
    }

    // Hide controls automatically after inactivity
    LaunchedEffect(showControls) {
        if (showControls) {
            delay(5000)
            showControls = false
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Screen Layout container
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { showControls = !showControls }
    ) {
        // Video Surface Render
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false // We render our own beautiful cinematic design controls
                    this.setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering State Ring
        if (isBuffering && !hasError) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NetflixRed, modifier = Modifier.size(54.dp))
            }
        }

        // Auto Repair / Reintentando View on stream break
        if (hasError) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = NetflixRed, modifier = Modifier.size(42.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Conexión Inestable.\nReintentando transmisión... (Intento $retryCount/5)",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // --- CUSTOM MODERN CONTROL WIDGET OVERLAYS ---
        AnimatedVisibility(
            visible = showControls && !hasError,
            enter = fadeIn() + slideInVertically(initialOffsetY = { 80 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { 80 })
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                // Return Navigation Header Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .align(Alignment.TopStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onBack(currentProgressSeconds) },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                            .size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = NetflixRed,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text(
                                    text = "EN VIVO",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "ExoPlayer Engine",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Center Navigation D-pad selection keys (Play, Pause, Skips)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rewind 10s
                    IconButton(
                        onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10000).coerceAtLeast(0L)) },
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "Retroceder 10 Segundos",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Main Action (Toggle Play/Pause)
                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                            isPlaying = !isPlaying
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .background(NetflixRed, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play o Pausa",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    // Fast Forward 10s
                    IconButton(
                        onClick = { exoPlayer.seekTo((exoPlayer.currentPosition + 10000).coerceAtMost(exoPlayer.duration)) },
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "Adelantar 10 Segundos",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Bottom Panel showing Timeline slider, timeline trackers, Quality, Multi-Audios, Subtitles
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Progress numerical counters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatSeconds(currentProgressSeconds),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = formatSeconds(totalDurationSeconds),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Progress slider line
                    Slider(
                        value = currentProgressSeconds.toFloat(),
                        onValueChange = {
                            currentProgressSeconds = it.toLong()
                            exoPlayer.seekTo(it.toLong() * 1000)
                        },
                        valueRange = 0f..totalDurationSeconds.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = NetflixRed,
                            activeTrackColor = NetflixRed,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Toolbar options: Subtitle, Audios, Qualities
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Subtitles config
                            Button(
                                onClick = { showSubtitleDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Subtitles, contentDescription = "", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Subtítulos: $selectedSubtitle", fontSize = 11.sp, color = Color.White)
                            }

                            // Audios config
                            Button(
                                onClick = { showAudioDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Audiotrack, contentDescription = "", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Audio: $selectedAudio", fontSize = 11.sp, color = Color.White)
                            }
                        }

                        // Qualities selection
                        Button(
                            onClick = { showQualityDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NetflixRed.copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, NetflixRed),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Calidad: $selectedQuality", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // --- DIALOG DIALOGS: SUBTITLE, DUAL AUDIO AND QUALITY SELECTIONS ---

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSubtitleDialog = false }) { Text("Cerrar") }
            },
            title = { Text("Subtítulos e Idioma de Texto") },
            text = {
                val subsOptions = listOf("Apagado", "Español", "Inglés", "Francés")
                Column {
                    subsOptions.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSubtitle = sub
                                    showSubtitleDialog = false
                                    val langCode = when (sub) {
                                        "Español" -> "es"
                                        "Inglés" -> "en"
                                        "Francés" -> "fr"
                                        else -> null
                                    }
                                    if (langCode != null) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setPreferredTextLanguage(langCode)
                                            .build()
                                    } else {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, true)
                                            .build()
                                    }
                                    Toast.makeText(context, "Subtítulo cambiado a: $sub", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedSubtitle == sub, onClick = null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = sub, color = Color.White)
                        }
                    }
                }
            }
        )
    }

    if (showAudioDialog) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAudioDialog = false }) { Text("Cerrar") }
            },
            title = { Text("Pista de Audio Dual / Múltiple") },
            text = {
                val audioOptions = listOf("Español Latino", "Inglés (Original)", "Portugués")
                Column {
                    audioOptions.forEach { aud ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAudio = aud
                                    showAudioDialog = false
                                    val langCode = when (aud) {
                                        "Español Latino" -> "spa"
                                        "Inglés (Original)" -> "eng"
                                        "Portugués" -> "por"
                                        else -> "spa"
                                    }
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setPreferredAudioLanguage(langCode)
                                        .build()
                                    Toast.makeText(context, "Canal de Audio cambiado a: $aud", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedAudio == aud, onClick = null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = aud, color = Color.White)
                        }
                    }
                }
            }
        )
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Cerrar") }
            },
            title = { Text("Selección de Calidad de Stream") },
            text = {
                val qualities = listOf("Auto", "4K Ultra HD", "1080p Full HD", "720p HD", "SD (Ahorro Datos)")
                Column {
                    qualities.forEach { qual ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedQuality = qual
                                    showQualityDialog = false
                                    Toast.makeText(context, "Cargando Stream en calidad: $qual", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedQuality == qual, onClick = null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = qual, color = Color.White)
                        }
                    }
                }
            }
        )
    }
}

// Utility mapper to parse long milliseconds/seconds to readable clocks
private fun formatSeconds(totalSeconds: Long): String {
    val hh = totalSeconds / 3600
    val mm = (totalSeconds % 3600) / 60
    val ss = totalSeconds % 60
    return if (hh > 0) {
        String.format("%02d:%02d:%02d", hh, mm, ss)
    } else {
        String.format("%02d:%02d", mm, ss)
    }
}
