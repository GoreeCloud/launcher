package com.goreecloud.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap

/** Original pictures rendered for this launcher by tools/wallpapers. Ten for Personal and ten others for Work. */
internal object WallpaperCollection {
    data class Design(val name:String,val file:String,val category:String)
    val designs=listOf(
        Design("Evening Tide","ocean","Landscapes"),
        Design("Violet Range","alpine","Landscapes"),
        Design("Amber Dunes","dunes","Landscapes"),
        Design("Northern Sky","aurora","Sky"),
        Design("Above the Clouds","clouds","Sky"),
        Design("Full Moon","moon","Sky"),
        Design("Silk Dawn","silk","Texture"),
        Design("Blossom","bloom","Nature"),
        Design("Painted Current","ink","Texture"),
        Design("Soap Bubbles","bubbles","Light"),
        Design("Blue Satin","graphite","Texture"),
        Design("Light Arcs","arcs","Light"),
        Design("Fluted Glass","fluted","Light"),
        Design("Colonnade","arcade","Architecture"),
        Design("Wave Wall","louver","Architecture"),
        Design("Studio Spheres","spheres","Architecture"),
        Design("Paper Depths","contour","Texture"),
        Design("Deep Space","nebula","Sky"),
        Design("Basalt","basalt","Texture"),
        Design("Signal Field","particles","Light")
    )
    const val PER_HOME=10
    val personal=(0 until PER_HOME).toList()
    val work=(PER_HOME until designs.size).toList()
    fun forProfile(work:Boolean)=if(work)this.work else personal
    fun asset(index:Int)="wallpapers/${designs[index].file}.webp"
    /** Decode no more pixels than the target needs. */
    fun sample(sourceWidth:Int,sourceHeight:Int,width:Int,height:Int):Int{
        var sample=1
        while(sourceWidth/(sample*2)>=width&&sourceHeight/(sample*2)>=height)sample*=2
        return sample
    }
    /** Fills the target and keeps the proportions, like the picture on screen. */
    fun load(context:Context,index:Int,width:Int,height:Int):Bitmap{
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        context.assets.open(asset(index)).use{BitmapFactory.decodeStream(it,null,bounds)}
        val source=checkNotNull(context.assets.open(asset(index)).use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample(bounds.outWidth,bounds.outHeight,width,height)})}){"Unreadable wallpaper"}
        if(source.width==width&&source.height==height)return source
        val target=createBitmap(width,height)
        val scale=maxOf(width.toFloat()/source.width,height.toFloat()/source.height)
        Canvas(target).drawBitmap(source,Matrix().apply{setScale(scale,scale);postTranslate((width-source.width*scale)/2,(height-source.height*scale)/2)},Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        source.recycle()
        return target
    }
}
