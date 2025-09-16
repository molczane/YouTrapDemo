package org.jetbrains.youtrapdemo.model

enum class IssueState { Blocked, Open, InProgress, Fixed, Cancelled, Unknown }

enum class LinkType { Blocks, DependsOn, Duplicates, Relates, Subtask, Parent }

data class IssueNode(
    val id: String,
    val key: String,
    val summary: String,
    val state: IssueState,
    val url: String,
    val projectId: String,
)

data class EdgeModel(
    val fromId: String,
    val toId: String,
    val type: LinkType,
    val label: String,
    val color: String,
    val directed: Boolean = true,
)

data class GraphModel(
    val nodes: List<IssueNode>,
    val edges: List<EdgeModel>,
)

data class ProjectDto(val id: String, val key: String, val name: String)

data class UserProfile(val id: String, val name: String, val email: String, val avatarUrl: String)

data class UiConfig(
    val stateColors: Map<String, String> = emptyMap(),
    val linkTypeColors: Map<String, String> = emptyMap(),
    val flags: Map<String, String> = emptyMap()
)
