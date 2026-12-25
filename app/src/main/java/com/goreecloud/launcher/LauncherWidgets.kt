package com.goreecloud.launcher

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Date
import java.util.concurrent.Executors

/** What the Android widgets say. Nothing here reads the phone, so every rule can be tested. */
internal object WidgetFacts{
    /** Preferences that change what a widget shows. Weather settings also decide whether a saved reading may stay. */
    fun shows(key:String?)=key!=null&&(key=="favorites"||key=="hidden"||key=="icon_pack"||key=="icon_shape"||key.startsWith("app_icon:")||key.startsWith("app_label:")||key in GlanceWeather.keys)
    const val OLD_MS=3_600_000L
    const val KEEP_MS=43_200_000L
    /** In the small and slim forms an alarm replaces the weather only when it is near. */
    const val NEAR_ALARM_MS=32_400_000L
    /** [kind] also names the glyph. [short] leaves out the word that the glyph already says. */
    data class Next(val kind:String,val text:String,val short:String)
    /** A low battery first, then an alarm of the next 24 hours, then the sun, then the battery. */
    fun next(level:Int,charging:Boolean,alarm:Long?,sun:Pair<String,Long>?,now:Long,time:(Long)->String):Next?{
        val battery=if(level in 0..100)Next("battery","Battery $level%","Battery $level%") else null
        return when{
            battery!=null&&GlanceExtras.lowBattery(level,charging)->battery.copy(kind="low")
            alarm!=null&&GlanceExtras.soon(alarm,now)->Next("alarm","Alarm ${time(alarm)}",time(alarm))
            sun!=null->Next("sun","${sun.first} ${time(sun.second)}","${sun.first} ${time(sun.second)}")
            else->battery
        }
    }
    fun replacesWeather(next:Next?,alarm:Long?,now:Long)=next?.kind=="low"||next?.kind=="alarm"&&alarm!=null&&alarm-now<=NEAR_ALARM_MS
    fun old(read:Long,now:Long)=now-read !in 0..OLD_MS
    fun usable(read:Long,now:Long)=now-read in 0..KEEP_MS
    /** Favorites a widget may show: the person's order, without hidden apps, Work apps or apps that are gone. */
    fun favorites(raw:String,hidden:Set<String>,installed:(String)->Boolean)=DrawerOrganization.favorites(raw).filter{!it.startsWith("profile:")&&it !in hidden&&installed(it)}
    /** How many apps fit, and whether the last place opens all of them. */
    data class Places(val shown:Int,val all:Boolean)
    fun places(form:WidgetArt.Form,width:Float,count:Int,large:Boolean)=when(form){
        WidgetArt.Form.WIDE->if(large)Places(minOf(count,3),false) else if(count>8)Places(7,true) else Places(count,false)
        WidgetArt.Form.SMALL->Places(minOf(count,4),false)
        WidgetArt.Form.SLIM->Places(minOf(count,5,((width-32)/56).toInt().coerceAtLeast(1)),false)
    }
}

/**
 * The last weather, for widgets only: temperature, condition, today's high and low, and when it was read.
 * No place is kept. Sunrise and sunset could hint at one, so they stay in memory and are gone when the launcher stops.
 */
internal object WidgetWeather{
    data class Saved(val celsius:Double,val code:Int,val day:Boolean,val high:Double?,val low:Double?,val read:Long){
        fun scene()=WeatherScene.of(code,day)
        fun range(fahrenheit:Boolean)=if(high==null||low==null)null else "H ${GlanceWeather.degrees(high,fahrenheit)} L ${GlanceWeather.degrees(low,fahrenheit)}"
    }
    private const val FILE="widget_weather"
    private const val KEY="reading"
    @Volatile private var sun:Pair<Long,Long>?=null
    fun encode(s:Saved)=listOf(s.celsius,s.code,s.day,s.high?:"",s.low?:"",s.read).joinToString("|")
    fun decode(raw:String?):Saved?=runCatching{
        val p=raw!!.split('|');require(p.size==6)
        Saved(p[0].toDouble().also{require(it in -100.0..70.0)},p[1].toInt().also{require(GlanceWeather.condition(it,true)!=null)},p[2].toBooleanStrict(),p[3].toDoubleOrNull(),p[4].toDoubleOrNull(),p[5].toLong().also{require(it>0)})
    }.getOrNull()
    fun save(context:Context,reading:GlanceWeather.Reading){
        sun=reading.today.sunrise?.let{rise->reading.today.sunset?.let{set->rise*1000 to set*1000}}
        val saved=Saved(reading.celsius,reading.code,reading.day,reading.today.high,reading.today.low,System.currentTimeMillis())
        context.getSharedPreferences(FILE,Context.MODE_PRIVATE).edit().putString(KEY,encode(saved)).apply()
        LauncherWidgets.refresh(context)
    }
    fun forget(context:Context){sun=null;context.getSharedPreferences(FILE,Context.MODE_PRIVATE).edit().clear().apply();LauncherWidgets.refresh(context)}
    fun read(context:Context,now:Long)=decode(context.getSharedPreferences(FILE,Context.MODE_PRIVATE).getString(KEY,null))?.takeIf{WidgetFacts.usable(it.read,now)}
    /** Today's sunrise and sunset, or nothing on any other day. */
    fun sun(now:Long)=sun?.takeIf{(rise,set)->now in rise-86_400_000L..set+86_400_000L&&day(rise)==day(now)}
    private fun day(at:Long)=Calendar.getInstance().apply{timeInMillis=at}.let{it.get(Calendar.YEAR)*1000+it.get(Calendar.DAY_OF_YEAR)}
}

/** Draws the widgets this app adds to the phone's widget list. They only read; they never start weather, location or network by themselves. */
internal object LauncherWidgets{
    const val PREFS="local_home"
    const val FAVORITES="com.goreecloud.launcher.widget.FAVORITES"
    const val CHOOSE="com.goreecloud.launcher.widget.CHOOSE"
    const val WEATHER="com.goreecloud.launcher.widget.WEATHER"
    const val READ="com.goreecloud.launcher.widget.READ"
    const val PIN="com.goreecloud.launcher.widget.PIN"
    const val KEY="com.goreecloud.launcher.widget.APP"
    const val TICK="com.goreecloud.launcher.widget.TICK"
    val requests=setOf(FAVORITES,CHOOSE,WEATHER,READ,PIN)
    private val providers=listOf(GlanceWidget::class.java,FavoritesWidget::class.java)
    private val worker=Executors.newSingleThreadExecutor{Thread(it,"launcher-widgets").apply{isDaemon=true}}
    private val main=Handler(Looper.getMainLooper())
    private const val INK=-1

    /** Redraws after something changed in the launcher. Changes that come together are drawn once. */
    fun refresh(context:Context){val app=context.applicationContext;main.removeCallbacksAndMessages(this);main.postAtTime({worker.execute{drawAll(app)}},this,android.os.SystemClock.uptimeMillis()+350)}
    private fun drawAll(context:Context){
        val manager=AppWidgetManager.getInstance(context)?:return
        providers.forEach{provider->runCatching{manager.getAppWidgetIds(ComponentName(context,provider)).forEach{draw(context,manager,provider,it)}}}
    }
    fun work(done:BroadcastReceiver.PendingResult?,body:()->Unit)=worker.execute{try{runCatching(body)}finally{done?.finish()}}

    fun draw(context:Context,manager:AppWidgetManager,provider:Class<*>,id:Int){
        val options=manager.getAppWidgetOptions(id)
        val build:(Float,Float)->RemoteViews=if(provider==GlanceWidget::class.java)glance(context) else favorites(context)
        val sizes=sizes(options)
        val views=if(Build.VERSION.SDK_INT>=31)RemoteViews(sizes.associateWith{build(it.width,it.height)})
            else if(sizes.size==1)build(sizes[0].width,sizes[0].height) else RemoteViews(build(sizes[1].width,sizes[1].height),build(sizes[0].width,sizes[0].height))
        manager.updateAppWidget(id,views)
    }
    /** Portrait first. A host that says nothing gets the size of the drawings. */
    private fun sizes(options:Bundle):List<SizeF>{
        if(Build.VERSION.SDK_INT>=31){
            @Suppress("DEPRECATION") val given=options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().filter{it.width>=40&&it.height>=40}.distinct().take(4)
            if(given.isNotEmpty())return given
        }
        fun of(key:String)=options.getInt(key,0).toFloat()
        val portrait=SizeF(of(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),of(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT));val landscape=SizeF(of(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),of(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        return listOf(portrait,landscape).filter{it.width>=40&&it.height>=40}.distinct().ifEmpty{listOf(SizeF(342f,164f))}
    }

    // ---- Shared parts
    private class Look(context:Context){
        val density=context.resources.displayMetrics.density
        /** The view behind the text is smooth, so two pixels for each dp are enough and keep the update small. */
        val scale=minOf(density,2f)
        val font=context.resources.configuration.fontScale
        /** From here on, less is shown and what stays is large. */
        val large=font>=1.5f
        val grow=font.coerceIn(1f,1.3f)
        val night=context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK==Configuration.UI_MODE_NIGHT_YES
        val corner=if(Build.VERSION.SDK_INT>=31)runCatching{context.resources.getDimension(android.R.dimen.system_app_widget_background_radius)/density}.getOrDefault(28f).coerceIn(0f,28f) else 28f
    }
    private fun RemoteViews.show(id:Int,visible:Boolean)=setViewVisibility(id,if(visible)View.VISIBLE else View.GONE)
    private fun RemoteViews.text(id:Int,value:CharSequence,dp:Float){setTextViewText(id,value);setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_DIP,dp)}
    /** Light and dark travel together where Android can switch between them by itself. */
    private fun RemoteViews.picture(look:Look,draw:(Boolean)->Bitmap){
        if(Build.VERSION.SDK_INT>=31)setIcon(R.id.widget_art,"setImageIcon",Icon.createWithBitmap(draw(false)),Icon.createWithBitmap(draw(true)))
        else setImageViewBitmap(R.id.widget_art,draw(look.night))
    }
    private fun home(context:Context,action:String,key:String?=null):PendingIntent{
        val intent=Intent(context,HomeActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if(key!=null)intent.putExtra(KEY,key)
        return PendingIntent.getActivity(context,action.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    fun widthOf(text:String,dp:Float,spacing:Float=0f)=Paint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);textSize=dp;letterSpacing=spacing}.measureText(text)

    // ---- Glance
    private fun glance(context:Context):(Float,Float)->RemoteViews{
        val now=System.currentTimeMillis();val look=Look(context)
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).all
        val format=DateFormat.getTimeFormat(context);val time={at:Long->format.format(Date(at)).replace('\u202f',' ')}
        val enabled=GlanceWeather.enabled(prefs);val authorized=GlanceWeather.authorized(prefs,WeatherLocation.granted(context));val fahrenheit=GlanceWeather.fahrenheit(prefs)
        val weather=if(authorized)WidgetWeather.read(context,now) else null;val old=weather!=null&&WidgetFacts.old(weather.read,now)
        val sunTimes=if(authorized)WidgetWeather.sun(now) else null
        val moment=WidgetMoment.at(minute(now),sunTimes?.first?.let(::minute),sunTimes?.second?.let(::minute))
        val battery=context.getSystemService(BatteryManager::class.java)
        val alarm=runCatching{context.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime}.getOrNull()
        val sun=sunTimes?.let{(rise,set)->listOf("Sunrise" to rise,"Sunset" to set).firstOrNull{it.second>now}}
        val next=WidgetFacts.next(battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?:-1,battery?.isCharging==true,alarm,sun,now,time)
        val overcast=weather!=null&&!old&&weather.scene() !in setOf(WeatherScene.CLEAR,WeatherScene.NIGHT,WeatherScene.PARTLY,WeatherScene.PARTLY_NIGHT)
        // A saved picture of the sun must not stay after sunset, nor the moon after sunrise.
        val scene=weather?.let{WeatherScene.of(it.code,if(old)it.day else moment!=WidgetMoment.NIGHT)}
        val twentyFour=DateFormat.is24HourFormat(context);val locale=context.resources.configuration.locales[0]
        val clock=PendingIntent.getActivity(context,1,Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return {width,height->
            val form=WidgetArt.form(width,height);val large=look.large&&form!=WidgetArt.Form.SLIM
            val views=RemoteViews(context.packageName,when{large->R.layout.widget_glance_large;form==WidgetArt.Form.WIDE->R.layout.widget_glance_wide;form==WidgetArt.Form.SMALL->R.layout.widget_glance_small;else->R.layout.widget_glance_slim})
            views.picture(look){night->
                val view=WidgetArt.glance(width,height,moment)
                val covered=overcast&&moment==WidgetMoment.NIGHT;val base=WidgetArt.palette(moment,overcast,night)
                val palette=if(covered)WidgetArt.Palette(base.skyTop,base.skyLow,base.waterTop,base.waterLow,0,0,0f,base.hills) else base
                WidgetArt.scene(width,height,look.scale,look.corner,view,palette,moment==WidgetMoment.NIGHT&&!covered&&form!=WidgetArt.Form.SMALL)}
            val wide=form==WidgetArt.Form.WIDE&&!large
            val setup=wide&&enabled&&!authorized
            // The clock takes the widest time of the day, so its size never jumps.
            val wanted=if(large)72f else when(form){WidgetArt.Form.WIDE->60f;WidgetArt.Form.SMALL->44f;WidgetArt.Form.SLIM->34f}
            val half=if(twentyFour)"" else "PM"
            val beside=if(wide&&weather!=null)92f else if(setup)136f-60f else if(form==WidgetArt.Form.SLIM)widthOf("Battery 100%",22f)*.8f+24f else 0f
            val margin=if(form==WidgetArt.Form.SLIM)40f else if(form==WidgetArt.Form.SMALL)28f else 36f
            val needed=widthOf("00:00",wanted,-.035f)+if(half.isEmpty())0f else widthOf(half,wanted/3)+5f
            val tall=when{large->(height-60f)/76*72;form==WidgetArt.Form.WIDE->(height-76f)/64*60;form==WidgetArt.Form.SMALL->(height-74f)/47*44;else->(height-20f)/36*34}
            val size=(wanted*GlanceExtras.fit(width-margin-beside,needed)).coerceAtMost(tall).coerceAtLeast(18f)
            views.setTextViewTextSize(R.id.widget_time,TypedValue.COMPLEX_UNIT_DIP,size);views.setTextViewTextSize(R.id.widget_half,TypedValue.COMPLEX_UNIT_DIP,size/3)
            if(!large){
                val room=width-margin-if(wide&&weather!=null)92f else if(setup)150f else 0f
                val dateSize=(if(form==WidgetArt.Form.SLIM)13f else 14f)*look.grow
                val full=DateFormat.getBestDateTimePattern(locale,"EEEEMMMMd");val short=DateFormat.getBestDateTimePattern(locale,"EEEMMMd")
                val pattern=if(form==WidgetArt.Form.WIDE&&widthOf(java.text.SimpleDateFormat(full,locale).format(Date(now)),dateSize)<=room)full else short
                views.setCharSequence(R.id.widget_date,"setFormat12Hour",pattern);views.setCharSequence(R.id.widget_date,"setFormat24Hour",pattern)
                views.setTextViewTextSize(R.id.widget_date,TypedValue.COMPLEX_UNIT_DIP,dateSize)
            }
            fun glyph(kind:String,dp:Float)=WidgetArt.glyph(kind,dp,look.density)
            if(wide){
                views.show(R.id.widget_weather,weather!=null);views.show(R.id.widget_setup,setup);views.show(R.id.widget_refresh,authorized&&(weather==null||old))
                if(weather!=null&&scene!=null){
                    views.setImageViewBitmap(R.id.widget_weather_icon,WidgetArt.weather(scene,34f,look.density))
                    views.text(R.id.widget_temperature,GlanceWeather.degrees(weather.celsius,fahrenheit),26f)
                    views.text(R.id.widget_lines,if(old)"At ${time(weather.read)}" else listOfNotNull(GlanceWeather.condition(weather.code,moment!=WidgetMoment.NIGHT),weather.range(fahrenheit)).joinToString("\n"),13f*look.grow)
                    views.setOnClickPendingIntent(R.id.widget_weather,home(context,READ))
                }
                if(setup)views.setOnClickPendingIntent(R.id.widget_setup,home(context,WEATHER))
                if(authorized){views.setImageViewBitmap(R.id.widget_refresh,glyph("refresh",24f));views.setOnClickPendingIntent(R.id.widget_refresh,home(context,READ))}
                views.show(R.id.widget_next,next!=null)
                next?.let{views.setImageViewBitmap(R.id.widget_next_icon,glyph(it.kind,20f));views.text(R.id.widget_next_text,it.text,14f*look.grow)}
            }else{
                // One fact fits: a low battery or a near alarm, else the weather, else what comes next.
                val instead=weather==null||WidgetFacts.replacesWeather(next,alarm,now)
                val textSize=if(large)28f else if(form==WidgetArt.Form.SLIM)(if(instead)16f else if(old)18f else 22f) else 16f*look.grow
                val iconSize=if(large)(if(instead)30f else 36f) else if(form==WidgetArt.Form.SLIM)(if(instead)22f else if(old)24f else 32f) else if(instead)20f else 24f
                views.show(R.id.widget_next,next!=null||!instead);views.show(R.id.widget_read,!instead&&old&&!large)
                if(!instead&&weather!=null&&scene!=null){
                    views.setImageViewBitmap(R.id.widget_next_icon,WidgetArt.weather(scene,iconSize,look.density));views.text(R.id.widget_next_text,GlanceWeather.degrees(weather.celsius,fahrenheit),textSize)
                    if(old&&!large)views.text(R.id.widget_read,time(weather.read),13f*look.grow.coerceAtMost(1.1f))
                    views.setOnClickPendingIntent(R.id.widget_next,home(context,READ))
                }else next?.let{views.setImageViewBitmap(R.id.widget_next_icon,glyph(it.kind,iconSize));views.text(R.id.widget_next_text,it.short,textSize)}
            }
            views.setOnClickPendingIntent(R.id.widget_root,clock)
            views
        }
    }
    private fun minute(at:Long)=Calendar.getInstance().apply{timeInMillis=at}.let{it.get(Calendar.HOUR_OF_DAY)*60+it.get(Calendar.MINUTE)}

    // ---- Favorites
    fun component(key:String)=if(key.startsWith("profile:"))null else ComponentName.unflattenFromString(key)
    /** Android answers only for a screen that is switched on now, whatever the app's own file said at first. */
    fun installed(context:Context,key:String)=component(key)?.let{runCatching{context.packageManager.getActivityInfo(it,0).exported}.getOrDefault(false)}==true
    fun favorites(context:Context,prefs:Map<String,*>)=WidgetFacts.favorites(prefs["favorites"] as? String?:"",(prefs["hidden"] as? String).orEmpty().lineSequence().filter{it.isNotBlank()}.toSet()){installed(context,it)}
    private fun favorites(context:Context):(Float,Float)->RemoteViews{
        val look=Look(context);val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).all
        val keys=favorites(context,prefs);val pins=AppPinStore(context);val shape=(prefs["icon_shape"] as? String)?:"original"
        val icons=AppIcons(context,prefs)
        return builder@{width,height->
            val form=WidgetArt.form(width,height);val large=look.large;val empty=keys.isEmpty()
            val views=RemoteViews(context.packageName,if(!empty)R.layout.widget_favorites else when(form){WidgetArt.Form.WIDE->R.layout.widget_favorites_empty;WidgetArt.Form.SMALL->R.layout.widget_favorites_empty_small;else->R.layout.widget_favorites_empty_slim})
            val places=WidgetFacts.places(form,width,keys.size,large)
            // By day the evening view of the icon, in dark mode the same view at night.
            views.picture(look){night->WidgetArt.scene(width,height,look.scale,look.corner,WidgetArt.favorites(width,height,if(form==WidgetArt.Form.WIDE)places.shown+(if(places.all)1 else 0) else keys.size),
                WidgetArt.palette(if(night)WidgetMoment.NIGHT else WidgetMoment.EVENING,false,false),night&&form!=WidgetArt.Form.SMALL,empty&&form!=WidgetArt.Form.SLIM&&!(large&&form==WidgetArt.Form.WIDE))}
            if(empty){
                if(form==WidgetArt.Form.WIDE){views.setTextViewTextSize(R.id.widget_title,TypedValue.COMPLEX_UNIT_DIP,if(large)36f else 22f*look.grow);views.show(R.id.widget_hint,!large&&height>=140);views.setTextViewTextSize(R.id.widget_choose,TypedValue.COMPLEX_UNIT_DIP,if(large)26f else 15f*look.grow)}
                views.setOnClickPendingIntent(R.id.widget_root,home(context,CHOOSE));if(form!=WidgetArt.Form.SMALL)views.setOnClickPendingIntent(R.id.widget_choose,home(context,CHOOSE))
                return@builder views
            }
            val alone=form==WidgetArt.Form.WIDE&&places.shown<=3&&!places.all||form==WidgetArt.Form.SMALL&&keys.size==1
            val columns=when(form){WidgetArt.Form.WIDE->if(alone)places.shown else 4;WidgetArt.Form.SMALL->if(alone)1 else 2;WidgetArt.Form.SLIM->places.shown}
            val count=places.shown+if(places.all)1 else 0;val rows=(count+columns-1)/columns
            val label=if(large)(if(form==WidgetArt.Form.WIDE)23f else 0f) else if(alone||form==WidgetArt.Form.WIDE)12f*look.grow else 0f
            val padding=when(form){WidgetArt.Form.WIDE->8f to 12f;WidgetArt.Form.SMALL->12f to 16f;WidgetArt.Form.SLIM->10f to 0f}
            val cellHeight=(height-padding.second*2)/rows-if(label>0)label*1.34f+4f else 4f;val cellWidth=(width-padding.first*2)/columns-WidgetArt.BADGE_ROOM*2
            val wanted=if(alone)(if(form==WidgetArt.Form.SMALL)82f else 72f) else if(form==WidgetArt.Form.SMALL)58f else 48f
            val size=minOf(wanted,if(alone)cellHeight-20f else cellHeight,cellWidth).coerceAtLeast(28f)
            val shadow=if(alone&&!large)size*.13f else 0f
            val px={dp:Float->(dp*look.density).toInt()}
            views.setViewPadding(R.id.widget_rows,px(padding.first),px(padding.second),px(padding.first),px(padding.second))
            listOf(R.id.widget_row_1,R.id.widget_row_2).forEachIndexed{r,row->
                views.removeAllViews(row);views.show(row,r<rows)
                if(r<rows)for(c in 0 until columns){
                    val i=r*columns+c;val cell=RemoteViews(context.packageName,R.layout.widget_app)
                    val key=keys.getOrNull(i)?.takeIf{i<places.shown}
                    if(key!=null){
                        val locked=component(key)?.packageName?.let(pins::locked)==true;val name=icons.label(key)
                        cell.setImageViewBitmap(R.id.widget_app_icon,icons.bitmap(key,size,shadow){WidgetArt.app(it,shape,locked,size,shadow,look.density)})
                        cell.show(R.id.widget_app_label,label>0);if(label>0)cell.text(R.id.widget_app_label,name,label)
                        cell.setViewPadding(R.id.widget_app_label,0,px(if(alone)6f else 3f),0,0)
                        cell.setContentDescription(R.id.widget_app,"Open $name"+if(locked)", locked" else "")
                        cell.setOnClickPendingIntent(R.id.widget_app,open(context,key))
                    }else if(places.all&&i==places.shown){
                        cell.setImageViewBitmap(R.id.widget_app_icon,WidgetArt.all(size,look.density));cell.text(R.id.widget_app_label,"All ${keys.size}",label);cell.setViewPadding(R.id.widget_app_label,0,px(3f),0,0)
                        cell.setContentDescription(R.id.widget_app,"Show all ${keys.size} favorites");cell.setOnClickPendingIntent(R.id.widget_app,home(context,FAVORITES))
                    }else cell.setViewVisibility(R.id.widget_app,View.INVISIBLE)
                    views.addView(row,cell)
                }
            }
            views.setOnClickPendingIntent(R.id.widget_root,home(context,FAVORITES))
            views
        }
    }
    /** Each app has an address of its own, so that Android never mixes up two buttons. */
    private fun open(context:Context,key:String)=PendingIntent.getActivity(context,0,Intent(context,WidgetLaunchActivity::class.java).setData(Uri.fromParts("launcher-widget",key,null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Asks to be drawn again when the view or the date changes. An inexact alarm that does not wake the phone. */
    fun schedule(context:Context){
        val now=System.currentTimeMillis();val sun=WidgetWeather.sun(now)
        val wait=WidgetMoment.untilNext(minute(now),sun?.first?.let(::minute),sun?.second?.let(::minute))*60_000L
        val again=PendingIntent.getBroadcast(context,2,Intent(context,GlanceWidget::class.java).setAction(TICK),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching{context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC,now+wait+1_000L,again)}
    }
    fun unschedule(context:Context){PendingIntent.getBroadcast(context,2,Intent(context,GlanceWidget::class.java).setAction(TICK),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let{context.getSystemService(AlarmManager::class.java).cancel(it);it.cancel()}}
}

/** Names and icons as the person set them in the launcher, read only for the apps that are shown. */
private class AppIcons(private val context:Context,private val prefs:Map<String,*>){
    private val packs=mutableMapOf<String,IconPack?>()
    private val made=mutableMapOf<String,Bitmap>()
    private fun pack(name:String)=packs.getOrPut(name){if(name.isBlank())null else IconPack.open(context.packageManager,name)}
    private fun info(key:String)=context.packageManager.getActivityInfo(LauncherWidgets.component(key)!!,0)
    fun label(key:String)=prefs["app_label:$key"] as? String?:runCatching{info(key).loadLabel(context.packageManager).toString()}.getOrDefault("App")
    private fun drawable(key:String)=runCatching{
        val choice=(prefs["app_icon:$key"] as? String).orEmpty();val component=LauncherWidgets.component(key)!!
        val own=Personalization.packParts(choice)?.let{(pkg,name)->pack(pkg)?.drawable(name)}
        if(choice=="system")info(key).loadIcon(context.packageManager) else own?:pack((prefs["icon_pack"] as? String).orEmpty())?.icon(component)?:info(key).loadIcon(context.packageManager)
    }.getOrDefault(context.packageManager.defaultActivityIcon)
    fun bitmap(key:String,size:Float,shadow:Float,make:(android.graphics.drawable.Drawable)->Bitmap)=made.getOrPut("$key|$size|$shadow"){make(drawable(key))}
}

/** The two entries in the phone's widget list. */
internal abstract class LauncherWidget:AppWidgetProvider(){
    override fun onReceive(context:Context,intent:Intent){
        when(intent.action){
            LauncherWidgets.TICK,AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED,Intent.ACTION_LOCALE_CHANGED,Intent.ACTION_MY_PACKAGE_REPLACED->{
                val manager=AppWidgetManager.getInstance(context)?:return
                onUpdate(context,manager,manager.getAppWidgetIds(ComponentName(context,javaClass)))
            }
            else->super.onReceive(context,intent)
        }
    }
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){
        if(ids.isEmpty())return
        val app=context.applicationContext;val self=javaClass
        LauncherWidgets.work(goAsync()){ids.forEach{LauncherWidgets.draw(app,manager,self,it)};if(self==GlanceWidget::class.java)LauncherWidgets.schedule(app)}
    }
    override fun onAppWidgetOptionsChanged(context:Context,manager:AppWidgetManager,id:Int,options:Bundle)=onUpdate(context,manager,intArrayOf(id))
}
internal class GlanceWidget:LauncherWidget(){
    override fun onDisabled(context:Context)=LauncherWidgets.unschedule(context)
}
internal class FavoritesWidget:LauncherWidget()
