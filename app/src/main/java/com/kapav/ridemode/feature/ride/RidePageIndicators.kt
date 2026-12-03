package com.kapav.ridemode.feature.ride

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.kapav.ridemode.core.database.PageWithWidgets
import com.kapav.ridemode.core.ui.theme.RideThinTitleFontFamily
import com.kapav.ridemode.core.ui.theme.RideUiTokens

/** Stable page identities and natural label widths avoid swapping and resizing whole rows. */
@Composable
internal fun RidePageIndicators(pages: List<PageWithWidgets>, selectedPage: Int,
    enabled: Boolean, reducedMotion: Boolean, onSelect: (Int) -> Unit) {
    val list = rememberLazyListState()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val currentStyle = MaterialTheme.typography.titleMedium
    val adjacentStyle = currentStyle.copy(fontFamily = RideThinTitleFontFamily, fontWeight = FontWeight.Light)
    // Reserve the larger of both styles so selection changes cannot shift neighboring labels.
    val widths = pages.map { page ->
        val name = AnnotatedString(page.page.name)
        val textWidth = maxOf(
            measurer.measure(name, style = currentStyle, softWrap = false, maxLines = 1).size.width,
            measurer.measure(name, style = adjacentStyle, softWrap = false, maxLines = 1).size.width)
        with(density) {
            (textWidth.toDp() + RideUiTokens.widgetPadding * 2).coerceAtLeast(RideUiTokens.minimumTouchTarget)
        }
    }
    BoxWithConstraints(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        val viewport = with(density) { maxWidth.roundToPx() }
        LaunchedEffect(selectedPage, pages.map { it.page.id to it.page.name }, viewport, widths, reducedMotion) {
            if (pages.isNotEmpty() && viewport > 0) {
                val index = selectedPage.coerceIn(pages.indices)
                val offset = with(density) { ((widths[index].roundToPx() - viewport) / 2).coerceAtMost(0) }
                if (reducedMotion) list.scrollToItem(index, offset)
                else list.animateScrollToItem(index, offset)
            }
        }
        LazyRow(state = list, userScrollEnabled = enabled, modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(RideUiTokens.rideRailItemGap),
            contentPadding = PaddingValues(horizontal = RideUiTokens.widgetPadding)) {
            itemsIndexed(pages, key = { _, page -> page.page.id }) { index, page ->
                val current = selectedPage == index
                val opacity by animateFloatAsState(
                    if (current) RideUiTokens.pageIndicatorCurrentOpacity else RideUiTokens.pageIndicatorAdjacentOpacity,
                    tween(if (reducedMotion) 0 else RideUiTokens.pageIndicatorTransitionMillis), label = "Page emphasis")
                TextButton(onClick = { onSelect(index) }, enabled = enabled,
                    modifier = Modifier.width(widths[index]).height(RideUiTokens.rideRailHeight).semantics {
                        selected = current
                        contentDescription = if (current) "Current page ${page.page.name}" else "Go to page ${page.page.name}"
                    }, colors = ButtonDefaults.textButtonColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    contentPadding = PaddingValues(horizontal = RideUiTokens.widgetPadding)) {
                    Text(page.page.name, style = if (current) currentStyle else adjacentStyle,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = opacity),
                        maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
