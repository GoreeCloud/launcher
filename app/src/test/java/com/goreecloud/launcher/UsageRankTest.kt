package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class UsageRankTest{
    private val a="com.a/.Main";private val b="com.b/.Main";private val c="com.c/.Main"
    @Test fun ordering(){val r=mapOf(a to UsageRank.Record(5,1),b to UsageRank.Record(1,3));assertEquals(listOf(a,b,c),UsageRank.rank(listOf(c,b,a),r,"frequent"));assertEquals(listOf(b,a,c),UsageRank.rank(listOf(c,b,a),r,"recent"))}
    @Test fun roundTrip(){val r=UsageRank.next(UsageRank.next(emptyMap(),a,10),a,20);assertEquals(UsageRank.Record(2,20),r[a]);assertEquals(r,UsageRank.decode(UsageRank.encode(r)))}
    @Test fun repeatedAndBackwardClockStillRankLatest(){val r=UsageRank.next(UsageRank.next(UsageRank.next(emptyMap(),a,100),b,100),a,20);assertEquals(listOf(a,b),UsageRank.rank(listOf(b,a),r,"recent"));assertEquals(2,r[a]?.count);assertTrue(r.getValue(a).last>r.getValue(b).last)}
    @Test fun malformedIgnored(){assertTrue(UsageRank.decode("bad\t-1\t10").isEmpty())}
    @Test fun backupNeverIncludesHistory(){val p=mapOf("home" to "", "dock" to "", "hidden" to "", "home_mode" to "recent","local_launch_history" to "private");val out=LayoutBackup.decode(LayoutBackup.encode(p));assertFalse(out.containsKey("local_launch_history"));assertEquals("recent",out["home_mode"])}
}
