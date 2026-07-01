package com.example.xenon.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.max
import com.example.xenon.AudioViewModel
import com.example.xenon.AudioTrack
import com.example.xenon.ui.theme.*

data class EqualizerSettings(
    val band60Hz: Float = 0f,
    val band230Hz: Float = 0f,
    val band910Hz: Float = 0f,
    val band4kHz: Float = 0f,
    val band14kHz: Float = 0f,
    val presetName: String = "Flat"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerScreen(viewModel: AudioViewModel, onClose: () -> Unit) {
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val allTracks by viewModel.allTracks.collectAsState(initial = emptyList())

    var progress by remember { mutableStateOf(0f) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderValueWhileDragging by remember { mutableStateOf(0f) }

    var playMode by remember { mutableStateOf("shuffle") }
    var isMuted by remember { mutableStateOf(false) }
    var volume by remember { mutableStateOf(0.8f) }

    var isMenuExpanded by remember { mutableStateOf(false) }
    var isQueueSheetVisible by remember { mutableStateOf(false) }
    var isEqualizerDialogVisible by remember { mutableStateOf(false) }

    var eqSettings by remember { mutableStateOf(EqualizerSettings()) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }

    // Extracts raw image bytes directly from the file, bypassing MediaStore failures
    var albumArtBitmap by remember(currentTrack?.path) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(currentTrack?.path) {
        currentTrack?.path?.let { path ->
            withContext(Dispatchers.IO) {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(path)
                    val data = retriever.embeddedPicture
                    if (data != null) {
                        albumArtBitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
                    } else {
                        albumArtBitmap = null
                    }
                    retriever.release()
                } catch (e: Exception) {
                    albumArtBitmap = null
                }
            }
        }
    }

    // Emulator for slider progress (replace 180f with track.duration if available in your model)
    LaunchedEffect(isPlaying, currentTrack) {
        if (isPlaying) {
            while (true) {
                delay(100)
                if (!isDraggingSlider) {
                    val duration = 180f
                    progress += 0.1f * playbackSpeed
                    if (progress >= duration) {
                        progress = 0f
                        if (playMode != "repeat") {
                            viewModel.nextTrack()
                        }
                    }
                }
            }
        }
    }

    fun formatTime(seconds: Float): String {
        val m = (seconds / 60).toInt()
        val s = (seconds % 60).toInt()
        return String.format("%d:%02d", m, s)
    }

    val codecExt = currentTrack?.path?.substringAfterLast('.')?.uppercase() ?: "MP3"
    val codecBadge = when (codecExt) {
        "FLAC", "ALAC", "WAV", "DSD" -> "XENON HI-RES"
        "MP3", "AAC", "OGG", "M4A" -> "XENON LOSSY"
        else -> "XENON AUDIO"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF131313))
            .systemBarsPadding() // <-- This stops the volume slider from getting cut off
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.LightGray)
                }

                Text("NOW PLAYING", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)

                Box {
                    IconButton(onClick = { isMenuExpanded = !isMenuExpanded }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = Color.LightGray)
                    }
                    DropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        modifier = Modifier.background(Color(0xFF1F1F1F))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play Queue", color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.List, contentDescription = null, tint = BrandPurple) },
                            onClick = { isMenuExpanded = false; isQueueSheetVisible = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Equalizer", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null, tint = BrandPurple) },
                            onClick = { isMenuExpanded = false; isEqualizerDialogVisible = true }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.Black)
                    .border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(32.dp))
            ) {
                if (albumArtBitmap != null) {
                    Image(
                        bitmap = albumArtBitmap!!.asImageBitmap(),
                        contentDescription = "Album Cover",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(SurfaceHover))
                }

                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.3f)))))

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(50.dp))
                        .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(10.dp)) {
                        Box(modifier = Modifier.width(1.5.dp).height(6.dp).background(BrandPurple, CircleShape))
                        Box(modifier = Modifier.width(1.5.dp).height(10.dp).background(BrandPurple, CircleShape))
                        Box(modifier = Modifier.width(1.5.dp).height(4.dp).background(BrandPurple, CircleShape))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$codecBadge • $codecExt", color = BrandPurple, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Spacer(modifier = Modifier.weight(0.15f))

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = currentTrack?.title ?: "No Track",
                    color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${currentTrack?.artist ?: "Unknown"} • ${currentTrack?.album ?: "Unknown"}",
                    color = Color(0xFFCBC3D7).copy(alpha = 0.7f), fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.weight(0.15f))

            Box(modifier = Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "Lyrics sync unavailable for local files.",
                    color = Color.Gray, fontSize = 13.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(0.1f))

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val displayTime = if (isDraggingSlider) sliderValueWhileDragging else progress
                    Text(formatTime(displayTime), color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    val remainingTime = max(0f, 180f - displayTime)
                    Text("-${formatTime(remainingTime)}", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                    value = if (isDraggingSlider) sliderValueWhileDragging else progress,
                    onValueChange = { isDraggingSlider = true; sliderValueWhileDragging = it },
                    onValueChangeFinished = { isDraggingSlider = false; progress = sliderValueWhileDragging },
                    valueRange = 0f..180f,
                    colors = SliderDefaults.colors(thumbColor = BrandPurple, activeTrackColor = BrandPurple, inactiveTrackColor = Color(0xFF2A2A2A)),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.weight(0.15f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { playMode = if (playMode == "shuffle") "repeat" else "shuffle" }) {
                    Icon(
                        imageVector = if (playMode == "shuffle") Icons.Default.Shuffle else Icons.Default.Refresh,
                        contentDescription = "Toggle Mode",
                        tint = if (playMode == "repeat") BrandPurple else Color.Gray
                    )
                }

                IconButton(onClick = { /* Implement prev track */ }) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Skip Back", tint = Color.White, modifier = Modifier.size(28.dp))
                }

                // FIXED: Play/Pause Toggle Logic
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(BrandPurple).clickable { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = { viewModel.nextTrack() }) {
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Skip Next", tint = Color.White, modifier = Modifier.size(28.dp))
                }

                IconButton(onClick = { isEqualizerDialogVisible = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "Equalizer", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))

            Row(modifier = Modifier.fillMaxWidth(0.7f).padding(bottom = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isMuted = !isMuted }) {
                    Icon(if (isMuted) Icons.Default.Close else Icons.Default.Check, contentDescription = "Volume", tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
                Slider(
                    value = if (isMuted) 0f else volume,
                    onValueChange = { volume = it; isMuted = false },
                    colors = SliderDefaults.colors(thumbColor = Color.Gray, activeTrackColor = Color.Gray, inactiveTrackColor = Color(0xFF2A2A2A)),
                    modifier = Modifier.weight(1f)
                )
            }

            // MODAL OVERLAYS
            if (isQueueSheetVisible) {
                PlayQueueBottomSheet(
                    currentTrack = currentTrack,
                    playlist = allTracks,
                    onTrackSelected = { /* Implement track selection */ isQueueSheetVisible = false },
                    onDismiss = { isQueueSheetVisible = false }
                )
            }

            if (isEqualizerDialogVisible) {
                EqualizerModalDialog(
                    settings = eqSettings,
                    playbackSpeed = playbackSpeed,
                    onSettingsChanged = { eqSettings = it },
                    onSpeedChanged = { playbackSpeed = it },
                    onDismiss = { isEqualizerDialogVisible = false }
                )
            }
        }
    }
}

@Composable
fun EqualizerModalDialog(
    settings: EqualizerSettings,
    playbackSpeed: Float,
    onSettingsChanged: (EqualizerSettings) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1F1F)),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Xenon System Equalizer", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

                val bands = listOf("60Hz" to settings.band60Hz, "230Hz" to settings.band230Hz, "910Hz" to settings.band910Hz, "4kHz" to settings.band4kHz, "14kHz" to settings.band14kHz)
                Row(modifier = Modifier.fillMaxWidth().height(180.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    bands.forEachIndexed { index, (label, valDb) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight().weight(1f)) {
                            Text("${valDb.toInt()}dB", color = Color.Gray, fontSize = 10.sp)
                            Slider(
                                value = valDb,
                                onValueChange = { newVal ->
                                    val updated = when (index) {
                                        0 -> settings.copy(band60Hz = newVal)
                                        1 -> settings.copy(band230Hz = newVal)
                                        2 -> settings.copy(band910Hz = newVal)
                                        3 -> settings.copy(band4kHz = newVal)
                                        else -> settings.copy(band14kHz = newVal)
                                    }
                                    onSettingsChanged(updated)
                                },
                                valueRange = -12f..12f,
                                colors = SliderDefaults.colors(thumbColor = BrandPurple, activeTrackColor = BrandPurple, inactiveTrackColor = Color.Black),
                                modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                            )
                            Text(label, color = Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("TEMPO SPEED: ${String.format("%.2fx", playbackSpeed)}", color = Color.LightGray, fontSize = 11.sp, modifier = Modifier.align(Alignment.Start))
                Slider(
                    value = playbackSpeed, onValueChange = onSpeedChanged, valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(thumbColor = BrandPurple, activeTrackColor = BrandPurple), modifier = Modifier.fillMaxWidth()
                )

                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = BrandPurple), modifier = Modifier.padding(top = 16.dp)) {
                    Text("Apply Parameters", color = Color.Black)
                }
            }
        }
    }
}

@Composable
fun PlayQueueBottomSheet(
    currentTrack: AudioTrack?,
    playlist: List<AudioTrack>,
    onTrackSelected: (AudioTrack) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).clickable(onClick = onDismiss, indication = null, interactionSource = remember { MutableInteractionSource() }),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f).clickable(enabled = false, onClick = {})
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Box(modifier = Modifier.size(40.dp, 4.dp).background(Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(50.dp)).align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PLAY QUEUE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Close", color = BrandPurple, modifier = Modifier.clickable { onDismiss() }, fontSize = 14.sp)
                }

                Text("NOW PLAYING", color = BrandPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(16.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceHover), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BrandPurple)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentTrack?.title ?: "No Track", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(currentTrack?.artist ?: "Unknown", color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("UP NEXT", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(playlist) { index, track ->
                        val ext = track.path.substringAfterLast('.').uppercase()
                        Row(modifier = Modifier.fillMaxWidth().clickable { onTrackSelected(track) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.width(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = Color.Gray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(modifier = Modifier.background(Color.DarkGray, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text(ext, color = Color.LightGray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}