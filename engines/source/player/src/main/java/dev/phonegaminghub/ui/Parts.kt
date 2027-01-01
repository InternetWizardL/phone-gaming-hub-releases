package dev.phonegaminghub.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Gives focus to one item when a page opens, so a controller always has somewhere to start. Nothing
 * can hold focus in touch mode, so it's given again when the controller takes over from touch.
 */
@Composable
fun rememberInitialFocus(key: Any?): FocusRequester {
    val requester = remember(key) { FocusRequester() }
    val inputMode = LocalInputModeManager.current.inputMode
    LaunchedEffect(requester, inputMode) {
        if (inputMode == InputMode.Touch) return@LaunchedEffect
        withFrameNanos { } // The item must be laid out first.
        // Throws when the page turned out to have no first item, which leaves focus where it was.
        runCatching { requester.requestFocus() }
    }
    return requester
}

/** Anything that can be selected. All of them show focus the same way. */
@Composable
fun Focusable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    accent: Color = Amber,
    background: Color = Raised,
    shape: Shape = Rounded,
    role: Role = Role.Button,
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val feedback = LocalFeedback.current
    val scale by animateFloatAsState(if (focused) 1.02f else 1f, label = "focus")
    Box(
        modifier
            .scale(scale)
            .onFocusChanged {
                if (it.isFocused && !focused) feedback?.focused()
                focused = it.isFocused
            }
            .clip(shape)
            .background(if (focused) Lifted else background)
            .border(2.dp, if (focused) accent else Color.Transparent, shape)
            .combinedClickable(role = role, onLongClick = onLongClick, onClick = onClick),
    ) { content() }
}

/** A row with an icon, a name, and what state it's in. */
@Composable
fun HubCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    description: String? = null,
    tint: Color = Amber,
    done: Boolean = false,
    /** From 0 to 1: shows a bar, and the percentage in place of [detail]. */
    progress: Float? = null,
    onClick: () -> Unit,
) {
    Focusable(onClick, modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, null, Modifier.size(24.dp), tint = tint)
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (description != null) Text(description, color = Muted, fontSize = 12.5.sp, lineHeight = 17.sp)
                if (progress != null) LinearProgressIndicator({ progress }, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp))
            }
            val side = progress?.let { "${(it * 100).toInt()}%" } ?: detail
            if (side != null) {
                Text(
                    side, Modifier.widthIn(max = 150.dp), color = if (done) Green else Muted, fontSize = 12.5.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (done) Icon(Icons.Check, null, Modifier.size(18.dp), tint = Green)
        }
    }
}

/** A filter at the top of a page. */
@Composable
fun Chip(icon: ImageVector?, label: String, selected: Boolean, modifier: Modifier = Modifier, tint: Color = Amber, detail: String? = null, onClick: () -> Unit) {
    Focusable(
        onClick, modifier.semantics { stateDescription = if (selected) "Selected" else "Not selected" },
        accent = tint, background = if (selected) Lifted else Color.Transparent, shape = CircleShape, role = Role.Tab,
    ) {
        Row(
            Modifier.heightIn(min = 40.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = if (selected) tint else Muted)
            Text(
                label, color = if (selected) White else Muted, fontSize = 13.5.sp, maxLines = 1,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            if (detail != null) Text(detail, color = Muted, fontSize = 11.sp, maxLines = 1)
        }
    }
}

/** A scrolling page of cards, in as many columns as fit. */
@Composable
fun Cards(minWidth: Dp, modifier: Modifier = Modifier, content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Wide enough to always be a single column, for text that has to be read in full. */
val OneColumn = 1000.dp

/** An item across the whole width of [Cards]. */
fun LazyGridScope.wide(key: Any, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(top = 6.dp, bottom = 2.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold)

@Composable
fun Body(text: String) =
    Text(text, Modifier.widthIn(max = 680.dp).padding(bottom = 4.dp), color = Muted, fontSize = 13.5.sp, lineHeight = 19.sp)

/** A button as printed on the controller, and what it does here. */
@Composable
fun Hint(button: String, action: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            button, Modifier.border(1.dp, Muted, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
            color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        )
        Text(action, color = Muted, fontSize = 12.sp, maxLines = 1)
    }
}

/** A text field that a controller can leave again, and that opens the keyboard when selected. */
@Composable
fun TextInput(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    options: KeyboardOptions = KeyboardOptions.Default, onSearch: () -> Unit = {},
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, keyboardOptions = options, shape = Rounded,
        keyboardActions = KeyboardActions(onSearch = {
            keyboard?.hide()
            onSearch()
        }),
        modifier = modifier.fillMaxWidth().onPreviewKeyEvent { event ->
            val act: () -> Unit = when (event.key) {
                Key.DirectionUp -> ({ focus.moveFocus(FocusDirection.Up) })
                Key.DirectionDown -> ({ focus.moveFocus(FocusDirection.Down) })
                Key.DirectionCenter -> ({ keyboard?.show() })
                else -> return@onPreviewKeyEvent false
            }
            if (event.type == KeyEventType.KeyDown) act()
            true
        },
    )
}
