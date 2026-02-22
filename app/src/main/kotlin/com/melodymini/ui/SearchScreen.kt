package com.melodymini.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.melodymini.data.SearchSource
import com.melodymini.data.Song
import com.melodymini.search.SearchUiState

@Composable
fun SearchScreen(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSourceChange: (SearchSource) -> Unit,
    onSongClick: (Int) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        // Top bar: source selector + search input + button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Source selector
            var expanded by remember { mutableStateOf(false) }
            Box {
                TextButton(
                    onClick = { expanded = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                ) {
                    Text(
                        text = if (state.source == SearchSource.NETEASE) "网易云" else "B站",
                        fontSize = 13.sp
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text("网易云音乐") },
                        onClick = {
                            onSourceChange(SearchSource.NETEASE)
                            expanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Bilibili") },
                        onClick = {
                            onSourceChange(SearchSource.BILIBILI)
                            expanded = false
                        }
                    )
                }
            }

            // Search input
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f).height(52.dp),
                placeholder = {
                    Text(
                        if (state.source == SearchSource.NETEASE) "输入歌名或歌手..."
                        else "输入Bilibili关键词...",
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Black.copy(alpha = 0.2f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboardController?.hide()
                    onSearch()
                }),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
            )

            Spacer(Modifier.width(8.dp))

            // Search button
            Button(
                onClick = {
                    keyboardController?.hide()
                    onSearch()
                },
                enabled = !state.isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black.copy(alpha = 0.35f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (state.isLoading) "搜索中..." else "搜索", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Error
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 4.dp))
        }

        // Results list
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            itemsIndexed(state.results) { index, song ->
                SongItem(song = song, onClick = { onSongClick(index) })
            }
        }

        // Pagination
        if (state.totalPages > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onPrevPage,
                    enabled = state.currentPage > 1
                ) { Text("< 上一页", color = Color.White.copy(alpha = if (state.currentPage > 1) 1f else 0.3f)) }

                Text(
                    "第 ${state.currentPage} / ${state.totalPages} 页",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                TextButton(
                    onClick = onNextPage,
                    enabled = state.currentPage < state.totalPages
                ) { Text("下一页 >", color = Color.White.copy(alpha = if (state.currentPage < state.totalPages) 1f else 0.3f)) }
            }
        }
    }
}

@Composable
private fun SongItem(song: Song, onClick: () -> Unit) {
    val prefix = if (song.source == SearchSource.BILIBILI) "[B站] " else ""
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        color = Color.Transparent,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = "$prefix${song.name} - ${song.artist}",
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            maxLines = 2
        )
    }
}
