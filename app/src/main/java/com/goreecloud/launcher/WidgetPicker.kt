package com.goreecloud.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ephemeral local filtering; no history, network or widget instance allocation. */
internal object WidgetPickerSearch {
    // Preserve the application name when it adds information, but avoid duplicate labels.
    fun secondaryLabel(label: String, app: String): String? =
        app.takeIf { it.isNotBlank() && !it.trim().equals(label.trim(), ignoreCase = true) }

    fun matches(query: String, label: String, app: String, packageName: String): Boolean {
        val fields = listOf(label, app, packageName).map(UniversalSearch::normalize)
        return UniversalSearch.normalize(query).split(' ').filter { it.isNotBlank() }
            .all { term -> fields.any { it.contains(term) } }
    }
}

private data class WidgetChoice(val provider: AppWidgetProviderInfo, val label: String, val app: String)
private data class WidgetPreview(val bitmap:ImageBitmap,val darkBackdrop:Boolean?)

/** Contrast is chosen from visible preview pixels, never by recoloring provider content.
 * Opaque or empty previews retain the current theme. */
internal object WidgetPreviewContrast {
    private fun linear(v:Int):Double {
        val x=v/255.0
        return if(x<=.04045)x/12.92 else Math.pow((x+.055)/1.055,2.4)
    }
    private fun luminance(rgb:Int)=.2126*linear((rgb ushr 16) and 255)+
        .7152*linear((rgb ushr 8) and 255)+.0722*linear(rgb and 255)
    private fun contrast(a:Double,b:Double)=(maxOf(a,b)+.05)/(minOf(a,b)+.05)
    fun darkBackdrop(pixels:IntArray,lightColor:Int,darkColor:Int):Boolean? {
        if(pixels.isEmpty())return null
        val light=luminance(lightColor)
        val dark=luminance(darkColor)
        var transparent=0
        var weight=0.0
        var lightScore=0.0
        var darkScore=0.0
        for(pixel in pixels){
            val alpha=(pixel ushr 24) and 255
            if(alpha<128)transparent++
            if(alpha<64)continue
            val a=alpha/255.0
            val l=luminance(pixel)
            // Approximate contrast after alpha compositing in linear light.
            lightScore+=a*contrast(a*l+(1-a)*light,light)
            darkScore+=a*contrast(a*l+(1-a)*dark,dark)
            weight+=a
        }
        if(weight==0.0||transparent.toLong()*20<pixels.size)return null
        return darkScore>lightScore
    }
}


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
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val dialogWindow=(LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { w ->
                WindowInsetsControllerCompat(w,w.decorView).apply {
                    isAppearanceLightStatusBars=false
                    isAppearanceLightNavigationBars=false
                }
            }
        }
        val barSurface=colorResource(R.color.gc_dark_surface)
        Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(), color = scheme.background
        ) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (hasFreeSlot) "Add or manage widgets" else "Manage widgets",
                        Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = close, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
                }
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
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                } else {
                    Text("Both widget positions are occupied. Manage or remove an existing widget to make room.",
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp))
                }
                HorizontalDivider(color = scheme.outlineVariant)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (management.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { Text("On this page", style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary, modifier = Modifier.padding(vertical = 8.dp)) }
                        items(management.size, span = { GridItemSpan(maxLineSpan) }) { index ->
                            val (label, action) = management[index]
                            TextButton(onClick = action, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(label, Modifier.fillMaxWidth())
                            }
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) { HorizontalDivider(color = scheme.outlineVariant) }
                    }
                    if (hasFreeSlot) {
                        if (visible.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(if (choices.isEmpty()) "No widgets available" else "No matching widgets",
                                color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        items(visible.size) { index ->
                            val choice = visible[index]
                            key(choice.provider.provider, choice.provider.profile) {
                                WidgetChoiceRow(choice) { add(choice.provider) }
                            }
                        }
                    }
                }
            }
        }
        SystemBarContrastScrims(barSurface,status=true)
        }
    }
}

@Composable
private fun WidgetChoiceRow(choice: WidgetChoice, add: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val info = choice.provider
    val scheme = MaterialTheme.colorScheme
    // Read only the provider's static preview resource. Never bind or inflate RemoteViews for preview.
    val lightPreviewColor=colorResource(R.color.gc_light_surfaceRaised).toArgb()
    val darkPreviewColor=colorResource(R.color.gc_dark_surfaceRaised).toArgb()
    val preview by produceState<WidgetPreview?>(null, info, lightPreviewColor, darkPreviewColor) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (info.previewImage == 0) null
                else info.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)?.let { drawable ->
                    val w = drawable.intrinsicWidth.coerceAtLeast(1)
                    val h = drawable.intrinsicHeight.coerceAtLeast(1)
                    val scale = minOf(320f / w, 200f / h, 1f)
                    val bitmap=drawable.toBitmap((w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),android.graphics.Bitmap.Config.ARGB_8888)
                    val pixels=IntArray(bitmap.width*bitmap.height)
                    bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
                    WidgetPreview(bitmap.asImageBitmap(),WidgetPreviewContrast.darkBackdrop(pixels,lightPreviewColor,darkPreviewColor))
                }
            }.getOrNull()
        }
    }
    val width = with(density) { info.minWidth.toDp().value.toInt() }
    val height = with(density) { info.minHeight.toDp().value.toInt() }
    Surface(shape = MaterialTheme.shapes.large, color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val previewBackground=when(preview?.darkBackdrop){
                true->Color(darkPreviewColor)
                false->Color(lightPreviewColor)
                null->scheme.surfaceContainerHigh
            }
            Surface(shape = MaterialTheme.shapes.medium, color = previewBackground,
                modifier = Modifier.fillMaxWidth().height(82.dp)) {
                Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                    val image = preview?.bitmap
                    if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else Text("No preview", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
            Text(choice.label, style = MaterialTheme.typography.titleSmall, minLines = 2,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            WidgetPickerSearch.secondaryLabel(choice.label, choice.app)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            } ?: Spacer(Modifier.height(16.dp))
            if (width > 0 && height > 0) Text("Minimum ${width} × ${height} dp",
                style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            TextButton(onClick = add, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics {
                contentDescription = "Add ${choice.label} from ${choice.app}"
            }) { Text("Add widget") }
        }
    }
}
