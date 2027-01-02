package com.goreecloud.launcher

import org.junit.Assert.*
import org.junit.Test

class ConnectedSearchTest {
    private val files=ConnectedSearch.Scope(ConnectedSearch.Source.LOCAL_FILES,"files","personal")
    private val messages=ConnectedSearch.Scope(ConnectedSearch.Source.MESSAGES,"sms","personal")
    private val dropbox=ConnectedSearch.Scope(ConnectedSearch.Source.DROPBOX,"dropbox-a","personal")
    private val work=ConnectedSearch.Scope(ConnectedSearch.Source.DROPBOX,"dropbox-a","work")
    private val google=ConnectedSearch.Scope(ConnectedSearch.Source.GOOGLE_DRIVE,"drive-a","personal")
    private val opencloud=ConnectedSearch.Scope(ConnectedSearch.Source.OPENCLOUD,"opencloud-a","personal")
    private val scopes=listOf(files,messages,dropbox,work,google,opencloud)
    private val grants=scopes.map{ConnectedSearch.Grant(it,1)}
    private val hit=ConnectedSearch.Hit("opaque-1","Example document","file")
    private fun plan(selected:Set<ConnectedSearch.Scope>,consent:Set<ConnectedSearch.Scope> = emptySet()) =
        ConnectedSearch.plan("example",2,selected,consent,grants)
    @Test fun localSourcesNeedSelectionAndGrant(){
        assertEquals(listOf(files,messages),plan(setOf(files,messages)).map{it.grant.scope})
        assertTrue(ConnectedSearch.plan("example",2,setOf(files),emptySet(),emptyList()).isEmpty())
    }
    @Test fun remoteConsentIsExactAccountAndProfile(){
        assertEquals(listOf(dropbox),plan(setOf(dropbox,work,google,opencloud),setOf(dropbox)).map{it.grant.scope})
        assertTrue(plan(setOf(work),setOf(dropbox)).isEmpty())
        assertTrue(plan(setOf(files),setOf(google)).none{it.grant.scope.source.remote})
    }
    @Test fun selectedCloudProvidersCanFederate(){
        val selected=setOf(dropbox,google,opencloud)
        assertEquals(selected,plan(selected,selected).map{it.grant.scope}.toSet())
    }
    @Test fun staleQueryAndRevocationRejectResults(){
        val request=plan(setOf(files)).single()
        assertTrue(ConnectedSearch.accept(request,3,grants,setOf(files),emptySet(),listOf(hit)).isEmpty())
        assertTrue(ConnectedSearch.accept(request,2,grants.filter{it.scope!=files},setOf(files),emptySet(),listOf(hit)).isEmpty())
        assertTrue(ConnectedSearch.accept(request,2,grants.map{it.copy(generation=2)},setOf(files),emptySet(),listOf(hit)).isEmpty())
    }
    @Test fun resultsHaveExactProvenanceAndRevocationAtOpen(){
        val request=plan(setOf(dropbox),setOf(dropbox)).single()
        val result=ConnectedSearch.accept(request,2,grants,setOf(dropbox),setOf(dropbox),listOf(hit)).single()
        assertEquals(dropbox,result.scope)
        assertTrue(ConnectedSearch.mayResolve(request,result,2,grants,setOf(dropbox),setOf(dropbox),setOf(result)))
        assertFalse(ConnectedSearch.mayResolve(request,result.copy(scope=work),2,grants,setOf(dropbox,work),setOf(dropbox,work),setOf(result)))
        assertFalse(ConnectedSearch.mayResolve(request,result,2,emptyList(),setOf(dropbox),setOf(dropbox),setOf(result)))
        assertFalse(ConnectedSearch.mayResolve(request,result,3,grants,setOf(dropbox),setOf(dropbox),setOf(result)))
    }
    @Test fun invalidAndDuplicateGrantsFailClosed(){
        assertTrue(ConnectedSearch.plan("example",2,setOf(files),emptySet(),grants+grants.first()).isEmpty())
        assertTrue(ConnectedSearch.plan("example",2,setOf(files),emptySet(),listOf(ConnectedSearch.Grant(files.copy(connection="../secret"),1))).isEmpty())
    }
    @Test fun invalidQueriesAreNeverDispatched(){
        for(q in listOf(" ","x","a\nb","a".repeat(161)))assertTrue(ConnectedSearch.plan(q,2,setOf(files),emptySet(),grants).isEmpty())
        assertTrue(ConnectedSearch.plan("example",0,setOf(files),emptySet(),grants).isEmpty())
    }
    @Test fun malformedOrOversizedProviderResponseIsRejected(){
        val r=plan(setOf(files)).single()
        for(hits in listOf(listOf(hit,hit),listOf(hit.copy(id="https://bad")),listOf(hit.copy(kind="message")),listOf(hit.copy(title="a\u202Eb")),List(21){hit.copy(id="r"+it)}))
            assertTrue(ConnectedSearch.accept(r,2,grants,setOf(files),emptySet(),hits).isEmpty())
    }
    @Test fun messageAndFileKindsRemainSeparate(){
        val r=plan(setOf(messages)).single()
        assertTrue(ConnectedSearch.accept(r,2,grants,setOf(messages),emptySet(),listOf(hit)).isEmpty())
        assertEquals(messages,ConnectedSearch.accept(r,2,grants,setOf(messages),emptySet(),listOf(hit.copy(kind="message"))).single().scope)
    }
    @Test fun consentRevocationAndReusedScopeRejectOldResults(){
        val r=plan(setOf(dropbox),setOf(dropbox)).single()
        val selected=setOf(dropbox)
        val result=ConnectedSearch.accept(r,2,grants,selected,selected,listOf(hit)).single()
        assertTrue(ConnectedSearch.accept(r,2,grants,selected,emptySet(),listOf(hit)).isEmpty())
        assertFalse(ConnectedSearch.mayResolve(r,result,2,grants,selected,emptySet(),setOf(result)))
        assertFalse(ConnectedSearch.mayResolve(r,result,2,grants,emptySet(),selected,setOf(result)))
        val next=ConnectedSearch.plan("other",3,selected,selected,grants).single()
        assertFalse(ConnectedSearch.mayResolve(next,result,3,grants,selected,selected,setOf(result)))
    }

    @Test fun resolutionRequiresExactAdmittedResult(){
        val selected=setOf(dropbox)
        val r=plan(selected,selected).single()
        val result=ConnectedSearch.accept(r,2,grants,selected,selected,listOf(hit)).single()
        val accepted=setOf(result)
        assertTrue(ConnectedSearch.mayResolve(r,result,2,grants,selected,selected,accepted))
        assertFalse(ConnectedSearch.mayResolve(r,result,2,grants,selected,selected,emptySet()))
        assertFalse(ConnectedSearch.mayResolve(r,result.copy(id="not-admitted"),2,grants,selected,selected,accepted))
        assertFalse(ConnectedSearch.mayResolve(r,result.copy(title="Changed"),2,grants,selected,selected,accepted))
        assertFalse(ConnectedSearch.mayResolve(r,result,2,grants,selected,selected,accepted+List(20){result.copy(id="extra-"+it)}))
        assertFalse(ConnectedSearch.mayResolve(r,result,2,grants.map{it.copy(generation=2)},selected,selected,accepted))
    }
}
