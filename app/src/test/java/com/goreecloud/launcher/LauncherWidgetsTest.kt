package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class LauncherWidgetsTest {
    private fun at(h:Int,m:Int=0)=h*60+m
    @Test fun theViewFollowsTheDrawings(){
        // The drawings: 7:24 AM morning, 1:45 PM day, 4:42 PM evening with sunset at 4:48, 10:05 PM night.
        val rise=at(7,20);val set=at(16,48)
        assertEquals(WidgetMoment.MORNING,WidgetMoment.at(at(7,24),rise,set));assertEquals(WidgetMoment.DAY,WidgetMoment.at(at(13,45),rise,set))
        assertEquals(WidgetMoment.EVENING,WidgetMoment.at(at(16,42),rise,set));assertEquals(WidgetMoment.NIGHT,WidgetMoment.at(at(22,5),rise,set));assertEquals(WidgetMoment.NIGHT,WidgetMoment.at(at(3),rise,set))
    }
    @Test fun usualHoursAreUsedWithoutAPossibleSun(){
        for((rise,set) in listOf(null to null,at(12) to at(12,10),5 to 1435,null to at(18)))assertEquals(WidgetMoment.EVENING,WidgetMoment.at(at(17),rise,set))
    }
    @Test fun theNextChangeIsAlwaysAheadAndWithinADay(){
        for(minute in 0 until 1440){val wait=WidgetMoment.untilNext(minute,at(7,20),at(16,48));assertTrue(wait in 1..1440)
            if(minute+wait<1440)assertNotEquals(WidgetMoment.at(minute,at(7,20),at(16,48)),WidgetMoment.at(minute+wait,at(7,20),at(16,48)))}
        assertEquals(1,WidgetMoment.untilNext(1439))
    }
    @Test fun aLowBatteryComesFirstThenTheAlarmThenTheSun(){
        val now=1_000_000_000_000L;val time={_:Long->"6:30 AM"};val alarm=now+8*3_600_000L;val sun="Sunset" to now+60_000L
        assertEquals("low",WidgetFacts.next(12,false,alarm,sun,now,time)?.kind);assertEquals("Battery 12%",WidgetFacts.next(12,false,alarm,sun,now,time)?.text)
        assertEquals("Alarm 6:30 AM",WidgetFacts.next(12,true,alarm,sun,now,time)?.text);assertEquals("6:30 AM",WidgetFacts.next(64,false,alarm,sun,now,time)?.short)
        assertEquals("Sunset 6:30 AM",WidgetFacts.next(64,false,now+30*3_600_000L,sun,now,time)?.text);assertEquals("battery",WidgetFacts.next(64,false,null,null,now,time)?.kind);assertNull(WidgetFacts.next(-1,false,null,null,now,time))
        assertTrue(WidgetFacts.replacesWeather(WidgetFacts.next(64,false,alarm,sun,now,time),alarm,now));val later=now+20*3_600_000L
        assertFalse(WidgetFacts.replacesWeather(WidgetFacts.next(64,false,later,sun,now,time),later,now));assertFalse(WidgetFacts.replacesWeather(WidgetFacts.next(64,false,null,sun,now,time),null,now))
    }
    @Test fun oldWeatherSaysSoAndThenLeaves(){
        val now=1_000_000_000_000L
        assertFalse(WidgetFacts.old(now-3_000_000L,now));assertTrue(WidgetFacts.old(now-3_700_000L,now));assertTrue(WidgetFacts.usable(now-3_700_000L,now));assertFalse(WidgetFacts.usable(now-44_000_000L,now));assertFalse(WidgetFacts.usable(now+60_000L,now))
    }
    @Test fun savedWeatherHoldsNoPlaceAndSurvivesNothingBroken(){
        val saved=WidgetWeather.Saved(1.0,2,true,4.0,-2.5,1_000L);val raw=WidgetWeather.encode(saved)
        assertEquals(saved,WidgetWeather.decode(raw));assertEquals(6,raw.split('|').size);assertEquals("H 39° L 28°",saved.range(true));assertEquals(WeatherScene.PARTLY,saved.scene())
        assertEquals(saved.copy(high=null,low=null),WidgetWeather.decode(WidgetWeather.encode(saved.copy(high=null,low=null))))
        for(bad in listOf(null,"","1|2|3","900.0|2|true|||5","1.0|77|true|||5","1.0|2|maybe|||5","1.0|2|true|||0"))assertNull(WidgetWeather.decode(bad))
    }
    @Test fun favoritesKeepTheirOrderAndLeaveOutWhatMustNotShow(){
        val raw="b/.B\na/.A\nprofile:10:w/.W\nsecret/.S\ngone/.G\nb/.B"
        assertEquals(listOf("b/.B","a/.A"),WidgetFacts.favorites(raw,setOf("secret/.S")){it!="gone/.G"})
    }
    @Test fun onlyWhatFitsIsShown(){
        val wide=WidgetArt.Form.WIDE;val small=WidgetArt.Form.SMALL;val slim=WidgetArt.Form.SLIM
        assertEquals(WidgetFacts.Places(7,true),WidgetFacts.places(wide,342f,12,false));assertEquals(WidgetFacts.Places(8,false),WidgetFacts.places(wide,342f,8,false));assertEquals(WidgetFacts.Places(3,false),WidgetFacts.places(wide,342f,12,true))
        assertEquals(4,WidgetFacts.places(small,164f,9,false).shown);assertEquals(5,WidgetFacts.places(slim,342f,9,false).shown);assertEquals(2,WidgetFacts.places(slim,164f,9,false).shown);assertEquals(1,WidgetFacts.places(slim,60f,9,false).shown)
    }
    @Test fun sizesChooseTheDrawnFormAndKeepTheSunInside(){
        assertEquals(WidgetArt.Form.WIDE,WidgetArt.form(342f,164f));assertEquals(WidgetArt.Form.SMALL,WidgetArt.form(164f,164f));assertEquals(WidgetArt.Form.SLIM,WidgetArt.form(342f,72f))
        val evening=WidgetArt.glance(342f,164f,WidgetMoment.EVENING);assertEquals(116f,evening.horizon,.01f);assertEquals(256f,evening.sunX,.1f);assertEquals(110f,evening.sunY,.01f);assertEquals(19f,evening.sunRadius,0f)
        for((w,h) in listOf(342f to 164f,164f to 164f,342f to 72f,110f to 60f,500f to 400f))for(m in WidgetMoment.entries){val v=WidgetArt.glance(w,h,m);assertTrue(v.horizon in 0f..h&&v.sunX in 0f..w&&v.sunY in 0f..h)}
        for(count in 0..9)assertTrue(WidgetArt.favorites(342f,164f,count).horizon in 30f..90f)
    }
    @Test fun coveredSkiesAreGrayByDayOnly(){
        assertEquals(0f,WidgetArt.palette(WidgetMoment.DAY,true,false).glowAlpha,0f);assertTrue(WidgetArt.palette(WidgetMoment.NIGHT,true,false).glowAlpha>0f)
        assertNotEquals(WidgetArt.palette(WidgetMoment.DAY,false,false).skyTop,WidgetArt.palette(WidgetMoment.DAY,false,true).skyTop)
    }
    /** White text over every sky and water, measured against the lightest point behind it without the sun's glow. */
    @Test fun whiteTextIsReadableOnEveryView(){
        fun part(v:Long)=(v/255.0).let{if(it<=.03928)it/12.92 else Math.pow((it+.055)/1.055,2.4)}
        fun light(c:Long)=.2126*part(c shr 16 and 255)+.7152*part(c shr 8 and 255)+.0722*part(c and 255)
        for(m in WidgetMoment.entries)for(covered in listOf(true,false))for(night in listOf(true,false)){val p=WidgetArt.palette(m,covered,night)
            for(c in listOf(p.skyTop,p.skyLow,p.waterTop,p.waterLow))assertTrue("$m $covered $night "+c.toString(16),1.05/(light(c)+.05)>=4.5)}
    }
    @Test fun onlyRelevantSettingsRedrawTheWidgets(){
        for(key in listOf("favorites","hidden","icon_pack","app_label:a/.A","app_icon:a/.A",GlanceWeather.ENABLED))assertTrue(key,LauncherWidgets.shows(key))
        for(key in listOf(null,"home","dock","wallpaper","local_launch_history"))assertFalse(LauncherWidgets.shows(key))
    }
}
