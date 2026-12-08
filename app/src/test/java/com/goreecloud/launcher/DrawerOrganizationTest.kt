package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class DrawerOrganizationTest {
    private val a="com.a/.Main";private val b="com.b/.Main";private val c="com.c/.Main"
    @Test fun appOnlyFilter(){
        assertTrue(DrawerOrganization.matches("caFE","Café Cafe","Notes","com.notes/.Main"))
        assertTrue(DrawerOrganization.matches("com.notes","Notes","Notes","com.notes/.Main"))
        assertFalse(DrawerOrganization.matches("2+3*4","Notes","Notes","com.notes/.Main"))
        assertFalse(DrawerOrganization.matches("wifi","Notes","Notes","com.notes/.Main"))
    }
    @Test fun favoritesFilterAndSort(){assertEquals(listOf(c,a),DrawerOrganization.order(listOf(a,b,c),setOf(a,c),true,true))}
    @Test fun usageSortPreservesEligibleProfileAndFavorites(){val work=SearchDiscovery.profileKey(a,12);val r=mapOf(a to UsageRank.Record(4,1),b to UsageRank.Record(1,8),work to UsageRank.Record(9,20));assertEquals(listOf(a,b,c),DrawerOrganization.orderBy(listOf(a,b,c),emptySet(),false,"frequent",r));assertEquals(listOf(b,a),DrawerOrganization.orderBy(listOf(a,b,c),setOf(a,b),true,"recent",r));assertEquals(listOf(work),DrawerOrganization.orderBy(listOf(work),emptySet(),false,"recent",r))}
    @Test fun usageSortAlwaysAvailable(){assertEquals("recent",DrawerOrganization.effectiveSort("recent"));assertEquals("frequent",DrawerOrganization.effectiveSort("frequent"));assertEquals("descending",DrawerOrganization.effectiveSort("descending"));assertEquals("ascending",DrawerOrganization.effectiveSort("unknown"))}
    @Test fun personalAndWorkRankTogetherWithoutMergingIdentities(){val work=SearchDiscovery.profileKey(a,12);val r=mapOf(a to UsageRank.Record(4,20),b to UsageRank.Record(1,30),work to UsageRank.Record(9,10));assertEquals(listOf(work,a,b),DrawerOrganization.orderBy(listOf(a,b,work),emptySet(),false,"frequent",r));assertEquals(listOf(b,a,work),DrawerOrganization.orderBy(listOf(a,b,work),emptySet(),false,"recent",r))}
    @Test fun noFavoriteReorderingByDefault(){assertEquals(listOf(a,b,c),DrawerOrganization.order(listOf(a,b,c),setOf(c),false,false))}
    @Test fun togglesAndBoundedDecode(){assertEquals(listOf(b),DrawerOrganization.toggle(listOf(a,b),a));assertEquals(listOf(a,b),DrawerOrganization.favorites("$a\n$a\ninvalid\n$b"));assertEquals(200,DrawerOrganization.favorites((1..220).joinToString("\n"){"com.x/.A$it"}).size)}
    @Test fun favoritesRoundTrip(){val p=mapOf("home" to "", "dock" to "", "hidden" to "", "favorites" to "$a\n$b");assertEquals("$a\n$b",LayoutBackup.decode(LayoutBackup.encode(p))["favorites"])}
    @Test fun duplicateKeysRejected(){val p=mapOf("home" to "", "dock" to "", "hidden" to "");val b=LayoutBackup.encode(p);assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(b+"home=\n".toByteArray())};assertThrows(IllegalArgumentException::class.java){LayoutBackup.decode(b+"h\\u006fme=\n".toByteArray())}}
    @Test fun accentInsensitiveMultiTermAppOnlySearch(){
        assertTrue(DrawerOrganization.matches("cafe","Café","Notes","com.notes/.Main"))
        assertTrue(DrawerOrganization.matches("notes cafe","Café","Notes","com.notes/.Main"))
        assertTrue(DrawerOrganization.matches("cafe com.notes","Café","Notes","com.notes/.Main"))
        assertTrue(DrawerOrganization.matches("CAFE   NOTES","Café","Notes","com.notes/.Main"))
        assertFalse(DrawerOrganization.matches("cafe camera","Café","Notes","com.notes/.Main"))
        assertFalse(DrawerOrganization.matches("2+3*4","Café","Notes","com.notes/.Main"))
        assertFalse(DrawerOrganization.matches("wifi","Café","Notes","com.notes/.Main"))
    }
}
