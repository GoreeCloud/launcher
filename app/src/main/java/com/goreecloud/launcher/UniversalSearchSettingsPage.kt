package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** General settings never receive credentials. The independent secure editor owns secret input. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UniversalSearchSettingsPage(
    mode:String,history:Boolean,calculator:Boolean,actions:Boolean,aiEnabled:Boolean,busy:Boolean,
    apps:Boolean,contacts:Boolean,shortcuts:Boolean,web:Boolean,contactsGranted:Boolean,shortcutGranted:Boolean,
    resultOrder:String,onResultOrder:(String)->Unit,
    standardBadges:Boolean,onStandardBadges:(Boolean)->Unit,
    resultFilters:Boolean,onResultFilters:(Boolean)->Unit,
    directAi:Boolean,onDirectAi:(Boolean)->Unit,
    onApps:(Boolean)->Unit,onContacts:(Boolean)->Unit,onShortcuts:(Boolean)->Unit,onWeb:(Boolean)->Unit,onContactPermission:()->Unit,
    webOrigin:String,onWebOrigin:(String)->Unit,
    onConfigure:()->Unit,onBack:()->Unit,onMode:(String)->Unit,onHistory:(Boolean)->Unit,
    conversions:Boolean,onConversions:(Boolean)->Unit,compactApps:Boolean,onCompactApps:(Boolean)->Unit,autoKeyboard:Boolean,onAutoKeyboard:(Boolean)->Unit,
    onCalculator:(Boolean)->Unit,onActions:(Boolean)->Unit
){
    val scheme=MaterialTheme.colorScheme
    SearchSettingsScaffold("Universal Search Settings",onBack,"Choose what search can access"){
        Surface(shape=MaterialTheme.shapes.large,color=scheme.primaryContainer,contentColor=scheme.onPrimaryContainer){
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text("Local by design",style=MaterialTheme.typography.titleMedium)
                Text("Search queries stay on this device unless you choose a connected service.",style=MaterialTheme.typography.bodyMedium)
            }
        }
        SearchSettingsGroup("Search options"){
            SearchSettingToggle("Apps","Installed visible apps",apps,onApps)
            SearchSettingToggle("Contacts",if(contactsGranted)"Device contacts · local only" else "Android permission required",contacts,onContacts)
            if(contacts&&!contactsGranted)TextButton(onClick=onContactPermission,modifier=Modifier.padding(horizontal=8.dp).heightIn(min=48.dp)){Text("Allow contacts access")}
            SearchSettingToggle("App shortcuts",if(shortcutGranted)"Native app actions" else "Requires default launcher access",shortcuts,onShortcuts)
            SearchSettingToggle("Calculator","Offline arithmetic",calculator,onCalculator)
            SearchSettingToggle("Unit conversions","Offline length, mass, time, temperature, volume and storage",conversions,onConversions)
            SearchSettingToggle("Device actions","Android settings shortcuts",actions,onActions)
        }
        SearchSettingsGroup("Connected search"){
            var serverDraft by remember(webOrigin){mutableStateOf(webOrigin)}
            SearchSettingToggle("Web search",if(webOrigin.isBlank())"Configure your own HTTPS SearXNG server first" else "Explicit browser search only",web){enabled->if(!enabled||webOrigin.isNotBlank())onWeb(enabled)}
            OutlinedTextField(serverDraft,{serverDraft=it.take(253)},Modifier.fillMaxWidth().padding(horizontal=14.dp),
                label={Text("Your SearXNG HTTPS origin")},placeholder={Text("https://search.example")},singleLine=true,shape=MaterialTheme.shapes.large,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Uri))
            Text("Use your own server or an explicitly authorized instance. Saving a server disables web search until you enable it again. No fallback.",Modifier.padding(horizontal=14.dp,vertical=6.dp),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
            FlowRow(Modifier.fillMaxWidth().padding(horizontal=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedButton(onClick={onWebOrigin(serverDraft)},enabled=WebSearchEngine.origin(serverDraft)!=null&&WebSearchEngine.origin(serverDraft)!=webOrigin){Text("Save server")}
                if(webOrigin.isNotBlank())TextButton(onClick={serverDraft="";onWebOrigin("")}){Text("Clear server")}
            }
        }
        SearchSettingsGroup("Appearance and results"){
            SearchSettingChoice("Result order",SearchOrder.labels,resultOrder,onResultOrder)
            SearchSettingChoice("Presentation",SearchPresentation.modes,mode,onMode)
            SearchSettingToggle("Limit apps to one row","Expand typed results when needed",compactApps,onCompactApps)
            SearchSettingToggle("Open keyboard automatically","Focus the query when Universal Search opens",autoKeyboard,onAutoKeyboard)
            SearchSettingToggle("Result filters","Filter typed searches by category",resultFilters,onResultFilters)
            SearchSettingToggle("Personal app badges","Off by default · Work badges always shown",standardBadges,onStandardBadges)
        }
        SearchSettingsGroup("Suggestions and privacy"){
            SearchSettingToggle("Local suggestions","Frequent and Recent · on-device",history,onHistory)
            Text("Turning off clears search-suggestion history only. Home and drawer use separate local launch counts. Searches are not saved or automatically sent.",Modifier.padding(start=14.dp,end=14.dp,bottom=12.dp),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        }
        SearchSettingsGroup("AI Support"){
            Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable(enabled=!busy,onClick=onConfigure).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text("Configure AI Support",style=MaterialTheme.typography.titleSmall)
                    Text(if(aiEnabled)"Configured" else "Disabled",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                }
                Text("›",style=MaterialTheme.typography.titleLarge,color=scheme.primary)
            }
            SearchSettingToggle("Send AI questions directly","Skip confirmation only when you tap Ask OpenRouter. Web AI still asks.",directAi,onDirectAi)
            Text("Credential entry is protected from screenshots. AI uses only the question you choose to send.",Modifier.padding(start=14.dp,end=14.dp,bottom=12.dp),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SearchSettingsScaffold(title:String,onBack:()->Unit,subtitle:String="",content:@Composable ColumnScope.()->Unit){
    val scheme=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(),color=scheme.background,contentColor=scheme.onBackground){
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
            Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp)){
                SettingsHeader(title,subtitle){TextButton(onClick=onBack){Text("Back")}}
            }
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter){
                Column(Modifier.widthIn(max=560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=12.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
            }
        }
    }
}
@Composable
private fun SearchSettingsGroup(title:String,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth()){
        SettingsSectionHeading(title)
        Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surfaceContainerLow){
            Column(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=4.dp),verticalArrangement=Arrangement.spacedBy(2.dp),content=content)
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchAiCredentialsPage(config:SearchAi.Config?,busy:Boolean,remembered:Boolean,onBack:()->Unit,
    onEnable:(SearchAi.Config,Boolean)->Unit,onDisable:()->Unit){
    val scheme=MaterialTheme.colorScheme
    var model by remember(config){mutableStateOf(config?.model?:SearchAi.DEFAULT_MODEL)}
    var token by remember(config){mutableStateOf(config?.token.orEmpty())}
    var rememberKey by remember(config){mutableStateOf(if(config==null)true else remembered)}
    var budget by remember(config){mutableStateOf<SearchAi.Budget?>(null)}
    var checking by remember{mutableStateOf(false)}
    var checkError by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val valid=SearchAi.valid(SearchAi.Config(model.trim(),token.trim()))
    SearchSettingsScaffold("AI Support configuration",onBack){
        Text("OpenRouter",style=MaterialTheme.typography.titleMedium,color=scheme.primary)
        Text(if(config!=null)"Configured" else "Disabled",style=MaterialTheme.typography.labelLarge)
        Text("Only explicitly approved questions are sent. Save your key encrypted on this device or use it for one search session.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        OutlinedTextField(model,{model=it.take(128);budget=null;checkError=false},Modifier.fillMaxWidth(),label={Text("Model ID")},shape=RoundedCornerShape(18.dp),singleLine=true,enabled=!busy&&!checking)
        OutlinedTextField(token,{token=it.take(4096);budget=null;checkError=false},Modifier.fillMaxWidth(),
            label={Text("OpenRouter API key")},shape=RoundedCornerShape(18.dp),
            visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
            singleLine=true,enabled=!busy&&!checking)
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            listOf("Auto" to SearchAi.DEFAULT_MODEL,"Free models" to SearchAi.FREE_MODEL,"Custom" to "").forEach{(label,id)->
                AssistChip(onClick={model=id},label={Text(label)},enabled=!busy&&!checking)
            }
        }
        SearchSettingToggle("Remember API key","Encrypted on this device only",rememberKey){if(!checking&&!busy)rememberKey=it}
        OutlinedButton(onClick={
            val candidate=SearchAi.Config(model.trim(),token.trim())
            checking=true;checkError=false;budget=null
            scope.launch{
                val result=withContext(Dispatchers.IO){runCatching{SearchAi.budget(candidate)}}
                checking=false;result.onSuccess{budget=it}.onFailure{checkError=true}
            }
        },enabled=valid&&!busy&&!checking,modifier=Modifier.fillMaxWidth()){Text(if(checking)"Checking…" else "Check key and budget")}
        if(checkError)Text("Key check failed. Verify your key and connection.",color=scheme.error)
        budget?.let{b->
            fun dollars(value:Double?)=value?.let{String.format(Locale.US,"$%.2f",it)}?:"Not set"
            Text("Key usage: "+dollars(b.used)+" · remaining: "+dollars(b.remaining)+" · limit: "+dollars(b.limit),style=MaterialTheme.typography.bodyMedium)
        }
        Text("Set hard spending limits in OpenRouter. Requests may incur charges. Free routing has limits and may be unavailable. Knowledge-only requests require ZDR routing; web tools have separate privacy terms. No relaxed retry.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        Button(onClick={onEnable(SearchAi.Config(model.trim(),token.trim()),rememberKey)},enabled=valid&&!busy&&!checking,modifier=Modifier.fillMaxWidth()){
            Text(if(rememberKey)"Save and enable AI" else "Enable for this session")
        }
        if(config!=null)OutlinedButton(onClick={token="";model=SearchAi.DEFAULT_MODEL;onDisable()},enabled=!busy&&!checking,modifier=Modifier.fillMaxWidth()){Text("Disable AI and clear credentials")}
        Text("Saving is local. Checking the key contacts OpenRouter. Web-assisted AI always requires confirmation. Direct Ask OpenRouter is optional in general settings.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
    }
}
@Composable
private fun SearchSettingChoice(title:String,options:Map<String,String>,selected:String,onSelect:(String)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Box(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable{expanded=true}.padding(horizontal=14.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(title,style=MaterialTheme.typography.titleMedium)
                Text(options[selected].orEmpty(),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("▾",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
        }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){
            options.forEach{(id,label)->
                DropdownMenuItem(text={Text(label)},onClick={onSelect(id);expanded=false},trailingIcon={if(id==selected)Text("✓")})
            }
        }
    }
}

@Composable
private fun SearchSettingToggle(title:String,description:String,checked:Boolean,onChange:(Boolean)->Unit){
    Surface(shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surfaceContainerLow){
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp).toggleable(value=checked,role=Role.Switch,onValueChange=onChange).semantics{contentDescription=title}.padding(horizontal=14.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f).padding(end=12.dp)){
            Text(title,style=MaterialTheme.typography.titleMedium)
            Text(description,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked=checked,onCheckedChange=null)
    }
    }
}
