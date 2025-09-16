package org.jetbrains.youtrap.api

import com.varabyte.kobweb.api.Api
import com.varabyte.kobweb.api.ApiContext
import com.varabyte.kobweb.api.http.setBodyText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val DEFAULT_CONFIG = UiConfig(
    stateColors = mapOf(
        "Blocked" to "#e74c3c",
        "Open" to "#3498db",
        "InProgress" to "#3498db",
        "Fixed" to "#2ecc71",
        "Cancelled" to "#95a5a6",
        "Unknown" to "#9b59b6",
    ),
    linkTypeColors = mapOf(
        "Blocks" to "#e67e22",
        "DependsOn" to "#e67e22",
        "Duplicates" to "#16a085",
        "Relates" to "#8e44ad",
        "Parent" to "#f1c40f",
        "Subtask" to "#f1c40f",
    ),
    flags = mapOf(
        "mockMode" to (System.getenv("YT_API_TOKEN").isNullOrBlank()).toString()
    )
)

@Api(routeOverride = "/api/config")
fun config(ctx: ApiContext) {
    val json = Json.encodeToString(DEFAULT_CONFIG)
    ctx.res.setBodyText(json)
}
