package com.example.rezeptplan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import java.io.File

/**
 * Rezeptbild aus dem lokalen Cache (`context.filesDir`), geladen mit Coil.
 * Fehlt das Bild (noch), erscheint ein neutraler Platzhalter mit Besteck-Symbol.
 */
@Composable
fun RecipeImage(
    imagePath: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    iconSize: Dp = 40.dp,
) {
    val file = imagePath?.let(::File)?.takeIf { it.isFile }
    Box(modifier = modifier.clip(shape)) {
        if (file == null) {
            ImageFallback(iconSize)
        } else {
            SubcomposeAsyncImage(
                model = file,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { ImageFallback(iconSize) },
                error = { ImageFallback(iconSize) },
            )
        }
    }
}

@Composable
private fun ImageFallback(iconSize: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Restaurant,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(iconSize),
        )
    }
}
