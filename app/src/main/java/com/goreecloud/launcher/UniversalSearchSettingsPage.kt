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

/** General settings never receive credentials. The independent secure editor owns secret input. */
@Composable
internal fun UniversalSearchSettingsPage(
    mode:String,history:Boolean,calculator:Boolean,actions:Boolean,aiEnabled:Boolean,busy:Boolean,
    onConfigure:()->Unit,onBack:()->Unit,onMode:(String)->Unit,onHistory:(Boolean)->Unit,
    onCalculator:(Boolean)->Unit,onActions:(Boolean)->Unit
){
    val scheme=MaterialTheme.colorScheme
    SearchSettingsScaffold("Universal Search Settings",onBack){
        SearchSettingsGroup("Search options"){
            SearchSettingToggle("Calculator","Offline arithmetic",calculator,onCalculator)
            HorizontalDivider(color=scheme.outlineVariant)
            SearchSettingToggle("Device actions","Android settings shortcuts",actions,onActions)
        }
        SearchSettingsGroup("Presentation"){
            SearchPresentation.modes.forEach{(value,label)->
                val selected=mode==value
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(selected,onClick={onMode(value)},role=Role.RadioButton).padding(horizontal=12.dp,vertical=4.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected=selected,onClick=null)
                    Spacer(Modifier.width(10.dp))
                    Text(label,style=MaterialTheme.typography.bodyLarge)
                }
            }
        }
        SearchSettingsGroup("Suggestions and privacy"){
            SearchSettingToggle("Local suggestions","Frequent and Recent launch history",history,onHistory)
            Text("Turning off clears history. Searches are not saved or automatically sent.",Modifier.padding(start=14.dp,end=14.dp,bottom=12.dp),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        }
        SearchSettingsGroup("AI Support"){
            Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable(enabled=!busy,onClick=onConfigure).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text("Configure AI Support",style=MaterialTheme.typography.titleSmall)
                    Text(if(aiEnabled)"Enabled for this session" else "Disabled",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                }
                Text("›",style=MaterialTheme.typography.titleLarge,color=scheme.primary)
            }
            Text("Credential entry is protected from screenshots. Each AI question requires approval.",Modifier.padding(start=14.dp,end=14.dp,bottom=12.dp),style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SearchSettingsScaffold(title:String,onBack:()->Unit,content:@Composable ColumnScope.()->Unit){
    val scheme=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(),color=scheme.background,contentColor=scheme.onBackground){
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
            Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick=onBack){Text("Back")}
                Text(title,style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
            }
            HorizontalDivider(color=scheme.outlineVariant)
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter){
                Column(Modifier.widthIn(max=560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=12.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
            }
        }
    }
}
@Composable
private fun SearchSettingsGroup(title:String,content:@Composable ColumnScope.()->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
        Text(title,Modifier.padding(horizontal=12.dp),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh){
            Column(content=content)
        }
    }
}
@Composable
internal fun SearchAiCredentialsPage(config:SearchAi.Config?,busy:Boolean,onBack:()->Unit,
    onEnable:(SearchAi.Config)->Unit,onDisable:()->Unit){
    val scheme=MaterialTheme.colorScheme
    var provider by remember(config){mutableStateOf(config?.provider?:SearchAi.GOREECLOUD)}
    var endpoint by remember(config){mutableStateOf(config?.endpoint.orEmpty())}
    var model by remember(config){mutableStateOf(config?.model.orEmpty())}
    var token by remember(config){mutableStateOf(config?.token.orEmpty())}
    val valid=SearchAi.endpoint(provider,endpoint)!=null&&model.isNotBlank()&&token.isNotBlank()&&token.none{it.isISOControl()}
    SearchSettingsScaffold("AI Support configuration",onBack){
        Text("AI provider",style=MaterialTheme.typography.titleMedium,color=scheme.primary)
        Text(if(config!=null)"Enabled for this search session" else "Disabled",style=MaterialTheme.typography.labelLarge)
        Text("Only explicitly approved questions are sent. Credentials stay in memory for this search session and are not saved.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        // A vertical choice list avoids clipped provider chips on narrow displays.
        listOf(SearchAi.GOREECLOUD,SearchAi.OPENROUTER).forEach{value->
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(provider==value,enabled=!busy,
                role=Role.RadioButton,onClick={if(provider!=value){provider=value;token="";model="";endpoint=""}}),
                verticalAlignment=Alignment.CenterVertically){
                RadioButton(selected=provider==value,onClick=null,enabled=!busy)
                Spacer(Modifier.width(12.dp));Text(value)
            }
        }
        if(provider==SearchAi.GOREECLOUD)OutlinedTextField(endpoint,{endpoint=it.take(300)},Modifier.fillMaxWidth(),label={Text("HTTPS server URL")},singleLine=true,enabled=!busy)
        OutlinedTextField(model,{model=it.take(128)},Modifier.fillMaxWidth(),label={Text("Model ID")},singleLine=true,enabled=!busy)
        OutlinedTextField(token,{token=it.take(4096)},Modifier.fillMaxWidth(),
            label={Text(if(provider==SearchAi.OPENROUTER)"OpenRouter API key" else "GoreeCloud API token")},
            visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
            singleLine=true,enabled=!busy)
        Text(if(provider==SearchAi.GOREECLOUD)"Requires a compatible deployed HTTPS API. Uses the local Ollama route with cloud processing disabled." else "External provider. Charges may apply; data-collection-denied routing is requested.",
            style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
        Button(onClick={onEnable(SearchAi.Config(provider,endpoint.trim(),model.trim(),token.trim()))},enabled=valid&&!busy,modifier=Modifier.fillMaxWidth()){
            Text(if(config==null)"Enable AI for this session" else "Apply AI configuration")
        }
        if(config!=null)OutlinedButton(onClick={token="";endpoint="";model="";onDisable()},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Disable AI and clear credentials")}
        Text("Configuring a provider does not send a request. Each question requires separate approval.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
    }
}
@Composable
private fun SearchSettingToggle(title:String,description:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp).toggleable(value=checked,role=Role.Switch,onValueChange=onChange).semantics{contentDescription=title}.padding(horizontal=14.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f).padding(end=12.dp)){
            Text(title,style=MaterialTheme.typography.titleSmall)
            Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked=checked,onCheckedChange=null)
    }
}
