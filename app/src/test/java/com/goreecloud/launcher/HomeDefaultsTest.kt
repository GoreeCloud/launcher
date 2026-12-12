package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class HomeDefaultsTest {
    @Test fun specifiedGrid(){assertEquals(6,HomeDefaults.ROWS);assertEquals(5,HomeDefaults.COLUMNS);assertEquals(10,HomeDefaults.homeCount(5));assertEquals(12,HomeDefaults.homeCount(6));assertEquals(3,HomeDefaults.PAGES)}
    @Test fun roleOrderAndCount(){val all=(1..20).map{"app$it"};val roles=listOf("app5","app4","app3","app2","app1");val (dock,home)=HomeDefaults.select(roles,all,emptySet(),5);assertEquals(roles,dock);assertEquals(10,home.size);assertTrue(home.none{it in dock})}
    @Test fun seedHonorsChosenDockCapacity(){
        val all=(1..20).map{"app$it"}
        for(n in 4..6){
            val (dock,home)=HomeDefaults.select(all.take(6),all,emptySet(),6,n)
            assertEquals(all.take(n),dock)
            assertEquals(12,home.size)
            assertTrue(home.none{it in dock})
        }
    }
    @Test fun missingAndHiddenRoles(){val (dock,home)=HomeDefaults.select(listOf("a",null,"a","missing","b"),listOf("a","b","c"),setOf("b"),6);assertEquals(listOf("a"),dock);assertEquals(listOf("c"),home)}
    @Test fun rowsBackup(){val input=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "","rows" to 6,"columns" to 7);assertEquals(input,LayoutBackup.decode(LayoutBackup.encode(input)))}
    @Test fun freshThreePagesWithCenteredPrimaryAndEmptyNeighbors(){
        val available=(1..40).map{"com.app$it/.Main"}
        val dock=available.take(5)
        for(columns in listOf(5,6)){
            val (chosen,home)=HomeDefaults.select(dock,available,emptySet(),columns)
            val seeded=HomeDefaults.seedPages(mapOf("rows" to 6,"columns" to columns),home)
            assertEquals(3,seeded["page_count"])
            assertEquals(1,seeded[HomePageSettings.PRIMARY_KEY])
            assertEquals(1,seeded[HomePageSettings.DEFAULT_KEY])
            assertEquals("",seeded["home"])
            assertEquals("",seeded["home_page_2"])
            assertEquals(columns*2,Workspace.decode(seeded["home_page_1"] as String).size)
            assertTrue(Workspace.decode(seeded["home_page_1"] as String).none{it in chosen})
            assertEquals(1,HomeDefaults.primaryPage(seeded))
            assertEquals(1,HomeDefaults.defaultPage(seeded))
        }
    }
    @Test fun legacyAndCustomizedPageCountsPreserved(){
        assertEquals(1,HomeDefaults.pageCount(mapOf("seeded" to true)))
        assertEquals(1,HomeDefaults.pageCount(mapOf("home" to "")))
        assertEquals(1,HomeDefaults.pageCount(mapOf("page_count" to 1)))
        val existing=mapOf("seeded" to true,"page_count" to 3,"home_page_1" to "com.other/.Main","widget_1" to 42)
        val seed=HomeDefaults.seedPages(existing,listOf("com.app/.Main"))
        assertEquals(3,seed["page_count"]);assertFalse(seed.containsKey("home_page_1"));assertFalse(seed.containsKey("widget_1"))
    }
    @Test fun manualEditsNotCappedByRecommendation(){
        val apps=(1..10).map{"com.app$it/.Main"}
        val added=Workspace.toggle(apps,"com.more/.Main",HomeDefaults.ROWS*HomeDefaults.COLUMNS)
        assertEquals(11,added.size)
        assertEquals(apps,Workspace.toggle(added,"com.more/.Main",HomeDefaults.ROWS*HomeDefaults.COLUMNS))
        assertEquals(9,Workspace.toggle(apps,apps.first(),HomeDefaults.ROWS*HomeDefaults.COLUMNS).size)
    }
    @Test fun freshBackupHasThreePagesAndLegacyBackupKeepsOne(){
        val fresh=LayoutBackup.decode(LayoutBackup.encode(emptyMap<String,Any>()))
        assertEquals(3,fresh["page_count"]);assertEquals(1,fresh[HomePageSettings.PRIMARY_KEY]);assertEquals(1,fresh[HomePageSettings.DEFAULT_KEY])
        val legacy=mapOf("home" to "","dock" to "","hidden" to "")
        assertEquals(1,LayoutBackup.decode(LayoutBackup.encode(legacy))["page_count"])
    }
}
