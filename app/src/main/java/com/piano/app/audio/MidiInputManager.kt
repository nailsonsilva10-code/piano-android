package com.piano.app.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class MidiNoteEvent(
    val midi: Int,
    val velocity: Int,
    val isNoteOn: Boolean
)

/**
 * Listens for connected USB/Bluetooth MIDI keyboards using Android's MidiManager API.
 * Gracefully degrades on devices without MIDI hardware support.
 */
class MidiInputManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val midiManager: MidiManager? =
        if (appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) {
            appContext.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        } else {
            null
        }

    private var openDevice: MidiDevice? = null
    private var openOutputPort: MidiOutputPort? = null
    private var registered = false

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _activeMidiNotes = MutableStateFlow<Set<Int>>(emptySet())
    val activeMidiNotes: StateFlow<Set<Int>> = _activeMidiNotes.asStateFlow()

    private val _noteEvents = MutableSharedFlow<MidiNoteEvent>(extraBufferCapacity = 64)
    val noteEvents: SharedFlow<MidiNoteEvent> = _noteEvents.asSharedFlow()

    val isSupported: Boolean
        get() = midiManager != null

    private val midiReceiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            var i = offset
            val end = offset + count
            while (i < end) {
                val status = msg[i].toInt() and 0xFF
                if (status < 0x80) {
                    i++
                    continue
                }
                val command = status and 0xF0
                when (command) {
                    0x90 -> { // Note On
                        if (i + 2 < end) {
                            val note = msg[i + 1].toInt() and 0x7F
                            val velocity = msg[i + 2].toInt() and 0x7F
                            if (velocity > 0) {
                                _activeMidiNotes.value = _activeMidiNotes.value + note
                                _noteEvents.tryEmit(MidiNoteEvent(note, velocity, true))
                            } else {
                                _activeMidiNotes.value = _activeMidiNotes.value - note
                                _noteEvents.tryEmit(MidiNoteEvent(note, 0, false))
                            }
                            i += 3
                        } else return
                    }

                    0x80 -> { // Note Off
                        if (i + 2 < end) {
                            val note = msg[i + 1].toInt() and 0x7F
                            _activeMidiNotes.value = _activeMidiNotes.value - note
                            _noteEvents.tryEmit(MidiNoteEvent(note, 0, false))
                            i += 3
                        } else return
                    }

                    0xB0, 0xA0, 0xE0 -> i += 3 // CC, poly pressure, pitch bend
                    0xC0, 0xD0 -> i += 2       // program change, channel pressure
                    else -> i++
                }
            }
        }
    }

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            if (openDevice == null && device.outputPortCount > 0) {
                connectDevice(device)
            }
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            if (openDevice?.info?.id == device.id) {
                disconnectCurrentDevice()
                tryAutoConnectFirstDevice()
            }
        }
    }

    fun start() {
        val manager = midiManager ?: return
        if (!registered) {
            runCatching {
                manager.registerDeviceCallback(deviceCallback, mainHandler)
                registered = true
            }
        }
        if (openDevice == null) {
            tryAutoConnectFirstDevice()
        }
    }

    private fun tryAutoConnectFirstDevice() {
        val manager = midiManager ?: return
        val devices = runCatching { manager.devices }.getOrNull() ?: return
        val firstOutput = devices.firstOrNull { it.outputPortCount > 0 } ?: return
        connectDevice(firstOutput)
    }

    private fun connectDevice(info: MidiDeviceInfo) {
        val manager = midiManager ?: return
        runCatching {
            manager.openDevice(
                info,
                { device ->
                    if (device == null) return@openDevice
                    val port = device.openOutputPort(0)
                    if (port == null) {
                        runCatching { device.close() }
                        return@openDevice
                    }
                    port.connect(midiReceiver)
                    openDevice = device
                    openOutputPort = port
                    val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
                        ?: info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                        ?: "Teclado MIDI"
                    _connectedDeviceName.value = name
                },
                mainHandler
            )
        }
    }

    private fun disconnectCurrentDevice() {
        runCatching { openOutputPort?.disconnect(midiReceiver) }
        runCatching { openOutputPort?.close() }
        runCatching { openDevice?.close() }
        openOutputPort = null
        openDevice = null
        _connectedDeviceName.value = null
        _activeMidiNotes.value = emptySet()
    }

    fun stop() {
        if (registered) {
            runCatching { midiManager?.unregisterDeviceCallback(deviceCallback) }
            registered = false
        }
        disconnectCurrentDevice()
    }
}
