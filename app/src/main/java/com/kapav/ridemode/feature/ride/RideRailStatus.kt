package com.kapav.ridemode.feature.ride

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.adamglin.phosphoricons.fill.Lightning
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.fill.BatteryEmpty
import com.adamglin.phosphoricons.fill.BatteryLow
import com.adamglin.phosphoricons.fill.BatteryMedium
import com.adamglin.phosphoricons.fill.BatteryHigh
import com.adamglin.phosphoricons.fill.BatteryFull
import com.kapav.ridemode.core.ui.theme.RideRailStatusFontFamily
import com.kapav.ridemode.core.ui.theme.RideUiTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
internal fun rideRailTextStyle(): TextStyle = MaterialTheme.typography.titleLarge.copy(
    fontFamily = RideRailStatusFontFamily, fontWeight = FontWeight.Normal,
    fontSize = RideUiTokens.rideRailStatusSize, lineHeight = RideUiTokens.rideRailStatusLineHeight,
    letterSpacing = androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp)
)

/** Rail status is independent of the user's placed Clock and Battery widgets. */
@Composable
internal fun RideRailTimeDate() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1_000L - System.currentTimeMillis() % 1_000L)
        }
    }
    // New formatters reflect time-zone changes while Ride remains open.
    val locale = LocalLocale.current.platformLocale
    val time = SimpleDateFormat("HH:mm", locale).format(now)
    val day = SimpleDateFormat("dd", locale).format(now)
    val month = SimpleDateFormat("MMM", Locale.ENGLISH).format(now).uppercase(Locale.ENGLISH)
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RideUiTokens.widgetPadding),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$time, $day-$month" }) {
        val style = rideRailTextStyle()
        Text(time, style = style, maxLines = 1, softWrap = false)
        Text("$day $month", style = style,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = RideUiTokens.rideRailDateOpacity),
            maxLines = 1, softWrap = false)
    }
}

@Composable
internal fun RideRailBattery() {
    val context = LocalContext.current
    var charging by remember(context) { mutableStateOf(false) }
    var percent by remember(context) { mutableStateOf<Int?>(null) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                charging = (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
                percent = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else null
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose { context.unregisterReceiver(receiver) }
    }
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RideUiTokens.rideRailItemGap),
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = (percent?.let { "Battery $it percent" } ?: "Battery unavailable") +
                if (charging) ", charging" else ""
        }) {
        val icon = if (charging) PhosphorIcons.Fill.Lightning else when (percent ?: -1) {
            in 0..10 -> PhosphorIcons.Fill.BatteryEmpty
            in 11..30 -> PhosphorIcons.Fill.BatteryLow
            in 31..60 -> PhosphorIcons.Fill.BatteryMedium
            in 61..90 -> PhosphorIcons.Fill.BatteryHigh
            in 91..100 -> PhosphorIcons.Fill.BatteryFull
            else -> PhosphorIcons.Fill.BatteryEmpty
        }
        Icon(icon, contentDescription = null, modifier = Modifier.size(with(LocalDensity.current) { RideUiTokens.rideRailBatteryIconSize.toDp() })
            .rotate(if (charging) 0f else -90f))
        Text(percent?.let { "$it%" } ?: "—", style = rideRailTextStyle(), maxLines = 1, softWrap = false)
    }
}
