package io.vesper.vps.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.R
import io.vesper.vps.domain.Appearance
import io.vesper.vps.domain.Os
import io.vesper.vps.domain.ServerMetrics
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*
import kotlinx.coroutines.CancellationException
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val missing = "—"
private fun fixed(value: Double, digits: Int = 1): String =
    if (value < 0) missing else String.format(Locale.ROOT, "%.${digits}f", value)
private fun percent(value: Double) = if (value < 0) missing else fixed(value) + "%"
private fun fraction(used: Double, total: Double) =
    if (used < 0 || total <= 0 || used > total) -1.0 else used * 100.0 / total

private fun bytes(value: Double): String {
    if (value < 0) return missing
    val units = listOf("B", "KiB", "MiB", "GiB", "TiB", "PiB", "EiB")
    var n = value
    var i = 0
    while (n >= 1024 && i < units.lastIndex) { n /= 1024; i++ }
    return fixed(n, if (i == 0 || n >= 100) 0 else 1) + " " + units[i]
}
private fun rate(n: Double) = if (n < 0) missing else bytes(n) + "/s"
private fun capacity(used: Double, total: Double) =
    if (total < 0) missing else bytes(used) + " / " + bytes(total)

private fun distribution(m: ServerMetrics): Os = when (m.distributionId.lowercase()) {
    "rocky" -> Os.ROCKY
    "almalinux" -> Os.ALMA
    "amzn" -> Os.AMAZON
    "ol" -> Os.ORACLE
    "arch" -> Os.ARCH
    "linuxmint" -> Os.MINT
    "opensuse-leap", "opensuse-tumbleweed" -> Os.OPENSUSE
    else -> Os.entries.firstOrNull { it.name.equals(m.distributionId, true) }
        ?: Os.entries.firstOrNull { m.os.startsWith(it.display, true) } ?: Os.LINUX
}

@Composable internal fun MetricsPanel(id: String, model: VesperViewModel) {
    var sample by remember(id) { mutableStateOf<ServerMetrics?>(null) }
    var time by remember(id) { mutableStateOf("") }
    var busy by remember(id) { mutableStateOf(true) }
    var failed by remember(id) { mutableStateOf(false) }
    var request by remember(id) { mutableIntStateOf(0) }
    val context = LocalContext.current
    LaunchedEffect(id, request) {
        try {
            sample = model.ssh.metrics(id)
            time = android.text.format.DateFormat.getTimeFormat(context).format(Date())
            failed = false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true // Keep the last good sample on screen, with its original timestamp.
        } finally {
            busy = false
        }
    }
    Dashboard(sample, time, busy, failed) {
        if (!busy) { busy = true; failed = false; request++ }
    }
}

@Composable private fun Dashboard(
    sample: ServerMetrics?, time: String, busy: Boolean, failed: Boolean, refresh: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, bottom = 22.dp, top = 6.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tr(R.string.status), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(tr(R.string.metrics_detail), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
                if (time.isNotEmpty()) Text(time, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                FilledTonalIconButton(refresh, enabled = !busy) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.Refresh, tr(R.string.refresh))
                }
            }
        }
        if (failed) item {
            Surface(shape = MaterialTheme.shapes.medium, color = c.errorContainer) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.operation_failed), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = refresh) { Text(tr(R.string.retry)) }
                }
            }
        }
        if (sample == null && busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (sample != null) {
            val m = sample
            item { SystemSummary(m) }
            item {
                Surface(color = c.surfaceContainer, shape = MaterialTheme.shapes.large) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Gauge(tr(R.string.cpu), m.cpu, c.primary)
                            Gauge(tr(R.string.memory), fraction(m.memoryUsed, m.memoryTotal), c.tertiary)
                            Gauge(tr(R.string.disk), fraction(m.diskUsed, m.diskTotal), c.secondary)
                        }
                        HorizontalDivider(color = c.outlineVariant)
                        Text(tr(R.string.load), style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(m.load1, m.load5, m.load15).forEachIndexed { index, load ->
                                Column(Modifier.weight(1f).background(c.surfaceContainerHigh, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 6.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Ltr { Text(fixed(load, 2), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                    Text(listOf(1, 5, 15)[index].toString() + " " + tr(R.string.minutes_short),
                                        style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            item {
                DetailCard(Icons.Outlined.Memory, tr(R.string.processor)) {
                    if (m.model.isNotBlank()) SelectionContainer {
                        Ltr { Text(m.model, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                    }
                    if (m.vendor.isNotBlank()) Reading(tr(R.string.cpu_vendor), m.vendor)
                    Reading(tr(R.string.logical_cpus), m.logical.takeIf { it > 0 }?.toString() ?: missing)
                    if (m.cores > 0) Reading(tr(R.string.cpu_cores), m.cores.toString())
                    if (m.mhz > 0) Reading(tr(R.string.cpu_clock), fixed(m.mhz, 0) + " MHz")
                    if (m.cache.isNotEmpty()) Reading(tr(R.string.cpu_cache), m.cache)
                    Reading(tr(R.string.cpu_busy), percent(m.cpu))
                    Reading(tr(R.string.io_wait), percent(m.ioWait))
                    Reading(tr(R.string.cpu_steal), percent(m.steal))
                    if (m.tasks.isNotBlank()) Reading(tr(R.string.tasks), m.tasks.replace("/", " / "))
                }
            }
            item {
                DetailCard(Icons.Outlined.Storage, tr(R.string.resources_title)) {
                    Reading(tr(R.string.memory), capacity(m.memoryUsed, m.memoryTotal))
                    Reading(tr(R.string.ram_available), bytes(m.memoryAvailable))
                    Reading(tr(R.string.swap), if (m.swapTotal == 0.0) tr(R.string.none) else capacity(m.swapUsed, m.swapTotal))
                    HorizontalDivider(color = c.outlineVariant)
                    Reading(tr(R.string.root_disk), capacity(m.diskUsed, m.diskTotal))
                    Reading(tr(R.string.disk_available), bytes(m.diskAvailable))
                }
            }
            item {
                DetailCard(Icons.Outlined.SwapVert, tr(R.string.network_traffic)) {
                    Reading(tr(R.string.received), bytes(m.received))
                    Reading(tr(R.string.sent_total), bytes(m.sent))
                    Reading(tr(R.string.download), rate(m.receiveRate))
                    Reading(tr(R.string.upload), rate(m.sendRate))
                }
            }
        }
    }
}

@Composable private fun SystemSummary(m: ServerMetrics) {
    val c = MaterialTheme.colorScheme
    val uptime = if (m.uptimeSeconds < 0) missing else {
        val days = m.uptimeSeconds / 86400
        val clock = android.text.format.DateUtils.formatElapsedTime(m.uptimeSeconds % 86400)
        if (days == 0L) clock else "$days " + tr(R.string.day_short) + "  " + clock
    }
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(c.primaryContainer, c.surfaceContainer)),
        MaterialTheme.shapes.large).padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OsIcon(distribution(m), 46.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr(R.string.os), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                SelectionContainer { Ltr { Text(m.os.ifBlank { missing }, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold) } }
            }
        }
        HorizontalDivider(color = c.onSurface.copy(alpha = .12f))
        Reading(tr(R.string.kernel), m.kernel)
        Reading(tr(R.string.architecture), m.arch)
        Reading(tr(R.string.uptime), uptime)
    }
}

@Composable private fun RowScope.Gauge(label: String, value: Double, color: Color) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = .09f)
    val ink = if (value >= 90) MaterialTheme.colorScheme.error else color
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(horizontal = 4.dp).sizeIn(maxWidth = 90.dp, maxHeight = 90.dp)
            .fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(track, 135f, 270f, false, style = stroke)
                if (value > 0) drawArc(ink, 135f, 270f * value.toFloat().coerceIn(0f, 100f) / 100f, false, style = stroke)
            }
            Ltr {
                Text(if (value < 0) missing else value.roundToInt().toString() + "%", fontWeight = FontWeight.Bold,
                    fontSize = 16.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable private fun DetailCard(icon: ImageVector, title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(color = c.surfaceContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Icon(icon, null, tint = c.primary, modifier = Modifier.size(21.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.primary, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable private fun Reading(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Text(label, Modifier.weight(.42f), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.weight(.58f), contentAlignment = Alignment.TopEnd) {
            SelectionContainer {
                Ltr { Text(value.ifBlank { missing }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 390, heightDp = 840)
@Composable private fun MetricsPreview() {
    val sample = remember {
        ServerMetrics.parse("""
            PRETTY_NAME=Ubuntu 24.04.2 LTS
            ID=ubuntu
            arch=x86_64
            kernel=6.8.0-52-generic
            model=AMD EPYC Processor
            online=4
            first=10 0 0 10 0 0 0 0
            last=33 0 3 84 0 0 0 0
            last_time=527208
            MemTotal=4194304
            MemAvailable=2156000
            diskTotal=83886080
            diskUsed=12058624
            load=0.32 0.14 0.22
            vesper_end=1
        """.trimIndent())
    }
    VesperTheme(Appearance.DARK) { Surface { Dashboard(sample, "11:02", false, false) {} } }
}
