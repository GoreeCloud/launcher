package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class FolderPreferencesTest {
    private val a="org.example.a/.Main"
    private val b="org.example.b/.Main"
    private val c="org.example.c/.Main"
    private val missing="org.example.missing/.Main"
    private val names=mapOf(a to "Zulu",b to "alpha",c to "Beta")
    private val members=listOf(a,b,c,missing,a)
    private val history=mapOf(a to UsageRank.Record(10,1),b to UsageRank.Record(3,9),c to UsageRank.Record(5,4))
    @Test fun orderingAndVisibility(){
        assertEquals(listOf(a,b,c),FolderPreferences.visible(members,names,emptySet(),history,"saved"))
        assertEquals(listOf(b,c,a),FolderPreferences.visible(members,names,emptySet(),history,"alphabetical"))
        assertEquals(listOf(a,c,b),FolderPreferences.visible(members,names,emptySet(),history,"frequent"))
        assertEquals(listOf(b,c,a),FolderPreferences.visible(members,names,emptySet(),history,"recent"))
        assertEquals(listOf(c,b),FolderPreferences.visible(members,names,setOf(a),history,"frequent"))
        assertEquals(listOf(a,b,c,missing,a),members)
    }
    @Test fun searchOnlyWithinVisibleFolder(){
        assertEquals(listOf(b),FolderPreferences.filtered(listOf(b,c),names," ALP "))
        assertTrue(FolderPreferences.filtered(listOf(b,c),names,"Zulu").isEmpty())
        assertEquals(listOf(b,c),FolderPreferences.filtered(listOf(b,c),names,""))
    }
    @Test fun defaultsAndInvalidOptions(){
        assertEquals(FolderPreferences(),FolderPreferences.from(emptyMap<String,Any>()))
        assertEquals("frosted",FolderPreferences.from(emptyMap<String,Any>()).tone)
        assertEquals("light",FolderPreferences.from(mapOf("folder_tone" to "light")).tone)
        assertEquals(0,FolderPreferences.from(emptyMap<String,Any>()).rows)
        assertEquals(6,FolderPreferences.from(mapOf("folder_rows" to 99)).rows)
        assertFalse(FolderPreferences.from(emptyMap<String,Any>()).search)
        assertTrue(FolderPreferences.from(mapOf("folder_search" to true)).search)
        assertFalse(FolderPreferences.from(mapOf("folder_search" to "true")).search)
        assertEquals("themed",FolderPreferences.from(mapOf("folder_tone" to "themed")).tone)
        assertEquals(FolderPreferences(),FolderPreferences.from(mapOf("folder_preview" to "invalid")))
        assertEquals(5,FolderPreferences.from(mapOf("folder_columns" to 99)).columns)
        assertEquals(2,FolderPreferences.from(mapOf("folder_columns" to -2)).columns)
        assertEquals(1,FolderPreferences.effectiveColumns(5,180,3f))
        assertEquals(4,FolderPreferences.effectiveColumns(5,300,1f))
        assertEquals(5,FolderPreferences.from(emptyMap<String,Any>()).columns)
        assertEquals(5,FolderPreferences.effectiveColumns(5,600,Float.NaN))
    }
    @Test fun folderLabelsAreShownByDefaultAndExplicitChoicesSurviveBackup(){
        assertTrue(FolderPreferences().labels)
        assertTrue(FolderPreferences.from(emptyMap<String,Any>()).labels)
        assertTrue(FolderPreferences.from(mapOf("folder_labels" to "false")).labels)
        assertTrue(FolderPreferences.from(mapOf("folder_labels" to true)).labels)
        assertFalse(FolderPreferences.from(mapOf("folder_labels" to false)).labels)
        val base=mapOf("page_count" to 1,"home" to a,"dock" to b,"hidden" to "")
        for(enabled in listOf(true,false)){
            val saved=base+("folder_labels" to enabled)
            assertEquals(enabled,FolderPreferences.from(LayoutBackup.decode(LayoutBackup.encode(saved))).labels)
        }
        assertTrue(FolderPreferences.from(LayoutBackup.decode(LayoutBackup.encode(base))).labels)
        assertTrue(FolderPreferences.from(emptyMap<String,Any>()).title)
    }
    @Test fun folderLabelsHaveTwoLineSpaceAndResponsiveColumns(){
        assertEquals(98,FolderPreferences.tileHeight(48,true,false,1f))
        assertEquals(76,FolderPreferences.tileHeight(48,false,false,1f))
        assertEquals(96,FolderPreferences.tileHeight(48,false,true,1f))
        assertEquals(130,FolderPreferences.tileHeight(48,true,false,2f))
        assertEquals(170,FolderPreferences.tileHeight(56,true,true,3f))
        assertEquals(98,FolderPreferences.tileHeight(48,true,false,Float.NaN))
        assertEquals(3,FolderPreferences.effectiveColumns(5,260,1f))
        assertEquals(5,FolderPreferences.effectiveColumns(5,344,1f))
        assertEquals(2,FolderPreferences.effectiveColumns(5,300,2f))
    }
    @Test fun portablePreferencesRoundTrip(){
        val p=mapOf("page_count" to 1,"home" to a,"dock" to b,"hidden" to "",
            "folder_columns" to 4,"folder_preview" to "first","folder_shape" to "circle",
            "folder_tone" to "dark","folder_window" to "expanded","folder_scroll" to "horizontal",
            "folder_sort" to "recent","folder_labels" to false,"folder_title" to false,"folder_search" to true,"folder_rows" to 3)
        val restored=LayoutBackup.decode(LayoutBackup.encode(p))
        assertEquals(p,restored)
        assertEquals(FolderPreferences(4,"first","circle","expanded","horizontal","recent",false,false,"dark",true,100,3),FolderPreferences.from(restored))
    }
    @Test fun surfaceDefaultsAndBoundedOpacity(){
        assertEquals(100,FolderPreferences.from(emptyMap<String,Any>()).opacity)
        assertEquals(80,FolderPreferences.from(mapOf("folder_opacity" to 0)).opacity)
        assertEquals(100,FolderPreferences.from(mapOf("folder_opacity" to 120)).opacity)
        assertEquals(100,FolderPreferences.from(mapOf("folder_opacity" to "85")).opacity)
        assertEquals(10,FolderPreferences.tones.size)
        for(tone in FolderPreferences.tones.keys){
            val p=mapOf("page_count" to 1,"home" to a,"dock" to b,"hidden" to "",
                "folder_tone" to tone,"folder_opacity" to 85)
            assertEquals(p,LayoutBackup.decode(LayoutBackup.encode(p)))
            assertEquals(tone,FolderPreferences.from(p).tone)
            assertEquals(85,FolderPreferences.from(p).opacity)
        }
        assertTrue(LayoutBackup.ownedKey("folder_opacity"))
    }
    @Test fun backupRejectsInvalidSettings(){
        val p=mapOf("page_count" to 1,"home" to a,"dock" to b,"hidden" to "")
        for(invalid in listOf(mapOf("folder_columns" to 100),mapOf("folder_rows" to 7),mapOf("folder_sort" to "evil"),mapOf("folder_labels" to "yes"),mapOf("folder_search" to "yes"),mapOf("folder_opacity" to 79),mapOf("folder_opacity" to 101),mapOf("folder_tone" to "invalid"))){
            try{LayoutBackup.encode(p+invalid);fail("Invalid folder preference accepted")}catch(_:IllegalArgumentException){}
        }
    }
}
