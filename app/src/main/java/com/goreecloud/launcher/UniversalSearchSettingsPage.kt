package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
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

/** Normal settings are capturable; credential editing is hosted only in a secure dialog. */
@Composable
internal fun UniversalSearchSettingsPage(
    mode:String,history:Boolean,calculator:Boolean,actions:Boolean,config:SearchAi.Config?,busy:Boolean,
    credentialsOnly:Boolean,onConfigure:()->Unit,onBack:()->Unit,onMode:(String)->Unit,onHistory:(Boolean)->Unit,onCalculator:(Boolean)->Unit,
    onActions:(Boolean)->Unit,onEnable:(SearchAi.Config)->Unit,onDisable:()->Unit
){
    val scheme=MaterialTheme.colorScheme
    var provider by remember(config){mutableStateOf(config?.provider?:SearchAi.GOREECLOUD)}
    var endpoint by remember(config){mutableStateOf(config?.endpoint.orEmpty())}
    var model by remember(config){mutableStateOf(config?.model.orEmpty())}
    var token by remember(config){mutableStateOf(config?.token.orEmpty())}
    val valid=SearchAi.endpoint(provider,endpoint)!=null&&model.isNotBlank()&&token.isNotBlank()&&token.none{it.isISOControl()}
    Surface(Modifier.fillMaxSize(),color=scheme.background,contentColor=scheme.onBackground){
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick=onBack){Text("Back")}
                Text(if(credentialsOnly)"AI Support configuration" else "Universal Search Settings",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f))
            }
            HorizontalDivider(color=scheme.outlineVariant)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)){
                if(!credentialsOnly){
                    Text("Search options",style=MaterialTheme.typography.titleMedium,color=scheme.primary)
                    Text("Installed apps are always searchable. Hidden apps stay excluded.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                    SearchSettingToggle("Calculator","Offline arithmetic results",calculator,onCalculator)
                    SearchSettingToggle("Device actions","Shortcuts to Android settings",actions,onActions)
                    HorizontalDivider()
                    Text("Presentation",style=MaterialTheme.typography.titleMedium,color=scheme.primary)
                    SearchPresentation.modes.forEach{(value,label)->
                        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(mode==value,onClick={onMode(value)},role=Role.RadioButton),
                            verticalAlignment=Alignment.CenterVertically){
                            RadioButton(selected=mode==value,onClick=null)
                            Spacer(Modifier.width(12.dp))
                            Text(label)
                        }
                    }
                    HorizontalDivider()
                    Text("Suggestions and privacy",style=MaterialTheme.typography.titleMedium,color=scheme.primary)
                    SearchSettingToggle("Local suggestions","Frequent and Recent launch counts and timestamps. Turning off deletes this history.",history,onHistory)
                    Text("Each suggestion tab shows at most two rows. Typed search remains uncapped. Queries are not saved or automatically sent.",style=MaterialTheme.typography.bodySmall,color=scheme.onSurfaceVariant)
                    HorizontalDivider()
                    Text("AI Support",style=MaterialTheme.typography.titleMedium,color=scheme.primary)
                    TextButton(onClick=onConfigure){Text("Configure AI Support")}
                }else{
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
        }
    }
}
@Composable
private fun SearchSettingToggle(title:String,description:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp).toggleable(value=checked,role=Role.Switch,onValueChange=onChange).semantics{contentDescription=title},verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f).padding(end=12.dp)){
            Text(title,style=MaterialTheme.typography.titleSmall)
            Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked=checked,onCheckedChange=null)
    }
}
