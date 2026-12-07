package com.cookie.glyphreceiver.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.SocketAddress
import java.net.SocketException

class UdpReceiver(
    private val port: Int,
    private val onMessage: (ByteArray) -> Unit
) {
    private var socket: DatagramSocket? = null
    @Volatile private var running = true
    @Volatile private var lastSender: SocketAddress? = null

    suspend fun start() = withContext(Dispatchers.IO) {
        if (!running) return@withContext // stop() was called before we got here
        try {
            socket = DatagramSocket(port)
            val buffer = ByteArray(8192)
            while (running) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket?.receive(packet)
                    lastSender = packet.socketAddress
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

    /** Sends to whoever sent the last frame. Returns false if no sender yet. Call off the main thread. */
    fun reply(data: ByteArray): Boolean {
        val to = lastSender ?: return false
        val s = socket ?: return false
        s.send(DatagramPacket(data, data.size, to))
        return true
    }

    fun stop() {
        running = false
        socket?.close()
    }
}
