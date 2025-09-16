package org.jetbrains.youtrap.api

import com.varabyte.kobweb.api.Api
import com.varabyte.kobweb.api.ApiContext
import com.varabyte.kobweb.api.http.setBodyText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Api(routeOverride = "/api/issues")
fun issues(ctx: ApiContext) {
    val user = currentUser(ctx)
    if (user == null) {
        ctx.res.setBodyText("Unauthorized")
        return
    }

    val projectId = ctx.req.params["projectId"]
    if (projectId == null) {
        ctx.res.setBodyText("Missing projectId")
        return
    }
    val q = ctx.req.params["q"]
    val limit = ctx.req.params["limit"]?.toIntOrNull() ?: 20
    val cursor = ctx.req.params["cursor"]

    val page = youTrackClient().issuesLight(projectId, q, limit, cursor)
    ctx.res.setBodyText(Json.encodeToString(page))
}
