package com.inferno.gallery.ui

import com.inferno.gallery.ui.utils.rubberSpring
import com.inferno.gallery.ui.utils.bounceClick
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.inferno.gallery.R
import com.inferno.gallery.data.NativeTimelineItem
import com.inferno.gallery.ui.utils.tick
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class TimelineScale(val labelRes: Int) {
    YEARS(R.string.scale_years),
    MONTHS(R.string.scale_months),
    ALL(R.string.scale_all)
}

private data class PeriodCard(val title: String, val cover: NativeTimelineItem.Media, val firstIndex: Int)

/** Years / Months overview. Newest is at the bottom, like the grid. */
@Composable
fun TimelineCards(
    items: List<NativeTimelineItem>,
    scale: TimelineScale,
    contentPadding: PaddingValues,
    onOpen: (Int) -> Unit
) {
    val cards = remember(items, scale) {
        val format = DateTimeFormatter.ofPattern(if (scale == TimelineScale.YEARS) "yyyy" else "LLLL yyyy")
        val zone = ZoneId.systemDefault()
        val result = LinkedHashMap<String, PeriodCard>()
        items.forEachIndexed { index, item ->
            if (item is NativeTimelineItem.Media) {
                val title = Instant.ofEpochSecond(item.dateAdded).atZone(zone).format(format)
                    .replaceFirstChar { it.uppercase() }
                val old = result[title]
                // cover is the latest photo of the period, the jump target is its first one
                result[title] = PeriodCard(title, item, old?.firstIndex ?: index)
            }
        }
        result.values.toList().asReversed()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        reverseLayout = true,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 64.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom)
    ) {
        items(cards, key = { it.title }) { card ->
            val appear = remember { Animatable(0.82f) }
            LaunchedEffect(Unit) { appear.animateTo(1f, rubberSpring()) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .graphicsLayer {
                        scaleX = appear.value
                        scaleY = appear.value
                    }
                    .bounceClick { onOpen(card.firstIndex) }
                    .clip(RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = card.cover.uriString,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = card.title,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                        .padding(20.dp)
                )
            }
        }
    }
}

@Composable
fun TimelineScaleSwitcher(
    selected: TimelineScale,
    onSelect: (TimelineScale) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        shadowElevation = 2.dp
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            TimelineScale.entries.forEach { scale ->
                val active = scale == selected
                val background by animateColorAsState(
                    if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    label = "scaleBackground"
                )
                Text(
                    text = stringResource(scale.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .bounceClick { if (!active) onSelect(scale) }
                        .clip(CircleShape)
                        .background(background)
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}
