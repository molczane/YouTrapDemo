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
