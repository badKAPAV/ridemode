package com.kapav.ridemode.feature.ride

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.bold.MapPin
import com.kapav.ridemode.R
import com.kapav.ridemode.core.ui.components.FadeRideConfirmation
import com.kapav.ridemode.core.ui.components.RideConfirmationDialog
import com.kapav.ridemode.core.ui.theme.RideUiTokens

@Composable
internal fun IncomingLocationUi(state: IncomingLocationState, dismiss: () -> Unit, retry: () -> Unit,
    search: () -> Unit, choose: (IncomingDestination.Place) -> Unit, replace: () -> Unit) {
    FadeRideConfirmation(state.takeIf { it.replaceDeadline != null }) { shown, opacity, interactive ->
        RideConfirmationDialog(stringResource(R.string.incoming_location_replace),
            (shown.destination as? IncomingDestination.Point)?.label.orEmpty(), shown.replaceDeadline!!,
            stringResource(R.string.incoming_location_replace_action), PhosphorIcons.Bold.MapPin,
            dismiss, replace, opacity, interactive)
    }
    if (state.loading || state.choices.isNotEmpty() || state.error != null) {
        AlertDialog(onDismissRequest = dismiss,
            title = { Text(stringResource(if (state.error != null) R.string.incoming_location_error else if (state.choices.isNotEmpty()) R.string.incoming_location_choose else R.string.incoming_location_loading)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(RideUiTokens.widgetPadding)) {
                    if (state.loading) CircularProgressIndicator()
                    state.error?.let { Text(it) }
                    state.choices.forEach { place ->
                        OutlinedButton(onClick = { choose(place) }, modifier = Modifier.fillMaxWidth()
                            .heightIn(min = RideUiTokens.minimumTouchTarget)) { Text(place.label) }
                    }
                }
            },
            confirmButton = {
                if (state.error != null) TextButton(onClick = retry) { Text(stringResource(R.string.incoming_location_retry)) }
            },
            dismissButton = {
                Row {
                    if (state.error != null) TextButton(onClick = search) { Text(stringResource(R.string.incoming_location_search)) }
                    TextButton(onClick = dismiss) { Text(stringResource(R.string.incoming_location_cancel)) }
                }
            })
    }
}
