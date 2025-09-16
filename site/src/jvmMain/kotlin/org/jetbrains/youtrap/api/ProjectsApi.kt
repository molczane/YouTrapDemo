package org.jetbrains.youtrap.api

import com.varabyte.kobweb.api.Api
import com.varabyte.kobweb.api.ApiContext
import com.varabyte.kobweb.api.http.Response
import com.varabyte.kobweb.api.http.setBodyText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Api(routeOverride = "/api/projects")
fun projects(ctx: ApiContext) {
    val user = currentUser(ctx)
    if (user == null) {
        ctx.res.setBodyText("Unauthorized")
        return
    }

    val useMock = System.getenv("YT_API_TOKEN").isNullOrBlank()
    val items = if (useMock) mockProjects(user) else youTrackClient().projects(user)

    ctx.res.setBodyText(Json.encodeToString(items))
}

private fun mockProjects(user: UserProfile): List<ProjectDto> = listOf(
    ProjectDto("P1", "P1", "Project One"),
    ProjectDto("P2", "P2", "Project Two"),
)
