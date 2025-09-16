package org.jetbrains.youtrap.api

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(val id: String, val name: String, val email: String, val avatarUrl: String)

@Serializable
data class ProjectDto(val id: String, val key: String, val name: String)

@Serializable
enum class IssueState { Blocked, Open, InProgress, Fixed, Cancelled, Unknown }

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
enum class LinkType { Blocks, DependsOn, Duplicates, Relates, Subtask, Parent }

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
data class GraphMeta(
    val topBlockers: List<TopBlocker> = emptyList(),
    val counts: Counts = Counts()
)

@Serializable
data class TopBlocker(val id: String, val count: Int)

@Serializable
data class Counts(val nodes: Int = 0, val edges: Int = 0)

@Serializable
data class GraphModel(
    val nodes: List<IssueNode>,
    val edges: List<EdgeModel>,
    val meta: GraphMeta,
)

@Serializable
data class UiConfig(
    val stateColors: Map<String, String>,
    val linkTypeColors: Map<String, String>,
    val flags: Map<String, String> = emptyMap()
)
