package com.sora.lyrics

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val songNo = Regex("\\d+")
val pageMark = Regex("\\(\\s*(\\d+)\\s*\\)")
val verse = Regex("(\\d+\\.)\\s*(.*)")
val highlight = Color(0xFFFFF176)

data class Page(val no: String, val lines: List<String>) {
    val songs = lines.filter { songNo.matches(it) }

    // Har gaane ka number aur uski pehli line
    val titles = lines.indices.filter { songNo.matches(lines[it]) }.map { i ->
        val first = lines.drop(i + 1).firstOrNull { it.isNotEmpty() }.orEmpty()
        lines[i] to (verse.matchEntire(first)?.groupValues?.get(2) ?: first)
    }
}

// "(1)" = naya page, akela number = gaane ka number
fun parsePages(text: String): List<Page> {
    val pages = mutableListOf<Pair<String, MutableList<String>>>()
    text.removePrefix("\uFEFF").lines().forEach { raw ->
        val line = raw.trim()
        val mark = pageMark.matchEntire(line)
        if (mark != null) pages.add(mark.groupValues[1] to mutableListOf<String>())
        else pages.lastOrNull()?.second?.add(line)
    }
    return pages.map { Page(it.first, it.second) }
}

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
    val pages = remember {
        parsePages(context.assets.open("songs.txt").bufferedReader().use { it.readText() })
    }
    val prefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    var favs by remember {
        mutableStateOf(prefs.getStringSet("favSongs", emptySet()).orEmpty().toSet())
    }
    var query by rememberSaveable { mutableStateOf("") }
    var onlyFavs by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(-1) }
    var textSize by rememberSaveable { mutableStateOf(18) }

    BackHandler(enabled = selected != -1) { selected = -1 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (selected == -1) "Sora Kinkin Kambol" else "(${pages[selected].no})")
                },
                navigationIcon = {
                    if (selected != -1) {
                        TextButton(onClick = { selected = -1 }) { Text("←", fontSize = 24.sp) }
                    }
                }
            )
        },
        bottomBar = {
            if (selected != -1) {
                BottomAppBar {
                    TextButton(onClick = { selected-- }, enabled = selected > 0) {
                        Text("◀ Previous")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { if (textSize > 12) textSize -= 2 }) { Text("A-") }
                    TextButton(onClick = { if (textSize < 32) textSize += 2 }) { Text("A+") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { selected++ }, enabled = selected < pages.lastIndex) {
                        Text("Next ▶")
                    }
                }
            }
        }
    ) { padding ->
        if (selected == -1) {
            val q = query.trim()
            val results = mutableListOf<Pair<String, Int>>()
            pages.forEachIndexed { i, page ->
                if (onlyFavs || songNo.matches(q)) {
                    page.songs
                        .filter { (!onlyFavs || it in favs) && (q.isEmpty() || it == q) }
                        .forEach { results.add("ken ken $it   (Page ${page.no})" to i) }
                } else if (q.isEmpty()) {
                    val list = page.songs.joinToString()
                    results.add("Page ${page.no}     ken ken: $list" to i)
                } else {
                    page.lines.firstOrNull { it.contains(q, ignoreCase = true) }
                        ?.let { results.add("Page ${page.no}: $it" to i) }
                }
            }
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("kenken") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
                FilterChip(
                    selected = onlyFavs,
                    onClick = { onlyFavs = !onlyFavs },
                    label = { Text("★ Favourite") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(results) { (label, index) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected = index }
                                .padding(16.dp)
                        ) {
                            Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            if (q.isEmpty() && !onlyFavs) {
                                pages[index].titles.forEach { (no, title) ->
                                    Text(
                                        "$no.  $title",
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .background(highlight)
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        } else {
            key(selected) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    val indent = (textSize * 1.8f).dp
                    var titleNext = false
                    pages[selected].lines.forEach { line ->
                        val v = verse.matchEntire(line)
                        if (line.isEmpty()) {
                            Spacer(Modifier.height(10.dp))
                        } else if (songNo.matches(line)) {
                            titleNext = true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.weight(1f))
                                Text(line, fontSize = textSize.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = {
                                    favs = if (line in favs) favs - line else favs + line
                                    prefs.edit().putStringSet("favSongs", favs).apply()
                                }) { Text(if (line in favs) "★" else "☆", fontSize = 22.sp) }
                                Spacer(Modifier.weight(1f))
                            }
                        } else {
                            val isTitle = titleNext
                            titleNext = false
                            Row {
                                Text(
                                    v?.groupValues?.get(1) ?: "",
                                    fontSize = textSize.sp,
                                    modifier = Modifier.width(indent)
                                )
                                Text(
                                    v?.groupValues?.get(2) ?: line,
                                    fontSize = textSize.sp,
                                    lineHeight = (textSize * 1.4).sp,
                                    fontWeight = if (isTitle) FontWeight.Bold else FontWeight.Normal,
                                    modifier = if (isTitle) Modifier.background(highlight) else Modifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
