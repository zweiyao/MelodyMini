package com.melodymini.player

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.palette.graphics.Palette
import com.melodymini.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.Request
import java.io.File

data class PlayerUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val lyrics: List<LyricLine> = emptyList(),
    val currentLyric: String = "欢迎使用 Melody",
    val albumArtUrl: String? = null,
    val paletteColors: List<Color> = listOf(Color(0xFF503C8C), Color(0xFF3C5078), Color(0xFF283C64)),
    val playMode: PlayMode = PlayMode.SEQUENTIAL,
    val volume: Float = 0.5f,
    val isLoading: Boolean = false,
    val showPlayer: Boolean = false,
    val error: String? = null
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state

    private var playlist: List<Song> = emptyList()
    private var currentIndex: Int = -1
    private var positionJob: Job? = null
    private var bilibiliAudioUrl: String? = null

    @OptIn(UnstableApi::class)
    val exoPlayer: ExoPlayer = ExoPlayer.Builder(application).build().apply {
        addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_ENDED -> {
                        viewModelScope.launch { playNext(auto = true) }
                    }
                    Player.STATE_READY -> {
                        _state.value = _state.value.copy(
                            durationMs = duration.coerceAtLeast(0),
                            isLoading = false,
                            isPlaying = isPlaying
                        )
                    }
                    Player.STATE_BUFFERING -> {
                        // keep current state
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                _state.value = _state.value.copy(isPlaying = playing)
                if (playing) startPositionUpdater() else stopPositionUpdater()
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("PlayerVM", "ExoPlayer error: ${error.message}")
                // If Bilibili direct play fails (403), download to temp file
                val audioUrl = bilibiliAudioUrl
                if (audioUrl != null) {
                    bilibiliAudioUrl = null
                    viewModelScope.launch { downloadBilibiliAudio(audioUrl) }
                } else {
                    // For NetEase, try fallback URL
                    val song = _state.value.currentSong
                    if (song != null && song.source == SearchSource.NETEASE && song.id > 0) {
                        val fallback = "https://music.163.com/song/media/outer/url?id=${song.id}.mp3"
                        exoPlayer.setMediaItem(MediaItem.fromUri(fallback))
                        exoPlayer.prepare()
                        exoPlayer.play()
                    } else {
                        _state.value = _state.value.copy(isLoading = false, error = "播放失败")
                    }
                }
            }
        })
    }

    fun setPlaylist(songs: List<Song>) {
        playlist = songs
    }

    fun playSongAt(index: Int) {
        if (index < 0 || index >= playlist.size) return
        val song = playlist[index]

        // If tapping same song that is already playing, just show player
        val current = _state.value.currentSong
        if (current != null && isSameSong(current, song) && exoPlayer.playbackState != Player.STATE_IDLE) {
            _state.value = _state.value.copy(showPlayer = true)
            return
        }

        currentIndex = index
        when (song.source) {
            SearchSource.NETEASE -> playNetEase(song)
            SearchSource.BILIBILI -> playBilibili(song)
        }
    }

    private fun isSameSong(a: Song, b: Song): Boolean {
        return if (a.source == SearchSource.NETEASE) a.id == b.id
        else a.bvid == b.bvid
    }

    // =========== NetEase ===========

    private fun playNetEase(song: Song) {
        _state.value = _state.value.copy(
            currentSong = song,
            showPlayer = true,
            isLoading = true,
            lyrics = emptyList(),
            currentLyric = "歌词加载中...",
            albumArtUrl = null,
            paletteColors = listOf(Color(0xFF503C8C), Color(0xFF3C5078), Color(0xFF283C64)),
            error = null
        )
        bilibiliAudioUrl = null
        viewModelScope.launch {
            // Launch parallel requests
            launch { fetchSongUrl(song.id) }
            launch { fetchLyrics(song.id) }
            launch { fetchAlbumArt(song.id) }
        }
    }

    private suspend fun fetchSongUrl(songId: Long) = withContext(Dispatchers.IO) {
        try {
            // Try third-party API first
            val request = Request.Builder()
                .url("https://musicbox-web-api.mu-jie.cc/wyy/mp3?rid=$songId")
                .build()
            val response = NetworkModule.genericClient.newCall(request).execute()
            val body = response.body?.string()?.trim() ?: ""
            response.close()

            val url = if (body.startsWith("http")) {
                body
            } else {
                // Try parsing as JSON
                try {
                    val obj = com.google.gson.JsonParser.parseString(body).asJsonObject
                    obj.get("url")?.asString?.takeIf { it.startsWith("http") }
                } catch (_: Exception) { null }
            }

            if (url != null) {
                withContext(Dispatchers.Main) {
                    exoPlayer.setMediaItem(MediaItem.fromUri(url))
                    exoPlayer.prepare()
                    exoPlayer.play()
                }
            } else {
                // Fallback to official link
                val fallback = "https://music.163.com/song/media/outer/url?id=$songId.mp3"
                withContext(Dispatchers.Main) {
                    exoPlayer.setMediaItem(MediaItem.fromUri(fallback))
                    exoPlayer.prepare()
                    exoPlayer.play()
                }
            }
        } catch (e: Exception) {
            Log.e("PlayerVM", "fetchSongUrl error: ${e.message}")
            val fallback = "https://music.163.com/song/media/outer/url?id=$songId.mp3"
            withContext(Dispatchers.Main) {
                exoPlayer.setMediaItem(MediaItem.fromUri(fallback))
                exoPlayer.prepare()
                exoPlayer.play()
            }
        }
    }

    private suspend fun fetchLyrics(songId: Long) {
        try {
            val resp = NetworkModule.netEaseApi.getLyric(id = songId)
            val text = resp.lrc?.lyric ?: ""
            val lines = LrcParser.parse(text)
            _state.value = _state.value.copy(
                lyrics = lines,
                currentLyric = if (lines.isEmpty()) "暂无歌词" else ""
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(currentLyric = "歌词加载失败")
        }
    }

    private suspend fun fetchAlbumArt(songId: Long) {
        try {
            val resp = NetworkModule.netEaseApi.getSongDetail(ids = "[$songId]")
            val picUrl = resp.songs?.firstOrNull()?.album?.picUrl
            if (picUrl != null) {
                val url = "$picUrl?param=800y800"
                _state.value = _state.value.copy(albumArtUrl = url)
                extractColors(url)
            }
        } catch (e: Exception) {
            Log.e("PlayerVM", "fetchAlbumArt error: ${e.message}")
        }
    }

    // =========== Bilibili ===========

    private fun playBilibili(song: Song) {
        _state.value = _state.value.copy(
            currentSong = song,
            showPlayer = true,
            isLoading = true,
            lyrics = emptyList(),
            currentLyric = "Bilibili视频 - 无歌词",
            albumArtUrl = song.picUrl.ifEmpty { null },
            paletteColors = listOf(Color(0xFF503C8C), Color(0xFF3C5078), Color(0xFF283C64)),
            error = null
        )
        viewModelScope.launch {
            // Extract colors from thumbnail if available
            if (song.picUrl.isNotEmpty()) {
                launch { extractColors(song.picUrl) }
            }
            fetchBilibiliAudio(song.bvid)
        }
    }

    private suspend fun fetchBilibiliAudio(bvid: String) {
        try {
            // Step 1: Get video info for cid
            val info = NetworkModule.bilibiliApi.getVideoInfo(bvid)
            if (info.code != 0 || info.data == null) {
                _state.value = _state.value.copy(isLoading = false, error = "获取视频信息失败")
                return
            }
            val cid = info.data.cid
            val pic = info.data.pic.let {
                if (it.startsWith("http")) it else "https:$it"
            }
            if (_state.value.albumArtUrl == null) {
                _state.value = _state.value.copy(albumArtUrl = pic)
                viewModelScope.launch { extractColors(pic) }
            }

            // Step 2: Get audio URL
            val playUrl = NetworkModule.bilibiliApi.getPlayUrl(bvid, cid)
            if (playUrl.code != 0 || playUrl.data == null) {
                _state.value = _state.value.copy(isLoading = false, error = "获取音频地址失败")
                return
            }

            // Find best audio stream from DASH
            var audioUrl: String? = null
            playUrl.data.dash?.audio?.let { streams ->
                audioUrl = streams.maxByOrNull { it.id }?.baseUrl
                    ?: streams.firstOrNull()?.baseUrl
            }
            // Fallback to durl
            if (audioUrl == null) {
                audioUrl = playUrl.data.durl?.firstOrNull()?.url
            }

            if (audioUrl == null) {
                _state.value = _state.value.copy(isLoading = false, error = "无法获取音频地址")
                return
            }

            // Try direct play first, store URL for fallback download
            bilibiliAudioUrl = audioUrl
            withContext(Dispatchers.Main) {
                exoPlayer.setMediaItem(MediaItem.fromUri(audioUrl!!))
                exoPlayer.prepare()
                exoPlayer.play()
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(isLoading = false, error = "加载失败: ${e.message}")
        }
    }

    private suspend fun downloadBilibiliAudio(url: String) = withContext(Dispatchers.IO) {
        try {
            _state.value = _state.value.copy(isLoading = true)
            val request = Request.Builder().url(url).build()
            val response = NetworkModule.bilibiliDownloadClient.newCall(request).execute()
            if (!response.isSuccessful) {
                _state.value = _state.value.copy(isLoading = false, error = "下载音频失败")
                response.close()
                return@withContext
            }
            val bytes = response.body?.bytes() ?: run {
                _state.value = _state.value.copy(isLoading = false, error = "音频数据为空")
                return@withContext
            }
            response.close()

            val tmpFile = File(getApplication<Application>().cacheDir, "bili_audio_${System.currentTimeMillis()}.m4a")
            tmpFile.writeBytes(bytes)

            withContext(Dispatchers.Main) {
                exoPlayer.setMediaItem(MediaItem.fromUri(tmpFile.toURI().toString()))
                exoPlayer.prepare()
                exoPlayer.play()
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(isLoading = false, error = "下载音频失败: ${e.message}")
        }
    }

    // =========== Color Extraction ===========

    private suspend fun extractColors(url: String) = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).build()
            val response = NetworkModule.genericClient.newCall(request).execute()
            val bytes = response.body?.bytes() ?: return@withContext
            response.close()
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext
            val scaled = Bitmap.createScaledBitmap(bitmap, 100, 100, true)
            val palette = Palette.from(scaled).generate()

            val colors = listOfNotNull(
                palette.vibrantSwatch?.rgb,
                palette.mutedSwatch?.rgb,
                palette.darkVibrantSwatch?.rgb,
                palette.darkMutedSwatch?.rgb,
                palette.lightVibrantSwatch?.rgb
            ).take(3).map { Color(it) }

            val finalColors = if (colors.size >= 3) colors
            else {
                val base = colors.firstOrNull() ?: Color(0xFF503C8C)
                val list = colors.toMutableList()
                while (list.size < 3) {
                    list.add(base.copy(alpha = 0.7f))
                }
                list
            }
            _state.value = _state.value.copy(paletteColors = finalColors)
        } catch (e: Exception) {
            Log.e("PlayerVM", "extractColors error: ${e.message}")
        }
    }

    // =========== Playback Controls ===========

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
        _state.value = _state.value.copy(positionMs = positionMs)
    }

    fun setVolume(vol: Float) {
        exoPlayer.volume = vol
        _state.value = _state.value.copy(volume = vol)
    }

    fun cyclePlayMode() {
        val next = when (_state.value.playMode) {
            PlayMode.SEQUENTIAL -> PlayMode.LOOP_ONE
            PlayMode.LOOP_ONE -> PlayMode.RANDOM
            PlayMode.RANDOM -> PlayMode.SEQUENTIAL
        }
        _state.value = _state.value.copy(playMode = next)
    }

    fun playNext(auto: Boolean = false) {
        if (playlist.isEmpty()) return
        val mode = _state.value.playMode
        if (mode == PlayMode.LOOP_ONE && auto) {
            exoPlayer.seekTo(0)
            exoPlayer.play()
            return
        }
        val nextIdx = when (mode) {
            PlayMode.RANDOM -> {
                if (playlist.size > 1) {
                    var n: Int
                    do { n = (Math.random() * playlist.size).toInt() } while (n == currentIndex)
                    n
                } else currentIndex
            }
            else -> (currentIndex + 1) % playlist.size
        }
        playSongAt(nextIdx)
    }

    fun playPrevious() {
        if (playlist.isEmpty()) return
        val prevIdx = (currentIndex - 1 + playlist.size) % playlist.size
        playSongAt(prevIdx)
    }

    fun hidePlayer() {
        _state.value = _state.value.copy(showPlayer = false)
    }

    // =========== Position Updater ===========

    private fun startPositionUpdater() {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            while (isActive) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0)
                val dur = exoPlayer.duration.coerceAtLeast(0)
                // Update current lyric
                val lyrics = _state.value.lyrics
                var lyricText = _state.value.currentLyric
                if (lyrics.isNotEmpty()) {
                    val idx = lyrics.indexOfLast { it.timeMs <= pos }
                    lyricText = if (idx >= 0) lyrics[idx].text else ""
                }
                _state.value = _state.value.copy(
                    positionMs = pos,
                    durationMs = dur,
                    currentLyric = lyricText
                )
                delay(200)
            }
        }
    }

    private fun stopPositionUpdater() {
        positionJob?.cancel()
        positionJob = null
    }

    override fun onCleared() {
        super.onCleared()
        positionJob?.cancel()
        exoPlayer.release()
        // Clean up temp files
        try {
            getApplication<Application>().cacheDir.listFiles()?.filter {
                it.name.startsWith("bili_audio_")
            }?.forEach { it.delete() }
        } catch (_: Exception) {}
    }
}
