package com.iosmus.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.Track

/**
 * Поиск: аты немесе авторы бойынша. Сұраныс бос болса —
 * әр түрлі авторлардан 6 ән ("Из вашей музыки").
 */
@Composable
fun SearchScreen(
    tracks: List<Track>,
    currentId: String?,
    bottomPad: Dp,
    onToggleFav: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }

    val q = query.trim().lowercase()
    val results: List<Track> =
        if (q.isEmpty()) {
            val seen = HashSet<String>()
            tracks.filter { seen.size < 6 && seen.add(it.artist) }
        } else {
            tracks.filter { "${it.title} ${it.artist}".lowercase().contains(q) }
        }

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = bottomPad)
    ) {
        item {
            Text(
                "Поиск", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp)
            )
        }
        item {
            val shape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                    .height(44.dp)
                    .clip(shape)
                    .background(Color.White.copy(alpha = .10f))
                    .border(1.dp, Color.White.copy(alpha = .22f), shape)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text("Название или артист", color = Muted, fontSize = 16.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
        }
        if (q.isEmpty() && results.isNotEmpty()) {
            item {
                Text(
                    "Из вашей музыки", color = Color.White, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp)
                )
            }
        }
        if (q.isNotEmpty() && results.isEmpty()) {
            item {
                Text(
                    "Ничего не найдено", color = Muted, fontSize = 16.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 18.dp)
                )
            }
        }
        itemsIndexed(results, key = { _, t -> t.id }) { i, t ->
            TrackRow(
                t = t,
                showDivider = i > 0,
                playing = t.id == currentId,
                onFav = { onToggleFav(t.id) },
                onClick = { onPlay(results, i) },
            )
        }
    }
}
