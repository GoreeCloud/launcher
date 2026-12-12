package com.goreecloud.launcher

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Shared native search treatment driven by the pinned GoreeCloud Expressive theme. */
@Composable
internal fun LauncherSearchField(value:String,onChange:(String)->Unit,modifier:Modifier,placeholder:String,
    leading:@Composable ()->Unit,trailing:@Composable ()->Unit,onSearch:()->Unit={},alwaysShowTrailing:Boolean=false){
    val scheme=MaterialTheme.colorScheme
    var focused by remember{mutableStateOf(false)}
    val shape=MaterialTheme.shapes.extraLarge
    TextField(value,onChange,modifier.heightIn(min=56.dp).onFocusChanged{focused=it.isFocused}
        .then(if(focused)Modifier.border(2.dp,scheme.primary,shape) else Modifier),singleLine=true,
        placeholder={Text(placeholder,maxLines=1,overflow=TextOverflow.Ellipsis)},
        leadingIcon=leading,trailingIcon=if(alwaysShowTrailing||value.isNotEmpty())trailing else null,shape=shape,
        textStyle=MaterialTheme.typography.bodyLarge,
        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={onSearch()}),
        colors=TextFieldDefaults.colors(focusedContainerColor=scheme.surfaceContainerHigh,
            unfocusedContainerColor=scheme.surfaceContainerHigh,
            focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent,
            cursorColor=scheme.primary))
}
