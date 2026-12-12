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
        Design("Blue Hour",listOf("#071727","#244c70","#87b3bb","#101f35"),0),
        Design("Dune Light",listOf("#442520","#b46e4b","#f3c591","#713c30"),1),
        Design("Northern Lights",listOf("#081822","#164e57","#8bd6ac","#112d42"),2),
        Design("Midnight Orbit",listOf("#080d1c","#283e64","#9ebce1","#111b32"),3),
        Design("Glacier",listOf("#132b40","#487d98","#c2e1e5","#254e65"),4),
        Design("Forest Mist",listOf("#0c292a","#34625b","#9abdab","#173d38"),0),
        Design("Ocean Current",listOf("#061f39","#125d83","#55c5c3","#0a3454"),2),
        Design("Copper Fold",listOf("#261917","#925647","#f0ad80","#562b28"),4),
        Design("Desert Moon",listOf("#1b2032","#765f7c","#efd1a3","#453546"),3),
        Design("Quiet Horizon",listOf("#28394c","#6f919d","#f1c9a6","#31475a"),1),
        Design("Obsidian Glass",listOf("#080c13","#273240","#8197ac","#111921"),5),
        Design("Emerald Canopy",listOf("#08231b","#235b48","#b4c990","#10382b"),0),
        Design("Solar Bloom",listOf("#2a1726","#a24950","#ffd293","#4a253b"),6),
        Design("Lavender Drift",listOf("#201a3c","#63538a","#d9c2e9","#38294e"),2),
        Design("Monochrome Atlas",listOf("#11151b","#46515b","#c7d1d6","#232a30"),7),
        Design("Coral Coast",listOf("#172b40","#497c88","#ffc2a1","#234e60"),1),
        Design("Celestial Eclipse",listOf("#090b20","#403e72","#e9c7a2","#1f1a40"),8),
        Design("Jade Silk",listOf("#112d30","#267a72","#9fe3bd","#183e42"),4),
        Design("Rain on Slate",listOf("#111c2b","#344c65","#a2c3d9","#203040"),9),
        Design("Rosewood",listOf("#301a27","#864858","#e9a9a0","#522c40"),5)
    )
    fun render(index:Int,width:Int,height:Int):Bitmap {
        require(index in designs.indices && width in 1..1440 && height in 1..3200)
        val d=designs[index];val colors=d.palette.map(Color::parseColor)
        val b=createBitmap(width,height,Bitmap.Config.ARGB_8888)
        val c=Canvas(b);c.scale(width/1000f,height/2200f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        fun gradient(a:Int,b:Int,y0:Float=0f,y1:Float=2200f):Shader=LinearGradient(0f,y0,0f,y1,a,b,Shader.TileMode.CLAMP)
        p.shader=gradient(colors[0],colors[1]);c.drawRect(0f,0f,1000f,2200f,p)
        p.shader=RadialGradient(700f,640f,850f, intArrayOf(withAlpha(colors[2],150),withAlpha(colors[2],0)),null,Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,1000f,1800f,p)
        when(d.style){
            0 -> { // layered, atmospheric mountain ridgelines
                for(layer in 0..5){
                    val y=890f+layer*210f
                    val r=Random(900+index*41+layer)
                    val path=Path().apply{moveTo(-100f,2200f);lineTo(-100f,y)
                        for(i in 0..10)lineTo(i*120f-100f,y-r.nextFloat()*(290f-layer*22f))
                        lineTo(1100f,2200f);close()}
                    p.shader=gradient(mix(colors[1],colors[2],.28f-layer*.04f),mix(colors[3],colors[0],layer*.12f),y-250,y+600)
                    c.drawPath(path,p)
                }
            }
            1 -> { // sweeping sunlit dune silhouettes
                for(layer in 0..5){
                    val y=960f+layer*240
                    val shift=if(layer%2==0)1f else -1f
                    val path=Path().apply{moveTo(-100f,y);cubicTo(180f,y-430*shift,580f,y+300*shift,1100f,y-120*shift);lineTo(1100f,2200f);lineTo(-100f,2200f);close()}
                    p.shader=LinearGradient(0f,y-230,1000f,y+300,intArrayOf(mix(colors[1],colors[2],.48f-layer*.055f),mix(colors[3],colors[0],.07f*layer)),null,Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
            2 -> { // translucent aurora / current ribbons
                for(i in 0..6){
                    val y=450f+i*220f
                    val path=Path().apply{moveTo(-200f,y);cubicTo(300f,y-520f,450f,y+420f,1200f,y-250f);lineTo(1200f,y+120f);cubicTo(600f,y+650f,200f,y-200f,-200f,y+200f);close()}
                    p.shader=LinearGradient(0f,y-300,1000f,y+400,intArrayOf(withAlpha(colors[1],35),withAlpha(colors[2],100-i*8),withAlpha(colors[3],30)),null,Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
            3 -> { // luminous planet and restrained starfield
                p.shader=null;val r=Random(1024+index)
                repeat(190){p.color=withAlpha(colors[2],40+r.nextInt(150));c.drawCircle(r.nextFloat()*1000,r.nextFloat()*1900,.5f+r.nextFloat()*1.7f,p)}
                p.shader=RadialGradient(365f,740f,430f,intArrayOf(colors[2],colors[1],colors[0]),floatArrayOf(0f,.58f,1f),Shader.TileMode.CLAMP)
                c.drawCircle(500f,900f,350f,p)
                p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=2.5f;p.color=withAlpha(colors[2],110)
                c.withSave{rotate(-23f,500f,900f);drawOval(-90f,700f,1090f,1100f,p)};p.style=Paint.Style.FILL
            }
            5 -> { // faceted glass planes
                for(i in 0..6){
                    val x=-260f+i*230f
                    val path=Path().apply{moveTo(x,-60f);lineTo(x+600f,360f);lineTo(x+120f,2260f);lineTo(x-420f,1740f);close()}
                    p.shader=LinearGradient(x,300f,x+480f,1800f,colors[3],mix(colors[1],colors[2],.22f),Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
            6 -> { // offset radial petals
                for(i in 0..8){
                    val radius=790f-i*68f
                    p.shader=RadialGradient(720f,820f,radius,intArrayOf(withAlpha(colors[2],92),withAlpha(colors[1],70),withAlpha(colors[3],0)),null,Shader.TileMode.CLAMP)
                    c.withSave{rotate(i*24f,720f,820f);drawOval(720f-radius,820f-radius*.58f,720f+radius,820f+radius*.58f,p)}
                }
            }
            7 -> { // topographic contour curves
                p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=2.8f
                for(i in 0..24){
                    val y=430f+i*75f
                    p.color=withAlpha(colors[2],(40+i*3).coerceAtMost(110))
                    val path=Path().apply{moveTo(-100f,y);cubicTo(230f,y-410f,550f,y+330f,1100f,y-130f)}
                    c.drawPath(path,p)
                }
                p.style=Paint.Style.FILL
            }
            8 -> { // eclipse with luminous corona
                p.shader=RadialGradient(510f,850f,520f,intArrayOf(colors[2],colors[1],withAlpha(colors[0],0)),floatArrayOf(0f,.62f,1f),Shader.TileMode.CLAMP)
                c.drawCircle(510f,850f,520f,p)
                p.shader=null;p.color=colors[0];c.drawCircle(500f,850f,320f,p)
            }
            9 -> { // fine diagonal rainfall over soft gradients
                p.shader=null;val r=Random(713+index)
                repeat(240){
                    val x=r.nextFloat()*1100f;val y=r.nextFloat()*2200f;val length=22f+r.nextFloat()*145f
                    p.color=withAlpha(colors[2],22+r.nextInt(52));p.strokeWidth=1f+r.nextFloat()*2f
                    c.drawLine(x,y,x- length*.28f,y+length,p)
                }
            }
            else -> { // polished diagonal layered folds
                for(i in 0..6){
                    val x=-350f+i*260
                    val path=Path().apply{moveTo(x,-100f);cubicTo(x+550,550f,x-240,1450f,x+400,2300f);lineTo(x+800,2300f);cubicTo(x+200,1350f,x+900,600f,x+360,-100f);close()}
                    p.shader=LinearGradient(x,650f,x+560,1250f,intArrayOf(colors[3],colors[1],mix(colors[2],colors[1],.26f),colors[3]),floatArrayOf(0f,.37f,.62f,1f),Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
        }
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
