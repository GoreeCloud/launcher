package com.goreecloud.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ephemeral local filtering; no history, network or widget instance allocation. */
internal object WidgetPickerSearch {
    fun matches(query: String, label: String, app: String, packageName: String): Boolean {
        val fields = listOf(label, app, packageName).map(UniversalSearch::normalize)
        return UniversalSearch.normalize(query).split(' ').filter { it.isNotBlank() }
            .all { term -> fields.any { it.contains(term) } }
    }
}

private data class WidgetChoice(val provider: AppWidgetProviderInfo, val label: String, val app: String)

@Composable
internal fun WidgetPickerDialog(
    providers: List<AppWidgetProviderInfo>,
    management: List<Pair<String, () -> Unit>>,
    hasFreeSlot: Boolean,
    close: () -> Unit,
    add: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    val manager = context.packageManager
    var query by remember { mutableStateOf("") }
    val choices = remember(providers, manager) {
        providers.map { info ->
            val pkg = info.provider.packageName
            val app = runCatching { manager.getApplicationLabel(manager.getApplicationInfo(pkg, 0)).toString() }
                .getOrDefault(pkg)
            val label = runCatching { info.loadLabel(manager) }.getOrDefault(app).ifBlank { app }
            WidgetChoice(info, label, app)
        }
    }
    val visible = remember(query, choices) {
        choices.filter { WidgetPickerSearch.matches(query, it.label, it.app, it.provider.provider.packageName) }
    }
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (hasFreeSlot) "Add or manage widgets" else "Manage widgets") },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasFreeSlot) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it.take(120) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Find widgets") },
                        shape = RoundedCornerShape(18.dp), singleLine = true,
                        trailingIcon = {
                            if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
                        }
                    )
                    Text(
                        if (visible.size == 1) "1 available widget" else "${visible.size} available widgets",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
                    )
                } else {
                    Text("Both widget positions are occupied. Manage or remove an existing widget to make room.",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    if (management.isNotEmpty()) {
                        item { Text("On this page", style = MaterialTheme.typography.labelLarge, color = scheme.primary) }
                        items(management.size) { index ->
                            val (label, action) = management[index]
                            TextButton(onClick = action, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(label, Modifier.fillMaxWidth())
                            }
                        }
                    }
                    if (hasFreeSlot) {
                        item {
                            Text("Available widgets", style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        if (visible.isEmpty()) item {
                            Text(if (choices.isEmpty()) "No widgets available" else "No matching widgets",
                                color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        items(visible.size) { index ->
                            val choice = visible[index]
                            key(choice.provider.provider, choice.provider.profile) {
                                WidgetChoiceRow(choice) { add(choice.provider) }
                            }
                            HorizontalDivider(color = scheme.outlineVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } }
    )
}

@Composable
private fun WidgetChoiceRow(choice: WidgetChoice, add: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val info = choice.provider
    val scheme = MaterialTheme.colorScheme
    // Read only the provider's static preview resource. Never bind or inflate RemoteViews for preview.
    val preview by produceState<ImageBitmap?>(null, info, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (info.previewImage == 0) null
                else info.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)?.let { drawable ->
                    val w = drawable.intrinsicWidth.coerceAtLeast(1)
                    val h = drawable.intrinsicHeight.coerceAtLeast(1)
                    val scale = minOf(160f / w, 100f / h, 1f)
                    drawable.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1)).asImageBitmap()
                }
            }.getOrNull()
        }
    }
    val width = with(density) { info.minWidth.toDp().value.toInt() }
    val height = with(density) { info.minHeight.toDp().value.toInt() }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(12.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.size(72.dp)) {
            Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
                val image = preview
                if (image != null) Image(image, null, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Fit)
                else Text("Widget", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(choice.label, style = MaterialTheme.typography.titleSmall)
            Text(choice.app, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            if (width > 0 && height > 0) Text("Minimum ${width} × ${height} dp", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            TextButton(onClick = add, modifier = Modifier.heightIn(min = 48.dp).semantics {
                contentDescription = "Add ${choice.label} from ${choice.app}"
            }) { Text("Add widget") }
        }
    }
}
