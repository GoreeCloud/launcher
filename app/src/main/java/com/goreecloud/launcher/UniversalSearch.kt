package com.goreecloud.launcher

import java.text.Normalizer
import java.util.Locale
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs

/** Local, bounded search. Callers supply only visible app metadata; no query persistence. */
internal object UniversalSearch {
    const val MAX_QUERY=160
    data class App(val key:String,val label:String,val original:String)
    data class Action(val key:String,val title:String,val terms:String)
    val actions=listOf(
        Action("wifi","Wi-Fi settings","wifi wi-fi wireless"),
        Action("bluetooth","Bluetooth settings","bluetooth"),
        Action("display","Display settings","display screen brightness"),
        Action("battery","Battery settings","battery power"),
        Action("storage","Storage settings","storage disk"),
        Action("notifications","Notification access settings","notification notifications"),
        Action("sound","Sound settings","sound volume audio ringtone"),
        Action("date","Date and time settings","date time clock timezone"),
        Action("accessibility","Accessibility settings","accessibility"),
        Action("airplane","Airplane mode settings","airplane flight"),
        Action("language","Language settings","language locale"),
        Action("applications","App settings","apps applications"),
        Action("launcher","Launcher settings","launcher home settings"))
    fun normalize(s:String):String=Normalizer.normalize(s.take(MAX_QUERY),Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT).trim().replace(Regex("\\s+")," ")
    private fun typo(a:String,b:String):Boolean {
        if(a.length<4||a.length>32||abs(a.length-b.length)>1)return false
        if(a==b)return true
        if(a.length==b.length){
            val diff=a.indices.filter{a[it]!=b[it]}
            return diff.size==1||(diff.size==2&&diff[1]==diff[0]+1&&a[diff[0]]==b[diff[1]]&&a[diff[1]]==b[diff[0]])
        }
        val short=if(a.length<b.length)a else b
        val long=if(a.length<b.length)b else a
        var i=0
        while(i<short.length&&short[i]==long[i])i++
        return short.substring(i)==long.substring(i+1)
    }
    private fun score(q:String,app:App):Int? {
        val names=listOf(normalize(app.label),normalize(app.original)).distinct()
        val pkg=normalize(app.key.substringBefore('/'))
        val component=normalize(app.key)
        if(q in names)return 0
        if(names.any{it.startsWith(q)})return 10
        if(names.any{it.contains(q)})return 20
        val words=names.flatMap{it.split(Regex("[^\\p{L}\\p{N}]+"))}.filter{it.isNotEmpty()}
        val tokens=q.split(' ')
        if(tokens.all{token->words.any{it.startsWith(token)}})return 25
        if(pkg==q)return 30
        if(pkg.contains(q)||component.contains(q))return 40
        if(tokens.all{token->words.any{it.startsWith(token)||typo(token,it)}})return 60
        return null
    }
    fun rank(query:String,apps:List<App>,excluded:Set<String>,usage:Map<String,UsageRank.Record> = emptyMap()):List<String>{
        val q=normalize(query)
        val visible=apps.filter{it.key !in excluded}.distinctBy{it.key}
        if(q.isBlank())return visible.map{it.key}
        return visible.mapNotNull{a->score(q,a)?.let{it to a.key}}.sortedWith(compareBy<Pair<Int,String>>{it.first}.thenByDescending{usage[it.second]?.count?:0}.thenByDescending{usage[it.second]?.last?:0L}.thenBy{it.second}).map{it.second}
    }
    fun matchingActions(query:String):List<Action>{
        val q=normalize(query)
        if(q.length<3)return emptyList()
        return actions.filter{a->normalize(a.title).contains(q)||a.terms.split(' ').any{it==q}}
    }
    /** Decimal arithmetic only, no eval, identifiers, network, or external execution. */
    fun calculate(query:String):String? {
        val s=query.trim().removePrefix("=").trim().replace('×','*').replace('÷','/').replace('−','-')
        if(s.length !in 1..120||s.none{it.isDigit()}||s.any{it !in "0123456789.+-*/()% "})return null
        if(query.trim().firstOrNull()!='='&&s.none{it in "+-*/%"})return null
        return runCatching{
            val p=Parser(s)
            val value=p.expression(0)
            p.space();require(p.pos==s.length)
            value.stripTrailingZeros().toPlainString().takeIf{it.length<=160}
        }.getOrNull()
    }
    private class Parser(val text:String){
        val mc=MathContext.DECIMAL64
        var pos=0
        fun space(){while(pos<text.length&&text[pos]==' ')pos++}
        fun consume(c:Char):Boolean{space();if(text.getOrNull(pos)==c){pos++;return true};return false}
        fun expression(depth:Int):BigDecimal{
            require(depth<=12)
            var v=term(depth)
            while(true)v=when{consume('+')->v.add(term(depth),mc);consume('-')->v.subtract(term(depth),mc);else->return v}
        }
        private fun term(depth:Int):BigDecimal{
            var v=atom(depth)
            while(true)v=when{consume('*')->v.multiply(atom(depth),mc);consume('/')->v.divide(atom(depth),mc);else->return v}
        }
        private fun atom(depth:Int):BigDecimal{
            require(depth<=12)
            var v=when{
                consume('+')->atom(depth+1)
                consume('-')->atom(depth+1).negate(mc)
                consume('(')->expression(depth+1).also{require(consume(')'))}
                else->{space();val start=pos;while(pos<text.length&&(text[pos].isDigit()||text[pos]=='.'))pos++
                    require(pos>start&&pos-start<=32);BigDecimal(text.substring(start,pos),mc)}
            }
            if(consume('%'))v=v.divide(BigDecimal(100),mc)
            return v
        }
    }
}
