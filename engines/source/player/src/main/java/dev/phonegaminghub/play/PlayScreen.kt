package dev.phonegaminghub.play

import android.text.format.DateUtils
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.phonegaminghub.ui.Batteries
import dev.phonegaminghub.ui.Black
import dev.phonegaminghub.ui.Body
import dev.phonegaminghub.ui.Cards
import dev.phonegaminghub.ui.CreditsPage
import dev.phonegaminghub.ui.Heading
import dev.phonegaminghub.ui.HubCard
import dev.phonegaminghub.ui.HubColors
import dev.phonegaminghub.ui.Icons
import dev.phonegaminghub.ui.Lifted
import dev.phonegaminghub.ui.Levels
import dev.phonegaminghub.ui.Line
import dev.phonegaminghub.ui.LowBattery
import dev.phonegaminghub.ui.Rounded
import dev.phonegaminghub.ui.Amber
import dev.phonegaminghub.ui.rememberInitialFocus
import dev.phonegaminghub.ui.rememberLevels
import dev.phonegaminghub.ui.wide
import kotlinx.coroutines.delay

@Composable
fun PlayScreen(play: PlayModel, credits: String?, onBack: () -> Unit, quit: () -> Unit) {
    BackHandler(onBack = onBack)
    val levels = rememberLevels()
    LowBatteryWarning(play, levels)
    MaterialTheme(colorScheme = HubColors) {
        Surface(Modifier.fillMaxSize(), color = Black) {
            Box(contentAlignment = Alignment.Center) {
                when (play.phase) {
                    PlayModel.Phase.LOADING -> CircularProgressIndicator()
                    PlayModel.Phase.PLAYING -> Picture(play)
                    PlayModel.Phase.FAILED -> Cards(1000.dp, Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                        wide("why") { Body(play.message.orEmpty()) }
                        item("back") { HubCard(Icons.Home, "Back to JoyRide", Modifier.focusRequester(rememberInitialFocus(Unit)), onClick = quit) }
                    }
                }
                if (play.menu && play.reading && credits != null) {
                    Box(Modifier.fillMaxSize().background(Black).windowInsetsPadding(WindowInsets.safeDrawing)) { CreditsPage(credits) }
                } else if (play.menu) {
                    Menu(play, credits, levels, quit)
                }
                if (play.phase != PlayModel.Phase.FAILED) Note(play, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

/** As large as fits in the game's own proportions. Touching it opens the menu. It has focus while playing, which must not show. */
@Composable
private fun Picture(play: PlayModel) {
    BoxWithConstraints(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClickLabel = "Open menu") { play.openMenu() }, contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { context ->
                SurfaceView(context).apply {
                    isFocusable = false
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) = play.setSurface(holder.surface)
                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
                        override fun surfaceDestroyed(holder: SurfaceHolder) = play.setSurface(null)
                    })
                }
            },
            modifier = Modifier.aspectRatio(play.aspectRatio, matchHeightConstraintsFirst = maxWidth / maxHeight > play.aspectRatio),
        )
    }
}

@Composable
private fun Menu(play: PlayModel, credits: String?, levels: Levels, quit: () -> Unit) {
    val first = rememberInitialFocus(Unit)
    fun ago(time: Long) = DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    Box(Modifier.fillMaxSize().background(Black.copy(alpha = 0.85f)).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Cards(250.dp, Modifier.padding(horizontal = 12.dp)) {
            wide("title") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Heading(play.title, Modifier.weight(1f))
                    Batteries(levels, Modifier.padding(start = 12.dp))
                }
            }
            if (play.canContinue && !play.started) {
                item("continue") {
                    HubCard(
                        Icons.History, "Continue", Modifier.focusRequester(first), description = "From where you left, ${play.savedAt(SaveFiles.LEFT)?.let(::ago)}",
                    ) { play.loadState(SaveFiles.LEFT) }
                }
                item("fresh") { HubCard(Icons.Play, "Start the game", description = "The game's own saves are there") { play.resume() } }
            } else {
                item("resume") { HubCard(Icons.Play, "Resume", Modifier.focusRequester(first)) { play.resume() } }
            }
            item("quit") { HubCard(Icons.Home, "Quit", description = "Saves where you are", onClick = quit) }
            if (play.started) {
                for (slot in 1..3) {
                    item("save$slot") {
                        HubCard(Icons.Save, "Save $slot", description = play.savedAt(SaveFiles.slot(slot))?.let { "Used ${ago(it)}" } ?: "Empty") {
                            play.saveState(SaveFiles.slot(slot))
                        }
                    }
                }
            }
            for (slot in 1..3) {
                play.savedAt(SaveFiles.slot(slot))?.let { time ->
                    item("load$slot") { HubCard(Icons.Open, "Load $slot", description = ago(time)) { play.loadState(SaveFiles.slot(slot)) } }
                }
            }
            if (play.discs > 1) {
                item("disc") { HubCard(Icons.Swap, "Change disc", detail = "${play.disc + 1} of ${play.discs}", description = "When the game asks for it") { play.nextDisc() } }
            }
            if (play.allButtons) {
                item("stick") {
                    HubCard(
                        Icons.Pad, "Left stick", detail = if (play.stickIsPad) "D-pad" else "Analog",
                        description = "Older games only know the D-pad",
                    ) { play.toggleStick() }
                }
            }
            play.switch?.let { switch ->
                item("switch") {
                    HubCard(
                        if (switch.shakes) Icons.Vibration else Icons.Chip, switch.label, detail = if (play.switchedOn) "On" else "Off",
                        description = switch.description, done = play.switchedOn,
                    ) { play.toggleSwitch() }
                }
            }
            item("swap") {
                HubCard(Icons.Swap, "Swap A and B", detail = if (play.swapAB) "On" else "Off", done = play.swapAB) { play.toggleSwap() }
            }
            if (play.started) item("restart") { HubCard(Icons.Update, "Restart the game", description = "Like turning it off and on") { play.restart() } }
            if (credits != null) item("credits") { HubCard(Icons.Info, "Credits and license") { play.reading = true } }
        }
    }
}

/** The menu shows the batteries, so this is for while the game runs. */
@Composable
private fun LowBatteryWarning(play: PlayModel, levels: Levels) {
    val controller = remember { LowBattery() }
    val phone = remember { LowBattery() }
    val running = play.phase == PlayModel.Phase.PLAYING && !play.menu
    LaunchedEffect(levels, running) {
        if (!running) return@LaunchedEffect
        val low = listOfNotNull(
            levels.controller?.takeIf(controller::reached)?.let { "Controller battery is at ${it.percent}%." },
            levels.phone?.takeIf(phone::reached)?.let { "Phone battery is at ${it.percent}%." },
        )
        if (low.isNotEmpty()) play.warning = low.joinToString(" ")
    }
}

@Composable
private fun Note(play: PlayModel, modifier: Modifier) {
    val message = play.message
    LaunchedEffect(message) {
        if (message != null) {
            delay(4000)
            play.message = null
        }
    }
    val warning = play.warning
    LaunchedEffect(warning, message) {
        if (warning != null && message == null) { // After whatever is there, and longer, because someone is busy playing.
            delay(8000)
            play.warning = null
        }
    }
    val text = message ?: warning ?: if (play.fast) "Fast forward" else return
    Row(
        modifier.padding(16.dp).widthIn(max = 560.dp).background(Lifted, Rounded).border(1.dp, Line, Rounded)
            .padding(horizontal = 14.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (message == null && warning != null) Icons.BatteryLow else Icons.Info, null, Modifier.size(18.dp), tint = Amber)
        Text(text, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
