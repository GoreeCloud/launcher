package com.goreecloud.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap

/** Original artwork made for this launcher by tools/wallpapers: the world inside its icon. Ten warm scenes for Personal, ten at midnight for Work. */
internal object WallpaperCollection {
    data class Design(val name:String,val file:String,val category:String)
    val designs=listOf(
        Design("Homeward","homeward","Warm"),
        Design("Open Home","open_home","Warm"),
        Design("Northern Lights","aurora","Warm"),
        Design("Cloud Home","cloud_home","Warm"),
        Design("Sky Islands","islands","Warm"),
        Design("Stepping Stones","stepping","Warm"),
        Design("Evening Village","village","Warm"),
        Design("Tide Line","tide","Warm"),
        Design("First Snow","snow","Warm"),
        Design("Morning Flight","balloons","Warm"),
        Design("Doorways","corridor","Midnight"),
        Design("Tile Sea","tilefield","Midnight"),
        Design("Clear View","glass","Midnight"),
        Design("Tile City","skyline","Midnight"),
        Design("Ascent","ascent","Midnight"),
        Design("Orbit","orbit","Midnight"),
        Design("Pathways","links","Midnight"),
        Design("Layers","layers","Midnight"),
        Design("One Home","relief","Midnight"),
        Design("Liftoff","liftoff","Midnight")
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
