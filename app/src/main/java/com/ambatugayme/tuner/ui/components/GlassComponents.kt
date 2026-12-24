package com.ambatugayme.tuner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.ambatugayme.tuner.ui.theme.LocalThemeVisuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    highEmphasis: Boolean = false,
    alphaOverride: Float? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val visuals = LocalThemeVisuals.current
    val base = if (highEmphasis) MaterialTheme.colorScheme.surfaceContainerHigh
    else MaterialTheme.colorScheme.surfaceContainer
    val effectiveAlpha = (alphaOverride ?: visuals.cardAlpha).coerceIn(0.45f, 1f)
    val shape = RoundedCornerShape(visuals.cornerRadiusDp.dp)
    val stroke = BorderStroke(
        width = 1.dp,
        color = borderColor ?: Color.White.copy(alpha = if (visuals.isAmoled) 0.14f else 0.11f)
    )
    val contentCol = MaterialTheme.colorScheme.onSurface

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = base.copy(alpha = effectiveAlpha),
            contentColor = contentCol,
            border = stroke
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = base.copy(alpha = effectiveAlpha),
            contentColor = contentCol,
            border = stroke
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun GlassPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun InfoIconButton(title: String, message: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = modifier.size(30.dp)) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(title) },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Got it") } }
        )
    }
}

@Composable
fun AppIconAvatar(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val iconBmp by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName).toBitmap(144, 144).asImageBitmap()
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape((size.value * 0.25f).dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        val bmp = iconBmp
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = packageName, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = packageName,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun SectionHeading(title: String, infoTitle: String? = null, infoBody: String? = null) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        if (infoTitle != null && infoBody != null) {
            InfoIconButton(title = infoTitle, message = infoBody, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}
