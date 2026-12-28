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
    primary = Color(0xFF82E8C4), onPrimary = Color(0xFF073629),
    primaryContainer = Color(0xFF17463B), onPrimaryContainer = Color(0xFFB2F9DE),
    secondary = Color(0xFFF4CB89), onSecondary = Color(0xFF422B09),
    background = Color(0xFF101719), onBackground = Color(0xFFEDF4F1),
    surface = Color(0xFF101719), onSurface = Color(0xFFEDF4F1),
    surfaceVariant = Color(0xFF273435), onSurfaceVariant = Color(0xFFAFBFBB),
    surfaceContainer = Color(0xFF1A2627), surfaceContainerHigh = Color(0xFF202D2F),
    outline = Color(0xFF51615F), outlineVariant = Color(0xFF33413F), error = Color(0xFFFFB4AB)
)
private val Light = lightColorScheme(
    primary = Color(0xFF006B52), onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F4DB), onPrimaryContainer = Color(0xFF07392B),
    secondary = Color(0xFF875D12), background = Color(0xFFF5FAF7), onBackground = Color(0xFF142522),
    surface = Color(0xFFF5FAF7), onSurface = Color(0xFF142522),
    surfaceVariant = Color(0xFFDCE9E4), onSurfaceVariant = Color(0xFF40524D),
    surfaceContainer = Color(0xFFE9F2EE), surfaceContainerHigh = Color(0xFFDFEBE5),
    outline = Color(0xFF71837C), outlineVariant = Color(0xFFC9D8D1)
)
@Composable fun VesperTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = appearance == Appearance.DARK || (appearance == Appearance.SYSTEM && androidx.compose.foundation.isSystemInDarkTheme())
    MaterialTheme(colorScheme = if (dark) Dark else Light,
        shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(30.dp)),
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
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
