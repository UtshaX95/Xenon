package com.example.xenon

import android.media.MediaMetadataRetriever
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import java.io.File

// ✅ FIX 1: Removed duplicate data class Song — now using AudioTrack from AudioTrack.kt
// ✅ FIX 2: Removed duplicate object AudioScanner — now using AudioScanner from AudioScanner.kt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var activeTab by remember { mutableStateOf("home") }
                var isPlaying by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    if (activeTab == "home") {
                        XenonHomeScreenContent()
                    }

                    // Mini Player
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF121212))
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // ✅ FIX 3: Removed backslashes \_  →  _ in URL
                                PremiumAlbumArt(
                                    coverUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuARpMwcuQEtVIMsNvtuPnRpmMxJnLYlYQ07mw2CKhaMw0aJQhDBDfuqV5xsi5rMKjhu37nsIroH71s8TIbPDguj1-nLqrGGYSw4O4TVV-bsxVNaDH1cLJYGJSQ-3dA2vC-8oSS_RBbb5FbpWRWTD9xW1Qo1iOscwkExS0OjoszNd4aWYKYJ48HadFAe_AbyJfacZDzAbn8xys3y9WAjPucfqzVCo3ehmZzj2G8haTMnj5uQ_XcgPb3epzCbOlCXLedixiu09S2fwCVA",
                                    contentDescription = "Current Track Art",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        "505",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text("Arctic Monkeys", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            IconButton(onClick = { isPlaying = !isPlaying }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Bottom Nav
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .width(310.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color(0xFF1E232D))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Triple("home", Icons.Filled.Home, "Home"),
                                Triple("search", Icons.Filled.Search, "Search"),
                                Triple("favorites", Icons.Filled.Favorite, "Favorites"),
                                Triple("profile", Icons.Filled.Person, "Profile")
                            ).forEach { (tab, icon, label) ->
                                val isActive = activeTab == tab
                                IconButton(
                                    onClick = { activeTab = tab },
                                    modifier = if (isActive) Modifier
                                        .size(44.dp)
                                        .background(Color.White, RoundedCornerShape(22.dp))
                                    else Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isActive) Color.Black else Color.Gray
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

@Composable
fun XenonHomeScreenContent() {
    val context = LocalContext.current
    // ✅ FIX: scanAudioFiles now returns List<AudioTrack> — updated all references
    val scannedSongs = remember { AudioScanner.scanAudioFiles(context) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(scrollState)
            .padding(bottom = 180.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidMetalText(
                text = "Xenon",
                style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold)
            )
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(Color(0xFF121212))
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.Gray)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "Search songs, artists, albums...",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Device Track List",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            // ✅ FIX 4: padding(horizontal, bottom) is invalid — split into start/end/bottom
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ✅ FIX: song is now AudioTrack type
            items(scannedSongs) { track ->
                DeviceSongCard(track = track)
            }
        }
    }
}

// ✅ FIX: Changed Song → AudioTrack, coverUrl → track.path, title → track.title, artist → track.artist
@Composable
fun DeviceSongCard(track: AudioTrack) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clickable { /* Audio playback trigger */ }
    ) {
        PremiumAlbumArt(
            coverUrl = track.path,
            contentDescription = track.title,
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Text(
            text = track.artist,
            color = Color.Gray,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
fun PremiumAlbumArt(
    coverUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val localBitmap = remember(coverUrl) {
        if (coverUrl.isNotEmpty() && !coverUrl.startsWith("http") && File(coverUrl).exists()) {
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(coverUrl)
                val artBytes = retriever.embeddedPicture
                retriever.release()
                if (artBytes != null) {
                    android.graphics.BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                } else null
            } catch (_: Exception) {
                // ✅ FIX 5: Changed catch (e: Exception) → catch (_: Exception)
                // because 'e' was never used — underscore suppresses the warning
                null
            }
        } else null
    }

    if (localBitmap != null) {
        Image(
            bitmap = localBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        SubcomposeAsyncImage(
            model = coverUrl,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        ) {
            val state = painter.state
            if (state is AsyncImagePainter.State.Loading || state is AsyncImagePainter.State.Error) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF2C3E50), Color(0xFF000000))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White.copy(alpha = 0.5f),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                SubcomposeAsyncImageContent()
            }
        }
    }
}

@Composable
fun LiquidMetalText(text: String, style: TextStyle) {
    val infiniteTransition = rememberInfiniteTransition(label = "LiquidMetal")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "MetallicGradientOffset"
    )

    val metallicBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF8B5CF6),
            Color(0xFF4CD7F6),
            Color(0xFFFFFFFF),
            Color(0xFF8B5CF6)
        ),
        start = Offset(offset, 0f),
        end = Offset(offset + 300f, 300f),
        tileMode = TileMode.Repeated
    )

    Text(text = text, style = style.copy(brush = metallicBrush))
}