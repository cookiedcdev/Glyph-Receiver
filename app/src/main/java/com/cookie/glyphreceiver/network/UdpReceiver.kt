package com.cookie.glyphreceiver.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.SocketException

class UdpReceiver(
    private val port: Int,
    private val onMessage: (ByteArray) -> Unit
) {
    private var socket: DatagramSocket? = null
    @Volatile private var running = true

    suspend fun start() = withContext(Dispatchers.IO) {
        if (!running) return@withContext // stop() was called before we got here
        try {
            socket = DatagramSocket(port)
            val buffer = ByteArray(8192)
            while (running) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket?.receive(packet)
                    onMessage(buffer.copyOf(packet.length))
                } catch (e: SocketException) {
                    if (running) throw e // real error; stop() closing the socket is the normal exit
                    break
                }
            }
        } finally {
            socket?.close()
        }
    }

    fun stop() {
        running = false
        socket?.close()
    }
}
