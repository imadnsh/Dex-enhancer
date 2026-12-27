package com.example.network

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice

data class ConnectedControllerInfo(
    val id: Int,
    val name: String,
    val isPlayStation: Boolean,
)

/**
 * Zero-permission live detector for connected Bluetooth / USB gamepads (e.g. PS5 DualSense).
 */
class GamepadMonitor(
    context: Context,
    private val onControllersChanged: (List<ConnectedControllerInfo>) -> Unit,
) {
    private val inputManager = context.applicationContext.getSystemService(Context.INPUT_SERVICE) as? InputManager
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = emitCurrent()
        override fun onInputDeviceRemoved(deviceId: Int) = emitCurrent()
        override fun onInputDeviceChanged(deviceId: Int) = emitCurrent()
    }

    fun start() {
        if (!registered) {
            inputManager?.registerInputDeviceListener(deviceListener, handler)
            registered = true
        }
        emitCurrent()
    }

    fun stop() {
        if (registered) {
            inputManager?.unregisterInputDeviceListener(deviceListener)
            registered = false
        }
    }

    fun emitCurrent() {
        val list = readConnectedControllers()
        onControllersChanged(list)
    }

    private fun readConnectedControllers(): List<ConnectedControllerInfo> {
        val ids = inputManager?.inputDeviceIds ?: InputDevice.getDeviceIds()
        return ids.asList().mapNotNull { id ->
            val dev = InputDevice.getDevice(id) ?: return@mapNotNull null
            if (dev.isVirtual) return@mapNotNull null
            val sources = dev.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (!isGamepad && !isJoystick) return@mapNotNull null
            val name = dev.name.orEmpty().ifBlank { "قبضة تحكم" }
            val lower = name.lowercase()
            val isPs = lower.contains("dualsense") ||
                lower.contains("playstation") ||
                lower.contains("dualshock") ||
                lower.contains("sony") ||
                dev.vendorId == 0x054C
            ConnectedControllerInfo(
                id = id,
                name = name,
                isPlayStation = isPs,
            )
        }.distinctBy { it.name }
    }
}
