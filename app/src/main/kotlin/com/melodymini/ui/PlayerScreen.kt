package com.melodymini.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.melodymini.data.PlayMode
import com.melodymini.player.PlayerUiState

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCyclePlayMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val artSize = (minOf(config.screenWidthDp, config.screenHeightDp) * 0.6f).dp

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))

        // Song name
        Text(
            text = state.currentSong?.name ?: "Melody",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(8.dp))

        // Album art
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (state.albumArtUrl != null) {
                AsyncImage(
                    model = state.albumArtUrl,
                    contentDescription = "Album Art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(artSize).clip(RoundedCornerShape(16.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(artSize),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.3f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("♪", fontSize = 60.sp, color = Color.White.copy(alpha = 0.3f))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Current lyric
        Text(
            text = state.currentLyric,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).heightIn(min = 44.dp),
        )

        Spacer(Modifier.height(8.dp))

        // Progress bar
        val duration = state.durationMs.coerceAtLeast(1)
        var sliderPos by remember { mutableFloatStateOf(0f) }
        var isDragging by remember { mutableStateOf(false) }
        val displayPos = if (isDragging) sliderPos else state.positionMs.toFloat()

        Slider(
            value = displayPos,
            onValueChange = { sliderPos = it; isDragging = true },
            onValueChangeFinished = {
                onSeek(sliderPos.toLong())
                isDragging = false
            },
            valueRange = 0f..duration.toFloat(),
            modifier = Modifier.fillMaxWidth().height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )

        // Time labels
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(state.positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Text(formatTime(state.durationMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }

        Spacer(Modifier.height(4.dp))

        // Controls row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play mode
            TextButton(
                onClick = onCyclePlayMode,
                modifier = Modifier.size(48.dp)
            ) {
                Text(
                    when (state.playMode) {
                        PlayMode.SEQUENTIAL -> "顺序"
                        PlayMode.LOOP_ONE -> "单曲"
                        PlayMode.RANDOM -> "随机"
                    },
                    color = Color.White,
                    fontSize = 11.sp
                )
            }

            // Previous
            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                Text("⏮", fontSize = 24.sp)
            }

            // Play/Pause
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = Color.White,
                    strokeWidth = 3.dp
                )
            } else {
                IconButton(onClick = onPlayPause, modifier = Modifier.size(56.dp)) {
                    Text(
                        if (state.isPlaying) "⏸" else "▶",
                        fontSize = 32.sp
                    )
                }
            }

            // Next
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Text("⏭", fontSize = 24.sp)
            }

            // Volume toggle area
            var showVolume by remember { mutableStateOf(false) }
            IconButton(
                onClick = { showVolume = !showVolume },
                modifier = Modifier.size(48.dp)
            ) {
                Text("🔊", fontSize = 20.sp)
            }
        }

        // Volume slider (collapsible)
        var showVolumeSlider by remember { mutableStateOf(false) }
        // Use a separate state to toggle
        val volBtnId = remember { mutableIntStateOf(0) }
        // Simple approach: show volume slider below controls
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🔈", fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
            Slider(
                value = state.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f).height(32.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White.copy(alpha = 0.8f),
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            Text("🔊", fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(Modifier.height(8.dp))
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
