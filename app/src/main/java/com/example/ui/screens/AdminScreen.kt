package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.UserProfile
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StreamViewModel

@Composable
fun AdminScreen(
    authViewModel: AuthViewModel,
    streamViewModel: StreamViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userProfile by authViewModel.activeUserProfile.collectAsState()
    val availableProfiles by authViewModel.availableProfiles.collectAsState()

    val apiHost by streamViewModel.apiHost.collectAsState()
    val isDemoMode by streamViewModel.isDemoMode.collectAsState()

    var hostInput by remember { mutableStateOf(apiHost) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(top = 16.dp)
    ) {
        // --- A. USER CORNER DECK (PROFILE CARD) ---
        item {
            userProfile?.let { profile ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = profile.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = profile.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = profile.email,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Surface(
                                color = NetflixRed.copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NetflixRed),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Text(
                                    text = profile.userRole,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- B. BILLING & SUBSCRIPTION EXPIRATION STATUS ---
        item {
            userProfile?.let { profile ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Suscripción Premium",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(LiveGreen, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = profile.subscriptionStatus,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LiveGreen
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Expiry values
                        Text(
                            text = "Fecha de Vencimiento: ${profile.expirationDate}",
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Tu plan de visualización familiar VIP se renovará automáticamente.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        val progressRatio = 0.85f // static representation of remaining sub time
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            color = LiveGreen,
                            trackColor = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Días consumidos: 105", fontSize = 10.sp, color = TextSecondary)
                            Text("Quedan: 572 días", fontSize = 10.sp, color = LiveGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- C. DYNAMIC API COUPLER (REST API ENDPOINTS MANAGEMENT) ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Conector Servidor IPTV / REST API",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "Sincroniza y descarga automáticamente tus canales M3U o base de datos de películas mediante REST API.",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Modo Demostración / Caché local", fontSize = 13.sp, color = Color.White)
                            Text("Desactiva para llamar a tu dominio web REST", fontSize = 10.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = isDemoMode,
                            onCheckedChange = { streamViewModel.toggleDemoMode(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NetflixRed)
                        )
                    }

                    if (isDemoMode) {
                        Surface(
                            color = NetflixRed.copy(alpha = 0.08f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NetflixRed.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Row(modifier = Modifier.padding(10.dp)) {
                                Icon(Icons.Default.Speed, contentDescription = "", tint = NetflixRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Modo Demo Activo: Cargando biblioteca de video UHD integrada de alta velocidad y streams auto-curativos. ¡Ideal para pruebas instantáneas!",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("URL Servidor REST (Xtream/IPTV Panel)") },
                        leadingIcon = { Icon(Icons.Default.Dns, contentDescription = "", tint = NetflixRed) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NetflixRed,
                            focusedLabelColor = NetflixRed,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            if (hostInput.startsWith("http")) {
                                streamViewModel.setServerHost(hostInput)
                                Toast.makeText(context, "Servidor API guardado: $hostInput", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Escribe una URL válida que empiece con http:// o https://", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NetflixRed),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sincronizar y Conectar Servidor", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // --- D. PROFILE QUICK SWAPPER ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Cambiar de Cuenta / Perfil",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        availableProfiles.forEach { profile ->
                            val isCurrent = userProfile?.name == profile.name
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        authViewModel.switchProfile(profile)
                                        Toast.makeText(context, "Traspasado a: ${profile.name}", Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) NetflixRed else Color.Transparent)
                                        .padding(if (isCurrent) 2.dp else 0.dp)
                                ) {
                                    AsyncImage(
                                        model = profile.avatarUrl,
                                        contentDescription = "",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(
                                    text = profile.name,
                                    fontSize = 10.sp,
                                    color = if (isCurrent) NetflixRed else Color.White,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- E. LOGOUT TRIGGERS ---
        item {
            Button(
                onClick = { authViewModel.logout() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.ExitToApp, contentDescription = "", tint = NetflixRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar Sesión de este Dispositivo", color = NetflixRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}
