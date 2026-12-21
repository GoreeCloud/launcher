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
        assertEquals("light",FolderPreferences.from(emptyMap<String,Any>()).tone)
        assertFalse(FolderPreferences.from(emptyMap<String,Any>()).search)
        assertTrue(FolderPreferences.from(mapOf("folder_search" to true)).search)
        assertFalse(FolderPreferences.from(mapOf("folder_search" to "true")).search)
        assertEquals("themed",FolderPreferences.from(mapOf("folder_tone" to "themed")).tone)
        assertEquals(FolderPreferences(),FolderPreferences.from(mapOf("folder_preview" to "invalid")))
        assertEquals(5,FolderPreferences.from(mapOf("folder_columns" to 99)).columns)
        assertEquals(2,FolderPreferences.from(mapOf("folder_columns" to -2)).columns)
        assertEquals(1,FolderPreferences.effectiveColumns(5,180,3f))
        assertEquals(3,FolderPreferences.effectiveColumns(5,300,1f))
        assertEquals(5,FolderPreferences.effectiveColumns(5,600,Float.NaN))
    }
    @Test fun portablePreferencesRoundTrip(){
        val p=mapOf("page_count" to 1,"home" to a,"dock" to b,"hidden" to "",
            "folder_columns" to 4,"folder_preview" to "first","folder_shape" to "circle",
            "folder_tone" to "dark","folder_window" to "expanded","folder_scroll" to "horizontal",
            "folder_sort" to "recent","folder_labels" to false,"folder_title" to false,"folder_search" to true)
        val restored=LayoutBackup.decode(LayoutBackup.encode(p))
        assertEquals(p,restored)
        assertEquals(FolderPreferences(4,"first","circle","expanded","horizontal","recent",false,false,"dark",true),FolderPreferences.from(restored))
    }
    @Test fun backupRejectsInvalidSettings(){
        val p=mapOf("page_count" to 1,"home" to a,"dock" to b,"hidden" to "")
        for(invalid in listOf(mapOf("folder_columns" to 100),mapOf("folder_sort" to "evil"),mapOf("folder_labels" to "yes"),mapOf("folder_search" to "yes"))){
            try{LayoutBackup.encode(p+invalid);fail("Invalid folder preference accepted")}catch(_:IllegalArgumentException){}
        }
    }
}
