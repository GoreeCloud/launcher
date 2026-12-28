package com.goreecloud.launcher

import android.util.AtomicFile
import java.io.File

/** The saved copies on this phone, each in its own file, with the photo it used. They are private to the launcher and are not part of any backup. */
internal class VersionStore(private val filesDir:File){
    private val dir=File(filesDir,"versions")
    private fun file(time:Long)=File(dir,"$time.copy")
    private fun photo(time:Long,work:Boolean)=File(dir,"$time-"+HomeWallpaper.photoFile(work))
    /** Unreadable files are skipped, never repaired by guessing. */
    @Synchronized fun all():List<SavedLayout.Copy> =dir.listFiles{f->f.name.endsWith(".copy")}.orEmpty().mapNotNull{f->
        runCatching{require(f.length() in 1..SavedLayout.LIMIT);SavedLayout.decode(AtomicFile(f).readFully())}.getOrNull()?.takeIf{file(it.time).name==f.name}
    }.sortedByDescending{it.time}
    /** Returns the copy that was written. Two copies never share a time. */
    @Synchronized fun save(raw:Map<String,*>,why:SavedLayout.Why,build:Int,now:Long):SavedLayout.Copy{
        check(dir.isDirectory||dir.mkdirs()){"No room"}
        var time=now;while(file(time).exists())time++
        val copy=SavedLayout.Copy(time,why,build,SavedLayout.values(raw));val bytes=SavedLayout.encode(copy)
        try{
            for(work in listOf(false,true))if(HomeWallpaper.choice(raw,work)==HomeWallpaper.PHOTO){
                val source=File(filesDir,HomeWallpaper.photoFile(work));if(source.isFile)source.copyTo(photo(time,work),true)
            }
            val target=AtomicFile(file(time));val stream=target.startWrite()
            try{stream.write(bytes);target.finishWrite(stream)}catch(e:Exception){target.failWrite(stream);throw e}
        }catch(e:Exception){delete(copy);throw e}
        // A new starting point replaces the earlier one.
        val kept=all();if(why==SavedLayout.Why.SETUP||why==SavedLayout.Why.CHOSEN)kept.filter{it.time!=time&&(it.why==SavedLayout.Why.SETUP||it.why==SavedLayout.Why.CHOSEN)}.forEach(::delete)
        SavedLayout.surplus(kept).forEach(::delete)
        return copy
    }
    @Synchronized fun delete(copy:SavedLayout.Copy){file(copy.time).delete();for(work in listOf(false,true))photo(copy.time,work).delete()}
    /** When the Work profile is gone, its data leaves the copies too. */
    @Synchronized fun forgetWork(){
        for(copy in all()){
            photo(copy.time,true).delete();val clean=SavedLayout.withoutWork(copy);if(clean==copy)continue
            val target=AtomicFile(file(copy.time));val stream=runCatching{target.startWrite()}.getOrNull()
            // A copy that cannot be cleaned is removed.
            if(stream==null){delete(copy);continue}
            try{stream.write(SavedLayout.encode(clean));target.finishWrite(stream)}catch(_:Exception){target.failWrite(stream);delete(copy)}
        }
    }
    fun photoOf(copy:SavedLayout.Copy,work:Boolean)=photo(copy.time,work).takeIf{it.isFile}
    /** Puts the photo of a copy in place before the settings point to it. */
    @Synchronized fun usePhoto(copy:SavedLayout.Copy,work:Boolean):Boolean{
        val source=photoOf(copy,work)?:return false;val part=File(filesDir,"copy-"+HomeWallpaper.photoFile(work))
        return try{source.copyTo(part,true);part.renameTo(File(filesDir,HomeWallpaper.photoFile(work)))}catch(_:java.io.IOException){part.delete();false}
    }
}
