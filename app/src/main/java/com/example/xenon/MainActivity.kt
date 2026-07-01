package com.example.xenon

import android.media.MediaMetadataRetriever
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import java.io.File
import com.example.xenon.ui.FullPlayerScreen

class MainActivity : ComponentActivity() {
    private val viewModel: AudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.loadTracks()

        setContent {
            MaterialTheme {
                val currentTrack by viewModel.currentTrack.collectAsState()
                val isPlaying by viewModel.isPlaying.collectAsState()
                var activeTab by remember { mutableStateOf("home") }
                var showFullPlayer by remember { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
                    if (activeTab == "home") {
                        XenonHomeScreenContent(viewModel = viewModel)
                    }

                    if (currentTrack != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF121212))
                                .clickable { showFullPlayer = true }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PremiumAlbumArt(
                                        coverUrl = currentTrack!!.path,
                                        contentDescription = "Current Track Art",
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.fillMaxWidth(0.7f)) {
                                        Text(
                                            currentTrack!!.title,
                                            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            currentTrack!!.artist,
                                            color = Color.Gray, fontSize = 12.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.togglePlayPause() }) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Play/Pause", tint = Color.White
                                    )
                                }
                            }
                        }
                    }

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
                                    modifier = if (isActive) Modifier.size(44.dp).background(Color.White, RoundedCornerShape(22.dp))
                                    else Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = icon, contentDescription = label,
                                        tint = if (isActive) Color.Black else Color.Gray
                                    )
                                }
                            }
                        }
                    }

                    if (showFullPlayer) {
                        FullPlayerScreen(viewModel = viewModel, onClose = { showFullPlayer = false })
                    }
                }
            }
        }
    }
}

@Composable
fun XenonHomeScreenContent(viewModel: AudioViewModel) {
    val scannedSongs by viewModel.allTracks.collectAsState()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black).verticalScroll(scrollState).padding(bottom = 180.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidMetalText(text = "Xenon", style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold))
            Icon(imageVector = Icons.Filled.Notifications, contentDescription = "Notifications", tint = Color.White, modifier = Modifier.size(24.dp))
        }

        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(54.dp).clip(RoundedCornerShape(27.dp))
                .background(Color(0xFF121212)).padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.Gray)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Search songs, artists, albums...", color = Color.Gray, fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Device Track List", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp)
        )

        LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(scannedSongs) { track ->
                DeviceSongCard(track = track, onClick = { viewModel.playTrack(track) })
            }
        }
    }
}

@Composable
fun DeviceSongCard(track: AudioTrack, onClick: () -> Unit) {
    Column(modifier = Modifier.width(140.dp).clickable { onClick() }) {
        PremiumAlbumArt(
            coverUrl = track.path, contentDescription = track.title,
            modifier = Modifier.size(140.dp).clip(RoundedCornerShape(16.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(text = track.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PremiumAlbumArt(coverUrl: String, contentDescription: String, modifier: Modifier = Modifier) {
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
                null
            }
        } else null
    }

    if (localBitmap != null) {
        Image(bitmap = localBitmap.asImageBitmap(), contentDescription = contentDescription, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        SubcomposeAsyncImage(model = coverUrl, contentDescription = contentDescription, modifier = modifier, contentScale = ContentScale.Crop) {
            val state = painter.state
            if (state is AsyncImagePainter.State.Loading || state is AsyncImagePainter.State.Error) {
                Box(
                    modifier = Modifier.fillMaxSize().background(brush = Brush.verticalGradient(colors = listOf(Color(0xFF2C3E50), Color(0xFF000000)))),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White.copy(alpha = 0.5f), strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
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
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "MetallicGradientOffset"
    )

    val metallicBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF8B5CF6), Color(0xFF4CD7F6), Color(0xFFFFFFFF), Color(0xFF8B5CF6)),
        start = Offset(offset, 0f), end = Offset(offset + 300f, 300f), tileMode = TileMode.Repeated
    )

    Text(text = text, style = style.copy(brush = metallicBrush))
}