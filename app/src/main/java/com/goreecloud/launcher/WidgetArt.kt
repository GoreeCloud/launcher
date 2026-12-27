package com.goreecloud.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.min

/** The time of day a widget shows. Sun times come from weather the person turned on; otherwise usual hours are used. */
internal enum class WidgetMoment{MORNING,DAY,EVENING,NIGHT;
    companion object{
        const val SUNRISE=390
        const val SUNSET=1110
        private fun starts(sunrise:Int,sunset:Int)=listOf(MORNING to sunrise-45,DAY to sunrise+120,EVENING to sunset-120,NIGHT to sunset+45)
        /** Minutes are counted from local midnight. An impossible pair, such as polar night, falls back to usual hours. */
        private fun usable(sunrise:Int?,sunset:Int?)=if(sunrise!=null&&sunset!=null&&sunrise in 45..720&&sunset in 720..1390&&sunset-sunrise>250)sunrise to sunset else SUNRISE to SUNSET
        fun at(minute:Int,sunrise:Int?=null,sunset:Int?=null):WidgetMoment{
            val (rise,set)=usable(sunrise,sunset)
            return starts(rise,set).lastOrNull{minute>=it.second}?.first?:NIGHT
        }
        /** Minutes until the picture changes, or until midnight when the date does. */
        fun untilNext(minute:Int,sunrise:Int?=null,sunset:Int?=null):Int{
            val (rise,set)=usable(sunrise,sunset)
            return (starts(rise,set).map{it.second}+1440).filter{it>minute}.min()-minute
        }
    }
}

/** The view from the app icon: a sun over hills and water. Colors and places are those of the drawings approved on December 24, 2026. */
internal object WidgetArt{
    /** Sky top and bottom, water top and bottom, sun, glow, hills. */
    class Palette(val skyTop:Long,val skyLow:Long,val waterTop:Long,val waterLow:Long,val sun:Long,val glow:Long,val glowAlpha:Float,val hills:Long)
    private val light=mapOf(
        WidgetMoment.MORNING to Palette(0xFF2B3A8C,0xFF66468E,0xFF1C7288,0xFF0B3A5E,0xFFFFE3B0,0xFFFF9E8C,.78f,0xFF3B3A86),
        WidgetMoment.DAY to Palette(0xFF1A4990,0xFF2E67A4,0xFF17748B,0xFF0B4067,0xFFFFE08A,0xFFBFE3FF,.45f,0xFF1F4F86),
        WidgetMoment.EVENING to Palette(0xFF33267E,0xFF713A88,0xFF1A6F85,0xFF0B3A60,0xFFFFE08A,0xFFFF8F7A,.78f,0xFF4B3493),
        WidgetMoment.NIGHT to Palette(0xFF0A0F2C,0xFF28306A,0xFF123B5E,0xFF071A30,0xFFF4EBC8,0xFF8C9BE8,.45f,0xFF171C4A))
    private val dark=mapOf(
        WidgetMoment.MORNING to Palette(0xFF1E2964,0xFF433065,0xFF144D61,0xFF092946,0xFFFFE3B0,0xFFA56964,.78f,0xFF282960),
        WidgetMoment.DAY to Palette(0xFF133266,0xFF204673,0xFF114E63,0xFF092D4C,0xFFFFE08A,0xFF7C95AD,.45f,0xFF163660),
        WidgetMoment.EVENING to Palette(0xFF231C5B,0xFF4A2961,0xFF134B5F,0xFF092948,0xFFFFE08A,0xFFA55F58,.78f,0xFF322568),
        WidgetMoment.NIGHT to Palette(0xFF090D26,0xFF1C224E,0xFF0E2946,0xFF071429,0xFFF4EBC8,0xFF5C679F,.45f,0xFF111639))
    private val grayLight=Palette(0xFF24405A,0xFF3E6078,0xFF1B5468,0xFF0B2E45,0,0,0f,0xFF2C4A62)
    private val grayDark=Palette(0xFF192D44,0xFF2A4157,0xFF13394D,0xFF092136,0,0,0f,0xFF1E3349)
    fun palette(moment:WidgetMoment,overcast:Boolean,night:Boolean)=
        if(overcast&&moment!=WidgetMoment.NIGHT)(if(night)grayDark else grayLight) else (if(night)dark else light).getValue(moment)

    /** Where things stand, in dp. [horizon] is the edge of the water; the sun is left out when the sky is covered. */
    class View(val horizon:Float,val sunX:Float,val sunY:Float,val sunRadius:Float,val reflection:Float=.5f)
    enum class Form{WIDE,SMALL,SLIM}
    fun form(width:Float,height:Float)=if(height<110)Form.SLIM else if(width<250)Form.SMALL else Form.WIDE
    fun glance(width:Float,height:Float,moment:WidgetMoment):View{
        // place across, height above the water, radius; measured in the drawings
        val (x,above,r)=when(form(width,height)){
            Form.WIDE->when(moment){WidgetMoment.MORNING->Triple(.649f,12f,17f);WidgetMoment.DAY->Triple(.649f,24f,13f);WidgetMoment.EVENING->Triple(.7485f,6f,19f);WidgetMoment.NIGHT->Triple(.649f,26f,12f)}
            Form.SMALL->when(moment){WidgetMoment.MORNING->Triple(.744f,10f,13f);WidgetMoment.DAY->Triple(.634f,17f,10f);WidgetMoment.EVENING->Triple(.768f,7f,14f);WidgetMoment.NIGHT->Triple(.634f,17f,9f)}
            Form.SLIM->when(moment){WidgetMoment.MORNING->Triple(.52f,6f,10f);WidgetMoment.DAY->Triple(.52f,16f,8f);WidgetMoment.EVENING->Triple(.52f,2f,11f);WidgetMoment.NIGHT->Triple(.52f,20f,8f)}
        }
        val horizon=height*when(form(width,height)){Form.WIDE->116f/164;Form.SMALL->114f/164;Form.SLIM->50f/72}
        return View(horizon,width*x,horizon-above,r)
    }
    fun favorites(width:Float,height:Float,count:Int):View{
        fun view(horizon:Float,x:Float,above:Float,r:Float,reflection:Float=.5f)=View(height*horizon,width*x,height*horizon-above,r,reflection)
        return when(form(width,height)){
            Form.WIDE->if(count==0)view(86f/164,.766f,8f,18f) else if(count<=3)view(70f/164,.8655f,6f,17f) else view(34f/164,.877f,4f,12f,.22f)
            Form.SMALL->if(count==0)view(92f/164,.744f,6f,14f) else if(count==1)view(84f/164,.78f,8f,14f) else view(40f/164,.805f,5f,10f,.22f)
            Form.SLIM->view(30f/72,.877f,4f,9f,.22f)
        }
    }

    private val starsAt=listOf(212 to 12,229 to 49,205 to 72,332 to 81,246 to 93,321 to 100,192 to 28,274 to 88,181 to 93,335 to 14)
    /** Draws at [scale] pixels for each dp. [apps] adds the three raised apps for a widget without favorites. */
    fun scene(width:Float,height:Float,scale:Float,corner:Float,view:View,palette:Palette,stars:Boolean,apps:Boolean=false):Bitmap{
        val bitmap=Bitmap.createBitmap((width*scale).toInt().coerceAtLeast(1),(height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap);canvas.scale(bitmap.width/width,bitmap.height/height)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        val card=Path().apply{addRoundRect(RectF(0f,0f,width,height),corner,corner,Path.Direction.CW)}
        // One rounded shape first and everything else on top of its pixels, so the edge stays smooth.
        paint.color=palette.waterLow.toInt();canvas.drawPath(card,paint)
        paint.xfermode=android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP)
        fun vertical(top:Float,bottom:Float,a:Int,b:Int){paint.color=-1;paint.shader=LinearGradient(0f,top,0f,bottom,a,b,Shader.TileMode.CLAMP)}
        val horizon=view.horizon
        vertical(0f,horizon,palette.skyTop.toInt(),palette.skyLow.toInt());canvas.drawRect(0f,0f,width,horizon,paint);paint.shader=null
        if(stars){paint.color=0xA6FFFFFF.toInt();starsAt.forEachIndexed{i,(x,y)->canvas.drawCircle(width*x/342f,horizon*y/116f,if(i in setOf(0,3,6,9))1.8f else 1.2f,paint)}}
        val sun=palette.glowAlpha>0f
        if(sun){
            val glow=palette.glow.toInt() and 0xFFFFFF
            paint.color=-1;paint.shader=RadialGradient(view.sunX,view.sunY,view.sunRadius*4,((palette.glowAlpha*255).toInt() shl 24) or glow,glow,Shader.TileMode.CLAMP)
            canvas.drawRect(0f,0f,width,horizon,paint);paint.shader=null
            paint.color=palette.sun.toInt();canvas.drawCircle(view.sunX,view.sunY,view.sunRadius,paint)
        }
        val k=min(1f,horizon/90f)
        fun hill(points:List<Pair<Float,Float>>)=Path().apply{points.forEachIndexed{i,(x,up)->if(i==0)moveTo(width*x/342f,horizon-up*k) else lineTo(width*x/342f,horizon-up*k)};close()}
        paint.color=palette.hills.toInt()
        canvas.drawPath(hill(listOf(0f to 0f,0f to 9f,34f to 20f,68f to 6f,116f to 0f)),paint)
        canvas.drawPath(hill(listOf(178f to 0f,219f to 8f,294f to 30f,342f to 14f,342f to 0f)),paint)
        vertical(horizon,height,palette.waterTop.toInt(),palette.waterLow.toInt());canvas.drawRect(0f,horizon,width,height,paint);paint.shader=null
        if(sun){
            val end=horizon+(height-horizon)*.62f;val r=view.sunRadius;val color=palette.sun.toInt() and 0xFFFFFF
            vertical(horizon,end,((view.reflection*255).toInt() shl 24) or color,color)
            canvas.drawPath(Path().apply{moveTo(view.sunX-r*1.05f,horizon);lineTo(view.sunX+r*1.05f,horizon);lineTo(view.sunX+r*.55f,end);lineTo(view.sunX-r*.55f,end);close()},paint);paint.shader=null
        }
        if(apps)raised(canvas,paint,width,height)
        return bitmap.apply{density=(160*scale).toInt()}
    }
    private fun raised(canvas:Canvas,paint:Paint,width:Float,height:Float){
        val small=form(width,height)==Form.SMALL
        val at=if(small)listOf(Triple(width/2-36f,height-46f,35f),Triple(width/2,height-37.5f,38f),Triple(width/2+35.5f,height-46f,35f))
            else listOf(Triple(width-136f,height-53f,44f),Triple(width-92f,height-42f,47f),Triple(width-47f,height-53f,44f))
        // Top light, top low and side of the warm, the pale and the rose app.
        val looks=listOf(Triple(0xFFFFD884,0xFFFFA552,0xFFC9702A),Triple(0xFFFFFFFF,0xFFD7DEFF,0xFF8E97C9),Triple(0xFFFF9FB8,0xFFF25A86,0xFFA52C58))
        at.forEach{(x,y,w)->paint.color=0x80062338.toInt();canvas.drawOval(RectF(x-w/2,y+w*.13f,x+w/2,y+w*.45f),paint)}
        listOf(0,2,1).forEach{i->val (x,y,w)=at[i];val (bright,low,side)=looks[i]
            val s=w/17.85f;val lift=3.6f*s
            val top=tile(x,y-lift/2,s);val bottom=tile(x,y+lift/2,s)
            paint.color=side.toInt();canvas.drawPath(bottom,paint);canvas.drawRect(x-w/2,y-lift/2,x+w/2,y+lift/2,paint)
            paint.color=-1;paint.shader=LinearGradient(x,y-lift/2-5.7f*s,x,y-lift/2+5.7f*s,bright.toInt(),low.toInt(),Shader.TileMode.CLAMP);canvas.drawPath(top,paint);paint.shader=null
        }
    }
    /** A square with round corners seen from above at an angle, as in the app icon. */
    private fun tile(cx:Float,cy:Float,s:Float)=Path().apply{
        addRoundRect(RectF(-6.5f,-6.5f,6.5f,6.5f),3.6f,3.6f,Path.Direction.CW)
        transform(android.graphics.Matrix().apply{setValues(floatArrayOf(.80f*s,-.80f*s,cx,.44f*s,.44f*s,cy,0f,0f,1f))})
    }

    val glyphs=mapOf(
        "sun" to "M12 3v3M4.5 10.5l2 1.5M19.5 10.5l-2 1.5M3 18h18M7.5 18a4.5 4.5 0 0 1 9 0",
        "alarm" to "M12 9v4l2.5 2M5 4L2.5 6.5M19 4l2.5 2.5M12 5.5a7.5 7.5 0 1 0 0 15 7.5 7.5 0 0 0 0-15",
        "battery" to "M5.5 7h10a3 3 0 0 1 3 3v4a3 3 0 0 1-3 3h-10a3 3 0 0 1-3-3v-4a3 3 0 0 1 3-3M21.5 10.5v3M6 10.5v3",
        "refresh" to "M19.5 12a7.5 7.5 0 1 1-2.2-5.3L19.5 9M19.5 4.5V9H15",
        "all" to "M5 5h5v5H5zM14 5h5v5h-5zM5 14h5v5H5zM14 14h5v5h-5z",
        "lock" to "M7.5 11V8a4.5 4.5 0 0 1 9 0v3M6 11h12v9H6z")
    private fun stroke(canvas:Canvas,name:String,left:Float,top:Float,size:Float,color:Int,width:Float=2f){
        val path=PathParser().parsePathString(glyphs.getValue(name)).toPath().asAndroidPath()
        canvas.save();canvas.translate(left,top);canvas.scale(size/24f,size/24f)
        canvas.drawPath(path,Paint(Paint.ANTI_ALIAS_FLAG).apply{this.color=color;style=Paint.Style.STROKE;strokeWidth=width;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND});canvas.restore()
    }
    private fun square(size:Float,density:Float,draw:(Canvas)->Unit)=canvas(size,size,density,draw)
    private fun canvas(width:Float,height:Float,density:Float,draw:(Canvas)->Unit):Bitmap=
        Bitmap.createBitmap((width*density).toInt().coerceAtLeast(1),(height*density).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888).apply{this.density=(160*density).toInt();Canvas(this).apply{scale(density,density)}.also(draw)}
    fun glyph(kind:String,size:Float,density:Float)=square(size,density){
        stroke(it,if(kind=="low")"battery" else kind,0f,0f,size,when(kind){"sun","alarm"->0xFFFFD07A;"low"->0xFFFFB3AA;"battery"->0xFF7BE8A0;else->0xFFFFFFFF}.toInt())}
    fun weather(scene:WeatherScene,size:Float,density:Float):Bitmap{
        val px=(size*density).toInt().coerceAtLeast(1);val bitmap=Bitmap.createBitmap(px,px,Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(density),LayoutDirection.Ltr,androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap()),Size(px.toFloat(),px.toFloat())){weatherIcon(scene)}
        return bitmap.apply{this.density=(160*density).toInt()}
    }

    const val BADGE_ROOM=5f
    /** One app: its icon in the person's icon shape, a lock when it has a Launcher PIN, and its shadow on the water when it stands alone. */
    fun app(icon:Drawable,shape:String,locked:Boolean,size:Float,shadow:Float,density:Float)=canvas(size+BADGE_ROOM*2,size+shadow,density){canvas->
        val box=RectF(BADGE_ROOM,0f,BADGE_ROOM+size,size);val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        if(shadow>0){paint.color=0x80062338.toInt();canvas.drawOval(RectF(box.left+size*.097f,size-shadow*.55f,box.right-size*.097f,size+shadow),paint)}
        val radius=size*.235f
        if(IconMask.on(shape)){
            canvas.save();canvas.translate(box.left,box.top);draw(canvas,MaskedIcon(icon,IconMask.of(shape)),0f,size);canvas.restore()
            paint.style=Paint.Style.STROKE;paint.strokeWidth=1f;paint.color=0x57FFFFFF;box.inset(.5f,.5f);canvas.drawPath(IconMask.path(IconMask.of(shape),box),paint);box.inset(-.5f,-.5f);paint.style=Paint.Style.FILL
        }else if(icon is AdaptiveIconDrawable){
            // Mask on a layer of its own, so that the edge is smooth on every Android version.
            val layer=canvas.saveLayer(box,null);paint.color=-1;canvas.drawRoundRect(box,radius,radius,paint)
            val keep=canvas.saveLayer(box,Paint().apply{xfermode=android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)})
            canvas.translate(box.left,box.top)
            val more=size*.25f
            listOfNotNull(icon.background,icon.foreground).forEach{draw(canvas,it,-more,size+more)}
            canvas.restoreToCount(keep);canvas.restoreToCount(layer)
            paint.style=Paint.Style.STROKE;paint.strokeWidth=1f;paint.color=0x57FFFFFF;box.inset(.5f,.5f);canvas.drawRoundRect(box,radius,radius,paint);box.inset(-.5f,-.5f);paint.style=Paint.Style.FILL
        }else{canvas.save();canvas.translate(box.left,box.top);draw(canvas,icon,0f,size);canvas.restore()}
        if(locked){paint.color=-1;val x=box.right+BADGE_ROOM-11f;val y=size-13f;canvas.drawCircle(x,y,11f,paint);stroke(canvas,"lock",x-7f,y-7f,14f,0xFF2A2068.toInt(),2.4f)}
    }
    /** Drawables measure whole pixels, so they are drawn on a fine grid. */
    private fun draw(canvas:Canvas,icon:Drawable,from:Float,to:Float){
        val old=icon.copyBounds();canvas.save();canvas.translate(from,from);canvas.scale((to-from)/432f,(to-from)/432f)
        icon.setBounds(0,0,432,432);icon.draw(canvas);icon.bounds=old;canvas.restore()
    }
    /** The white button that opens every favorite. */
    fun all(size:Float,density:Float)=canvas(size+BADGE_ROOM*2,size,density){
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=-1};it.drawRoundRect(RectF(BADGE_ROOM,0f,BADGE_ROOM+size,size),size*.27f,size*.27f,paint)
        stroke(it,"all",BADGE_ROOM+size/2-13f,size/2-13f,26f,0xFF2A2068.toInt())
    }
}
