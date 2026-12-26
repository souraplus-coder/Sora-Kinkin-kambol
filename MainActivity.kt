package com.sora.lyrics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Song(val title: String, val lyrics: String)

// Gaane songs.txt file se aate hain. "#" wali line = naye gaane ka naam.
fun parseSongs(text: String): List<Song> =
    text.removePrefix("\uFEFF").replace("\r\n", "\n")
        .split(Regex("(?m)^#"))
        .drop(1)
        .map { Song(it.substringBefore("\n").trim(), it.substringAfter("\n", "").trim()) }
        .filter { it.title.isNotEmpty() }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LyricsBook()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsBook() {
    val context = LocalContext.current
    val songs = remember {
        parseSongs(context.assets.open("songs.txt").bufferedReader().use { it.readText() })
    }
    var query by rememberSaveable { mutableStateOf("") }
    // -1 matlab list dikhao, warna us number ka gaana dikhao
    var selected by rememberSaveable { mutableStateOf(-1) }
    var textSize by rememberSaveable { mutableStateOf(20) }

    BackHandler(enabled = selected != -1) { selected = -1 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (selected == -1) "Sora Kinkin Kambol" else songs[selected].title)
                },
                navigationIcon = {
                    if (selected != -1) {
                        TextButton(onClick = { selected = -1 }) { Text("←", fontSize = 24.sp) }
                    }
                },
                actions = {
                    if (selected != -1) {
                        TextButton(onClick = { if (textSize > 14) textSize -= 2 }) { Text("A-") }
                        TextButton(onClick = { if (textSize < 36) textSize += 2 }) { Text("A+") }
                    }
                }
            )
        }
    ) { padding ->
        if (selected == -1) {
            val found = songs.withIndex().filter { (_, song) ->
                song.title.contains(query, ignoreCase = true) ||
                    song.lyrics.contains(query, ignoreCase = true)
            }
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("🔍 Gaana khojo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(found) { (index, song) ->
                        Text(
                            text = "${index + 1}. ${song.title}",
                            fontSize = 20.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected = index }
                                .padding(16.dp)
                        )
                        HorizontalDivider()
                    }
                }
            }
        } else {
            key(selected) {
                Text(
                    text = songs[selected].lyrics,
                    fontSize = textSize.sp,
                    lineHeight = (textSize * 1.6).sp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                )
            }
        }
    }
}
