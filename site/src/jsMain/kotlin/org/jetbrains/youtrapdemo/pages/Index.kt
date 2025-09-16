package org.jetbrains.youtrapdemo.pages

import androidx.compose.runtime.*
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

@Page("/")
@Composable
fun MainPage() {
    val ctx = rememberPageContext()
    val scope = rememberCoroutineScope()

    var user by remember { mutableStateOf<UserProfile?>(null) }
    var projects by remember { mutableStateOf<List<ProjectDto>>(emptyList()) }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }

    var uiConfig by remember { mutableStateOf(UiConfig()) }

    var showOnlyBlockers by remember { mutableStateOf(false) }
    var hideResolved by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    var model by remember { mutableStateOf(GraphModel(emptyList(), emptyList())) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var searchJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        // Fetch user
        val meResp = window.fetch("/api/auth/me").await()
        if (meResp.status.toInt() == 401) {
            ctx.router.navigateTo("/login")
            return@LaunchedEffect
        }
        user = meResp.json().await().unsafeCast<UserProfile>()
        // Load config and projects
        uiConfig = window.fetch("/api/config").await().json().await().unsafeCast<UiConfig>()
        projects = window.fetch("/api/projects").await().json().await().unsafeCast<Array<ProjectDto>>().toList()
        selectedProjectId = projects.firstOrNull()?.id
    }

    fun reloadGraph() {
        val pid = selectedProjectId ?: return
        loading = true
        error = null
        scope.launch {
            try {
                val url = buildString {
                    append("/api/graph?projectIds=")
                    append(pid)
                    append("&showOnlyBlockers=")
                    append(showOnlyBlockers)
                    append("&hideResolved=")
                    append(hideResolved)
                    if (query.isNotBlank()) {
                        append("&search=")
                        append(js("encodeURIComponent")(query) as String)
                    }
                }
                val resp = window.fetch(url).await()
                if (resp.ok) {
                    model = resp.json().await().unsafeCast<GraphModel>()
                } else if (resp.status.toInt() == 401) {
                    ctx.router.navigateTo("/login")
                } else {
                    error = "Failed to load graph: ${'$'}{resp.status}"
                }
            } catch (t: Throwable) {
                error = t.message
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(selectedProjectId, showOnlyBlockers, hideResolved) { reloadGraph() }
    LaunchedEffect(query) {
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            reloadGraph()
        }
    }

    Div({ style { width(100.vw); height(100.vh); display(DisplayStyle.Flex); flexDirection(FlexDirection.Column) } }) {
        HeaderBar(user?.name, user?.avatarUrl)
        FiltersBar(showOnlyBlockers, { showOnlyBlockers = it }, hideResolved, { hideResolved = it }, query) { q -> query = q }
        Div({ style { flexGrow(1); display(DisplayStyle.Flex); minHeight(0.px) } }) {
            Div({ style { flexGrow(1); minWidth(0.px); position(Position.Relative) } }) {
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
            ProjectSidebar(projects, selectedProjectId) { id -> selectedProjectId = id }
        }
    }
}
