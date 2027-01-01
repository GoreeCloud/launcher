package com.goreecloud.launcher

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class WallpaperCollectionTest {
    @Test fun eachHomeHasTenOfItsOwn(){
        assertEquals(10,WallpaperCollection.personal.size);assertEquals(10,WallpaperCollection.work.size)
        assertEquals(WallpaperCollection.designs.indices.toList(),WallpaperCollection.personal+WallpaperCollection.work)
        assertEquals(20,WallpaperCollection.designs.map{it.name}.toSet().size);assertEquals(20,WallpaperCollection.designs.map{it.file}.toSet().size)
    }
    @Test fun personalIsTheBeachAndWorkIsTheEarth(){
        assertEquals(setOf("Beach"),WallpaperCollection.personal.map{WallpaperCollection.designs[it].category}.toSet())
        assertEquals(setOf("Earth"),WallpaperCollection.work.map{WallpaperCollection.designs[it].category}.toSet())
        assertEquals(HomeWallpaper.DEFAULT_PERSONAL,WallpaperCollection.designs[WallpaperCollection.personal.first()].name);assertEquals(HomeWallpaper.DEFAULT_WORK,WallpaperCollection.designs[WallpaperCollection.work.first()].name)
    }
    @Test fun everyDesignHasAPictureAndNoPictureIsLeftOver(){
        val folder=File("src/main/assets/wallpapers")
        assertEquals(WallpaperCollection.designs.indices.map{File(WallpaperCollection.asset(it)).name}.toSet(),folder.list().orEmpty().toSet())
        for(file in folder.listFiles().orEmpty()){
            val head=file.readBytes().copyOf(12)
            assertEquals(file.name,"RIFF",String(head,0,4));assertEquals(file.name,"WEBP",String(head,8,4));assertTrue(file.name,file.length() in 5_000..900_000)
        }
    }
    @Test fun decodingNeverGoesBelowTheTarget(){
        assertEquals(1,WallpaperCollection.sample(1080,2400,1080,2400));assertEquals(1,WallpaperCollection.sample(1080,2400,1440,3200))
        assertEquals(2,WallpaperCollection.sample(1080,2400,540,1200));assertEquals(1,WallpaperCollection.sample(1080,2400,540,1201));assertEquals(8,WallpaperCollection.sample(1080,2400,135,300))
    }
}
