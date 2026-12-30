package com.samioutic.angaar.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import java.util.UUID
import kotlin.math.sin
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class Telemetry(val rpm: Int = 0, val speed: Int = 0, val coolant: Int = 0, val volts: Float = 0f,
    val throttle: Int = 0, val load: Int = 0, val status: String = "Demo data")

interface ObdSource { fun stream(): Flow<Telemetry> }

class DemoObd : ObdSource {
    override fun stream() = flow {
        var t = 0.0
        while (true) {
            val w = (sin(t) + 1) / 2
            emit(Telemetry((850 + w * 4200).toInt(), (w * 110).toInt(), 88, 14.1f, (w * 70).toInt(), (15 + w * 60).toInt()))
            t += 0.06; delay(120)
        }
    }
}

/** ELM327 over Bluetooth SPP. Pair the adapter in Android settings first. */
class Elm327(private val address: String) : ObdSource {
    @SuppressLint("MissingPermission")
    override fun stream() = flow {
        val socket = BluetoothAdapter.getDefaultAdapter()!!.getRemoteDevice(address)
            .createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"))
        socket.use { s ->
            s.connect()
            suspend fun ask(cmd: String): String {
                s.outputStream.write("$cmd\r".toByteArray())
                val b = StringBuilder()
                withTimeout(5000) {
                    while (true) {
                        if (s.inputStream.available() == 0) { delay(10); continue }
                        val ch = s.inputStream.read().toChar()
                        if (ch == '>') break
                        b.append(ch)
                    }
                }
                return b.toString()
            }
            suspend fun pid(p: String, n: Int = 1): Int {
                val r = ask("01$p").replace(Regex("\\s"), "")
                val i = r.indexOf("41$p")
                return if (i < 0 || r.length < i + 4 + n * 2) 0 else r.substring(i + 4, i + 4 + n * 2).toIntOrNull(16) ?: 0
            }
            listOf("ATZ", "ATE0", "ATSP0").forEach { ask(it) }
            while (true) emit(Telemetry(pid("0C", 2) / 4, pid("0D"), pid("05") - 40,
                ask("ATRV").trim().removeSuffix("V").toFloatOrNull() ?: 0f,
                pid("11") * 100 / 255, pid("04") * 100 / 255, "Connected"))
        }
    }.catch { emit(Telemetry(status = "Adapter not connected")) }.flowOn(Dispatchers.IO)
}
