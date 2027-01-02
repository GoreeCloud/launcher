package com.goreecloud.launcher

/**
 * Pure local admission/projection contract for future reviewed search adapters.
 * Does not authenticate accounts, open files, invoke providers or grant permissions.
 * A trusted Android/Mesh controller must supply verified, current grants.
 * No network, persistence, credentials, URI or query logging.
 */
internal object ConnectedSearch {
    const val MAX_QUERY = 160
    const val MAX_PROVIDERS = 8
    const val MAX_RESULTS = 20
    enum class Source(val remote: Boolean) {
        MESSAGES(false), LOCAL_FILES(false), DROPBOX(true), GOOGLE_DRIVE(true), OPENCLOUD(true), OTHER_MESH(true)
    }
    data class Scope(val source: Source, val connection: String, val profile: String)
    data class Grant(val scope: Scope, val generation: Long)
    // Query generations are supplied by the controller and must never be reused.
    data class Request(val generation: Long, val query: String, val grant: Grant)
    data class Hit(val id: String, val title: String, val kind: String)
    data class Result(val scope: Scope, val id: String, val title: String, val kind: String, val queryGeneration: Long, val grantGeneration: Long)
    private val identifier = Regex("[a-zA-Z0-9][a-zA-Z0-9_.-]{0,95}")
    private val kinds = setOf("message", "file", "folder", "document", "media")
    private fun valid(scope: Scope) = identifier.matches(scope.connection) && identifier.matches(scope.profile)
    private fun valid(grant: Grant) = valid(grant.scope) && grant.generation > 0
    private fun allows(source: Source, kind: String) = when (source) {
        Source.MESSAGES -> kind == "message"
        else -> kind in kinds && kind != "message"
    }
    private fun unique(grants: List<Grant>): Map<Scope, Grant>? {
        if (grants.size > MAX_PROVIDERS || grants.any { !valid(it) }) return null
        val map = grants.associateBy { it.scope }
        return map.takeIf { it.size == grants.size }
    }
    private fun admitted(scope: Scope, selected: Set<Scope>, remoteConsent: Set<Scope>) =
        selected.size <= MAX_PROVIDERS && remoteConsent.size <= MAX_PROVIDERS && scope in selected && (!scope.source.remote || scope in remoteConsent)
    /** Remote queries are opt-in per exact scope, not merely because an adapter is installed. */
    fun plan(query: String, generation: Long, selected: Set<Scope>, remoteConsent: Set<Scope>, grants: List<Grant>): List<Request> {
        if (query.length > MAX_QUERY || generation <= 0 || selected.size > MAX_PROVIDERS || remoteConsent.size > MAX_PROVIDERS) return emptyList()
        val q = query.trim()
        if (q.length < 2 || q.any { Character.isISOControl(it) }) return emptyList()
        val active = unique(grants) ?: return emptyList()
        return active.values.filter { admitted(it.scope, selected, remoteConsent) }
            .map { Request(generation, q, it) }
    }
    /** Accept only current-query, current-grant results. Provider cannot choose provenance or executable target. */
    fun accept(request: Request, currentGeneration: Long, currentGrants: List<Grant>, selected: Set<Scope>, remoteConsent: Set<Scope>, hits: List<Hit>): List<Result> {
        if (request.generation != currentGeneration || request.generation <= 0 || hits.size > MAX_RESULTS) return emptyList()
        val active = unique(currentGrants) ?: return emptyList()
        if (active[request.grant.scope] != request.grant || !admitted(request.grant.scope, selected, remoteConsent)) return emptyList()
        if (hits.any { !identifier.matches(it.id) || it.title.isBlank() || it.title.length > 160 || it.title.any { c -> Character.isISOControl(c) || Character.getType(c) == Character.FORMAT.toInt() } || !allows(request.grant.scope.source, it.kind) }) return emptyList()
        if (hits.map { it.id }.toSet().size != hits.size) return emptyList()
        return hits.map { Result(request.grant.scope, it.id, it.title, it.kind, request.generation, request.grant.generation) }
    }
    /** Recheck current grant before a trusted adapter resolves an opaque result ID. */
    fun mayResolve(request: Request, result: Result, generation: Long, grants: List<Grant>, selected: Set<Scope>, remoteConsent: Set<Scope>, admittedResults: Set<Result>): Boolean =
        admittedResults.size <= MAX_RESULTS && result in admittedResults &&
            request.generation == generation && generation > 0 && result.scope == request.grant.scope &&
            result.queryGeneration == generation && result.grantGeneration == request.grant.generation &&
            admitted(result.scope, selected, remoteConsent) &&
            identifier.matches(result.id) && allows(result.scope.source,result.kind) &&
            unique(grants)?.get(result.scope) == request.grant
}
