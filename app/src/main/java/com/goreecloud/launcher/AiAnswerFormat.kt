package com.goreecloud.launcher

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** Limited display-only Markdown. No HTML, remote images, or executable links. */
internal fun formatAiAnswer(raw:String):AnnotatedString=buildAnnotatedString{
    val pattern=Regex("""\*\*([^*\n]+)\*\*|`([^`\n]+)`""")
    raw.take(12000).lines().forEachIndexed{index,line->
        if(index>0)append("\n")
        val heading=line.startsWith("# ")||line.startsWith("## ")||line.startsWith("### ")
        val text=if(heading)line.trimStart('#').trimStart() else if(line.startsWith("- "))"• "+line.drop(2) else line
        val start=length
        var offset=0
        for(match in pattern.findAll(text)){
            append(text.substring(offset,match.range.first))
            val bold=match.groups[1]?.value
            if(bold!=null)withStyle(SpanStyle(fontWeight=FontWeight.Bold)){append(bold)}
            else withStyle(SpanStyle(fontFamily=FontFamily.Monospace)){append(match.groups[2]?.value.orEmpty())}
            offset=match.range.last+1
        }
        append(text.substring(offset))
        if(heading)addStyle(SpanStyle(fontWeight=FontWeight.Bold),start,length)
    }
}
