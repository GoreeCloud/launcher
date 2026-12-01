package com.goreecloud.launcher

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser

internal data class PackChoice(val packageName:String,val label:String)
internal class IconPack private constructor(private val resources:Resources,private val packageName:String,private val mapping:Map<String,String>) {
    fun icon(component:ComponentName):Drawable? {
        val name=mapping[component.flattenToString()] ?: return null
        return drawable(name)
    }
    fun names()=mapping.values.distinct().sorted()
    fun drawable(name:String):Drawable? {
        if(!IconMapping.validDrawable(name))return null
        return runCatching {
            val id=resources.getIdentifier(name,"drawable",packageName)
            if(id==0)null else resources.getDrawable(id,null)
        }.getOrNull()
    }
    companion object {
        val actions=listOf("org.adw.launcher.THEMES","com.novalauncher.THEME","com.anddoes.launcher.THEME")
        fun choices(pm:PackageManager):List<PackChoice> = actions.flatMap { action ->
            runCatching { pm.queryIntentActivities(Intent(action),0) }.getOrDefault(emptyList())
        }.mapNotNull { r ->
            val info=r.activityInfo?.applicationInfo ?: return@mapNotNull null
            PackChoice(info.packageName,runCatching { info.loadLabel(pm).toString() }.getOrDefault(info.packageName))
        }.distinctBy{it.packageName}.sortedBy{it.label.lowercase()}
        fun open(pm:PackageManager,packageName:String):IconPack? = runCatching {
            if(choices(pm).none{it.packageName==packageName})return null
            val resources=pm.getResourcesForApplication(packageName)
            val id=resources.getIdentifier("appfilter","xml",packageName)
            if(id==0)return null
            val mapping=linkedMapOf<String,String>()
            resources.getXml(id).use { parser ->
                var events=0
                while(parser.eventType!=XmlPullParser.END_DOCUMENT && events++<50000 && mapping.size<15000){
                    if(parser.eventType==XmlPullParser.START_TAG && parser.name=="item"){
                        val raw=parser.getAttributeValue(null,"component").orEmpty()
                        val drawable=parser.getAttributeValue(null,"drawable").orEmpty()
                        val key=IconMapping.componentKey(raw)
                        if(key!=null&&IconMapping.validDrawable(drawable))mapping.putIfAbsent(key,drawable)
                    }
                    parser.next()
                }
            }
            IconPack(resources,packageName,mapping)
        }.getOrNull()
    }
}
/** Only conventional component identifiers and drawable resource names are accepted. */
internal object IconMapping {
    private val pkg=Regex("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+")
    private val cls=Regex("[A-Za-z0-9_.$]+")
    fun validPackage(value:String)=value.length<=200&&pkg.matches(value)
    fun validDrawable(value:String)=value.length in 1..100&&Regex("[a-z][a-z0-9_]*").matches(value)
    fun componentKey(raw:String):String? {
        if(raw.length>350||!raw.startsWith("ComponentInfo{")||!raw.endsWith("}"))return null
        val parts=raw.removePrefix("ComponentInfo{").removeSuffix("}").split("/")
        if(parts.size!=2||!validPackage(parts[0])||!cls.matches(parts[1])||parts[1]==".")return null
        val full=if(parts[1].startsWith("."))parts[0]+parts[1] else parts[1]
        return parts[0]+"/"+full
    }
}
