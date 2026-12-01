package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.SongEntity
import com.example.domain.model.Mood
import com.example.ui.components.SongRowItem
import com.example.ui.viewmodel.AiDiscoverViewModel
import com.example.ui.viewmodel.MainViewModel

private val PromptSuggestions = listOf(
    "Play relaxing music",
    "Workout energy",
    "Focus study",
    "My favorites",
    "Happy morning"
)

@Composable
fun AiDiscoverScreen(
    mainViewModel: MainViewModel,
    aiDiscoverViewModel: AiDiscoverViewModel,
    onScanClick: () -> Unit,
    onImportClick: () -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onChangeMood: (SongEntity) -> Unit
) {
    val detectedMood by aiDiscoverViewModel.detectedMood.collectAsStateWithLifecycle()
    val selectedMood by aiDiscoverViewModel.selectedMood.collectAsStateWithLifecycle()
    val moodTracks by aiDiscoverViewModel.moodTracks.collectAsStateWithLifecycle()
    val assistantResponse by aiDiscoverViewModel.assistantResponse.collectAsStateWithLifecycle()
    val playbackState by mainViewModel.playbackState.collectAsStateWithLifecycle()
    val allSongs by mainViewModel.allSongs.collectAsStateWithLifecycle()

    val activeMood = selectedMood ?: detectedMood
    var queryText by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("ai_discover_screen"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "ON-DEVICE INTELLIGENCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "AI Discover & Offline DJ",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }

        // Offline AI Assistant Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.label_ai_assistant),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Ask for any mood, activity, or artist — runs 100% locally",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.hint_ask_assistant),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    aiDiscoverViewModel.askAssistant(queryText)
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_dj_query_input")
                        )

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { aiDiscoverViewModel.askAssistant(queryText) },
                                modifier = Modifier.testTag("ai_dj_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_query),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Prompt Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PromptSuggestions) { suggestion ->
                            AssistChip(
                                onClick = {
                                    queryText = suggestion
                                    aiDiscoverViewModel.askAssistant(suggestion)
                                },
                                label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }

                    // Assistant Reply
                    AnimatedVisibility(visible = assistantResponse != null) {
                        assistantResponse?.let { reply ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = reply.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (reply.recommendedSongs.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                mainViewModel.playSong(
                                                    reply.recommendedSongs.first(),
                                                    reply.recommendedSongs
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("ai_reply_play_button")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play Curated Mix (${reply.recommendedSongs.size})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detected Mood Feature Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, activeMood.color.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    activeMood.color.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeMood == detectedMood) "CONTEXTUAL MOOD MATCH" else "SELECTED MOOD",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeMood.color
                            )
                            Text(
                                text = "${activeMood.emoji} ${activeMood.displayName} Mix",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Energy ${(activeMood.energyTarget * 100).toInt()}% · Valence ${(activeMood.valenceTarget * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (moodTracks.isNotEmpty()) {
                                    mainViewModel.playSong(moodTracks.first(), moodTracks)
                                }
                            },
                            enabled = moodTracks.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = activeMood.color),
                            modifier = Modifier.testTag("discover_play_mood")
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF0E111A),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play Mix", color = Color(0xFF0E111A))
                        }

                        OutlinedButton(
                            onClick = { aiDiscoverViewModel.generateAndSaveMoodPlaylist(activeMood) },
                            enabled = allSongs.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("discover_save_mood_mix")
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_generate_mix))
                        }
                    }
                }
            }
        }

        // 7-Mood Selector Strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(Mood.entries) { mood ->
                    val isSelected = activeMood == mood
                    FilterChip(
                        selected = isSelected,
                        onClick = { aiDiscoverViewModel.selectMood(mood) },
                        label = { Text("${mood.emoji} ${mood.displayName}") },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = mood.color.copy(alpha = 0.24f),
                            selectedLabelColor = mood.color
                        ),
                        modifier = Modifier.testTag("discover_mood_chip_${mood.name.lowercase()}")
                    )
                }
            }
        }

        // Mood Tracks
        if (moodTracks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add local songs to unlock Mood Mixes",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Every scanned or imported track is automatically analyzed offline into a 6D acoustic profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onScanClick, shape = RoundedCornerShape(12.dp)) {
                                Text("Scan Device")
                            }
                            OutlinedButton(onClick = onImportClick, shape = RoundedCornerShape(12.dp)) {
                                Text("Import Audio")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "Top ${activeMood.displayName} Matches (${moodTracks.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            items(moodTracks, key = { "mood_${it.id}" }) { song ->
                SongRowItem(
                    song = song,
                    isCurrent = playbackState.currentSong?.id == song.id,
                    isPlaying = playbackState.isPlaying,
                    onClick = { mainViewModel.playSong(song, moodTracks) },
                    onToggleLike = { mainViewModel.toggleLike(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onChangeMood = { onChangeMood(song) },
                    onToggleDislike = { mainViewModel.toggleDislike(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
