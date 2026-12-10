package io.github.rch40.luckyslake.sensor

import io.github.rch40.luckyslake.BuildConfig
import io.github.rch40.luckyslake.domain.LakeSensor
import io.github.rch40.luckyslake.domain.SensorReading
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID

/**
 * Reads the live Lake Cane water temperature from the WeatherActive sensor feed, the same one
 * luckyslakeswim.com's widget uses. The feed address and login come from secrets.properties;
 * without them this returns null and the app shows the estimate.
 *
 * The broker keeps the latest reading per sensor, so a fresh connection gets it within seconds.
 */
class LakeSensorClient {
    val isConfigured: Boolean get() = BuildConfig.LAKE_SENSOR_URL.isNotBlank()

    suspend fun latestReading(timeoutMillis: Long = 10_000): SensorReading? {
        if (!isConfigured) return null
        return withContext(Dispatchers.IO) {
            val client = MqttClient(BuildConfig.LAKE_SENSOR_URL, "android_" + UUID.randomUUID().toString().take(8), MemoryPersistence())
            val result = CompletableDeferred<SensorReading>()
            try {
                val options = MqttConnectOptions().apply {
                    isCleanSession = true
                    connectionTimeout = 5
                    if (BuildConfig.LAKE_SENSOR_USER.isNotBlank()) {
                        userName = BuildConfig.LAKE_SENSOR_USER
                        password = BuildConfig.LAKE_SENSOR_PASSWORD.toCharArray()
                    }
                }
                client.connect(options)
                client.subscribe(BuildConfig.LAKE_SENSOR_TOPIC) { _, message ->
                    LakeSensor.parseLakeCane(String(message.payload))?.let { result.complete(it) }
                }
                withTimeoutOrNull(timeoutMillis) { result.await() }
            } catch (e: Exception) {
                null
            } finally {
                runCatching { if (client.isConnected) client.disconnect() }
                runCatching { client.close() }
            }
        }
    }
}
