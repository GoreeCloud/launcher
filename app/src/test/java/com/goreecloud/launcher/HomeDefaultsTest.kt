package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class HomeDefaultsTest {
    @Test fun specifiedGrid(){assertEquals(6,HomeDefaults.ROWS);assertEquals(5,HomeDefaults.COLUMNS);assertEquals(10,HomeDefaults.homeCount(5));assertEquals(12,HomeDefaults.homeCount(6))}
    @Test fun roleOrderAndCount(){val all=(1..20).map{"app$it"};val roles=listOf("app5","app4","app3","app2","app1");val (dock,home)=HomeDefaults.select(roles,all,emptySet(),5);assertEquals(roles,dock);assertEquals(10,home.size);assertTrue(home.none{it in dock})}
    @Test fun missingAndHiddenRoles(){val (dock,home)=HomeDefaults.select(listOf("a",null,"a","missing","b"),listOf("a","b","c"),setOf("b"),6);assertEquals(listOf("a"),dock);assertEquals(listOf("c"),home)}
    @Test fun rowsBackup(){val input=mapOf("page_count" to 1,"home" to "","dock" to "","hidden" to "","rows" to 6,"columns" to 7);assertEquals(input,LayoutBackup.decode(LayoutBackup.encode(input)))}
}
