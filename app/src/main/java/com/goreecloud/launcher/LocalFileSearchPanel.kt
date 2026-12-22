package com.goreecloud.launcher

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.delay

/** Explicit foreground file search; folder and results are deliberately not saved. */
@Composable internal fun LocalFileSearchPanel(initialQuery:String,close:()->Unit){
    val context=LocalContext.current
    var tree by remember{mutableStateOf<Uri?>(null)}
    var query by remember{mutableStateOf(initialQuery.take(160))}
    var selectionIssue by remember{mutableStateOf<String?>(null)}
    var retry by remember{mutableIntStateOf(0)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){r->
        if(r.resultCode==Activity.RESULT_OK){
            val uri=r.data?.data
            if(uri!=null&&((r.data?.flags?:0) and Intent.FLAG_GRANT_READ_URI_PERMISSION)!=0&&LocalDocumentSearch.allowed(context,uri)){
                tree=uri;selectionIssue=null;retry++
            }else{
                tree=null;selectionIssue="Choose a folder on local device storage."
            }
        }
    }
    var outcome by remember(tree,query,retry){mutableStateOf<LocalDocumentSearch.Outcome?>(null)}
    var openIssue by remember(tree,query,retry){mutableStateOf<String?>(null)}
    LaunchedEffect(tree,query,retry){
        val selected=tree
        if(selected!=null&&LocalFileScan.validQuery(query)){
            delay(220)
            outcome=LocalDocumentSearch.search(context,selected,query)
        }
    }
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=SecureFlagPolicy.SecureOn)){
        GlassWindow()
        Surface(Modifier.fillMaxWidth(.94f).widthIn(max=560.dp).heightIn(max=560.dp).glass(MaterialTheme.shapes.extraLarge),shape=MaterialTheme.shapes.extraLarge,color=androidx.compose.ui.graphics.Color.Transparent,contentColor=MaterialTheme.colorScheme.onSurface){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("Search local files",style=MaterialTheme.typography.titleLarge)
                Text("Choose a local folder to search file names. No file contents, permanent access or cloud queries.",style=MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    FilledTonalButton(onClick={
                        runCatching{picker.launch(LocalDocumentSearch.picker())}.onFailure{selectionIssue="Android folder picker unavailable."}
                    }){Text(if(tree==null)"Choose folder" else "Change folder")}
                    if(tree!=null)TextButton(onClick={tree=null;selectionIssue=null}){Text("Forget folder")}
                }
                selectionIssue?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
                OutlinedTextField(query,{query=it.take(160)},Modifier.fillMaxWidth(),singleLine=true,label={Text("File name")})
                if(tree==null)Text("Select a folder to begin.",style=MaterialTheme.typography.bodyMedium)
                else if(!LocalFileScan.validQuery(query))Text("Enter at least two characters.")
                else if(outcome==null)LinearProgressIndicator(Modifier.fillMaxWidth())
                else{
                    outcome?.issue?.let{Text(it);TextButton(onClick={retry++}){Text("Retry")}}
                    outcome?.result?.let{result->
                        if(result.hits.isEmpty())Text("No matching files")
                        if(result.limited)Text("Search limit reached. Try a smaller folder or a more specific query.",style=MaterialTheme.typography.bodySmall)
                        LazyColumn(Modifier.weight(1f,fill=false)){
                            items(result.hits,key={it.id}){node->
                                TextButton(onClick={
                                    val selected=tree
                                    if(selected!=null&&LocalDocumentSearch.open(context,selected,node))close()
                                    else openIssue="File unavailable or folder access changed. Choose a folder again if needed."
                                },modifier=Modifier.fillMaxWidth()){
                                    Text(node.name,Modifier.fillMaxWidth(),maxLines=2,overflow=TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                openIssue?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
                TextButton(onClick=close){Text("Back to Universal Search")}
            }
        }
    }
}
