package dev.phonegaminghub.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.BatteryState
import android.hardware.input.InputManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** How full a battery is, from 0 to 100. */
data class Charge(val percent: Int, val charging: Boolean)

/** Says once that a battery is almost empty, and not again until it has been charged. */
class LowBattery {
    private var said = false

    fun reached(charge: Charge?): Boolean {
        if (charge == null) return false
        // The second number is higher, so that one that goes back and forth between two doesn't warn each time.
        if (charge.charging || charge.percent > 15) said = false
        if (said || charge.charging || charge.percent > LOW) return false
        said = true
        return true
    }

    companion object {
        const val LOW = 10
    }
}

object Power {
    /** From what Android announces when the phone's battery changes. */
    fun phone(announced: Intent?): Charge? {
        val level = announced?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: return null
        val scale = announced.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        return Charge(level * 100 / scale, announced.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
    }

    /** Null without a controller, or if it keeps its battery to itself, as some do. Android can't ask before version 12. */
    fun controller(): Charge? {
        controllerForTest?.let { return it() }
        if (Build.VERSION.SDK_INT < 31) return null
        return InputDevice.getDeviceIds().toList().mapNotNull(InputDevice::getDevice)
            .filter { !it.isVirtual && it.supportsSource(InputDevice.SOURCE_GAMEPAD) }
            .mapNotNull { pad -> pad.batteryState.let { charge(it.isPresent, it.capacity, it.status) } }
            .minByOrNull { it.percent } // With several, the one that needs charging first
    }

    /** Some controllers say that they have a battery, and then that it's at nothing because they don't know. */
    @VisibleForTesting
    fun charge(present: Boolean, capacity: Float, status: Int): Charge? {
        val known = status != BatteryState.STATUS_UNKNOWN
        if (!present || capacity.isNaN() || capacity < 0 || (capacity == 0f && !known)) return null
        return Charge((capacity * 100).roundToInt().coerceIn(0, 100), status == BatteryState.STATUS_CHARGING)
    }

    @VisibleForTesting
    var controllerForTest: (() -> Charge?)? = null
}

/** Null for what isn't known. */
data class Levels(val controller: Charge?, val phone: Charge?)

/** The batteries of the phone and the controller. Asks for nothing while it isn't on screen. */
@Composable
fun rememberLevels(): Levels {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var phone by remember { mutableStateOf<Charge?>(null) }
    var pad by remember { mutableStateOf<Charge?>(null) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) { phone = Power.phone(intent) }
            }
            val input = context.getSystemService(InputManager::class.java)
            val devices = object : InputManager.InputDeviceListener {
                override fun onInputDeviceAdded(id: Int) { pad = Power.controller() }
                override fun onInputDeviceChanged(id: Int) { pad = Power.controller() }
                override fun onInputDeviceRemoved(id: Int) { pad = Power.controller() }
            }
            try {
                phone = Power.phone(ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED))
                input?.registerInputDeviceListener(devices, Handler(Looper.getMainLooper()))
                while (true) {
                    pad = Power.controller()
                    delay(60_000)
                }
            } finally {
                context.unregisterReceiver(receiver)
                input?.unregisterInputDeviceListener(devices)
            }
        }
    }
    return Levels(pad, phone)
}

@Composable
fun Batteries(levels: Levels, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        levels.controller?.let { Battery(Icons.Pad, "Controller", it) }
        levels.phone?.let { Battery(Icons.Phone, "Phone", it) }
    }
}

@Composable
private fun Battery(icon: ImageVector, name: String, charge: Charge) {
    val color = when {
        charge.charging -> Green
        charge.percent <= 15 -> Low
        charge.percent <= 30 -> Amber
        else -> White
    }
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "$name battery ${charge.percent}%" + if (charge.charging) ", charging" else "" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = Muted)
        Canvas(Modifier.size(22.dp, 11.dp)) {
            val line = 1.3.dp.toPx()
            val body = Size(size.width - 2.5.dp.toPx(), size.height)
            drawRoundRect(Muted, Offset(line / 2, line / 2), Size(body.width - line, body.height - line), CornerRadius(3.dp.toPx()), Stroke(line))
            drawRoundRect(Muted, Offset(body.width + 0.7.dp.toPx(), size.height * 0.3f), Size(1.6.dp.toPx(), size.height * 0.4f), CornerRadius(1.dp.toPx()))
            val inside = body.width - line * 4
            // Never quite empty, so that the color still shows.
            drawRoundRect(color, Offset(line * 2, line * 2), Size(inside * (charge.percent / 100f).coerceAtLeast(0.08f), body.height - line * 4), CornerRadius(1.3.dp.toPx()))
        }
        Text("${charge.percent}%", color = color, fontSize = 12.sp, maxLines = 1)
    }
}

private val Low = Color(0xFFE5645A)
