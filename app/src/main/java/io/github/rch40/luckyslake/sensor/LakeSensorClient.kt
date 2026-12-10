package io.github.rch40.luckyslake.sensor

import io.github.rch40.luckyslake.BuildConfig
import io.github.rch40.luckyslake.domain.LakeSensor
import io.github.rch40.luckyslake.domain.MqttCodec
import io.github.rch40.luckyslake.domain.SensorReading
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.util.UUID

/**
 * Reads the live Lake Cane water temperature from the WeatherActive sensor feed, the same one
 * luckyslakeswim.com's widget uses: MQTT over a websocket. The feed address and login come from
 * secrets.properties; without them the app shows the estimate.
 *
 * The broker keeps the latest reading per sensor, so a fresh connection gets it within seconds.
 */
class LakeSensorClient {
    private val http = OkHttpClient()

    val isConfigured: Boolean get() = BuildConfig.LAKE_SENSOR_URL.isNotBlank()

    /** The latest reading, or a failure saying why (shown on Home to help set it up). */
    suspend fun latestReading(timeoutMillis: Long = 12_000): Result<SensorReading> {
        if (!isConfigured) return Result.failure(IllegalStateException("not set up"))
        val result = CompletableDeferred<Result<SensorReading>>()
        val reader = MqttCodec.Reader()
        val request = Request.Builder()
            .url(BuildConfig.LAKE_SENSOR_URL)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()

        val socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val id = "android_" + UUID.randomUUID().toString().take(8)
                webSocket.send(
                    MqttCodec.connect(id, BuildConfig.LAKE_SENSOR_USER, BuildConfig.LAKE_SENSOR_PASSWORD).toByteString(),
                )
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                for ((type, flags, body) in reader.feed(bytes.toByteArray())) {
                    when (type) {
                        MqttCodec.CONNACK -> {
                            val code = MqttCodec.connackCode(body)
                            if (code == 0) {
                                webSocket.send(MqttCodec.subscribe(1, BuildConfig.LAKE_SENSOR_TOPIC).toByteString())
                            } else {
                                result.complete(Result.failure(IllegalStateException("login refused (code $code)")))
                            }
                        }
                        MqttCodec.PUBLISH -> {
                            val publish = MqttCodec.parsePublish(flags, body)
                            LakeSensor.parseLakeCane(String(publish.payload, Charsets.UTF_8))
                                ?.let { result.complete(Result.success(it)) }
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                result.complete(Result.failure(IllegalStateException("can't connect: ${t.message ?: t.javaClass.simpleName}")))
            }
        })

        return try {
            withTimeoutOrNull(timeoutMillis) { result.await() }
                ?: Result.failure(IllegalStateException("no Lake Cane reading within ${timeoutMillis / 1000}s"))
        } finally {
            runCatching { socket.send(MqttCodec.disconnect().toByteString()) }
            socket.close(1000, null)
        }
    }
}
