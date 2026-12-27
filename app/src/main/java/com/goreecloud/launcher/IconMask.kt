package com.goreecloud.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

/** One shape for every app icon. Off unless the person turns it on; nothing is cut off, because a small icon gets a plate in its own color. */
internal object IconMask {
    const val KEY="icon_shape"
    const val OFF="original"
    const val FIRST="rounded"
    val names=linkedMapOf(FIRST to "Rounded","circle" to "Circle","square" to "Square","drop" to "Drop","home" to "Home")
    /** Every value the setting may hold. */
    val values:List<String> =listOf(OFF)+names.keys
    fun of(value:String?)=value?.takeIf{it in names}?:OFF
    fun on(value:String?)=of(value)!=OFF
    fun detail(value:String?)=names[of(value)]?.let{"On · $it"}?:"Off · every app keeps its own icon"
    /** The shape in use. Reading it while drawing the screen draws the icons again when it changes. */
    var shape by mutableStateOf(OFF)

    /** Corner sizes as a part of the width: top left, top right, bottom right, bottom left. */
    fun corners(shape:String)=when(shape){
        "circle"->floatArrayOf(.5f,.5f,.5f,.5f)
        "square"->floatArrayOf(.1f,.1f,.1f,.1f)
        "drop"->floatArrayOf(.5f,.5f,.5f,.24f)
        "home"->floatArrayOf(.414f,.414f,.172f,.172f)
        else->floatArrayOf(.293f,.293f,.293f,.293f)
    }
    fun path(shape:String,box:RectF)=Path().apply{addRoundRect(box,corners(shape).flatMap{listOf(it*box.width(),it*box.width())}.toFloatArray(),Path.Direction.CW)}

    /** How an icon that has no plate of its own is laid on one. [left], [top] and [size] place the whole picture as parts of the plate. */
    data class Fit(val plate:Int,val left:Float,val top:Float,val size:Float)
    private const val SMALL=.62f
    /** [pixels] is the icon as a small square picture, [side] pixels wide. */
    fun fit(pixels:IntArray,side:Int):Fit{
        fun alpha(i:Int)=pixels[i] ushr 24
        var x0=side;var y0=side;var x1=-1;var y1=-1;var count=0
        for(y in 0 until side)for(x in 0 until side)if(alpha(y*side+x)>=128){count++;x0=minOf(x0,x);y0=minOf(y0,y);x1=maxOf(x1,x);y1=maxOf(y1,y)}
        if(count==0)return Fit(-1,0f,0f,1f)
        val w=x1-x0+1;val h=y1-y0+1
        // The outer rim, one pixel inside so that soft edges do not count.
        val rim=buildList{for(y in y0..y1){
            val row=(x0..x1).filter{alpha(y*side+it)>=250}
            if(row.isNotEmpty()){add(pixels[y*side+row[minOf(1,row.size-1)]]);add(pixels[y*side+row[maxOf(0,row.size-2)]])}
        }}
        val edge=average(rim.ifEmpty{pixels.filter{it ushr 24>=128}}){1f}
        val even=rim.isNotEmpty()&&rim.count{far(it,edge)>42}<=rim.size/12
        // A tile already: its own edge color runs on into the new shape.
        if(even&&count>=w*h*.72f&&minOf(w,h)>=maxOf(w,h)*.86f){
            val scale=side/minOf(w,h).toFloat()
            return Fit(edge,-(x0+w/2f)/side*scale+.5f,-(y0+h/2f)/side*scale+.5f,scale)
        }
        val own=average(pixels.filter{it ushr 24>=128}){.08f+saturation(it)}
        val scale=SMALL*side/maxOf(w,h)
        return Fit(plate(own),-(x0+w/2f)/side*scale+.5f,-(y0+h/2f)/side*scale+.5f,scale)
    }
    /** A light plate for most icons and a dark one for icons that would disappear on it. */
    fun plate(color:Int):Int{
        val light=(.299f*red(color)+.587f*green(color)+.114f*blue(color))/255f
        return if(light>.82f)mix(color,0xFF20283C.toInt(),.86f) else mix(color,-1,.84f)
    }
    private fun red(c:Int)=c shr 16 and 255
    private fun green(c:Int)=c shr 8 and 255
    private fun blue(c:Int)=c and 255
    private fun far(a:Int,b:Int)=maxOf(abs(red(a)-red(b)),abs(green(a)-green(b)),abs(blue(a)-blue(b)))
    private fun saturation(c:Int):Float{val most=maxOf(red(c),green(c),blue(c));return if(most==0)0f else (most-minOf(red(c),green(c),blue(c)))/most.toFloat()}
    private fun mix(a:Int,b:Int,share:Float):Int{
        fun part(x:Int,y:Int)=(x+(y-x)*share+.5f).toInt().coerceIn(0,255)
        return (255 shl 24) or (part(red(a),red(b)) shl 16) or (part(green(a),green(b)) shl 8) or part(blue(a),blue(b))
    }
    private fun average(colors:List<Int>,weight:(Int)->Float):Int{
        var r=0f;var g=0f;var b=0f;var all=0f
        colors.forEach{val k=weight(it);r+=red(it)*k;g+=green(it)*k;b+=blue(it)*k;all+=k}
        if(all<=0f)return -1
        return (255 shl 24) or ((r/all+.5f).toInt() shl 16) or ((g/all+.5f).toInt() shl 8) or (b/all+.5f).toInt()
    }
}

/** An app icon in the chosen shape. It draws from the app's own picture at any size and keeps no large copy. */
internal class MaskedIcon(private val icon:Drawable,private val shape:String):Drawable(){
    private var fit:IconMask.Fit?=null
    private fun measure()=fit?:run{
        val side=48;val small=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888)
        picture(Canvas(small),0f,0f,side.toFloat())
        val pixels=IntArray(side*side).also{small.getPixels(it,0,side,0,0,side,side)}
        small.recycle();IconMask.fit(pixels,side).also{fit=it}
    }
    /** Drawables measure whole pixels, so they are drawn on a fine grid. */
    private fun picture(canvas:Canvas,left:Float,top:Float,size:Float,part:Drawable=icon){
        val old=part.copyBounds();canvas.save();canvas.translate(left,top);canvas.scale(size/432f,size/432f)
        part.setBounds(0,0,432,432);part.draw(canvas);part.bounds=old;canvas.restore()
    }
    override fun draw(canvas:Canvas){
        val box=RectF(bounds);if(box.isEmpty)return
        // Mask on a layer of its own, so that the edge is smooth on every Android version.
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=-1}
        val layer=canvas.saveLayer(box,null);canvas.drawPath(IconMask.path(shape,box),paint)
        val keep=canvas.saveLayer(box,Paint().apply{xfermode=PorterDuffXfermode(PorterDuff.Mode.SRC_IN)})
        if(icon is AdaptiveIconDrawable){
            val more=box.width()*.25f
            listOfNotNull(icon.background,icon.foreground).forEach{picture(canvas,box.left-more,box.top-more,box.width()+more*2,it)}
        }else{
            val fit=measure();canvas.drawColor(fit.plate)
            picture(canvas,box.left+fit.left*box.width(),box.top+fit.top*box.width(),fit.size*box.width())
        }
        canvas.restoreToCount(keep);canvas.restoreToCount(layer)
    }
    override fun getIntrinsicWidth()=icon.intrinsicWidth
    override fun getIntrinsicHeight()=icon.intrinsicHeight
    override fun setAlpha(alpha:Int){}
    override fun setColorFilter(filter:ColorFilter?){}
    @Deprecated("Android no longer reads it") override fun getOpacity()=PixelFormat.TRANSLUCENT
}
