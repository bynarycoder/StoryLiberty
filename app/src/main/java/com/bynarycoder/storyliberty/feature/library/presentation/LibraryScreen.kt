package com.bynarycoder.storyliberty.feature.library.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bynarycoder.storyliberty.R
import com.bynarycoder.storyliberty.feature.settings.data.SettingsRepository
import com.bynarycoder.storyliberty.feature.story.domain.Story
import com.bynarycoder.storyliberty.feature.story.domain.StoryRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(stories: StoryRepository, onOpenStory: (String) -> Unit, onOpenSettings: () -> Unit) {
    val result = remember(stories) { runCatching { stories.loadAll() } }
    var selectedGenre by rememberSaveable { mutableStateOf("All") }
    val allStories = result.getOrDefault(emptyList())
    val genres = listOf("All") + allStories.map { it.genre }.distinct().sorted()
    val visibleStories = if (selectedGenre == "All") allStories else allStories.filter { it.genre == selectedGenre }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.library_title)) }, actions = {
            IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
        })
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            item {
                Spacer(Modifier.height(16.dp))
                Image(painter = painterResource(R.drawable.storyliberty_logo),
                    contentDescription = "StoryLiberty logo", modifier = Modifier.size(96.dp).clip(CircleShape))
                Spacer(Modifier.height(12.dp))
                Text("YOUR READING ROOM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text("Pick a story and choose where it goes.", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                if (genres.size > 1) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        genres.forEach { genre ->
                            FilterChip(selected = selectedGenre == genre, onClick = { selectedGenre = genre },
                                label = { Text(genre) })
                        }
                    }
                }
                HorizontalDivider()
            }
            when {
                result.isFailure -> item { Text("Stories couldn't be loaded. Close and reopen the app, then try again.", modifier = Modifier.padding(vertical = 24.dp), style = MaterialTheme.typography.bodyLarge) }
                allStories.isEmpty() -> item { Text("There are no stories in this edition yet.", modifier = Modifier.padding(vertical = 24.dp), style = MaterialTheme.typography.bodyLarge) }
                visibleStories.isEmpty() -> item { Text("No stories in this genre yet. Choose another genre.", modifier = Modifier.padding(vertical = 24.dp)) }
                else -> items(visibleStories, key = { it.id }) { story ->
                    StoryShelfEntry(story, onClick = { onOpenStory(story.id) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun StoryShelfEntry(story: Story, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .semantics { contentDescription = "Open story: ${story.title}, by ${story.author}" }
            .padding(vertical = 20.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // A simple, high-contrast book spine rather than decorative placeholder artwork.
        Box(Modifier.width(52.dp).height(76.dp).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Text("S", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary)
        }
        Column(Modifier.weight(1f)) {
            Text(story.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text("${story.genre} · by ${story.author}", style = MaterialTheme.typography.labelLarge)
            if (story.description.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(story.description, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text("Open story →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
