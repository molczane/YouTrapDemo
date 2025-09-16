package org.jetbrains.youtrap.api

import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

/**
 * Very small YouTrack client wrapper. For MVP, we support a mock mode when YT_API_TOKEN is absent.
 */
interface YouTrackClient {
    fun projects(user: UserProfile): List<ProjectDto>
    // Light issues search; for MVP we only implement in mock
    fun issuesLight(projectId: String, q: String?, limit: Int, cursor: String?): IssuesPage
    fun graph(
        projectIds: List<String>,
        showOnlyBlockers: Boolean,
        hideResolved: Boolean,
        search: String?
    ): GraphModel
}

data class IssuesPage(val items: List<IssueNode>, val nextCursor: String?)

fun youTrackClient(): YouTrackClient {
    val token = System.getenv("YT_API_TOKEN")
    val base = System.getenv("YT_BASE_URL")
    return if (token.isNullOrBlank() || base.isNullOrBlank()) MockYouTrackClient else RealYouTrackClient(base!!, token!!)
}

private object MockYouTrackClient : YouTrackClient {
    private val projects = listOf(
        ProjectDto("P1", "P1", "Project One"),
        ProjectDto("P2", "P2", "Project Two"),
    )

    // Simple canned demo dataset with blockers
    private val issuesByProject: Map<String, List<IssueNode>> = mapOf(
        "P1" to listOf(
            IssueNode("P1-1", "P1-1", "Login fails on Safari", IssueState.Blocked, "https://youtrack.example.com/issue/P1-1", "P1"),
            IssueNode("P1-2", "P1-2", "Auth service returns 500", IssueState.Open, "https://youtrack.example.com/issue/P1-2", "P1"),
            IssueNode("P1-3", "P1-3", "Upgrade Ktor", IssueState.InProgress, "https://youtrack.example.com/issue/P1-3", "P1"),
            IssueNode("P1-4", "P1-4", "Fix NPE in parser", IssueState.Fixed, "https://youtrack.example.com/issue/P1-4", "P1"),
            IssueNode("P1-5", "P1-5", "Migrate CI", IssueState.Open, "https://youtrack.example.com/issue/P1-5", "P1"),
        ),
        "P2" to listOf(
            IssueNode("P2-1", "P2-1", "Docs build broken", IssueState.Open, "https://youtrack.example.com/issue/P2-1", "P2"),
            IssueNode("P2-2", "P2-2", "Refactor module X", IssueState.Cancelled, "https://youtrack.example.com/issue/P2-2", "P2"),
        )
    )

    private val edgesMock: List<EdgeModel> = listOf(
        EdgeModel("P1-2", "P1-1", LinkType.Blocks, "Blocks", color = "#e67e22"),
        EdgeModel("P1-3", "P1-2", LinkType.DependsOn, "Depends on", color = "#e67e22"),
        EdgeModel("P1-4", "P1-3", LinkType.Relates, "Relates", color = "#8e44ad"),
        EdgeModel("P1-5", "P1-1", LinkType.Relates, "Relates", color = "#8e44ad"),
    )

    override fun projects(user: UserProfile): List<ProjectDto> = projects

    override fun issuesLight(projectId: String, q: String?, limit: Int, cursor: String?): IssuesPage {
        val list = issuesByProject[projectId].orEmpty()
            .filter { q.isNullOrBlank() || it.key.contains(q!!, true) || it.summary.contains(q!!, true) }
        return IssuesPage(list.take(limit), nextCursor = null)
    }

    override fun graph(
        projectIds: List<String>,
        showOnlyBlockers: Boolean,
        hideResolved: Boolean,
        search: String?
    ): GraphModel {
        val nodes = projectIds.flatMap { pid -> issuesByProject[pid].orEmpty() }
            .filter { n ->
                (search.isNullOrBlank() || n.key.contains(search!!, true) || n.summary.contains(search!!, true)) &&
                    (!hideResolved || (n.state != IssueState.Fixed && n.state != IssueState.Cancelled))
            }
        val nodeIds = nodes.map { it.id }.toSet()
        var edges = edgesMock.filter { e -> e.fromId in nodeIds && e.toId in nodeIds }
        if (showOnlyBlockers) {
            val blockers = edges.map { it.fromId }.toSet()
            edges = edges.filter { it.fromId in blockers }
        }
        val meta = GraphMeta(
            topBlockers = edges.groupBy { it.fromId }.map { TopBlocker(it.key, it.value.size) }.sortedByDescending { it.count }.take(5),
            counts = Counts(nodes.size, edges.size)
        )
        return GraphModel(nodes, edges, meta)
    }
}

private class RealYouTrackClient(private val baseUrl: String, private val token: String) : YouTrackClient {
    override fun projects(user: UserProfile): List<ProjectDto> {
        // Minimal placeholder for MVP: return empty until real integration is added.
        return emptyList()
    }

    override fun issuesLight(projectId: String, q: String?, limit: Int, cursor: String?): IssuesPage {
        return IssuesPage(emptyList(), null)
    }

    override fun graph(
        projectIds: List<String>,
        showOnlyBlockers: Boolean,
        hideResolved: Boolean,
        search: String?
    ): GraphModel {
        return GraphModel(emptyList(), emptyList(), GraphMeta(emptyList(), Counts(0, 0)))
    }
}
