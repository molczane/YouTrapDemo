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
fun mapIssueGraphToGraphModel(items: List<GraphIssueFromServer>): GraphModel {
    // Build a mutable map of nodes so we can add placeholders for linked issues
    val nodesMap = linkedMapOf<String, IssueNode>()

    items.forEach { issue ->
        if (!nodesMap.containsKey(issue.idReadable)) {
            nodesMap[issue.idReadable] = IssueNode(
                id = issue.idReadable,
                key = issue.idReadable,
                summary = issue.summary,
                state = IssueState.Unknown,
                url = issue.url,
                projectId = issue.project.name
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

    fun colorFor(type: LinkType): String = when (type) {
        LinkType.DependsOn -> "#e67e22"
        LinkType.Relates -> "#8e44ad"
        LinkType.Blocks -> "#e74c3c"
        LinkType.Duplicates -> "#2980b9"
        LinkType.Subtask -> "#16a085"
        LinkType.Parent -> "#34495e"
        LinkType.Unknown -> "#95a5a6" // neutral gray for unknown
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
