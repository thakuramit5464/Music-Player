package com.example.musicplayer.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.musicplayer.data.model.Playlist
import com.example.musicplayer.data.model.Song
import com.example.musicplayer.ui.components.SongListItem
import com.example.musicplayer.ui.player.PlayerViewModel
import com.example.musicplayer.ui.theme.*

@Composable
fun LibraryScreen(
    onSongClick: (Song) -> Unit,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloadedSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Songs", "Playlists", "Downloads")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Header
        Text(
            text = "Your Library",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = OnBackground,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        )

        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Background,
            contentColor = Accent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = Accent
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            title,
                            color = if (selectedTab == index) Accent else OnBackgroundSecondary,
                            fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> SongsTab(songs = songs, onSongClick = {
                playerViewModel.playSong(it, songs)
                onSongClick(it)
            })
            1 -> PlaylistsTab(playlists = playlists)
            2 -> SongsTab(songs = downloaded, onSongClick = {
                playerViewModel.playSong(it, downloaded)
                onSongClick(it)
            })
        }
    }
}

@Composable
private fun SongsTab(songs: List<Song>, onSongClick: (Song) -> Unit) {
    if (songs.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.MusicOff,
            message = "No songs yet"
        )
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
        items(songs, key = { it.id }) { song ->
            SongListItem(song = song, onClick = { onSongClick(song) })
        }
    }
}

@Composable
private fun PlaylistsTab(playlists: List<Playlist>) {
    if (playlists.isEmpty()) {
        EmptyState(icon = Icons.Rounded.QueueMusic, message = "No playlists yet")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(playlists, key = { it.id }) { playlist ->
            PlaylistCard(playlist = playlist)
        }
    }
}

@Composable
private fun PlaylistCard(playlist: Playlist) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (playlist.coverArtUrl.isNotEmpty()) {
                AsyncImage(
                    model = playlist.coverArtUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Rounded.QueueMusic, null, tint = OnBackgroundTertiary, modifier = Modifier.size(40.dp))
            }
        }
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                playlist.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = OnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${playlist.songCount} songs",
                style = MaterialTheme.typography.bodySmall,
                color = OnBackgroundSecondary
            )
        }
    }
}

@Composable
private fun EmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = OnBackgroundTertiary, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(16.dp))
            Text(message, style = MaterialTheme.typography.bodyLarge, color = OnBackgroundTertiary)
        }
    }
}
