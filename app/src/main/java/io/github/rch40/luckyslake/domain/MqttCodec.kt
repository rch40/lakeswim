package io.github.rch40.luckyslake.domain

import java.io.ByteArrayOutputStream

/**
 * Just enough MQTT 3.1.1 to log in, subscribe, and read published messages.
 *
 * The Lake Cane sensor feed is MQTT over websockets. The usual Java library (Eclipse Paho) can't do
 * websockets on Android because it relies on java.util.prefs, so the app speaks the few packets
 * it needs itself, over OkHttp's websocket.
 */
object MqttCodec {
    data class Publish(val topic: String, val payload: ByteArray)

    fun connect(clientId: String, username: String?, password: String?, keepAliveSeconds: Int = 60): ByteArray {
        var flags = 0x02 // clean session
        if (!username.isNullOrEmpty()) flags = flags or 0x80
        if (!password.isNullOrEmpty()) flags = flags or 0x40
        val body = ByteArrayOutputStream().apply {
            writeString("MQTT")
            write(4) // protocol level 3.1.1
            write(flags)
            write(keepAliveSeconds shr 8); write(keepAliveSeconds and 0xFF)
            writeString(clientId)
            if (!username.isNullOrEmpty()) writeString(username)
            if (!password.isNullOrEmpty()) writeString(password)
        }.toByteArray()
        return packet(0x10, body)
    }

    fun subscribe(packetId: Int, topic: String): ByteArray {
        val body = ByteArrayOutputStream().apply {
            write(packetId shr 8); write(packetId and 0xFF)
            writeString(topic)
            write(0) // QoS 0
        }.toByteArray()
        return packet(0x82, body)
    }

    fun disconnect(): ByteArray = byteArrayOf(0xE0.toByte(), 0)

    /**
     * Collects bytes from websocket frames (a frame may hold part of a packet or several packets)
     * and hands back each complete packet as (type, flags, body).
     */
    class Reader {
        private var buffer = ByteArray(0)

        fun feed(bytes: ByteArray): List<Triple<Int, Int, ByteArray>> {
            buffer += bytes
            val packets = mutableListOf<Triple<Int, Int, ByteArray>>()
            while (true) {
                if (buffer.size < 2) break
                var multiplier = 1
                var length = 0
                var i = 1
                var complete = false
                while (i < buffer.size && i <= 4) {
                    val b = buffer[i].toInt() and 0xFF
                    length += (b and 0x7F) * multiplier
                    multiplier *= 128
                    i++
                    if (b and 0x80 == 0) { complete = true; break }
                }
                if (!complete || buffer.size < i + length) break
                val first = buffer[0].toInt() and 0xFF
                packets += Triple(first shr 4, first and 0x0F, buffer.copyOfRange(i, i + length))
                buffer = buffer.copyOfRange(i + length, buffer.size)
            }
            return packets
        }
    }

    const val CONNACK = 2
    const val PUBLISH = 3
    const val SUBACK = 9

    /** Decodes a PUBLISH body. QoS above 0 carries a 2-byte packet id after the topic. */
    fun parsePublish(flags: Int, body: ByteArray): Publish {
        val topicLength = ((body[0].toInt() and 0xFF) shl 8) or (body[1].toInt() and 0xFF)
        val topic = String(body, 2, topicLength, Charsets.UTF_8)
        val qos = (flags shr 1) and 0x03
        val start = 2 + topicLength + if (qos > 0) 2 else 0
        return Publish(topic, body.copyOfRange(start, body.size))
    }

    /** CONNACK return code: 0 is accepted, 4 bad username or password, 5 not authorised. */
    fun connackCode(body: ByteArray): Int = if (body.size >= 2) body[1].toInt() and 0xFF else -1

    private fun packet(header: Int, body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(header)
        var length = body.size
        do {
            var digit = length % 128
            length /= 128
            if (length > 0) digit = digit or 0x80
            out.write(digit)
        } while (length > 0)
        out.write(body)
        return out.toByteArray()
    }

    private fun ByteArrayOutputStream.writeString(s: String) {
        val bytes = s.toByteArray(Charsets.UTF_8)
        write(bytes.size shr 8); write(bytes.size and 0xFF)
        write(bytes)
    }
}
