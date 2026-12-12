package com.goreecloud.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Same accessible mode controls in setup, editor and settings. */
@Composable
internal fun LauncherModePicker(value:String,onSelect:(String)->Unit){
    Column(Modifier.fillMaxWidth().selectableGroup(),verticalArrangement=Arrangement.spacedBy(6.dp)){
        LauncherLayoutMode.labels.forEach{(id,title)->
            Surface(shape=MaterialTheme.shapes.large,color=if(id==value)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer){
                Row(Modifier.fillMaxWidth().heightIn(min=64.dp).selectable(selected=id==value,role=Role.RadioButton,onClick={onSelect(id)}).semantics{contentDescription="Layout mode: $title"}
                    .padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    RadioButton(selected=id==value,onClick=null)
                    Column(Modifier.weight(1f)){
                        Text(title,style=MaterialTheme.typography.titleMedium)
                        Text(LauncherLayoutMode.descriptions.getValue(id),style=MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
