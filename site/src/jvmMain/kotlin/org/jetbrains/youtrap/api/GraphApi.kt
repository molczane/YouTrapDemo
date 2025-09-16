package org.jetbrains.youtrap.api

import com.varabyte.kobweb.api.Api
import com.varabyte.kobweb.api.ApiContext
import com.varabyte.kobweb.api.http.setBodyText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private data class GraphCacheKey(
    val userId: String,
    val projectIds: String,
    val showOnlyBlockers: Boolean,
    val hideResolved: Boolean,
    val search: String?
)

private data class CacheEntry(val payload: GraphModel, val expiresAtMillis: Long)

private val cache = mutableMapOf<GraphCacheKey, CacheEntry>()

private fun ttlMillis(): Long = (System.getenv("CACHE_TTL_SEC")?.toLongOrNull() ?: 90L) * 1000

@Api(routeOverride = "/api/graph")
fun graph(ctx: ApiContext) {
    val user = currentUser(ctx)
    if (user == null) {
        ctx.res.setBodyText("Unauthorized")
        return
    }

    val projectIds = ctx.req.params["projectIds"]?.split(',')?.filter { it.isNotBlank() } ?: emptyList()
    val showOnlyBlockers = ctx.req.params["showOnlyBlockers"]?.toBooleanStrictOrNull() ?: false
    val hideResolved = ctx.req.params["hideResolved"]?.toBooleanStrictOrNull() ?: false
    val search = ctx.req.params["search"]

    if (projectIds.isEmpty()) {
        ctx.res.setBodyText("Missing projectIds")
        return
    }

    val key = GraphCacheKey(user.id, projectIds.joinToString(","), showOnlyBlockers, hideResolved, search)
    val now = System.currentTimeMillis()
    val cached = cache[key]
    if (cached != null && cached.expiresAtMillis > now) {
        ctx.res.setBodyText(Json.encodeToString(cached.payload))
        return
    }

    val result = youTrackClient().graph(projectIds, showOnlyBlockers, hideResolved, search)
    cache[key] = CacheEntry(result, now + ttlMillis())
    ctx.res.setBodyText(Json.encodeToString(result))
}
