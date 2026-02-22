package com.melodymini

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.melodymini.player.PlayerViewModel
import com.melodymini.search.SearchViewModel
import com.melodymini.ui.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MelodyTheme {
                MelodyApp(activity = this)
            }
        }
    }
}

@Composable
fun MelodyApp(
    activity: ComponentActivity,
    searchVm: SearchViewModel = viewModel(),
    playerVm: PlayerViewModel = viewModel()
) {
    val searchState by searchVm.state.collectAsStateWithLifecycle()
    val playerState by playerVm.state.collectAsStateWithLifecycle()

    // Keep screen on while playing
    LaunchedEffect(playerState.isPlaying) {
        if (playerState.isPlaying) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Sync playlist when search results change
    LaunchedEffect(searchState.results) {
        playerVm.setPlaylist(searchState.results)
    }

    // Back button handling
    BackHandler(enabled = playerState.showPlayer) {
        playerVm.hidePlayer()
    }
    BackHandler(enabled = !playerState.showPlayer) {
        activity.moveTaskToBack(true)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Flowing background
        FlowingBackground(colors = playerState.paletteColors)

        if (playerState.showPlayer) {
            PlayerScreen(
                state = playerState,
                onPlayPause = playerVm::togglePlayPause,
                onPrev = playerVm::playPrevious,
                onNext = { playerVm.playNext(auto = false) },
                onSeek = playerVm::seekTo,
                onVolumeChange = playerVm::setVolume,
                onCyclePlayMode = playerVm::cyclePlayMode
            )
        } else {
            SearchScreen(
                state = searchState,
                onQueryChange = searchVm::setQuery,
                onSearch = searchVm::search,
                onSourceChange = searchVm::setSource,
                onSongClick = { index -> playerVm.playSongAt(index) },
                onPrevPage = searchVm::prevPage,
                onNextPage = searchVm::nextPage
            )
        }
    }
}
