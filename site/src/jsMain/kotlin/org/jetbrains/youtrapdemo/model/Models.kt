package org.jetbrains.youtrapdemo.model

import kotlinx.serialization.Serializable

@Serializable
enum class IssueState { Blocked, Open, InProgress, Fixed, Cancelled, Unknown }

@Serializable
enum class LinkType { Blocks, DependsOn, Duplicates, Relates, Subtask, Parent }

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
    val links: List<LinkEntry> = emptyList()
)

// Mapping from backend issue-centric graph to our GraphModel
fun mapIssueGraphToGraphModel(items: List<GraphIssueFromServer>): GraphModel {
    val nodes = items.map { issue ->
        IssueNode(
            id = issue.idReadable,
            key = issue.idReadable,
            summary = issue.summary,
            state = IssueState.Unknown,
            url = issue.url,
            projectId = issue.project.name
        )
    }
    val nodeIds = nodes.map { it.id }.toSet()
    val edges = buildList {
        items.forEach { src ->
            src.links.forEach { link ->
                val typeName = link.linkType.name
                val linkType = if (typeName.equals("Depend", true)) LinkType.DependsOn else LinkType.Relates
                val color = when (linkType) {
                    LinkType.DependsOn -> "#e67e22"
                    LinkType.Relates -> "#8e44ad"
                    LinkType.Blocks -> "#e74c3c"
                    LinkType.Duplicates -> "#2980b9"
                    LinkType.Subtask -> "#16a085"
                    LinkType.Parent -> "#34495e"
                }
                val outward = link.direction.equals("OUTWARD", true)
                link.issues.forEach { ref ->
                    val otherId = ref.idReadable
                    if (otherId in nodeIds) {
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
                    }
                }
            }
        }
    }
    return GraphModel(nodes = nodes, edges = edges)
}
