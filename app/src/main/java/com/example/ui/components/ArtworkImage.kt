package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R

@Composable
fun ArtworkImage(
    artworkUri: String?,
    contentDescription: String = stringResource(R.string.cd_album_artwork),
    modifier: Modifier = Modifier,
    size: Dp? = null,
    cornerRadius: Dp = 14.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 1.5.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val sizedModifier = if (size != null) modifier.size(size) else modifier
    val context = LocalContext.current

    Surface(
        modifier = sizedModifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = borderColor?.let { BorderStroke(borderWidth, it) }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                placeholder = painterResource(R.drawable.img_artwork_fallback),
                error = painterResource(R.drawable.img_artwork_fallback),
                fallback = painterResource(R.drawable.img_artwork_fallback),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        }
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

fun formatListeningHours(totalMs: Long): String {
    val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        totalMinutes > 0L -> "${totalMinutes}m"
        else -> "${(totalMs / 1000L).coerceAtLeast(0L)}s"
    }
}
