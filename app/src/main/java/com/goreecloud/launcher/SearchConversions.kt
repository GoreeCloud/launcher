package com.goreecloud.launcher

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale

/** Bounded offline conversions; no inferred currencies, network, executable expressions or history. */
internal object SearchConversions {
    const val ENABLED="search_conversions_enabled"
    const val COMPACT="search_single_app_row"
    const val KEYBOARD="search_auto_keyboard"
    val preferenceKeys=setOf(ENABLED,COMPACT,KEYBOARD)
    private val mc=MathContext.DECIMAL64
    private data class UnitValue(val dimension:String,val symbol:String,val scale:BigDecimal)
    private val units=buildMap<String,UnitValue>{
        fun add(d:String,s:String,f:String,vararg aliases:String){
            val unit=UnitValue(d,s,BigDecimal(f))
            (listOf(s)+aliases).forEach{put(it.lowercase(Locale.ROOT),unit)}
        }
        add("length","mm","0.001","millimeter","millimeters")
        add("length","cm","0.01","centimeter","centimeters")
        add("length","m","1","meter","meters","metre","metres")
        add("length","km","1000","kilometer","kilometers")
        add("length","in","0.0254","inch","inches")
        add("length","ft","0.3048","foot","feet")
        add("length","yd","0.9144","yard","yards")
        add("length","mi","1609.344","mile","miles")
        add("mass","mg","0.000001","milligram","milligrams")
        add("mass","g","0.001","gram","grams")
        add("mass","kg","1","kilogram","kilograms")
        add("mass","lb","0.45359237","lbs","pound","pounds")
        add("mass","oz","0.028349523125","ounce","ounces")
        add("time","ms","0.001","millisecond","milliseconds")
        add("time","s","1","sec","second","seconds")
        add("time","min","60","minute","minutes")
        add("time","h","3600","hr","hour","hours")
        add("time","day","86400","days")
        add("time","week","604800","weeks")
        add("volume","ml","0.001","milliliter","milliliters")
        add("volume","L","1","liter","liters","litre","litres")
        add("volume","usgal","3.785411784","us gallon","us gallons")
        add("volume","uscup","0.2365882365","us cup","us cups")
        add("storage","B","1","byte","bytes")
        add("storage","KB","1000")
        add("storage","MB","1000000")
        add("storage","GB","1000000000")
        add("storage","TB","1000000000000")
        add("storage","KiB","1024")
        add("storage","MiB","1048576")
        add("storage","GiB","1073741824")
        add("storage","TiB","1099511627776")
    }
    private val pattern=Regex("^([+-]?(?:[0-9]{1,20}(?:\\.[0-9]{1,12})?|\\.[0-9]{1,12}))\\s*([a-zA-Z°]+(?: [a-zA-Z]+)?)\\s+(?:to|in)\\s+([a-zA-Z°]+(?: [a-zA-Z]+)?)$",RegexOption.IGNORE_CASE)
    private fun temperature(s:String)=when(s.lowercase(Locale.ROOT)){
        "c","°c","celsius"->"C";"f","°f","fahrenheit"->"F";"k","kelvin"->"K";else->null
    }
    private fun temperatureValue(n:BigDecimal,from:String,to:String):BigDecimal?{
        val five=BigDecimal(5);val nine=BigDecimal(9);val offset=BigDecimal("273.15");val thirtyTwo=BigDecimal(32)
        val c=when(from){"C"->n;"F"->n.subtract(thirtyTwo).multiply(five).divide(nine,mc);else->n.subtract(offset)}
        if(c<BigDecimal("-273.15"))return null
        return when(to){"C"->c;"F"->c.multiply(nine).divide(five,mc).add(thirtyTwo);else->c.add(offset)}
    }
    fun convert(raw:String):String? {
        if(raw.length>120)return null
        val match=pattern.matchEntire(raw.trim().replace(Regex("\\s+")," "))?:return null
        val (amount,source,target)=match.destructured
        // Reject bit abbreviations rather than silently treating bits as bytes.
        if(listOf(source,target).any{it.lowercase(Locale.ROOT) in setOf("b","kb","mb","gb","tb","kib","mib","gib","tib")&&!it.endsWith("B")})return null
        return runCatching{
            val n=BigDecimal(amount)
            val fromTemp=temperature(source);val toTemp=temperature(target)
            val pair=if(fromTemp!=null&&toTemp!=null){
                (temperatureValue(n,fromTemp,toTemp)?:return null) to if(toTemp=="K")"K" else "°$toTemp"
            }else{
                val from=units[source.lowercase(Locale.ROOT)]?:return null
                val to=units[target.lowercase(Locale.ROOT)]?:return null
                if(from.dimension!=to.dimension)return null
                n.multiply(from.scale).divide(to.scale,mc) to to.symbol
            }
            val value=pair.first.round(mc).stripTrailingZeros().toPlainString()
            if(value.length>64)null else "$value ${pair.second}"
        }.getOrNull()
    }
    fun appLimit(total:Int,columns:Int,typed:Boolean,compact:Boolean,expanded:Boolean):Int =
        if(typed&&compact&&!expanded)minOf(total.coerceAtLeast(0),columns.coerceAtLeast(1)) else total.coerceAtLeast(0)
}
