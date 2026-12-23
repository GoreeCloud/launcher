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
        Design("Midnight Rack",listOf("#090E22","#34558C","#E4E8FF","#25294F"),3),
        Design("Glacier",listOf("#102239","#517EA5","#D3F5F7","#1C4265"),4),
        Design("Forest Mist",listOf("#0A211F","#397C67","#C2DEAC","#173B35"),0),
        Design("Ocean Current",listOf("#081F42","#087F9B","#91F5E5","#103966"),2),
        Design("Copper Fold",listOf("#2B171D","#BE7351","#FFD4A2","#552B39"),4),
        Design("Copper Patchbay",listOf("#24192C","#795478","#FFCE8A","#3C2949"),3),
        Design("Quiet Horizon",listOf("#182C43","#729FA8","#FFE0BA","#2B4D65"),1),
        Design("Obsidian Glass",listOf("#0B1019","#34415D","#C0CDE8","#202938"),5),
        Design("Emerald Canopy",listOf("#0D2E25","#347B54","#DBE9A4","#12392D"),0),
        Design("Solar Bloom",listOf("#32182B","#BC5370","#FFE2A2","#633452"),6),
        Design("Lavender Drift",listOf("#231B46","#8063B6","#F0D6FF","#37315A"),2),
        Design("Monochrome Atlas",listOf("#141C27","#596C7E","#D8E4E9","#263341"),7),
        Design("Coral Coast",listOf("#173344","#398B9B","#FFD4AF","#2C5261"),1),
        Design("Silicon Core",listOf("#090D29","#6352AA","#FFCEAF","#23254F"),8),
        Design("Jade Silk",listOf("#112F37","#2E9584","#C5F7CE","#184954"),4),
        Design("Rain on Slate",listOf("#101D2D","#4C6A89","#CADCF4","#263A53"),9),
        Design("Rosewood",listOf("#331D2C","#B06173","#F4BEB0","#532D48"),5),
        Design("Moonlit Orchard",listOf("#0B1230","#35488A","#F6E7C1","#16204A"),10),
        Design("Golden Field",listOf("#2C1B12","#C98A3C","#FFE3A3","#5A3A1E"),11),
        Design("Paper Lanterns",listOf("#1C0F1E","#A8465A","#FFC98F","#3A1C38"),12),
        Design("Atrium Light",listOf("#141C26","#5C7389","#F2E3CC","#25313F"),13),
        Design("City Dusk",listOf("#10162B","#4C5F9A","#FFC8A2","#1C2644"),14),
        Design("Paper Layers",listOf("#13252E","#3F7F8C","#E4F2EE","#1E3C48"),15),
        Design("Signal Arcs",listOf("#0C1A24","#1F7A8C","#BFEFE6","#143542"),16),
        Design("Slate Tiles",listOf("#151A22","#4E5F75","#C9D6E6","#232C39"),17)
    )
    /** Two sets without overlap: calm scenery for Personal, structure and material for Work. */
    val personal=listOf(0,1,2,5,6,9,11,12,13,15,18,20,21,22)
    val work=listOf(10,3,4,7,8,14,16,17,19,23,24,25,26,27)
    fun forProfile(work:Boolean)=if(work)this.work else personal
    val categories=listOf("Landscapes","Atmosphere","Technology","Sculptural","Graphic")
    fun category(index:Int)=when(designs[index].style){
        0,1,10,11->"Landscapes"
        2,9,12->"Atmosphere"
        3,8->"Technology"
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
            3 -> { // front-plane network equipment: rack units or fiber patch panel
                val rack=index==3
                val left=145f;val right=855f;val top=510f;val bottom=1640f
                p.shader=LinearGradient(left,top,right,bottom,intArrayOf(colors[3],colors[0],colors[3]),null,Shader.TileMode.CLAMP)
                c.drawRoundRect(left,top,right,bottom,28f,28f,p)
                p.shader=null;p.color=mix(colors[3],colors[2],.25f)
                c.drawRoundRect(left+18,top+18,left+54,bottom-18,8f,8f,p)
                c.drawRoundRect(right-54,top+18,right-18,bottom-18,8f,8f,p)
                for(i in 0..22){
                    p.color=colors[0];val y=top+42+i*47
                    c.drawCircle(left+36,y,4f,p);c.drawCircle(right-36,y,4f,p)
                }
                for(unit in 0..6){
                    val y=top+65+unit*143f
                    p.shader=LinearGradient(0f,y,0f,y+126,intArrayOf(mix(colors[3],colors[2],.20f),colors[0],colors[3]),null,Shader.TileMode.CLAMP)
                    c.drawRoundRect(left+66,y,right-66,y+126,9f,9f,p)
                    p.shader=null
                    for(port in 0..7){
                        val x=left+100+port*61f
                        p.color=mix(colors[0],colors[1],.15f)
                        c.drawRoundRect(x,y+35,x+46,y+84,4f,4f,p)
                        p.color=mix(colors[2],colors[1],.28f)
                        if(rack){
                            c.drawRect(x+9,y+42,x+37,y+46,p)
                            p.color=colors[3];c.drawRect(x+10,y+59,x+36,y+74,p)
                        }else{
                            c.drawRoundRect(x+10,y+46,x+36,y+71,5f,5f,p)
                            p.color=colors[0];c.drawRect(x+17,y+51,x+29,y+66,p)
                        }
                    }
                    p.color=colors[2];c.drawCircle(right-88,y+19,3.5f,p)
                    p.color=withAlpha(colors[2],70);c.drawRect(left+84,y+105,right-84,y+107,p)
                }
                if(!rack){
                    // Each cable originates at a visible patch connector; no fabricated network topology.
                    for(port in 0..5){
                        val x=left+123+port*61f
                        val y=top+65+(port%3)*143f+62
                        val path=Path().apply{moveTo(x,y);cubicTo(x,y+130,right-100,y+180,right-92,bottom+80+port*28)}
                        p.style=Paint.Style.STROKE;p.strokeCap=Paint.Cap.ROUND;p.strokeWidth=15f;p.color=colors[0];c.drawPath(path,p)
                        p.strokeWidth=8f;p.color=mix(colors[1],colors[2],.32f+port*.08f);c.drawPath(path,p)
                        p.style=Paint.Style.FILL
                    }
                }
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
            8 -> { // stylized printed circuit board with a single packaged processor
                val x=500f;val y=1070f
                p.shader=null;p.style=Paint.Style.STROKE
                for(side in 0..3)c.withSave{
                    rotate(side*90f,x,y)
                    for(pin in 0..11){
                        val px=x-165+pin*30f
                        val bend=if(pin<6)-1f else 1f
                        val end=px+bend*(30+pin%6*17)
                        val path=Path().apply{moveTo(px,y-215);lineTo(px,y-330-pin%3*26);lineTo(end,y-410-pin%3*26);lineTo(end,y-550-pin%4*18)}
                        p.strokeWidth=3f;p.color=withAlpha(colors[2],125);drawPath(path,p)
                        p.style=Paint.Style.FILL;drawCircle(end,y-550-pin%4*18,6f,p)
                        p.style=Paint.Style.STROKE
                    }
                }
                p.style=Paint.Style.FILL
                p.shader=LinearGradient(x-245,y-245,x+245,y+245,intArrayOf(colors[3],colors[0],colors[3]),null,Shader.TileMode.CLAMP)
                c.drawRoundRect(x-230,y-230,x+230,y+230,16f,16f,p)
                p.shader=null;p.color=mix(colors[2],colors[1],.45f)
                for(side in 0..3)c.withSave{
                    rotate(side*90f,x,y)
                    for(pin in 0..11){val px=x-165+pin*30f;drawRect(px-6,y-250,px+6,y-206,p)}
                }
                p.shader=LinearGradient(x-175,y-175,x+175,y+175,intArrayOf(colors[2],colors[1],colors[3]),null,Shader.TileMode.CLAMP)
                c.drawRoundRect(x-180,y-180,x+180,y+180,12f,12f,p)
                p.shader=null;p.color=withAlpha(colors[0],120)
                for(row in 0..7)for(col in 0..7)c.drawRect(x-144+col*37,y-144+row*37,x-113+col*37,y-113+row*37,p)
                p.color=colors[2];c.drawCircle(x-199,y-199,7f,p)
            }
            9 -> { // rain in diagonal motion with fine droplets
                p.shader=null;val r=Random(713+index)
                repeat(390){
                    val x=r.nextFloat()*1100f;val y=r.nextFloat()*2200f;val length=22f+r.nextFloat()*160f
                    p.color=withAlpha(colors[2],22+r.nextInt(100));p.strokeWidth=.7f+r.nextFloat()*2f
                    c.drawLine(x,y,x-length*.32f,y+length,p)
                }
            }
            10 -> { // moon and stars above quiet orchard hills
                p.shader=null;val r=Random(2210)
                repeat(240){p.color=withAlpha(colors[2],40+r.nextInt(170));c.drawCircle(r.nextFloat()*1000f,r.nextFloat()*1150f,.8f+r.nextFloat()*2.2f,p)}
                p.shader=RadialGradient(focalX,640f,330f,intArrayOf(withAlpha(colors[2],120),withAlpha(colors[2],0)),null,Shader.TileMode.CLAMP);c.drawCircle(focalX,640f,330f,p)
                p.shader=null;p.color=colors[2];c.drawCircle(focalX,640f,92f,p)
                p.color=withAlpha(colors[1],46);c.drawCircle(focalX-28,620f,20f,p);c.drawCircle(focalX+30,666f,14f,p);c.drawCircle(focalX+12,600f,9f,p)
                for(layer in 0..3){
                    val y=1230f+layer*215f
                    fun hill(x:Float)=y+70f*kotlin.math.sin(x/190f+layer*1.7f)+34f*kotlin.math.sin(x/83f+layer)
                    val path=Path().apply{moveTo(-20f,2300f);for(j in 0..52)lineTo(-20f+j*20f,hill(-20f+j*20f));lineTo(1020f,2300f);close()}
                    p.shader=gradient(mix(colors[3],colors[0],layer*.27f),mix(colors[3],colors[0],.22f+layer*.26f),y-80,y+420);c.drawPath(path,p)
                    p.shader=null;p.color=mix(colors[0],Color.BLACK,.12f+layer*.1f)
                    for(tree in 0..(9-layer)){val x=30f+tree*(1000f/(9-layer))+layer*23f;val size=18f+layer*9f;c.drawRect(x-2-layer*.6f,hill(x)-size*.7f,x+2+layer*.6f,hill(x)+8f,p);c.drawCircle(x,hill(x)-size*1.35f,size,p)}
                }
            }
            11 -> { // furrows running to a low sun
                val horizon=980f
                p.shader=RadialGradient(focalX,horizon-40,430f,intArrayOf(withAlpha(colors[2],230),withAlpha(colors[2],70),withAlpha(colors[2],0)),floatArrayOf(0f,.35f,1f),Shader.TileMode.CLAMP);c.drawRect(0f,350f,1000f,horizon,p)
                p.shader=null;p.color=colors[2];c.drawCircle(focalX,horizon-60,74f,p)
                p.shader=gradient(mix(colors[1],colors[2],.25f),colors[0],horizon,2200f);c.drawRect(0f,horizon,1000f,2200f,p)
                for(i in -13..13){
                    val path=Path().apply{moveTo(focalX+i*9f,horizon);lineTo(focalX+i*9f+5f,horizon);lineTo(focalX+i*230f+120f,2300f);lineTo(focalX+i*230f,2300f);close()}
                    p.shader=gradient(withAlpha(colors[2],30),withAlpha(if(i%2==0)colors[0] else colors[3],150),horizon,2200f);c.drawPath(path,p)
                }
                p.shader=null;p.color=mix(colors[3],colors[0],.45f)
                val far=Path().apply{moveTo(0f,horizon+6);for(j in 0..50)lineTo(j*20f,horizon-14f-18f*kotlin.math.abs(kotlin.math.sin(j*.9f))-(if(j%7<3)16f else 0f));lineTo(1000f,horizon+6);close()};c.drawPath(far,p)
            }
            12 -> { // soft lanterns floating at different depths
                val r=Random(4412)
                repeat(46){
                    val depth=it/46f;val x=r.nextFloat()*1000f;val y=120f+r.nextFloat()*1900f;val radius=18f+depth*depth*92f
                    p.shader=RadialGradient(x,y,radius*2.1f,intArrayOf(withAlpha(colors[2],(70+depth*70).toInt()),withAlpha(colors[1],36),withAlpha(colors[1],0)),floatArrayOf(0f,.45f,1f),Shader.TileMode.CLAMP);c.drawCircle(x,y,radius*2.1f,p)
                    p.shader=LinearGradient(x,y-radius,x,y+radius,withAlpha(colors[2],(90+depth*90).toInt()),withAlpha(colors[1],(80+depth*90).toInt()),Shader.TileMode.CLAMP)
                    c.drawRoundRect(x-radius*.62f,y-radius*.8f,x+radius*.62f,y+radius*.8f,radius*.5f,radius*.5f,p)
                }
            }
            13 -> { // nested arches with daylight at the far end
                for(i in 0..7){
                    val t=i/7f;val half=560f-t*400f;val top=300f+t*430f;val bottom=2300f-t*820f
                    p.shader=LinearGradient(500-half,top,500+half,bottom,mix(colors[0],colors[2],t*.62f),mix(colors[3],colors[1],t),Shader.TileMode.CLAMP)
                    val arch=Path().apply{moveTo(500-half,bottom);lineTo(500-half,top+half);arcTo(500-half,top,500+half,top+half*2,180f,180f,false);lineTo(500+half,bottom);close()}
                    c.drawPath(arch,p)
                    p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=2.4f;p.color=withAlpha(colors[2],46+i*12);c.drawPath(arch,p);p.style=Paint.Style.FILL
                }
            }
            14 -> { // three depths of a city with a few lit windows
                for(layer in 0..2){
                    val r=Random(6100+layer);var x=-40f;val base=2300f
                    while(x<1040f){
                        val width=70f+r.nextFloat()*(60f+layer*30f);val top=1010f+layer*250f+r.nextFloat()*280f
                        p.shader=gradient(mix(colors[1],colors[0],.12f+layer*.34f),mix(colors[3],colors[0],.2f+layer*.3f),top,top+900f);c.drawRect(x,top,x+width,base,p)
                        p.shader=null
                        var wy=top+34f
                        while(wy<2150f){var wx=x+14f;while(wx<x+width-16f){if(r.nextFloat()<.17f){p.color=withAlpha(colors[2],70+layer*50);c.drawRect(wx,wy,wx+9f,wy+15f,p)};wx+=22f};wy+=38f}
                        x+=width+3f+r.nextFloat()*10f
                    }
                }
            }
            15 -> { // cut paper sheets, each with a soft shadow below its edge
                for(layer in 0..6){
                    val y=430f+layer*255f;val swing=if(layer%2==0)1f else -1f
                    fun edge(dy:Float)=Path().apply{moveTo(-60f,y+dy);cubicTo(260f,y-230f*swing+dy,640f,y+250f*swing+dy,1060f,y-90f*swing+dy);lineTo(1060f,2300f);lineTo(-60f,2300f);close()}
                    p.shader=null
                    for(s in 1..7){p.color=withAlpha(colors[0],20);c.drawPath(edge(-s*4f),p)}
                    p.shader=LinearGradient(0f,y-200,1000f,y+500,mix(colors[2],colors[1],(layer*.17f)),mix(colors[1],colors[3],(layer*.17f)),Shader.TileMode.CLAMP);c.drawPath(edge(0f),p)
                }
            }
            16 -> { // concentric arcs from one corner
                p.style=Paint.Style.STROKE;p.shader=null
                for(i in 0..19){
                    val radius=240f+i*98f
                    p.strokeWidth=if(i%4==0)30f else 10f+i%3*7f
                    p.color=withAlpha(mix(colors[1],colors[2],(i%5)*.22f),150-i*5);c.drawCircle(980f,2080f,radius,p)
                }
                p.style=Paint.Style.FILL;p.color=colors[2];c.drawCircle(980f,2080f,92f,p)
            }
            17 -> { // tilted stone tiles catching light from one side
                val r=Random(7717)
                c.withSave{
                    rotate(-14f,500f,1100f)
                    for(row in -2..16)for(col in -2..8){
                        val x=col*156f+(if(row%2==0)0f else 78f)-60f;val y=row*156f-90f;val tone=r.nextFloat()
                        p.shader=LinearGradient(x,y,x+146f,y+146f,mix(colors[1],colors[2],tone*.34f),mix(colors[3],colors[0],.2f+tone*.5f),Shader.TileMode.CLAMP);drawRoundRect(x,y,x+146f,y+146f,18f,18f,p)
                        p.shader=null;p.color=withAlpha(colors[2],34);drawRoundRect(x+5f,y+4f,x+141f,y+7f,2f,2f,p)
                    }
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
