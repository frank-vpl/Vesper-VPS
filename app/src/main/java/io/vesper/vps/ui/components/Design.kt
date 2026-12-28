package io.vesper.vps.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import io.vesper.vps.R
import io.vesper.vps.domain.*

private val Dark = darkColorScheme(
    primary = Color(0xFF61E1B1), onPrimary = Color(0xFF082C26),
    primaryContainer = Color(0xFF173F3C), onPrimaryContainer = Color(0xFF9AF7D4),
    secondary = Color(0xFFF6C77C), onSecondary = Color(0xFF38260C),
    secondaryContainer = Color(0xFF2C344C), onSecondaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF101322), onBackground = Color(0xFFF4F6FF),
    surface = Color(0xFF101322), onSurface = Color(0xFFF4F6FF),
    surfaceVariant = Color(0xFF262D45), onSurfaceVariant = Color(0xFFA9B3CF),
    surfaceContainerLowest = Color(0xFF0D101D), surfaceContainerLow = Color(0xFF161A2C),
    surfaceContainer = Color(0xFF1B2034), surfaceContainerHigh = Color(0xFF232A41),
    surfaceContainerHighest = Color(0xFF2A334F),
    outline = Color(0xFF76829F), outlineVariant = Color(0xFF303952), error = Color(0xFFFF9DA3)
)
private val Light = lightColorScheme(
    primary = Color(0xFF00684F), onPrimary = Color.White,
    primaryContainer = Color(0xFFBDF4DF), onPrimaryContainer = Color(0xFF054535),
    secondary = Color(0xFF915906), secondaryContainer = Color(0xFFDFE8FC), onSecondaryContainer = Color(0xFF24334F),
    background = Color(0xFFF2F5FB), onBackground = Color(0xFF162039),
    surface = Color(0xFFF7F9FF), onSurface = Color(0xFF162039),
    surfaceVariant = Color(0xFFE3E9F5), onSurfaceVariant = Color(0xFF505D76),
    surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEAF0FA),
    surfaceContainerHighest = Color(0xFFE1E9F7), outline = Color(0xFF7987A2), outlineVariant = Color(0xFFD8E1F0)
)
@Composable fun VesperTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = appearance == Appearance.DARK || (appearance == Appearance.SYSTEM && androidx.compose.foundation.isSystemInDarkTheme())
    MaterialTheme(colorScheme = if (dark) Dark else Light,
        shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(26.dp)),
        content = content)
}

@Composable fun tr(@StringRes id: Int) = stringResource(id)
@Composable fun Ltr(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}
@Composable fun LargeHeading(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}
@Composable fun SectionHeading(title: String, action: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        action?.invoke()
    }
}
@Composable fun OsIcon(os: Os, size: Dp = 44.dp) {
    val color = Color(os.color)
    Box(Modifier.size(size).clip(RoundedCornerShape(13.dp)).background(color.copy(alpha = .16f))
        .border(1.dp, color.copy(alpha = .35f), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
        when (os) {
            Os.UBUNTU -> Icon(Icons.Outlined.DonutLarge, os.display, tint = color, modifier = Modifier.size(size * .58f))
            Os.WINDOWS -> Icon(Icons.Outlined.Window, os.display, tint = color, modifier = Modifier.size(size * .55f))
            Os.ROUTER -> Icon(Icons.Outlined.Router, os.display, tint = color, modifier = Modifier.size(size * .55f))
            Os.ANDROID -> Icon(Icons.Outlined.Android, os.display, tint = color, modifier = Modifier.size(size * .55f))
            else -> Text(os.mark, color = color, fontSize = (size.value * .40f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
@Composable fun Dot(color: Color) {
    Box(Modifier.size(7.dp).clip(CircleShape).background(color))
}
@Composable fun stateLabel(state: ConnectionState): String = tr(when (state) {
    ConnectionState.CONNECTING -> R.string.connecting
    ConnectionState.CONNECTED -> R.string.connected
    ConnectionState.WAITING -> R.string.waiting_network
    ConnectionState.RECONNECTING -> R.string.reconnecting
    ConnectionState.TRUST_REQUIRED -> R.string.trust_required
    ConnectionState.ERROR -> R.string.failed
    ConnectionState.CLOSED -> R.string.closed
})
@Composable fun StatusPill(state: ConnectionState) {
    val c = when (state) {
        ConnectionState.CONNECTED -> MaterialTheme.colorScheme.primary
        ConnectionState.ERROR -> MaterialTheme.colorScheme.error
        ConnectionState.CLOSED -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.secondary
    }
    Row(Modifier.clip(CircleShape).background(c.copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(c); Text(stateLabel(state), color = c, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
@Composable fun EmptyState(icon: ImageVector, title: String, detail: String? = null, action: @Composable (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp)) }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (detail != null) Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        action?.invoke()
    }
}
@Composable fun InfoCard(icon: ImageVector, title: String, detail: String, action: @Composable (() -> Unit)? = null) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            action?.invoke()
        }
    }
}
@Composable fun ConfirmDialog(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit, confirmLabel: String = tr(R.string.confirm)) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } })
}
@Composable fun ListLine(icon: ImageVector, title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}
