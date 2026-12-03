package com.kapav.ridemode.feature.ride

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.kapav.ridemode.R
import java.util.UUID

/** Only this boundary is exported. External extras/flags/components are never forwarded. */
class IncomingLocationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val payload = runCatching { incomingLocationText(intent) }.getOrNull()
        if (payload == null) Toast.makeText(this, R.string.incoming_location_unsupported, Toast.LENGTH_LONG).show()
        else startActivity(Intent(this, RideActivity::class.java)
            .putExtra(EXTRA_REQUEST_ID, UUID.randomUUID().toString())
            .putExtra(EXTRA_LOCATION, payload))
        finish()
    }

    companion object {
        internal const val EXTRA_LOCATION = "com.kapav.ridemode.INCOMING_LOCATION"
        internal const val EXTRA_REQUEST_ID = "com.kapav.ridemode.INCOMING_REQUEST_ID"
    }
}

internal fun incomingLocationText(intent: Intent): String? {
    val text = when (intent.action) {
        Intent.ACTION_VIEW -> intent.dataString
        Intent.ACTION_SEND -> if (intent.type == "text/plain") intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString() else null
        else -> null
    }
    return text?.takeIf { it.isNotBlank() && it.length <= IncomingLocationParser.MAX_INPUT }
        ?.takeIf { runCatching { IncomingLocationParser.parse(it) }.isSuccess }
}
