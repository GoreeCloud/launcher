package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchDiscoveryTest {
    private val standard=SearchDiscovery.Entry("com.app/.Main","com.app/.Main",SearchDiscovery.STANDARD,10)
    private val work=SearchDiscovery.Entry(SearchDiscovery.profileKey(standard.component,7),standard.component,"Work",20)
    @Test fun duplicateProfilesAreSeparate(){
        assertEquals(standard.component,SearchDiscovery.component(work.key))
        assertEquals(7L,SearchDiscovery.serial(work.key))
        assertNull(SearchDiscovery.serial(standard.key))
        val visible=SearchDiscovery.visible(listOf(standard,work,work),emptySet())
        assertEquals(2,visible.size)
        assertEquals(2,UniversalSearch.rank("App",visible.map{UniversalSearch.App(it.key,"App","App")},emptySet()).size)
        assertTrue(SearchDiscovery.visible(visible,setOf(standard.key)).isEmpty())
    }
    @Test fun verifiedProfileTypesOnly(){
        assertEquals("Work",SearchDiscovery.otherProfileLabel(SearchDiscovery.MANAGED_TYPE,true))
        assertEquals("Other profile",SearchDiscovery.otherProfileLabel("android.os.usertype.profile.CLONE",true))
        assertNull(SearchDiscovery.otherProfileLabel("android.os.usertype.profile.PRIVATE",true))
        assertNull(SearchDiscovery.otherProfileLabel(null,true))
        assertEquals("Other profile",SearchDiscovery.otherProfileLabel(null,false))
    }
    @Test fun historyRankAndNewUpdates(){
        val entries=listOf(standard,work)
        val history=mapOf(standard.key to UsageRank.Record(5,1),work.key to UsageRank.Record(2,2))
        assertEquals(listOf(standard.key,work.key),SearchDiscovery.suggestions(entries,history,"Frequent"))
        assertEquals(listOf(work.key,standard.key),SearchDiscovery.suggestions(entries,history,"Recent"))
        assertEquals(listOf(work.key,standard.key),SearchDiscovery.suggestions(entries,emptyMap(),"New/Updated"))
        assertTrue(SearchDiscovery.suggestions(entries,emptyMap(),"Recent").isEmpty())
    }
    @Test fun localHistoryNotPortable(){
        val data=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "",
            SearchDiscovery.HISTORY_KEY to "private",SearchDiscovery.HISTORY_ENABLED to true)
        val restored=LayoutBackup.decode(LayoutBackup.encode(data))
        assertFalse(restored.containsKey(SearchDiscovery.HISTORY_KEY))
        assertFalse(restored.containsKey(SearchDiscovery.HISTORY_ENABLED))
    }
    @Test fun responsiveTwoRowLimit(){
        assertEquals(2,SearchDiscovery.SUGGESTION_ROWS)
        for(columns in 1..6)assertEquals(columns*2,SearchDiscovery.suggestionLimit(columns))
        assertEquals(2,SearchDiscovery.suggestionLimit(0))
        assertEquals(12,SearchDiscovery.suggestionLimit(99))
    }
    @Test fun searchColumnsRespectFontScale(){
        assertEquals(5,SearchDiscovery.columns(340,48,1f))
        assertEquals(3,SearchDiscovery.columns(340,48,1.6f))
        assertEquals(1,SearchDiscovery.columns(20,56,2f))
        assertEquals(6,SearchDiscovery.columns(1000,48,1f))
    }
    @Test fun searchLabelsDoNotBreakWords(){
        val fits:(String)->Boolean={it.length<=10}
        assertEquals(listOf("Gallery"),SearchDiscovery.labelLines("Gallery",fits))
        assertEquals(listOf("GoreeCloud","Contacts"),SearchDiscovery.labelLines("GoreeCloud Contacts",fits))
        assertEquals(listOf("FlorisBoard"),SearchDiscovery.labelLines("FlorisBoard",fits))
        assertEquals(listOf("Very Long","App Name"),SearchDiscovery.labelLines("Very Long App Name",fits))
    }
}
