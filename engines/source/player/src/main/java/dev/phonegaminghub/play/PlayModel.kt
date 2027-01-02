package dev.phonegaminghub.play

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.phonegaminghub.core.GamePad
import dev.phonegaminghub.core.Trigger
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A game being played. */
class PlayModel(private val app: Application) : AndroidViewModel(app) {
    enum class Phase { LOADING, PLAYING, FAILED }

    private val engine get() = engineForTest ?: NativeEngine
    private val prefs = app.getSharedPreferences("play", Context.MODE_PRIVATE)
    private var console: Console? = null
    private var pad = GamePad()
    private val left = Trigger()
    private val right = Trigger()

    var phase by mutableStateOf(Phase.LOADING)
        private set
    var title by mutableStateOf("")
        private set
    var message by mutableStateOf<String?>(null)

    /** Shows once there's no message. */
    var warning by mutableStateOf<String?>(null)
    var aspectRatio by mutableFloatStateOf(1.5f)
        private set

    /** False until the player has chosen to continue or to start afresh. */
    var started by mutableStateOf(false)
        private set

    /** The game stands still while the menu is open. */
    var menu by mutableStateOf(false)
        private set
    /** The credits are open, over the menu. */
    var reading by mutableStateOf(false)
    var fast by mutableStateOf(false)
        private set
    var swapAB by mutableStateOf(prefs.getBoolean("swapAB", false))
        private set

    /** Goes up when a state is saved, so that the menu shows the new time. */
    private var saved by mutableIntStateOf(0)

    private var files: SaveFiles? = null
    private var battery: ByteArray? = null
    private var visible = true
    private var opened = false

    var stickIsPad by mutableStateOf(prefs.getBoolean("stickIsPad", false))
        private set

    /** What the menu calls it, and whether it's on. Null if this console has nothing like it. */
    val switch: Switch? get() = console?.switch
    var switchedOn by mutableStateOf(false)
        private set
    private var switchName = ""

    private fun chooseSwitch(system: Console, name: String, game: ByteArray) {
        val switch = system.switch ?: return
        switchName = "switch ${system.id} $name"
        val suggested = if (switch.shakes && rumble == null) false else switch.suggest(game)
        switchedOn = prefs.getBoolean(switchName, suggested)
        engine.setOption(switch.option, if (switchedOn) switch.on else switch.off)
    }

    fun toggleSwitch() {
        val switch = switch ?: return
        switchedOn = !switchedOn
        prefs.edit { putBoolean(switchName, switchedOn) }
        engine.setOption(switch.option, if (switchedOn) switch.on else switch.off)
    }

    /** Which disc is in, from 0, and how many there are. */
    var disc by mutableIntStateOf(0)
        private set
    var discs by mutableIntStateOf(0)
        private set

    /** Whether the controller has more to do for the game, so that the player's own functions need Select as well. */
    val allButtons: Boolean get() = console?.allButtons == true

    fun open(intent: Intent, console: (String) -> Console?) {
        if (opened) return // The screen was turned or came back.
        opened = true
        val uri = intent.data ?: return fail("There's no game to play.")
        val system = intent.getStringExtra(SYSTEM)?.let(console) ?: return fail("There's no game to play.")
        val fileName = intent.getStringExtra(FILE).orEmpty()
        title = intent.getStringExtra(TITLE).orEmpty()
        this.console = system
        if (intent.getBooleanExtra(RUMBLE, false)) rumble = Rumble(rumbleForTest ?: PadRumble(app) { controller })
        pad = GamePad(system.allButtons).also { if (stickIsPad) it.stickIsPad = true }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val folder = intent.getStringExtra(FOLDER)?.let { Folder(app.contentResolver, it.toUri()) }
                    val name = if (system.onDisc) loadDisc(system, uri, fileName, folder) else loadCartridge(system, uri, fileName, folder)
                    val saves = SaveFiles(File(app.filesDir, "play"), folder, system.id, name)
                    battery = saves.read(SaveFiles.BATTERY)?.also(engine::setBattery)
                    files = saves
                }
                aspectRatio = engine.aspectRatio()
                discs = engine.discs()
                disc = engine.disc()
                phase = Phase.PLAYING
                menu = canContinue
                engine.setPaused(menu || !visible)
                engine.start()
                started = !menu
                if (!menu) message = if (system.allButtons) "Hold Select: L2 opens the menu, R2 speeds up." else "L2 opens the menu, R2 speeds up."
                launch { followShape() }
                launch { followRumble() }
                saveNowAndThen()
            } catch (e: IOException) {
                fail("$title can't be played: ${e.message}.")
            } catch (e: SecurityException) {
                fail("JoyRide no longer has access to this file. Choose the JoyRide folder again in Settings.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) { // Storage apps throw all kinds of things.
                fail("$title can't be played: $e.")
            }
        }
    }

    /** Both return what its saves are called. */
    private fun loadCartridge(system: Console, uri: Uri, fileName: String, folder: Folder?): String {
        val input = app.contentResolver.openInputStream(uri) ?: throw IOException("the file couldn't be opened")
        val game = input.use { GameFile.read(fileName, system, it) }
        engine.open(system.library, systemDir(system, folder).path, app.cacheDir.path, emptyArray(), IntArray(0))?.let { throw IOException(it) }
        system.options.forEach(engine::setOption)
        chooseSwitch(system, fileName.substringBeforeLast('.'), game.data)
        if (!engine.load(game.name, game.data, system.controller, 0, "")) throw IOException("it isn't a working ${system.name} game")
        return fileName.substringBeforeLast('.')
    }

    private fun loadDisc(system: Console, uri: Uri, fileName: String, folder: Folder?): String {
        val resolver = app.contentResolver
        val parent = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()?.substringBeforeLast('/', "")?.ifEmpty { null }
        val beside = if (folder == null || parent == null) emptyMap() else folder.children(parent).filter { !it.isFolder }.associate { it.name to folder.uri(it.id) }
        val uris = beside + (fileName to uri)
        val disc = Disc.of(fileName, uris.keys.toList()) { name ->
            resolver.openInputStream(uris.getValue(name))?.use { String(it.readUpTo(1024 * 1024), Charsets.UTF_8) }.orEmpty()
        }
        val opened = mutableListOf<Pair<String, Int>>()
        for ((asked, name) in disc.files) {
            val file = resolver.openFileDescriptor(uris.getValue(name), "r") ?: throw IOException("$name couldn't be opened")
            opened += asked to detach(file) // The engine closes it.
        }
        if (disc.list != null) {
            val list = File(app.cacheDir, "discs.m3u").apply { writeText(disc.list) }
            opened += disc.start to ParcelFileDescriptor.open(list, ParcelFileDescriptor.MODE_READ_ONLY).let(detach)
        }
        engine.open(system.library, systemDir(system, folder).path, app.cacheDir.path, opened.map { it.first }.toTypedArray(), opened.map { it.second }.toIntArray())
            ?.let { throw IOException(it) }
        system.options.forEach(engine::setOption)
        if (!engine.load(disc.start, ByteArray(0), system.controller, disc.first, disc.firstName)) throw IOException("it isn't a working ${system.name} game")
        return disc.saveName
    }

    private fun InputStream.readUpTo(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (output.size() < limit) output.write(buffer, 0, read(buffer).takeIf { it > 0 } ?: break)
        return output.toByteArray()
    }

    /** Where the engine looks for a BIOS. It can't see the JoyRide folder, so it gets copies. */
    private fun systemDir(system: Console, folder: Folder?): File {
        val dir = File(app.filesDir, "system").apply { mkdirs() }
        val wanted = system.bios ?: return dir
        // Without a BIOS many games work all the same, so this isn't worth failing for.
        runCatching {
            val bios = folder?.find("bios") ?: return dir
            for (file in folder.children(bios)) {
                val mine = File(dir, file.name.lowercase())
                if (file.isFolder || !wanted.matches(mine.name) || mine.exists() && mine.lastModified() >= file.modified) continue
                val data = app.contentResolver.openInputStream(folder.uri(file.id))?.use { it.readUpTo(4 * 1024 * 1024) } ?: continue
                mine.writeBytes(data)
            }
        }
        return dir
    }

    private fun fail(why: String) {
        message = why
        phase = Phase.FAILED
    }

    /** Null if it's switched off, which also saves asking. */
    private var rumble: Rumble? = null
    private var controller = -1

    private suspend fun followRumble() {
        val rumble = rumble ?: return
        while (phase == Phase.PLAYING) {
            rumble.set(if (menu || !visible) 0 else engine.rumble())
            delay(25)
        }
    }

    /** Some consoles change the shape of their picture while a game runs. */
    private suspend fun followShape() {
        while (phase == Phase.PLAYING) {
            delay(250)
            aspectRatio = engine.aspectRatio()
        }
    }

    private suspend fun saveNowAndThen() {
        while (true) {
            delay(15_000)
            if (!menu && visible) withContext(Dispatchers.IO) { saveBattery() }
        }
    }

    /** Only writes if the game has saved something since. */
    @Synchronized
    private fun saveBattery() {
        val saves = files ?: return
        val now = engine.battery()?.takeIf { it.isNotEmpty() } ?: return // Empty until the game has saved anything.
        if (battery?.contentEquals(now) == true || (battery == null && now.all { it == now[0] })) return
        store(SaveFiles.BATTERY, now, saves)
        battery = now
    }

    private fun store(kind: String, data: ByteArray, saves: SaveFiles): Boolean = try {
        if (!saves.write(kind, data)) message = "Saved on the phone, but not in the JoyRide folder."
        true
    } catch (e: IOException) {
        message = "Couldn't save: ${e.message}. Is the phone full?"
        false
    }

    // Menu

    fun openMenu() {
        if (phase != Phase.PLAYING || menu) return
        menu = true
        setSpeed(false)
        rumble?.stop()
        engine.setButtons(0)
        engine.setSticks(0, 0, 0, 0)
        pad.release()
        engine.setPaused(true)
        saveBattery()
    }

    private fun toggleMenu() = if (menu) resume() else openMenu()

    fun resume() {
        menu = false
        reading = false
        started = true
        message = null
        engine.setPaused(!visible)
    }

    fun savedAt(kind: String): Long? {
        saved
        return files?.time(kind)
    }

    val canContinue: Boolean get() = savedAt(SaveFiles.LEFT) != null

    fun saveState(kind: String) {
        val saves = files ?: return
        val data = engine.state()
        if (data == null) {
            message = "This game can't be saved here."
        } else {
            message = null
            if (store(kind, data, saves) && message == null) message = "Saved."
            saved++
        }
    }

    fun loadState(kind: String) {
        val data = files?.read(kind)
        if (data != null && engine.setState(data)) resume() else message = "That save doesn't work with this version."
    }

    fun restart() {
        engine.reset()
        resume()
    }

    fun nextDisc() {
        if (engine.setDisc((disc + 1) % discs)) {
            disc = engine.disc()
            resume()
            message = "Disc ${disc + 1} is in."
        } else {
            message = "The disc couldn't be changed."
        }
    }

    fun toggleStick() {
        stickIsPad = !stickIsPad
        pad.stickIsPad = stickIsPad
        prefs.edit { putBoolean("stickIsPad", stickIsPad) }
    }

    fun toggleSwap() {
        swapAB = !swapAB
        prefs.edit { putBoolean("swapAB", swapAB) }
    }

    fun setSpeed(fast: Boolean) {
        this.fast = fast
        engine.setFast(fast)
    }

    fun setSurface(surface: Surface?) = engine.setSurface(surface)

    // Leaving and coming back

    fun onShow() {
        visible = true
        if (phase == Phase.PLAYING && !menu) engine.setPaused(false)
    }

    /** Saves right away rather than in the background, because Android may end the app at any moment after this. */
    fun onHide(leaving: Boolean) {
        visible = false
        rumble?.stop()
        if (phase != Phase.PLAYING) return
        engine.setPaused(true)
        saveBattery()
        // Looking at the menu and leaving again must not replace the place to continue from.
        if (started) files?.let { saves -> engine.state()?.let { store(SaveFiles.LEFT, it, saves) } }
        saved++
        if (leaving) {
            phase = Phase.LOADING
            engine.close()
        }
    }

    // Controls

    /** Returns false for what the game has no use for. */
    fun onKey(event: KeyEvent): Boolean {
        controller = event.deviceId
        if (phase != Phase.PLAYING) return false
        val down = event.action == KeyEvent.ACTION_DOWN
        // The triggers are followed in the menu too, or one let go there would seem to be held for ever.
        when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_L2 -> { triggers(left.onButton(down), false); return true }
            KeyEvent.KEYCODE_BUTTON_R2 -> { triggers(false, right.onButton(down)); return true }
        }
        if (menu) return false
        val buttons = pad.onKey(event.keyCode, down, swapAB) ?: return false
        engine.setButtons(buttons)
        return true
    }

    /** What L2 and R2 do, each having just been [leftPressed] or [rightPressed], or else perhaps been let go. */
    private fun triggers(leftPressed: Boolean, rightPressed: Boolean) {
        if (!allButtons) {
            if (leftPressed) toggleMenu()
            if (fast != (right.isDown && !menu)) setSpeed(!fast)
            return
        }
        val select = pad.isDown(GamePad.SELECT)
        if (leftPressed && (menu || select)) return toggleMenu()
        if (menu) return
        if (rightPressed && select) return setSpeed(!fast)
        pad.set(GamePad.L2, left.isDown && !select)
        engine.setButtons(pad.set(GamePad.R2, right.isDown && !select))
    }

    fun onMotion(event: MotionEvent): Boolean {
        if (phase != Phase.PLAYING || !event.isFromSource(InputDevice.SOURCE_JOYSTICK)) return false
        triggers(
            left.onAxis(maxOf(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))),
            right.onAxis(maxOf(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))),
        )
        if (menu) return false
        if (allButtons) {
            val sticks = listOf(MotionEvent.AXIS_X, MotionEvent.AXIS_Y, MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ).map { (event.getAxisValue(it) * 32767).toInt() }
            if (stickIsPad) engine.setSticks(0, 0, sticks[2], sticks[3]) else engine.setSticks(sticks[0], sticks[1], sticks[2], sticks[3])
        }
        engine.setButtons(
            pad.onStick(
                event.getAxisValue(MotionEvent.AXIS_HAT_X), event.getAxisValue(MotionEvent.AXIS_HAT_Y),
                event.getAxisValue(MotionEvent.AXIS_X), event.getAxisValue(MotionEvent.AXIS_Y),
            ),
        )
        return true
    }

    companion object {
        private const val SYSTEM = "system"
        private const val TITLE = "title"
        private const val FILE = "file"
        private const val FOLDER = "folder"
        const val SWAP_CONFIRM = "swapConfirm"
        const val VIBRATION = "vibration"
        const val RUMBLE = "rumble"
        const val SOUNDS = "sounds"

        @VisibleForTesting
        var engineForTest: Engine? = null

        @VisibleForTesting
        var rumbleForTest: Rumble.Output? = null

        /** Hands an open file to the engine. Robolectric can't. */
        @VisibleForTesting
        var detach: (ParcelFileDescriptor) -> Int = ParcelFileDescriptor::detachFd

        /** [player] is the activity that plays it. */
        fun intent(player: ComponentName, systemId: String, title: String, fileName: String, uri: Uri, folder: Uri?, swapConfirm: Boolean): Intent =
            Intent().setComponent(player).setData(uri).putExtra(SYSTEM, systemId).putExtra(TITLE, title).putExtra(FILE, fileName)
                .putExtra(FOLDER, folder?.toString()).putExtra(SWAP_CONFIRM, swapConfirm)
    }
}
