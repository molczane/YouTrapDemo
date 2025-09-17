package org.jetbrains.youtrapdemo.pages

import androidx.compose.runtime.*
import com.varabyte.kobweb.browser.http.FetchDefaults.Headers
import com.varabyte.kobweb.browser.http.http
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

    var uiConfig by remember { mutableStateOf(UiConfig()) }

    var showOnlyBlockers by remember { mutableStateOf(false) }
    var hideResolved by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    var model by remember { mutableStateOf(GraphModel(emptyList(), emptyList())) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var searchJob by remember { mutableStateOf<Job?>(null) }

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
            userDto = response?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<UserDto>(it) } ?: UserDto( "Ernest", "e@g.pl", "")
            userDto?.let { user = UserProfile("1", it.name, it.email, it.picture) }
            println("Response: $response")
        }
    }

    LaunchedEffect(Unit) {
        // Fetch user
        val meResp = window.fetch("/api/auth/me").await()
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
//        if (meResp.status.toInt() == 401) {
//            ctx.router.navigateTo("/login")
//            return@LaunchedEffect
//        }

//        val userEndpointResponse = window.http.get("/api/auth/me").decodeToString()
//        user = userEndpointResponse.takeIf { it.isNotBlank() }?.let { json.decodeFromString<UserProfile>(it) }
        println("User: $user")

        // Load config and projects
        val uiConfigEndpointResponse = window.http.get("/api/config").decodeToString()
        uiConfig = uiConfigEndpointResponse.takeIf { it.isNotBlank() }?.let { json.decodeFromString<UiConfig>(it) } ?: UiConfig()
        println("Config: $uiConfig")

        // Load projects from the new backend using the provided JWT
        val fetchedProjects: List<ProjectDto> = if (headers != null) {
            val raw = window.http.tryGet("https://youtrapbackend.onrender.com/api/youtrack/projects", headers!!)?.decodeToString()
            val fromServer = raw?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<List<ProjectDtoFromServer>>(it) } ?: emptyList()
            fromServer.map { ProjectDto(id = it.id, key = it.shortName, name = it.name) }
        } else emptyList()
        projects = fetchedProjects
        println("Projects: $projects")

        selectedProjectId = projects.firstOrNull()?.id
        selectedProjectKey = projects.firstOrNull()?.key
        println("Selected project: $selectedProjectId / key=$selectedProjectKey")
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
                val gm = mapIssueGraphToGraphModel(items)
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

    LaunchedEffect(selectedProjectKey) {
        if (headers == null) return@LaunchedEffect
        val key = selectedProjectKey ?: return@LaunchedEffect
        try {
            loading = true
            error = null
            val url = "https://youtrapbackend.onrender.com/api/youtrack/projects/${key}/issues"
            val raw = window.http.tryGet(url, headers!!)?.decodeToString()
            println("Issues raw: ${raw}")
            val issues: List<IssueLiteFromServer> = raw?.takeIf { it.isNotBlank() }?.let { json.decodeFromString<List<IssueLiteFromServer>>(it) } ?: emptyList()
            issuesForProject = issues
            val firstId = issues.firstOrNull()?.idReadable
            if (firstId != null) {
                loadIssueGraph(firstId)
            } else {
                model = GraphModel(emptyList(), emptyList())
            }
        } catch (t: Throwable) {
            error = t.message
        } finally {
            loading = false
        }
    }

    LaunchedEffect(query, issuesForProject) {
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            val q = query.trim()
            if (q.isBlank()) return@launch
            val match = issuesForProject.firstOrNull { it.idReadable.contains(q, ignoreCase = true) }
            if (match != null) {
                loadIssueGraph(match.idReadable)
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
                    uiConfig = UiConfig()
                    showOnlyBlockers = false
                    hideResolved = true
                    query = ""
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
                if (loading) {
                    Div({ style { padding(1.cssRem) } }) { SpanText("Loading graph…") }
                } else if (error != null) {
                    Div({ style { padding(1.cssRem); color(Color.red) } }) { SpanText(error ?: "") }
                } else if (model.nodes.isEmpty()) {
                    Div({ style { padding(1.cssRem) } }) { SpanText("No data") }
                } else {
                    GraphCanvas(model, uiConfig.stateColors)
                }
            }
            ProjectSidebar(projects, selectedProjectId, uiConfig) { id ->
                selectedProjectId = id
                selectedProjectKey = projects.firstOrNull { it.id == id }?.key
            }
        }
    }
}
