package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchConversionsTest {
    @Test fun exactDimensions(){
        for((query,result) in mapOf(
            "1 km to m" to "1000 m","12 inches to ft" to "1 ft",
            "1 lb to g" to "453.59237 g","2 hours in min" to "120 min",
            "1 us gallon to ml" to "3785.411784 ml",
            "1 GiB to MiB" to "1024 MiB","1 GB to MB" to "1000 MB",
            "1.5 m to cm" to "150 cm","0.5 kg to g" to "500 g",
            "  2   km   to   m  " to "2000 m"
        ))assertEquals(query,result,SearchConversions.convert(query))
    }
    @Test fun temperatureAndSignedValues(){
        assertEquals("32 °F",SearchConversions.convert("0 C to F"))
        assertEquals("0 °C",SearchConversions.convert("32 F to C"))
        assertEquals("-40 °C",SearchConversions.convert("-40 F to C"))
        assertEquals("273.15 K",SearchConversions.convert("0 C to K"))
        assertEquals("0 K",SearchConversions.convert("-273.15 C to K"))
        assertNull(SearchConversions.convert("-274 C to K"))
    }
    @Test fun boundedAndUnambiguous(){
        for(q in listOf("1 km to kg","1 USD to EUR","1 gallon to L","1 cup to ml","1 mb to B",
            "1 Mib to B","1 MB to mb","1e99 m to km","123456789012345678901 m to cm",
            "1; rm -rf /","1 km to m extra","1 km","9".repeat(130),"https://example.org","1 K to kg")){
            assertNull(q,SearchConversions.convert(q))
        }
    }
    @Test fun compactModeIsOptionalAndExpandable(){
        assertEquals(17,SearchConversions.appLimit(17,5,true,false,false))
        assertEquals(5,SearchConversions.appLimit(17,5,true,true,false))
        assertEquals(17,SearchConversions.appLimit(17,5,true,true,true))
        assertEquals(17,SearchConversions.appLimit(17,5,false,true,false))
        assertEquals(2,SearchConversions.appLimit(2,5,true,true,false))
        assertEquals(1,SearchConversions.appLimit(17,0,true,true,false))
        assertEquals(0,SearchConversions.appLimit(0,5,true,true,false))
    }
    @Test fun settingsArePortableButNotQueryHistory(){
        val p=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "",
            SearchConversions.ENABLED to false,SearchConversions.COMPACT to true,SearchConversions.KEYBOARD to false)
        assertEquals(p,LayoutBackup.decode(LayoutBackup.encode(p)))
        for(key in SearchConversions.preferenceKeys)assertTrue(LayoutBackup.ownedKey(key))
        assertFalse(LayoutBackup.ownedKey("search_query"))
    }
}
