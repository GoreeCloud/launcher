package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class UniversalSearchTest{
    private val apps=listOf(UniversalSearch.App("com.clock/.Main","Clock","Clock"),UniversalSearch.App("com.calc/.Main","Calculator","Calculator"),UniversalSearch.App("org.notes/.Main","Café Notes","Notes"))
    @Test fun ranksExactPrefixAndTypos(){
        assertEquals(listOf("com.calc/.Main"),UniversalSearch.rank("calcluator",apps,emptySet()))
        assertEquals(listOf("org.notes/.Main"),UniversalSearch.rank("cafe n",apps,emptySet()))
        assertEquals(listOf("com.clock/.Main"),UniversalSearch.rank("com.clock",apps,emptySet()))
    }
    @Test fun hiddenAppsNeverReturned(){
        assertTrue(UniversalSearch.rank("clock",apps,setOf("com.clock/.Main")).isEmpty())
        assertEquals(2,UniversalSearch.rank("",apps,setOf("com.clock/.Main")).size)
    }
    @Test fun offlineArithmetic(){
        assertEquals("14",UniversalSearch.calculate("2+3*4"))
        assertEquals("20",UniversalSearch.calculate("(2+3)*4"))
        assertEquals("15",UniversalSearch.calculate("200*7.5%"))
        assertEquals("0.5",UniversalSearch.calculate("1 ÷ 2"))
        assertEquals("-4",UniversalSearch.calculate("=-4"))
    }
    @Test fun rejectsInvalidAndUnboundedInput(){
        for(s in listOf("1/0","2+","2..1+3","1+2 trailing","12","(".repeat(20)+"1+2"+")".repeat(20),"1+".repeat(100)+"1","1+2;run"))assertNull(s,UniversalSearch.calculate(s))
    }
    @Test fun actionsAreAllowlisted(){
        assertEquals("wifi",UniversalSearch.matchingActions("wifi").single().key)
        assertTrue(UniversalSearch.matchingActions("delete files").isEmpty())
        assertTrue(UniversalSearch.matchingActions("w").isEmpty())
    }
    @Test fun equalSearchMatchesUseCombinedProfileUsage(){
        val personal="com.example/.Main"
        val work=SearchDiscovery.profileKey(personal,42)
        val apps=listOf(UniversalSearch.App(personal,"Example","Example"),UniversalSearch.App(work,"Example","Example"))
        val usage=mapOf(personal to UsageRank.Record(2,20),work to UsageRank.Record(8,10))
        assertEquals(listOf(work,personal),UniversalSearch.rank("example",apps,emptySet(),usage))
        assertEquals(listOf(personal),UniversalSearch.rank("example",apps,setOf(work),usage))
    }

    @Test fun equalRanksHaveStableIdentityTieBreak(){
        val a=UniversalSearch.App("com.example/.Main","Example","Example")
        val b=UniversalSearch.App(SearchDiscovery.profileKey(a.key,42),"Example","Example")
        assertEquals(UniversalSearch.rank("example",listOf(a,b),emptySet()),UniversalSearch.rank("example",listOf(b,a),emptySet()))
        assertEquals(listOf(b.key,a.key),UniversalSearch.rank("",listOf(b,a),emptySet()))
    }
}
