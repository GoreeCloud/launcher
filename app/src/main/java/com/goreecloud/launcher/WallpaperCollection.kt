package com.goreecloud.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import kotlin.random.Random

/** Original, deterministic local artwork. Vector-derived rendering avoids raster upscaling. */
internal object WallpaperCollection {
    data class Design(val name:String,val palette:List<String>,val style:Int)
    val designs=listOf(
        Design("Blue Hour",listOf("#081426","#2A638B","#F4B895","#14243D"),0),
        Design("Dune Light",listOf("#251520","#BD7652","#FFDAA0","#573047"),1),
        Design("Northern Lights",listOf("#07151C","#146E72","#B6FFDA","#203151"),2),
        Design("Midnight Orbit",listOf("#090E22","#34558C","#E4E8FF","#25294F"),3),
        Design("Glacier",listOf("#102239","#517EA5","#D3F5F7","#1C4265"),4),
        Design("Forest Mist",listOf("#0A211F","#397C67","#C2DEAC","#173B35"),0),
        Design("Ocean Current",listOf("#081F42","#087F9B","#91F5E5","#103966"),2),
        Design("Copper Fold",listOf("#2B171D","#BE7351","#FFD4A2","#552B39"),4),
        Design("Desert Moon",listOf("#24192C","#795478","#FFCE8A","#3C2949"),3),
        Design("Quiet Horizon",listOf("#182C43","#729FA8","#FFE0BA","#2B4D65"),1),
        Design("Obsidian Glass",listOf("#0B1019","#34415D","#C0CDE8","#202938"),5),
        Design("Emerald Canopy",listOf("#0D2E25","#347B54","#DBE9A4","#12392D"),0),
        Design("Solar Bloom",listOf("#32182B","#BC5370","#FFE2A2","#633452"),6),
        Design("Lavender Drift",listOf("#231B46","#8063B6","#F0D6FF","#37315A"),2),
        Design("Monochrome Atlas",listOf("#141C27","#596C7E","#D8E4E9","#263341"),7),
        Design("Coral Coast",listOf("#173344","#398B9B","#FFD4AF","#2C5261"),1),
        Design("Celestial Eclipse",listOf("#090D29","#6352AA","#FFCEAF","#23254F"),8),
        Design("Jade Silk",listOf("#112F37","#2E9584","#C5F7CE","#184954"),4),
        Design("Rain on Slate",listOf("#101D2D","#4C6A89","#CADCF4","#263A53"),9),
        Design("Rosewood",listOf("#331D2C","#B06173","#F4BEB0","#532D48"),5)
    )
    val categories=listOf("Landscapes","Atmosphere","Space","Sculptural","Graphic")
    fun category(index:Int)=when(designs[index].style){
        0,1->"Landscapes"
        2,9->"Atmosphere"
        3,8->"Space"
        4,5,6->"Sculptural"
        else->"Graphic"
    }
    fun indices(filter:String?):List<Int> = designs.indices.filter{filter==null||category(it)==filter}
    fun render(index:Int,width:Int,height:Int):Bitmap {
        require(index in designs.indices && width in 1..1440 && height in 1..3200)
        val d=designs[index];val colors=d.palette.map(Color::parseColor)
        val b=createBitmap(width,height,Bitmap.Config.ARGB_8888)
        val c=Canvas(b);c.scale(width/1000f,height/2200f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        fun gradient(a:Int,b:Int,y0:Float=0f,y1:Float=2200f):Shader=LinearGradient(0f,y0,0f,y1,a,b,Shader.TileMode.CLAMP)
        val focalX=if(index%2==0)680f else 320f
        p.shader=LinearGradient(0f,0f,1000f,2200f,intArrayOf(colors[0],colors[1],colors[3],colors[0]),floatArrayOf(0f,.46f,.82f,1f),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,1000f,2200f,p)
        p.shader=RadialGradient(focalX,640f,760f,intArrayOf(withAlpha(colors[2],135),withAlpha(colors[2],24),withAlpha(colors[2],0)),floatArrayOf(0f,.44f,1f),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,1000f,1800f,p)
        when(d.style){
            0 -> { // layered ridgelines with mist and a low sun
                p.shader=null;p.color=withAlpha(colors[2],190);c.drawCircle(focalX,650f,66f,p)
                for(layer in 0..5){
                    val y=950f+layer*210f
                    val r=Random(900+index*41+layer)
                    val points=(0..10).map{j->j*120f-100f to y-r.nextFloat()*(320f-layer*26f)}
                    val path=Path().apply{
                        moveTo(-100f,2300f);lineTo(points.first().first,points.first().second)
                        points.zipWithNext().forEach{(u,v)->quadTo(u.first,u.second,(u.first+v.first)/2,(u.second+v.second)/2)}
                        lineTo(points.last().first,points.last().second);lineTo(1100f,2300f);close()
                    }
                    p.shader=gradient(mix(colors[1],colors[2],.39f-layer*.06f),mix(colors[3],colors[0],layer*.16f),y-300,y+640)
                    c.drawPath(path,p)
                }
            }
            1 -> { // sweeping sand and water surfaces, thin specular ridges
                for(layer in 0..4){
                    val y=850f+layer*285f
                    val shift=if((layer+index)%2==0)1f else -1f
                    val ridge=Path().apply{moveTo(-100f,y);cubicTo(200f,y-420*shift,610f,y+270*shift,1100f,y-150*shift)}
                    val fill=Path(ridge).apply{lineTo(1100f,2300f);lineTo(-100f,2300f);close()}
                    p.shader=LinearGradient(50f,y-220,1000f,y+410,intArrayOf(mix(colors[1],colors[2],.67f-layer*.12f),colors[1],mix(colors[3],colors[0],.09f*layer)),null,Shader.TileMode.CLAMP)
                    c.drawPath(fill,p)
                    p.shader=null;p.color=withAlpha(colors[2],80-layer*10);p.style=Paint.Style.STROKE;p.strokeWidth=2.2f;c.drawPath(ridge,p);p.style=Paint.Style.FILL
                }
            }
            2 -> { // long luminous ribbons fading into deep sky
                for(i in 0..7){
                    val x=-460f+i*145f
                    val path=Path().apply{moveTo(x,-180f);cubicTo(x+900,460f,x-220,1170f,x+730,1850f);lineTo(x+810,1850f);cubicTo(x-35,1120f,x+1020,460f,x+110,-180f);close()}
                    p.shader=LinearGradient(x,180f,x+660,1660f,intArrayOf(withAlpha(colors[1],0),withAlpha(colors[2],115-i*9),withAlpha(colors[1],24),withAlpha(colors[2],0)),null,Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
            3 -> { // planetary limb with restrained stars and orbital rings
                p.shader=null;val r=Random(1024+index)
                repeat(180){p.color=withAlpha(colors[2],36+r.nextInt(145));c.drawCircle(r.nextFloat()*1000,r.nextFloat()*1900,.6f+r.nextFloat()*1.8f,p)}
                val x=focalX;val y=930f
                p.shader=RadialGradient(x-110f,y-150f,510f,intArrayOf(colors[2],colors[1],colors[3],colors[0]),floatArrayOf(0f,.45f,.76f,1f),Shader.TileMode.CLAMP)
                c.drawCircle(x,y,380f,p)
                p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=2.4f
                c.withSave{rotate(-24f,x,y);repeat(4){n->p.color=withAlpha(colors[2],150-n*28);drawOval(x-610-n*25,y-130-n*8,x+610+n*25,y+130+n*8,p)}}
                p.style=Paint.Style.FILL
            }
            4 -> { // sculpted silk, narrow light along each fold
                for(i in 0..5){
                    val x=-620f+i*300
                    val path=Path().apply{moveTo(x,-100f);cubicTo(x+890,420f,x-300,1420f,x+620,2300f);lineTo(x+1020,2300f);cubicTo(x+30,1280f,x+1170,420f,x+370,-100f);close()}
                    p.shader=LinearGradient(x,500f,x+700,1510f,intArrayOf(colors[0],colors[3],colors[1],mix(colors[2],colors[1],.63f),colors[3]),floatArrayOf(0f,.29f,.46f,.57f,1f),Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
            5 -> { // layered precision-cut glass facets
                for(i in 0..5){
                    val x=-400f+i*290f
                    val path=Path().apply{moveTo(x,-90f);lineTo(x+720f,520f);lineTo(x+120f,2300f);lineTo(x-390f,1600f);close()}
                    p.shader=LinearGradient(x,280f,x+600f,1720f,intArrayOf(colors[0],mix(colors[1],colors[2],.41f),colors[3]),floatArrayOf(0f,.44f,1f),Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                    p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=1.8f;p.color=withAlpha(colors[2],65);c.drawPath(path,p);p.style=Paint.Style.FILL
                }
            }
            6 -> { // translucent radial botanical sculpture
                for(i in 0..10){
                    val radius=820f-i*51f
                    p.shader=RadialGradient(focalX,850f,radius,intArrayOf(withAlpha(colors[2],0),withAlpha(colors[1],105),withAlpha(colors[2],118),withAlpha(colors[3],0)),floatArrayOf(0f,.47f,.71f,1f),Shader.TileMode.CLAMP)
                    c.withSave{rotate(i*33f,focalX,850f);drawOval(focalX-radius,850f-radius*.39f,focalX+radius,850f+radius*.39f,p)}
                }
            }
            7 -> { // cartographic relief contours, graphic but quiet
                p.shader=null;p.style=Paint.Style.STROKE
                for(i in 0..26){
                    val y=380f+i*75f
                    p.strokeWidth=if(i%5==0)3.5f else 1.5f
                    p.color=withAlpha(colors[2],if(i%5==0)145 else 56)
                    val path=Path().apply{moveTo(-100f,y);cubicTo(190f,y-360f,580f,y+350f,1100f,y-160f)}
                    c.drawPath(path,p)
                }
                p.style=Paint.Style.FILL
            }
            8 -> { // offset eclipse and luminous atmospheric ring
                p.shader=RadialGradient(focalX,850f,660f,intArrayOf(colors[2],colors[1],withAlpha(colors[2],0)),floatArrayOf(0f,.46f,1f),Shader.TileMode.CLAMP)
                c.drawCircle(focalX,850f,660f,p)
                p.shader=null;p.color=colors[0];c.drawCircle(focalX-32f,850f-25f,370f,p)
                p.style=Paint.Style.STROKE;p.strokeWidth=2.8f;p.color=withAlpha(colors[2],120);c.drawCircle(focalX-32f,825f,372f,p);p.style=Paint.Style.FILL
            }
            9 -> { // rain in diagonal motion with fine droplets
                p.shader=null;val r=Random(713+index)
                repeat(390){
                    val x=r.nextFloat()*1100f;val y=r.nextFloat()*2200f;val length=22f+r.nextFloat()*160f
                    p.color=withAlpha(colors[2],22+r.nextInt(100));p.strokeWidth=.7f+r.nextFloat()*2f
                    c.drawLine(x,y,x-length*.32f,y+length,p)
                }
            }
        }
        // Darken the lower third softly for icon and dock legibility.
        p.shader=gradient(withAlpha(colors[0],0),withAlpha(colors[0],100),1450f,2200f)
        c.drawRect(0f,1450f,1000f,2200f,p)
        // Subtle deterministic grain to reduce visible gradient banding.
        p.shader=null;val grain=Random(index+8192)
        repeat(10000){p.color=if(grain.nextBoolean())0x0BFFFFFF else 0x09000000;val x=grain.nextFloat()*1000f;val y=grain.nextFloat()*2200f;c.drawRect(x,y,x+1.5f,y+1.5f,p)}
        return b
    }
    private fun withAlpha(c:Int,a:Int)=Color.argb(a.coerceIn(0,255),Color.red(c),Color.green(c),Color.blue(c))
    private fun mix(a:Int,b:Int,t:Float):Int {
        val f=t.coerceIn(0f,1f)
        fun v(x:Int,y:Int)=(x+(y-x)*f).toInt()
        return Color.rgb(v(Color.red(a),Color.red(b)),v(Color.green(a),Color.green(b)),v(Color.blue(a),Color.blue(b)))
    }
}
