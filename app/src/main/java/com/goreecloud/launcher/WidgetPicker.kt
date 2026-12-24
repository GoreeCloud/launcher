package com.goreecloud.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.ui.graphics.luminance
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


/** One app and its widgets. Closed groups keep a long list short; a search opens what it finds. */
private data class WidgetGroup(val pkg:String,val app:String,val choices:List<WidgetChoice>)
/** A built-in item. [note] says where it is now; [action] is null while it is already on this page. */
internal data class BuiltInWidget(val title:String,val detail:String,val glyph:String,val action:(()->Unit)?)

/** Home cells a widget needs at least, the way Android sizes them. */
internal object WidgetCells {
    fun of(dp:Int)=((dp.coerceAtLeast(1)+30+69)/70).coerceAtLeast(1)
    fun label(width:Int,height:Int)="${of(width)} × ${of(height)}"
}

@Composable
internal fun WidgetPickerDialog(
    providers: List<AppWidgetProviderInfo>,
    management: List<Pair<String, () -> Unit>>,
    builtIn: List<BuiltInWidget>,
    home: String,
    hasFreeSlot: Boolean,
    glyph: @Composable (String, Color) -> Unit,
    close: () -> Unit,
    add: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    val manager = context.packageManager
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    val choices = remember(providers, manager) {
        providers.map { info ->
            val pkg = info.provider.packageName
            val app = runCatching { manager.getApplicationLabel(manager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            val label = runCatching { info.loadLabel(manager) }.getOrDefault(app).ifBlank { app }
            WidgetChoice(info, label, app)
        }
    }
    val visible = remember(query, choices) { choices.filter { WidgetPickerSearch.matches(query, it.label, it.app, it.provider.provider.packageName) } }
    val groups = remember(visible) { visible.groupBy { it.provider.provider.packageName }.map { (pkg, list) -> WidgetGroup(pkg, list.first().app, list) }.sortedBy { it.app.lowercase() } }
    val own = builtIn.filter { WidgetPickerSearch.matches(query, it.title, "GoreeCloud", it.detail) }
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val dialogWindow=(LocalView.current.parent as? DialogWindowProvider)?.window
        val lightBars=scheme.background.luminance()>.5f
        SideEffect {
            dialogWindow?.let { w -> WindowInsetsControllerCompat(w,w.decorView).apply { isAppearanceLightStatusBars=lightBars;isAppearanceLightNavigationBars=lightBars } }
        }
        Surface(Modifier.fillMaxSize(), color = scheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Widgets", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        Text(home, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                    IconButton(onClick = close, modifier = Modifier.semantics { contentDescription = "Close widgets" }) { glyph("close", scheme.onSurface) }
                }
                LauncherSearchField(query, { query = it.take(120) }, Modifier.fillMaxWidth().padding(bottom = 4.dp), "Find widgets",
                    { glyph("search", scheme.onSurfaceVariant) },
                    { if (query.isNotEmpty()) IconButton(onClick = { query = "" }, modifier = Modifier.semantics { contentDescription = "Clear widget search" }) { glyph("close", scheme.onSurfaceVariant) } })
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (management.isNotEmpty() && query.isBlank()) {
                        item { PickerHeading("On this page") }
                        items(management.size) { index ->
                            val (label, action) = management[index]
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = action).heightIn(min = 52.dp).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                glyph(if (label.startsWith("Remove")) "trash" else "move", scheme.onSurfaceVariant)
                                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    if (own.isNotEmpty()) {
                        item { PickerHeading("GoreeCloud") }
                        items(own.size, key = { "own:" + own[it].title }) { BuiltInRow(own[it], glyph) }
                    }
                    if (hasFreeSlot) {
                        item { PickerHeading(if (visible.size == 1) "1 available widget" else "${visible.size} available widgets") }
                        if (visible.isEmpty()) item {
                            Text(if (choices.isEmpty()) "No widgets available" else "No matching widgets", color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
                        }
                        items(groups.size, key = { "app:" + groups[it].pkg }) { index ->
                            val group = groups[index]
                            val expanded = query.isNotBlank() || open == group.pkg
                            Column(Modifier.fillMaxWidth()) {
                                WidgetGroupRow(group, expanded, glyph) { open = if (open == group.pkg) null else group.pkg }
                                if (expanded) LazyRow(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                    items(group.choices.size) { i -> val choice = group.choices[i];key(choice.provider.provider, choice.provider.profile) { WidgetPreviewItem(choice, group.choices.size == 1) { add(choice.provider) } } }
                                }
                            }
                        }
                    } else item {
                        Text("This page has the most widgets it can hold. Remove one, or choose another page.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable private fun PickerHeading(title: String) = SettingsSectionHeading(title, MaterialTheme.colorScheme.primary)

@Composable private fun BuiltInRow(item: BuiltInWidget, glyph: @Composable (String, Color) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val run = item.action
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).then(if (run != null) Modifier.clickable(role = Role.Button, onClick = run) else Modifier)
        .semantics(mergeDescendants = true) { contentDescription = if (run != null) "Add ${item.title}" else "${item.title}, on this page" }.heightIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(scheme.primaryContainer), contentAlignment = Alignment.Center) { glyph(item.glyph, scheme.onPrimaryContainer) }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        if (run != null) glyph("plus", scheme.primary) else Text("Added", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
    }
}

@Composable private fun WidgetGroupRow(group: WidgetGroup, expanded: Boolean, glyph: @Composable (String, Color) -> Unit, toggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val manager = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(null, group.pkg) { value = withContext(Dispatchers.IO) { runCatching { manager.getApplicationIcon(group.pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull() } }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = toggle)
        .semantics { stateDescription = if (expanded) "Open" else "Closed" }.heightIn(min = 60.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { icon?.let { Image(it, null, Modifier.size(40.dp)) } }
        Column(Modifier.weight(1f)) {
            Text(group.app, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (group.choices.size == 1) "1 widget" else "${group.choices.size} widgets", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        glyph(if (expanded) "up" else "down", scheme.onSurfaceVariant)
    }
}

@Composable private fun WidgetPreviewItem(choice: WidgetChoice, single: Boolean, add: () -> Unit) {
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
                    val scale = minOf(480f / w, 320f / h, 1f)
                    val bitmap=drawable.toBitmap((w * scale).toInt().coerceAtLeast(1),(h * scale).toInt().coerceAtLeast(1),android.graphics.Bitmap.Config.ARGB_8888)
                    val pixels=IntArray(bitmap.width*bitmap.height)
                    bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
                    WidgetPreview(bitmap.asImageBitmap(),WidgetPreviewContrast.darkBackdrop(pixels,lightPreviewColor,darkPreviewColor))
                }
            }.getOrNull()
        }
    }
    val size = with(density) { WidgetCells.label(info.minWidth.toDp().value.toInt(), info.minHeight.toDp().value.toInt()) }
    Column(Modifier.width(if (single) 300.dp else 210.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClick = add)
        .semantics(mergeDescendants = true) { contentDescription = "Add ${choice.label} from ${choice.app}" }.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val backdrop=when(preview?.darkBackdrop){true->Color(darkPreviewColor);false->Color(lightPreviewColor);null->scheme.surfaceContainerHigh}
        Box(Modifier.fillMaxWidth().height(124.dp).clip(RoundedCornerShape(20.dp)).background(backdrop).padding(10.dp), contentAlignment = Alignment.Center) {
            val image = preview?.bitmap
            if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else Text(choice.label, style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(choice.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(size, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
    }
}
