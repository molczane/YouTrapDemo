package org.jetbrains.youtrapdemo.model

import kotlinx.serialization.Serializable

@Serializable
enum class IssueState { Blocked, Open, InProgress, Fixed, Cancelled, Unknown }

@Serializable
enum class LinkType { Blocks, DependsOn, Duplicates, Relates, Subtask, Parent, Unknown }

@Serializable
data class IssueNode(
    val id: String,
    val key: String,
    val summary: String,
    val state: IssueState,
    val url: String,
    val projectId: String,
    // Optional display label for the state, can contain backend-provided state like "Reopened".
    // If null, UI falls back to enum name.
    val stateLabel: String? = null,
)

@Serializable
data class EdgeModel(
    val fromId: String,
    val toId: String,
    val type: LinkType,
    val label: String,
    val color: String,
    val directed: Boolean = true,
)

@Serializable
data class GraphModel(
    val nodes: List<IssueNode>,
    val edges: List<EdgeModel>,
)

fun GraphModel.isNotEmpty() = nodes.isNotEmpty() || edges.isNotEmpty()

@Serializable
data class ProjectDto(val id: String, val key: String, val name: String)

@Serializable
data class ProjectDtoFromServer(val id: String, val name: String, val shortName: String)

@Serializable
data class UserProfile(val id: String, val name: String, val email: String, val avatarUrl: String)

@Serializable
data class UserDto(val name: String, val email: String, val picture: String)

@Serializable
data class UiConfig(
    val stateColors: Map<String, String> = emptyMap(),
    val linkTypeColors: Map<String, String> = emptyMap(),
    val flags: Map<String, String> = emptyMap()
)

// Default UI configuration defined in the app (no remote /api/config needed)
val DEFAULT_UI_CONFIG = UiConfig(
    stateColors = mapOf(
        IssueState.Blocked.name to "#e74c3c",
        IssueState.Open.name to "#3498db",
        IssueState.InProgress.name to "#3498db",
        IssueState.Fixed.name to "#2ecc71",
        IssueState.Cancelled.name to "#95a5a6",
        IssueState.Unknown.name to "#9b59b6",
    ),
    linkTypeColors = mapOf(
        "Blocks" to "#e67e22",
        "DependsOn" to "#e67e22",
        "Duplicates" to "#16a085",
        "Relates" to "#8e44ad",
        "Parent" to "#f1c40f",
        "Subtask" to "#f1c40f",
    ),
)

// ===== New DTOs for external backend APIs =====
@Serializable
data class YouTrackProjectRef(val name: String)

@Serializable
data class IssueLiteFromServer(
    val idReadable: String,
    val summary: String,
    val project: YouTrackProjectRef,
    val created: Long,
    val updated: Long,
    val url: String,
    val state: String? = null,
)

@Serializable
data class LinkTypeInfo(val name: String)

@Serializable
data class LinkedIssueRef(val idReadable: String)

@Serializable
data class LinkEntry(
    val direction: String, // "OUTWARD" or "INWARD"
    val linkType: LinkTypeInfo,
    val issues: List<LinkedIssueRef>
)

@Serializable
data class GraphIssueFromServer(
    val idReadable: String,
    val summary: String,
    val project: YouTrackProjectRef,
    val created: Long,
    val updated: Long,
    val url: String,
    val state: String? = null,
    val links: List<LinkEntry>? = null
)

fun mapBackendStateToIssueState(raw: String?): IssueState {
    if (raw.isNullOrBlank()) return IssueState.Unknown
    val norm = raw.trim().lowercase().replace(" ", "").replace("-", "").replace("_", "")
    return when (norm) {
        "open", "new" -> IssueState.Open
        "inprogress" -> IssueState.InProgress
        "blocked", "blocker" -> IssueState.Blocked
        "fixed", "resolved", "done", "closed" -> IssueState.Fixed
        "cancelled", "canceled" -> IssueState.Cancelled
        else -> IssueState.Unknown
    }
}

// Mapping from backend issue-centric graph to our GraphModel
fun mapIssueGraphToGraphModel(
    items: List<GraphIssueFromServer>,
    enrich: ((String) -> IssueNode?)? = null
): GraphModel {
    // Build a mutable map of nodes so we can add placeholders for linked issues
    val nodesMap = linkedMapOf<String, IssueNode>()

    items.forEach { issue ->
        if (!nodesMap.containsKey(issue.idReadable)) {
            val mapped = mapBackendStateToIssueState(issue.state)
            val raw = issue.state?.trim()
            nodesMap[issue.idReadable] = IssueNode(
                id = issue.idReadable,
                key = issue.idReadable,
                summary = issue.summary,
                state = mapped,
                url = issue.url,
                projectId = issue.project.name,
                stateLabel = if (mapped == IssueState.Unknown) raw?.takeUnless { it.isBlank() } else null
            )
        }
    }

    fun mapLinkType(name: String): LinkType = when {
        name.equals("Depend", true) -> LinkType.DependsOn
        name.equals("Duplicate", true) -> LinkType.Duplicates
        name.equals("Relates", true) -> LinkType.Relates
        name.equals("Subtask", true) -> LinkType.Subtask
        name.equals("Blocker", true) -> LinkType.Blocks
        else -> LinkType.Unknown
    }

    fun colorFor(type: LinkType): String {
        // Use the same color mapping as the legend (DEFAULT_UI_CONFIG.linkTypeColors)
        val fromConfig = DEFAULT_UI_CONFIG.linkTypeColors[type.name]
        if (fromConfig != null) return fromConfig
        // Fallback for unknown / unmapped link types
        return when (type) {
            LinkType.Unknown -> "#95a5a6" // neutral gray for unknown
            else -> "#888888"
        }
    }

    val edges = buildList {
        items.forEach { src ->
            val srcBaseUrl = src.url.substringBeforeLast("/") // e.g. https://youtrack.jetbrains.com/issue
            (src.links ?: emptyList()).forEach { link ->
                val typeName = link.linkType.name
                val linkType = mapLinkType(typeName)
                val color = colorFor(linkType)
                val outward = link.direction.equals("OUTWARD", true) || link.direction.equals("BOTH", true)

                link.issues.forEach { ref ->
                    val otherId = ref.idReadable
                    // Add placeholder node if it's missing
                    if (!nodesMap.containsKey(otherId)) {
                        val enriched = enrich?.invoke(otherId)
                        if (enriched != null) {
                            nodesMap[otherId] = enriched
                        } else {
                            val url = "$srcBaseUrl/$otherId"
                            // Try to keep project the same as source (IDs in YouTrack often share the same project prefix)
                            val projectId = src.project.name
                            nodesMap[otherId] = IssueNode(
                                id = otherId,
                                key = otherId,
                                summary = "",
                                state = IssueState.Unknown,
                                url = url,
                                projectId = projectId
                            )
                        }
                    }

                    // Create edge even if it was a placeholder node
                    val from = if (outward) src.idReadable else otherId
                    val to = if (outward) otherId else src.idReadable
                    add(
                        EdgeModel(
                            fromId = from,
                            toId = to,
                            type = linkType,
                            label = typeName,
                            color = color,
                            directed = true
                        )
                    )

                    // If direction is BOTH, also add the reverse edge for undirected-like relations
                    if (link.direction.equals("BOTH", true)) {
                        add(
                            EdgeModel(
                                fromId = otherId,
                                toId = src.idReadable,
                                type = linkType,
                                label = typeName,
                                color = color,
                                directed = true
                            )
                        )
                    }
                }
            }
        }
    }

    return GraphModel(nodes = nodesMap.values.toList(), edges = edges)
}

// Deterministic color for arbitrary state labels (e.g., backend-provided states)
fun dynamicColorForState(label: String): String {
    val norm = label.trim().lowercase()
    var hash = 0
    for (ch in norm) {
        hash = (hash * 31 + ch.code) and 0x7fffffff
    }
    val hue = (hash % 360)
    val sat = 65 // percent
    val light = 55 // percent
    return hslToHex(hue.toDouble(), sat.toDouble(), light.toDouble())
}

private fun hslToHex(h: Double, sPercent: Double, lPercent: Double): String {
    val s = (sPercent / 100.0).coerceIn(0.0, 1.0)
    val l = (lPercent / 100.0).coerceIn(0.0, 1.0)

    val c = (1 - kotlin.math.abs(2 * l - 1)) * s
    val hp = (h % 360.0) / 60.0
    val x = c * (1 - kotlin.math.abs(hp % 2 - 1))

    val (r1, g1, b1) = when {
        hp < 1 -> Triple(c, x, 0.0)
        hp < 2 -> Triple(x, c, 0.0)
        hp < 3 -> Triple(0.0, c, x)
        hp < 4 -> Triple(0.0, x, c)
        hp < 5 -> Triple(x, 0.0, c)
        else -> Triple(c, 0.0, x)
    }

    val m = l - c / 2
    val r = ((r1 + m) * 255.0).toInt().coerceIn(0, 255)
    val g = ((g1 + m) * 255.0).toInt().coerceIn(0, 255)
    val b = ((b1 + m) * 255.0).toInt().coerceIn(0, 255)

    fun toHex(v: Int) = v.toString(16).padStart(2, '0')
    return "#${toHex(r)}${toHex(g)}${toHex(b)}"
}
