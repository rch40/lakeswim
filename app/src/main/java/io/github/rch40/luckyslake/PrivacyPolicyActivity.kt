package io.github.rch40.luckyslake

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.rch40.luckyslake.ui.LuckysTheme

/**
 * Health Connect shows this screen when the swimmer taps "privacy policy" on the permission page.
 * Google Play requires one for any app that reads Health Connect data.
 */
class PrivacyPolicyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LuckysTheme {
                Surface {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                        Text("How this app uses your health data", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "\nThe app reads open water swim workouts, their distance, and their GPS route from Health Connect. " +
                                "It uses the route only to check whether the swim was at Lake Cane, and keeps the swim's " +
                                "time and distance to count your crossings.\n\n" +
                                "In this version everything stays on your phone. Nothing is sent to any server, and the app " +
                                "never writes to Health Connect.",
                        )
                    }
                }
            }
        }
    }
}
