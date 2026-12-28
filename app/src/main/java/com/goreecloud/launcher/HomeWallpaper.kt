package com.goreecloud.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.scale
import java.io.File
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One wallpaper per profile, drawn by the launcher. The Android home and lock wallpapers are never changed. */
internal object HomeWallpaper {
    const val ANDROID="android"
    const val PHOTO="photo"
    const val DEFAULT_WORK="Clay Steps"
    const val DEFAULT_PERSONAL="Golden Hour"
    fun default(work:Boolean)=if(work)DEFAULT_WORK else DEFAULT_PERSONAL
    val dimRange=0..60
    fun key(work:Boolean)=if(work)WorkSpace.PREFIX+"wallpaper" else "wallpaper"
    fun dimKey(work:Boolean)=key(work)+"_dim"
    fun versionKey(work:Boolean)=key(work)+"_version"
    fun placeKey(work:Boolean)=key(work)+"_place"
    /** A new photo waits here until the person uses it. */
    fun draftFile(work:Boolean)="new-"+photoFile(work)
    fun photoFile(work:Boolean)=if(work)"wallpaper-work.jpg" else "wallpaper-personal.jpg"
    fun design(choice:String,work:Boolean)=WallpaperCollection.forProfile(work).firstOrNull{WallpaperCollection.designs[it].name==choice}?:-1
    /** Personal keeps the Android wallpaper until the person chooses. Work always starts with its own.
     * A design that no longer exists is replaced by the first one of the same home. */
    fun choice(raw:Map<String,*>,work:Boolean):String{
        val saved=raw[key(work)] as? String
        return when{
            saved==ANDROID||saved==PHOTO->saved
            saved!=null->if(design(saved,work)>=0)saved else default(work)
            else->if(work)DEFAULT_WORK else ANDROID
        }
    }
    fun dim(raw:Map<String,*>,work:Boolean)=((raw[dimKey(work)] as? Int)?:0).coerceIn(dimRange)/100f
    /** How much of the Work home is on screen, from 0 to 1, at a pager position. */
    fun workShare(position:Float,count:Int,twoHomes:Boolean):Float{
        if(!twoHomes)return 0f
        val base=floor(position).toInt();val part=position-base
        fun isWork(page:Int)=LoopingHomePages.logical(count,page)==WorkSpace.PAGE
        return (if(isWork(base))1f-part else 0f)+(if(isWork(base+1))part else 0f)
    }
    /** Personal stays solid below a Work image, so the swipe never shows a dark gap between them. */
    fun personalAlpha(share:Float,workDrawn:Boolean)=if(share>=1f)0f else if(workDrawn)1f else 1f-share
    /** White labels need a darker picture behind them. Only a very bright picture is shaded much, because the labels have their own shadow. */
    fun contrastDim(luminance:Float)=(((luminance-.42f)/.58f).coerceIn(0f,1f)).let{Math.pow(it.toDouble(),1.4).toFloat()*.34f}
}

internal class LoadedWallpaper(val image:ImageBitmap,val contrastDim:Float,val soft:ImageBitmap)

internal object WallpaperLoader {
    private const val KEPT=2
    private const val SAVED=4
    private val cache=LinkedHashMap<String,LoadedWallpaper>()
    @Synchronized private fun cached(key:String)=cache[key]
    @Synchronized private fun keep(key:String,value:LoadedWallpaper){
        cache.remove(key);cache[key]=value
        while(cache.size>KEPT)cache.remove(cache.keys.first())
    }
    private val drawing=Any()
    /** Two homes and their cards ask for the same picture at once; only the first one draws it. */
    fun load(context:Context,choice:String,work:Boolean,version:Int,width:Int,height:Int,place:PhotoPlace=PhotoPlace()):LoadedWallpaper?=synchronized(drawing){loadOnce(context,choice,work,version,width,height,place)}
    /** The whole photo, for placing it. */
    fun whole(context:Context,work:Boolean,draft:Boolean):LoadedWallpaper?{
        val file=File(context.filesDir,if(draft)HomeWallpaper.draftFile(work) else HomeWallpaper.photoFile(work)).path
        return BitmapFactory.decodeFile(file)?.let{LoadedWallpaper(it.asImageBitmap(),HomeWallpaper.contrastDim(luminance(it)),soften(it).asImageBitmap())}
    }
    /** A small picture for lists, without touching the full-size cache. */
    fun small(context:Context,choice:String,photo:File):ImageBitmap?=when(choice){
        HomeWallpaper.ANDROID->null
        HomeWallpaper.PHOTO->BitmapFactory.decodeFile(photo.path,BitmapFactory.Options().apply{inSampleSize=4})?.asImageBitmap()
        else->WallpaperCollection.designs.indexOfFirst{it.name==choice}.takeIf{it>=0}?.let{WallpaperCollection.load(context,it,360,800).asImageBitmap()}
    }
    /** Earlier versions saved drawn wallpapers here. */
    private fun clearEarlier(context:Context){context.cacheDir.listFiles{f->f.name.startsWith("wallpaper-")}.orEmpty().forEach{it.delete()}}
    private fun loadOnce(context:Context,choice:String,work:Boolean,version:Int,width:Int,height:Int,place:PhotoPlace):LoadedWallpaper?{
        if(choice==HomeWallpaper.ANDROID||width<=0||height<=0)return null
        val short=minOf(width,height).coerceAtMost(1440);val long=maxOf(width,height).coerceAtMost(3200)
        val placed=choice==HomeWallpaper.PHOTO&&place!=PhotoPlace()
        val key="$work|$choice|$version|$short|$long"+if(placed)"|"+place.encode() else ""
        cached(key)?.let{return it}
        val bitmap=if(choice==HomeWallpaper.PHOTO)BitmapFactory.decodeFile(File(context.filesDir,HomeWallpaper.photoFile(work)).path)?.let{if(placed)place(it,place,width,height) else it}
            else HomeWallpaper.design(choice,work).takeIf{it>=0}?.let{clearEarlier(context);WallpaperCollection.load(context,it,short,long)}
        return bitmap?.let{LoadedWallpaper(it.asImageBitmap(),HomeWallpaper.contrastDim(luminance(it)),soften(it).asImageBitmap()).also{loaded->keep(key,loaded)}}
    }
    /** Only the chosen part of the photo, at the size of the screen. */
    private fun place(photo:Bitmap,place:PhotoPlace,width:Int,height:Int):Bitmap{
        val shrink=minOf(1f,3200f/maxOf(width,height));val w=(width*shrink).toInt().coerceAtLeast(1);val h=(height*shrink).toInt().coerceAtLeast(1)
        val part=place.part(photo.width,photo.height,w,h);val scale=w/part.width;val target=androidx.core.graphics.createBitmap(w,h)
        android.graphics.Canvas(target).drawBitmap(photo,android.graphics.Matrix().apply{setTranslate(-part.left,-part.top);postScale(scale,scale)},android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG))
        photo.recycle();return target
    }
    /** Halving keeps every pixel's share, so the small copy is an even blur. */
    private fun soften(bitmap:Bitmap):Bitmap{
        var current=bitmap
        while(minOf(current.width,current.height)>48){val next=current.scale(current.width/2,current.height/2);if(current!==bitmap)current.recycle();current=next}
        return if(current===bitmap)bitmap.copy(Bitmap.Config.ARGB_8888,false) else current
    }
    private fun luminance(bitmap:Bitmap):Float{
        val small=bitmap.scale(16,16);var sum=0f
        for(x in 0 until 16)for(y in 0 until 16){val c=small.getPixel(x,y)
            sum+=(.2126f*android.graphics.Color.red(c)+.7152f*android.graphics.Color.green(c)+.0722f*android.graphics.Color.blue(c))/255f}
        if(small!==bitmap)small.recycle()
        return sum/256f
    }
    /** Copies a chosen photo into private launcher storage, no larger than the screen needs and without its hidden details. The photo in use stays until this one is used. */
    fun savePhoto(context:Context,uri:Uri,work:Boolean){
        val limit=3200
        val bitmap=if(Build.VERSION.SDK_INT>=28)ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver,uri)){decoder,info,_->
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
            val longest=maxOf(info.size.width,info.size.height)
            if(longest>limit)decoder.setTargetSize((info.size.width.toLong()*limit/longest).toInt().coerceAtLeast(1),(info.size.height.toLong()*limit/longest).toInt().coerceAtLeast(1))
        }else{
            val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            context.contentResolver.openInputStream(uri).use{BitmapFactory.decodeStream(it,null,bounds)}
            var sample=1;while(maxOf(bounds.outWidth,bounds.outHeight)/sample>limit)sample*=2
            context.contentResolver.openInputStream(uri).use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}
        }
        checkNotNull(bitmap){"Unreadable image"}
        val target=File(context.filesDir,HomeWallpaper.draftFile(work));val part=File(context.filesDir,target.name+".part")
        try{
            part.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.JPEG,92,it))}
            check(part.renameTo(target))
        }finally{part.delete();bitmap.recycle()}
    }
}

@Composable internal fun loadedWallpaper(context:Context,raw:Map<String,*>,work:Boolean,width:Int,height:Int):LoadedWallpaper?{
    val choice=HomeWallpaper.choice(raw,work);val version=(raw[HomeWallpaper.versionKey(work)] as? Int)?:0;val place=if(choice==HomeWallpaper.PHOTO)PhotoPlace.parse(raw[HomeWallpaper.placeKey(work)] as? String) else PhotoPlace()
    val loaded by produceState<LoadedWallpaper?>(null,choice,version,width,height,place){
        value=withContext(Dispatchers.Default){runCatching{WallpaperLoader.load(context,choice,work,version,width,height,place)}.getOrNull()}
    }
    return loaded
}

/** Sits behind the Home pages and follows the swipe between Personal and Work. */
@Composable internal fun HomeWallpaperLayer(context:Context,raw:Map<String,*>,twoHomes:Boolean,count:Int,pager:PagerState,modifier:Modifier=Modifier){
    BoxWithConstraints(modifier.fillMaxSize()){
        val personal=loadedWallpaper(context,raw,false,constraints.maxWidth,constraints.maxHeight)
        val work=if(twoHomes)loadedWallpaper(context,raw,true,constraints.maxWidth,constraints.maxHeight) else null
        val personalDim=(HomeWallpaper.dim(raw,false)+(personal?.contrastDim?:0f)).coerceAtMost(.75f)
        val workDim=if(twoHomes)(HomeWallpaper.dim(raw,true)+(work?.contrastDim?:0f)).coerceAtMost(.75f) else 0f
        fun share()=HomeWallpaper.workShare(pager.currentPage+pager.currentPageOffsetFraction,count,twoHomes)
        val personalIn by animateFloatAsState(if(personal!=null)1f else 0f,tween(220),label="Personal wallpaper")
        val workIn by animateFloatAsState(if(work!=null)1f else 0f,tween(220),label="Work wallpaper")
        if(personal!=null)Image(personal.image,null,Modifier.fillMaxSize().graphicsLayer{alpha=personalIn*HomeWallpaper.personalAlpha(share(),work!=null)},contentScale=ContentScale.Crop)
        if(work!=null)Image(work.image,null,Modifier.fillMaxSize().graphicsLayer{alpha=workIn*share()},contentScale=ContentScale.Crop)
        if(personalDim>0f||workDim>0f)Box(Modifier.fillMaxSize().graphicsLayer{val s=share();alpha=personalDim*(1f-s)+workDim*s}.background(Color.Black))
    }
}
