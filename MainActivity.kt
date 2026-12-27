package com.sora.lyrics

import android.content.Context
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val songNo = Regex("\\d+")
val pageMark = Regex("\\(\\s*(\\d+)\\s*\\)")
val verse = Regex("(\\d+\\.)\\s*(.*)")

data class Page(val no: String, val lines: List<String>) {
    val songs = lines.filter { songNo.matches(it) }
}

data class Item(val label: String, val titles: List<String>, val page: Int, val song: String)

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

// Har gaane ki poori lines, chahe woh agle page tak jaye
fun splitSongs(pages: List<Page>): Map<String, List<String>> {
    val songs = linkedMapOf<String, MutableList<String>>()
    var current: MutableList<String>? = null
    pages.forEach { page ->
        page.lines.forEach { line ->
            if (songNo.matches(line)) current = songs.getOrPut(line) { mutableListOf<String>() }
            else current?.add(line)
        }
    }
    return songs
}

fun firstLine(lines: List<String>?): String {
    val line = lines?.firstOrNull { it.isNotEmpty() }.orEmpty()
    return verse.matchEntire(line)?.groupValues?.get(2) ?: line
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
    val songs = remember { splitSongs(pages) }
    val prefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    var favs by remember {
        mutableStateOf(prefs.getStringSet("favSongs", emptySet()).orEmpty().toSet())
    }
    var query by rememberSaveable { mutableStateOf("") }
    var onlyFavs by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(-1) }
    var favSong by rememberSaveable { mutableStateOf("") }
    var textSize by rememberSaveable { mutableStateOf(18) }

    val isFav = favSong.isNotEmpty()
    val isOpen = isFav || selected != -1
    val favList = songs.keys.filter { it in favs }
    val number = favSong.toIntOrNull() ?: 0
    val prevFav = favList.lastOrNull { (it.toIntOrNull() ?: 0) < number }
    val nextFav = favList.firstOrNull { (it.toIntOrNull() ?: 0) > number }

    BackHandler(enabled = isOpen) {
        selected = -1
        favSong = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isFav) "★ Favourite"
                        else if (selected != -1) "(${pages[selected].no})"
                        else "Sora Kinkin Kambol"
                    )
                },
                navigationIcon = {
                    if (isOpen) {
                        TextButton(onClick = {
                            selected = -1
                            favSong = ""
                        }) { Text("←", fontSize = 24.sp) }
                    }
                }
            )
        },
        bottomBar = {
            if (isOpen) {
                BottomAppBar {
                    TextButton(
                        onClick = { if (isFav) favSong = prevFav ?: favSong else selected-- },
                        enabled = if (isFav) prevFav != null else selected > 0
                    ) { Text("◀ Previous") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { if (textSize > 12) textSize -= 2 }) { Text("A-") }
                    TextButton(onClick = { if (textSize < 32) textSize += 2 }) { Text("A+") }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { if (isFav) favSong = nextFav ?: favSong else selected++ },
                        enabled = if (isFav) nextFav != null else selected < pages.lastIndex
                    ) { Text("Next ▶") }
                }
            }
        }
    ) { padding ->
        if (!isOpen) {
            val q = query.trim()
            val results = mutableListOf<Item>()
            if (onlyFavs) {
                favList.forEach { no ->
                    val lines = songs[no].orEmpty()
                    if (q.isEmpty() || no == q || lines.any { it.contains(q, ignoreCase = true) }) {
                        results.add(Item("ken ken $no", listOf(firstLine(lines)), -1, no))
                    }
                }
            } else {
                pages.forEachIndexed { i, page ->
                    if (songNo.matches(q)) {
                        if (q in page.songs) {
                            val title = firstLine(songs[q])
                            results.add(Item("ken ken $q   (Page ${page.no})", listOf(title), i, ""))
                        }
                    } else if (q.isEmpty()) {
                        val titles = page.songs.map { "$it.  ${firstLine(songs[it])}" }
                        val list = page.songs.joinToString()
                        results.add(Item("Page ${page.no}     ken ken: $list", titles, i, ""))
                    } else {
                        page.lines.firstOrNull { it.contains(q, ignoreCase = true) }
                            ?.let { results.add(Item("Page ${page.no}", listOf(it), i, "")) }
                    }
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
                    items(results) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = item.page
                                    favSong = item.song
                                }
                                .padding(16.dp)
                        ) {
                            Text(item.label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            item.titles.forEach {
                                Text(
                                    it,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        } else {
            key(selected, favSong) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    val indent = (textSize * 1.8f).dp
                    val shown =
                        if (isFav) listOf(favSong) + songs[favSong].orEmpty()
                        else pages[selected].lines
                    shown.forEach { line ->
                        val v = verse.matchEntire(line)
                        if (line.isEmpty()) {
                            Spacer(Modifier.height(10.dp))
                        } else if (songNo.matches(line)) {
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
                            Row {
                                Text(
                                    v?.groupValues?.get(1) ?: "",
                                    fontSize = textSize.sp,
                                    modifier = Modifier.width(indent)
                                )
                                Text(
                                    v?.groupValues?.get(2) ?: line,
                                    fontSize = textSize.sp,
                                    lineHeight = (textSize * 1.4).sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
