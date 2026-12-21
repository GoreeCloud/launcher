package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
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

/** A scoped editor, not a second settings catalog. Saving a server never grants web consent. */
@Composable
internal fun SearchServerEditor(origin:String,close:()->Unit,save:(String)->Unit){
    var draft by remember(origin){mutableStateOf(origin)}
    AlertDialog(onDismissRequest=close,title={Text("SearXNG server")},text={
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            OutlinedTextField(draft,{draft=it.take(253)},Modifier.fillMaxWidth(),
                label={Text("Your SearXNG HTTPS origin")},placeholder={Text("https://search.example")},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Uri))
            Text("Use your own server or an explicitly authorized instance. Saving a server disables web search until you enable it again. No fallback.",style=MaterialTheme.typography.bodySmall)
            if(origin.isNotBlank())TextButton(onClick={save("")}){Text("Clear server")}
        }
    },confirmButton={TextButton(onClick={save(draft)},enabled=WebSearchEngine.origin(draft)!=null&&WebSearchEngine.origin(draft)!=origin){Text("Save server")}},
        dismissButton={TextButton(onClick=close){Text("Cancel")}})
}

@Composable
private fun SearchSettingsScaffold(title:String,onBack:()->Unit,content:@Composable ColumnScope.()->Unit){
    val scheme=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(),color=scheme.background,contentColor=scheme.onBackground){
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
            Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp)){
                SettingsHeader(title,back={TextButton(onClick=onBack){Text("Back")}})
            }
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter){
                Column(Modifier.widthIn(max=560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=12.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
            }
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
private fun SearchSettingToggle(title:String,description:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp).toggleable(value=checked,role=Role.Switch,onValueChange=onChange).semantics{contentDescription=title}.padding(horizontal=14.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f).padding(end=12.dp)){
            Text(title,style=MaterialTheme.typography.titleMedium)
            Text(description,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked=checked,onCheckedChange=null)
    }
}
