package com.sora.lyrics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Song(val title: String, val lyrics: String)

// Apne gaane yahan likho. Naya gaana = ek naya Song(...) block.
val songs = listOf(
    Song(
        "Gaana 1 ka naam",
        """
Pehli line yahan
Dusri line yahan

Agla antara yahan
        """.trimIndent()
    ),
    Song(
        "Gaana 2 ka naam",
        """
Is gaane ke lyrics yahan
        """.trimIndent()
    ),
)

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
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                itemsIndexed(songs) { index, song ->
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
