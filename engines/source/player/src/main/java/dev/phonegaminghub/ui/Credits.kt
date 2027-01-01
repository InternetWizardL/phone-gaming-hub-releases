package dev.phonegaminghub.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** The notices that the projects inside the app ask to come with every copy. */
@Composable
fun CreditsPage(file: String) {
    val assets = LocalContext.current.assets
    val parts = remember { assets.open(file).bufferedReader().use { it.readText() }.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() && it != "```" } }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 200.dp.toPx() }
    val first = rememberInitialFocus(Unit)
    LazyColumn(
        Modifier.fillMaxSize().focusRequester(first).onPreviewKeyEvent { event ->
            val by = when (event.key) { Key.DirectionDown -> step; Key.DirectionUp -> -step; else -> return@onPreviewKeyEvent false }
            if (event.type == KeyEventType.KeyDown) scope.launch { list.animateScrollBy(by) }
            true
        }.focusable(),
        list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(parts) { part ->
            if (part.startsWith("#")) Heading(part.trimStart('#', ' ')) else Text(part.removePrefix("```text").removeSuffix("```").trim(), color = Muted, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
    }
}
