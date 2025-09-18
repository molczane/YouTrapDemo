package org.jetbrains.youtrapdemo.pages

import androidx.compose.runtime.*
import com.varabyte.kobweb.browser.http.FetchDefaults.Headers
import com.varabyte.kobweb.browser.http.http
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.silk.components.text.SpanText
import kotlinx.browser.window
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.await
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.youtrapdemo.components.FiltersBar
import org.jetbrains.youtrapdemo.components.HeaderBar
import org.jetbrains.youtrapdemo.components.ProjectSidebar
import org.jetbrains.youtrapdemo.graph.GraphCanvas
import org.jetbrains.youtrapdemo.model.GraphModel
import org.jetbrains.youtrapdemo.model.ProjectDto
import org.jetbrains.youtrapdemo.model.UiConfig
import org.jetbrains.youtrapdemo.model.UserProfile
import kotlinx.serialization.json.Json
import org.jetbrains.youtrapdemo.model.UserDto
import org.jetbrains.youtrapdemo.model.isNotEmpty
import org.jetbrains.youtrapdemo.model.ProjectDtoFromServer
import org.jetbrains.youtrapdemo.model.IssueLiteFromServer
import org.jetbrains.youtrapdemo.model.GraphIssueFromServer
import org.jetbrains.youtrapdemo.model.mapIssueGraphToGraphModel
import org.jetbrains.youtrapdemo.model.IssueNode
import org.jetbrains.youtrapdemo.model.IssueState
import org.jetbrains.youtrapdemo.model.LinkType

val json = Json {
    ignoreUnknownKeys = true
    // optional: isLenient = true, explicitNulls = false, encodeDefaults = true, prettyPrint = false, etc.
}

@Page("/")
@Composable
fun MainPage() {
    val ctx = rememberPageContext()
    val scope = rememberCoroutineScope()

    var user by remember { mutableStateOf<UserProfile?>(null) }
    var userDto by remember { mutableStateOf<UserDto?>(null) }
    var projects by remember { mutableStateOf<List<ProjectDto>>(emptyList()) }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var selectedProjectKey by remember { mutableStateOf<String?>(null) }

    var issuesForProject by remember { mutableStateOf<List<IssueLiteFromServer>>(emptyList()) }

    var uiConfig by remember { mutableStateOf(org.jetbrains.youtrapdemo.model.DEFAULT_UI_CONFIG) }

    var showOnlyBlockers by remember { mutableStateOf(false) }
    var hideResolved by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    var model by remember { mutableStateOf(GraphModel(emptyList(), emptyList())) }
    var fullProjectGraph by remember { mutableStateOf<GraphModel?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var searchJob by remember { mutableStateOf<Job?>(null) }
    var buildGraphJob by remember { mutableStateOf<Job?>(null) }

    // Kodee mascots loader support
    val kodeeAssets = remember {
        listOf(
            "/Kodee_Assets_Digital_Kodee-waving.svg",
            "/Kodee_Assets_Digital_Kodee-sitting.svg",
            "/Kodee_Assets_Digital_Kodee-jumping.svg",
            "/Kodee_Assets_Digital_Kodee-sharing.svg",
            "/Kodee_Assets_Digital_Kodee-winter.svg",
            "/Kodee_Assets_Digital_Kodee-regular-156px-more.svg",
            "/Kodee_Assets_Digital_Kodee-petite-56px-24px.svg",
            "/Kodee_Assets_Digital_Kodee-small-156px-56px.svg",
            "/Kodee_Assets_Digital_Kodee-naughty.svg",
            "/Kodee_Assets_Digital_Kodee-greeting.svg",
            "/Kodee_Assets_Digital_Kodee-in-love.svg",
            "/Kodee_Assets_Digital_Kodee-jumping copy.svg"
        )
    }
    var kodeeIndex by remember { mutableStateOf(0) }

    // Rotate Kodee while any graph work is in progress
    LaunchedEffect(loading, buildGraphJob) {
        while (loading || (buildGraphJob?.isActive == true)) {
            kodeeIndex = (kodeeIndex + 1) % kotlin.math.max(1, kodeeAssets.size)
            delay(300)
        }
    }

    val currentUrl by remember { mutableStateOf(window.location.href) }

    var jwtToken by remember { mutableStateOf<String?>(null) }

    var headers by remember { mutableStateOf<MutableMap<String, String>?>(null) }

    LaunchedEffect(currentUrl) {
        if(currentUrl.contains("token=")) {
            jwtToken = window.location.search
                .substringAfter("token=")
            println("jwtToken: $jwtToken")
            headers = mutableMapOf("Authorization" to "Bearer $jwtToken")
            val response = window.http.tryGet("https://youtrapbackend.onrender.com/api/user/me", headers)?.decodeToString()
//            val response = window.http.tryGet("https://73b75f9736dd.ngrok-free.app/api/user/me", headers)?.decodeToString()
            userDto = response?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<UserDto>(it) } ?: UserDto( "Ernest", "e@g.pl", "")
            userDto?.let { user = UserProfile("1", it.name, it.email, it.picture) }
            println("Response: $response")
        }
    }

    LaunchedEffect(Unit) {
        // Fetch user
        //val meResp = window.fetch("/api/auth/me").await()
        if(headers != null) {
            val headers = mapOf("Authorization" to "Bearer $jwtToken")
            val response =
                window.http.tryGet("https://youtrapbackend.onrender.com/api/user/me", headers)?.decodeToString()
            userDto = response?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<UserDto>(it) } ?: UserDto( "Ernest", "e@g.pl", "")
            userDto?.let { user = UserProfile("1", it.name, it.email, it.picture) }
        }
        else {
            ctx.router.navigateTo("/login")
        }
        println("User: $user")

        // Initialize UI config locally (no remote fetch)
        uiConfig = org.jetbrains.youtrapdemo.model.DEFAULT_UI_CONFIG
        println("Config (local): $uiConfig")

        // Load projects from the new backend using the provided JWT
        val fetchedProjects: List<ProjectDto> = if (headers != null) {
            val raw = window.http.tryGet("https://youtrapbackend.onrender.com/api/youtrack/projects", headers!!)?.decodeToString()
            val fromServer = raw?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<List<ProjectDtoFromServer>>(it) } ?: emptyList()
            fromServer.map { ProjectDto(id = it.id, key = it.shortName, name = it.name) }
        } else emptyList()
        projects = fetchedProjects
        println("Projects: $projects")

        val beDefault = projects.firstOrNull { it.key.equals("BE", ignoreCase = true) }
        selectedProjectId = beDefault?.id ?: projects.firstOrNull()?.id
        selectedProjectKey = beDefault?.key ?: projects.firstOrNull()?.key
        println("Selected project: $selectedProjectId / key=$selectedProjectKey")
    }

    // Merge unknown state labels from provided nodes into uiConfig with deterministic colors.
    fun updateUiStatesFromGraphNodes(nodes: Collection<IssueNode>) {
        val labels = nodes.mapNotNull { n ->
            val raw = n.stateLabel?.trim()
            if (raw.isNullOrBlank()) null else raw
        }.toSet()
        if (labels.isEmpty()) return
        val existing = uiConfig.stateColors
        var updated = existing
        labels.forEach { lbl ->
            if (!updated.containsKey(lbl)) {
                updated = updated + (lbl to org.jetbrains.youtrapdemo.model.dynamicColorForState(lbl))
            }
        }
        if (updated !== existing) {
            uiConfig = uiConfig.copy(stateColors = updated)
        }
    }

    fun loadIssueGraph(issueId: String) {
        if (headers == null) {
            error = "Not authenticated"
            return
        }
        loading = true
        error = null
        scope.launch {
            try {
                val url = "https://youtrapbackend.onrender.com/api/youtrack/issues/${issueId}/graph"
                val raw = window.http.tryGet(url, headers!!)?.decodeToString()
                println("Graph raw: ${raw}")
                val items: List<GraphIssueFromServer> = raw?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<List<GraphIssueFromServer>>(it) } ?: emptyList()
                // Enrich placeholders using current project issues so states/summaries are preserved
                val enrichFn: (String) -> IssueNode? = { wantedId ->
                    val src = issuesForProject.firstOrNull { it.idReadable == wantedId }
                    if (src != null) {
                        val mapped = org.jetbrains.youtrapdemo.model.mapBackendStateToIssueState(src.state)
                        val raw = src.state?.trim()
                        IssueNode(
                            id = src.idReadable,
                            key = src.idReadable,
                            summary = src.summary,
                            state = mapped,
                            url = src.url,
                            projectId = src.project.name,
                            stateLabel = if (mapped == IssueState.Unknown) raw?.takeUnless { it.isBlank() } else null
                        )
                    } else null
                }
                val gm = mapIssueGraphToGraphModel(items, enrich = enrichFn)
                // Update UI state colors with any unknown labels from this graph (may include cross-project issues)
                updateUiStatesFromGraphNodes(gm.nodes)
                model = gm
                if (!gm.isNotEmpty()) {
                    error = "No graph data for ${issueId}"
                }
            } catch (t: Throwable) {
                error = t.message
            } finally {
                loading = false
            }
        }
    }

    fun graphFromProjectIssues(issues: List<IssueLiteFromServer>): GraphModel {
        val nodes = issues.map {
            run {
                val mapped = org.jetbrains.youtrapdemo.model.mapBackendStateToIssueState(it.state)
                val raw = it.state?.trim()
                IssueNode(
                    id = it.idReadable,
                    key = it.idReadable,
                    summary = it.summary,
                    state = mapped,
                    url = it.url,
                    projectId = it.project.name,
                    stateLabel = if (mapped == IssueState.Unknown) raw?.takeUnless { lbl -> lbl.isBlank() } else null
                )
            }
        }
        return GraphModel(nodes, emptyList())
    }

    // Extract a connected subgraph for a given issue ID from a larger graph.
    // Connectivity is treated as undirected (i.e., we traverse edges regardless of direction).
    fun subgraphConnectedTo(graph: GraphModel, issueId: String): GraphModel {
        if (graph.nodes.isEmpty()) return GraphModel(emptyList(), emptyList())
        val nodeIds = graph.nodes.map { it.id }.toSet()
        if (issueId !in nodeIds) return GraphModel(emptyList(), emptyList())

        // Build undirected adjacency from existing directed edges
        val adj = mutableMapOf<String, MutableSet<String>>()
        graph.edges.forEach { e ->
            adj.getOrPut(e.fromId) { mutableSetOf() }.add(e.toId)
            adj.getOrPut(e.toId) { mutableSetOf() }.add(e.fromId)
        }

        val visited = linkedSetOf<String>()
        val queue: ArrayDeque<String> = ArrayDeque()
        queue.add(issueId)
        visited.add(issueId)
        while (queue.isNotEmpty()) {
            val v = queue.removeFirst()
            adj[v]?.forEach { w ->
                if (visited.add(w)) queue.add(w)
            }
        }

        val nodes = graph.nodes.filter { it.id in visited }
        val edges = graph.edges.filter { it.fromId in visited && it.toId in visited }
        return GraphModel(nodes, edges)
    }

    // Filter graph to components reachable from any Blocked node by traversing only 'is required for' edges.
    // We approximate 'is required for' as the reverse direction of DependsOn edges.
    fun filterToBlockersSubgraphs(graph: GraphModel): GraphModel {
        if (graph.nodes.isEmpty()) return GraphModel(emptyList(), emptyList())
        val blockedIds = graph.nodes.filter { it.state == IssueState.Blocked }.map { it.id }.toSet()
        if (blockedIds.isEmpty()) return GraphModel(emptyList(), emptyList())

        // Build adjacency for "is required for" traversals.
        // We want to start from blocked nodes and be able to reach connected issues.
        // Treat edges as follows:
        // - DependsOn: use FORWARD direction (fromId -> toId). This lets us expand from a blocked issue
        //   to the issues it references via "Depend" (as seen in backend data). This matches user expectation
        //   that starting from a blocked issue like BE-9 we can reach BE-7, then BE-3, etc.
        // - Blocks: use natural direction (fromId -> toId), since a blocker points to the blocked issue.
        val adj = mutableMapOf<String, MutableSet<String>>()
        graph.edges.forEach { e ->
            when (e.type) {
                LinkType.DependsOn -> {
                    // forward: dependent -> prerequisite
                    adj.getOrPut(e.fromId) { mutableSetOf() }.add(e.toId)
                }
                LinkType.Blocks -> {
                    // blocker -> blocked
                    adj.getOrPut(e.fromId) { mutableSetOf() }.add(e.toId)
                }
                LinkType.Subtask -> {
                    // Treat a blocked subtask as blocking its parent.
                    // Our edges are parent -> subtask, so to move from a blocked subtask to its parent
                    // we traverse the reverse direction (subtask -> parent).
                    adj.getOrPut(e.toId) { mutableSetOf() }.add(e.fromId)
                }
                // If Parent edges ever appear, treat them similarly (child -> parent)
                LinkType.Parent -> {
                    adj.getOrPut(e.toId) { mutableSetOf() }.add(e.fromId)
                }
                else -> Unit
            }
        }

        val visited = linkedSetOf<String>()
        val stack = ArrayDeque<String>()
        // Seed with all blocked
        blockedIds.forEach { id ->
            if (visited.add(id)) stack.add(id)
        }
        while (stack.isNotEmpty()) {
            val v = stack.removeLast()
            adj[v]?.forEach { w ->
                if (visited.add(w)) stack.add(w)
            }
        }

        val nodes = graph.nodes.filter { it.id in visited }
        val edges = graph.edges.filter { it.fromId in visited && it.toId in visited }
        return GraphModel(nodes, edges)
    }

    suspend fun buildFullProjectGraph(issues: List<IssueLiteFromServer>): GraphModel {
        // Seed with all project issues as nodes (so even isolated ones are shown)
        val nodesMap = linkedMapOf<String, IssueNode>()
        issues.forEach { it ->
            nodesMap[it.idReadable] = run {
                val mapped = org.jetbrains.youtrapdemo.model.mapBackendStateToIssueState(it.state)
                val raw = it.state?.trim()
                IssueNode(
                    id = it.idReadable,
                    key = it.idReadable,
                    summary = it.summary,
                    state = mapped,
                    url = it.url,
                    projectId = it.project.name,
                    stateLabel = if (mapped == IssueState.Unknown) raw?.takeUnless { lbl -> lbl.isBlank() } else null
                )
            }
        }
        val edgeSet = LinkedHashSet<String>()
        val edges = mutableListOf<org.jetbrains.youtrapdemo.model.EdgeModel>()

        // For each issue, fetch its dependency graph and merge
        for (issue in issues) {
            try {
                val url = "https://youtrapbackend.onrender.com/api/youtrack/issues/${issue.idReadable}/graph"
                val raw = window.http.tryGet(url, headers!!)?.decodeToString()
                if (!raw.isNullOrBlank()) {
                    val items: List<GraphIssueFromServer> = json.decodeFromString<List<GraphIssueFromServer>>(raw)
                    val gm = mapIssueGraphToGraphModel(items, enrich = { id -> nodesMap[id] })
                    // Merge nodes with upgrade of placeholders when richer data arrives
                    gm.nodes.forEach { n ->
                        val existing = nodesMap[n.id]
                        if (existing == null) {
                            nodesMap[n.id] = n
                        } else {
                            val newIsBetter =
                                (existing.state == IssueState.Unknown && n.state != IssueState.Unknown) ||
                                (existing.stateLabel == null && n.stateLabel != null) ||
                                (existing.summary.isBlank() && n.summary.isNotBlank())
                            if (newIsBetter) {
                                nodesMap[n.id] = existing.copy(
                                    state = if (existing.state == IssueState.Unknown) n.state else existing.state,
                                    stateLabel = existing.stateLabel ?: n.stateLabel,
                                    summary = if (existing.summary.isBlank()) n.summary else existing.summary
                                )
                            }
                        }
                    }
                    // Merge edges with de-duplication by fromId|toId|type
                    gm.edges.forEach { e ->
                        val key = "${e.fromId}|${e.toId}|${e.type}"
                        if (edgeSet.add(key)) {
                            edges.add(e)
                        }
                    }
                }
            } catch (_: Throwable) {
                // Best-effort: ignore individual failures
            }
        }
        return GraphModel(nodes = nodesMap.values.toList(), edges = edges)
    }

    LaunchedEffect(selectedProjectKey) {
        if (headers == null) return@LaunchedEffect
        val key = selectedProjectKey ?: return@LaunchedEffect
        try {
            loading = true
            error = null
            // cancel any previous build job and reset full graph
            buildGraphJob?.cancel()
            fullProjectGraph = null
            // Reset states to defaults when switching projects so legend doesn't contain unused states
            uiConfig = uiConfig.copy(stateColors = org.jetbrains.youtrapdemo.model.DEFAULT_UI_CONFIG.stateColors)

            val url = "https://youtrapbackend.onrender.com/api/youtrack/projects/${key}/issues"
//            val url = "https://73b75f9736dd.ngrok-free.app/api/youtrack/projects/${key}/issues"
            val raw = window.http.tryGet(url, headers!!)?.decodeToString()
            println("Issues raw: $raw")
            val issues: List<IssueLiteFromServer> = raw?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<List<IssueLiteFromServer>>(it) } ?: emptyList()
            issuesForProject = issues
            // Update UI config with any new backend-provided states and assign deterministic colors
            run {
                val labels = issues.mapNotNull { st ->
                    val raw = st.state?.trim()
                    val mapped = org.jetbrains.youtrapdemo.model.mapBackendStateToIssueState(st.state)
                    if (raw.isNullOrBlank() || mapped != IssueState.Unknown) null else raw
                }.toSet()
                if (labels.isNotEmpty()) {
                    val existing = uiConfig.stateColors
                    var updated = existing
                    labels.forEach { lbl ->
                        if (!updated.containsKey(lbl)) {
                            updated = updated + (lbl to org.jetbrains.youtrapdemo.model.dynamicColorForState(lbl))
                        }
                    }
                    if (updated !== existing) uiConfig = uiConfig.copy(stateColors = updated)
                }
            }
            // Show all issues as nodes immediately
            model = graphFromProjectIssues(issues)

            // Build a full project graph with relations in the background
            buildGraphJob = scope.launch {
                val combined = buildFullProjectGraph(issues)
                // Merge any unknown states that appear in combined graph nodes (may include cross-project issues)
                updateUiStatesFromGraphNodes(combined.nodes)
                fullProjectGraph = combined
                if (query.trim().isBlank() && selectedProjectKey == key) {
                    model = if (showOnlyBlockers) filterToBlockersSubgraphs(combined) else combined
                }
            }
        } catch (t: Throwable) {
            error = t.message
        } finally {
            loading = false
        }
    }

    LaunchedEffect(query, issuesForProject, showOnlyBlockers) {
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            val q = query.trim()
            if (q.isBlank()) {
                // With no query, draw all project issues and all relations between them
                val base = fullProjectGraph ?: graphFromProjectIssues(issuesForProject)
                // Merge any unknown states present in the graph (e.g., from cross-project nodes)
                updateUiStatesFromGraphNodes(base.nodes)
                val g = if (showOnlyBlockers) filterToBlockersSubgraphs(base) else base
                model = g
                return@launch
            }
            // Prioritize exact ID match, then fallback to first substring match by ID or summary
            val exact = issuesForProject.firstOrNull { it.idReadable.equals(q, ignoreCase = true) }
            val match = exact ?: issuesForProject.firstOrNull {
                it.idReadable.contains(q, ignoreCase = true) || it.summary.contains(q, ignoreCase = true)
            }
            if (match != null) {
                // Show the connected subgraph for the found issue. Prefer the prebuilt full project graph.
                val fg = fullProjectGraph
                if (fg != null) {
                    val baseSub = subgraphConnectedTo(fg, match.idReadable)
                    if (baseSub.isNotEmpty()) {
                        // Merge any unknown states from this subgraph
                        updateUiStatesFromGraphNodes(baseSub.nodes)
                        val sub = if (showOnlyBlockers) filterToBlockersSubgraphs(baseSub) else baseSub
                        model = sub
                    } else {
                        // Fallback: fetch the issue-centric graph from backend if our full graph isn't ready/connected
                        loadIssueGraph(match.idReadable)
                    }
                } else {
                    // If full graph not ready yet, fetch the graph for this issue from backend
                    loadIssueGraph(match.idReadable)
                }
            } else {
                // No match: keep showing project issues (and relations, if ready)
                val base = fullProjectGraph ?: graphFromProjectIssues(issuesForProject)
                model = if (showOnlyBlockers) filterToBlockersSubgraphs(base) else base
            }
        }
    }

    Div({ style { width(100.vw); height(100.vh); display(DisplayStyle.Flex); flexDirection(FlexDirection.Column); backgroundColor(Color("#FAFBFD")) } }) {
        HeaderBar(user?.name, user?.avatarUrl) {
            // onLogout
            scope.launch {
                try {
                    // Attempt backend logout (clears mock cookie if used)
                    runCatching { window.fetch("/api/auth/logout").await() }
                    // Reset local state
                    user = null
                    userDto = null
                    projects = emptyList()
                    selectedProjectId = null
                    uiConfig = org.jetbrains.youtrapdemo.model.DEFAULT_UI_CONFIG
                    showOnlyBlockers = false
                    hideResolved = true
                    query = ""
                    buildGraphJob?.cancel()
                    buildGraphJob = null
                    fullProjectGraph = null
                    model = GraphModel(emptyList(), emptyList())
                    loading = false
                    error = null
                    searchJob?.cancel()
                    searchJob = null
                    jwtToken = null
                    headers = null
                } finally {
                    ctx.router.navigateTo("/login")
                }
            }
        }
        FiltersBar(showOnlyBlockers, { showOnlyBlockers = it }, hideResolved, { hideResolved = it }, query) { q -> query = q }
        Div({ style { flexGrow(1); display(DisplayStyle.Flex); minHeight(0.px) } }) {
            Div({ style { flexGrow(1); minWidth(0.px); position(Position.Relative); backgroundColor(Color.white) } }) {
                val isGraphBusy = loading || (buildGraphJob?.isActive == true)
                if (error != null) {
                    Div({ style { padding(1.cssRem); color(Color.red) } }) { SpanText(error ?: "", Modifier.color(Color.black)) }
                } else if (model.nodes.isEmpty()) {
                    // No nodes yet. If busy, show a loading notice; otherwise no data.
                    if (isGraphBusy) {
                        Div({ style { padding(1.cssRem); display(DisplayStyle.Flex); alignItems(AlignItems.Center); gap(0.5.cssRem) } }) {
                            Img(src = kodeeAssets[kodeeIndex], alt = "Loading") {
                                style { width(48.px); height(48.px) }
                            }
                            SpanText("Loading graph…", Modifier.color(Color.black))
                        }
                    } else {
                        Div({ style { padding(1.cssRem) } }) { SpanText("No data", Modifier.color(Color.black)) }
                    }
                } else {
                    // Show graph
                    GraphCanvas(model, uiConfig.stateColors)
                    // Overlay loader when background work is ongoing
                    if (isGraphBusy) {
                        Div({
                            style {
                                position(Position.Absolute)
                                top(10.px); right(10.px)
                                property("background", "rgba(255,255,255,0.9)")
                                padding(0.5.cssRem)
                                borderRadius(8.px)
                                property("box-shadow", "0 2px 6px rgba(0,0,0,.12)")
                                property("border", "1px solid #E4E7EB")
                                property("z-index", "3")
                            }
                            attr("role", "status")
                            attr("aria-live", "polite")
                        }) {
                            Div({ style { display(DisplayStyle.Flex); alignItems(AlignItems.Center); gap(0.5.cssRem) } }) {
                                Img(src = kodeeAssets[kodeeIndex], alt = "Loading") { style { width(24.px); height(24.px) } }
                                SpanText("Loading graph…", Modifier.color(Color.black))
                            }
                        }
                    }
                }
            }
            ProjectSidebar(projects, selectedProjectId, uiConfig) { id ->
                selectedProjectId = id
                selectedProjectKey = projects.firstOrNull { it.id == id }?.key
            }
        }
    }
}
