package org.jetbrains.youtrapdemo.components

import androidx.compose.runtime.*
import com.varabyte.kobweb.silk.components.text.SpanText
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.css.rgb
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.youtrapdemo.model.ProjectDto
import org.jetbrains.youtrapdemo.model.UiConfig

@Composable
fun ProjectSidebar(projects: List<ProjectDto>, selectedId: String?, uiConfig: UiConfig, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val selected = projects.firstOrNull { it.id == selectedId }
    val displayText = selected?.let { "${it.key} — ${it.name}" } ?: "Select project…"

    val q = query.trim()
    val filtered: List<ProjectDto> = if (q.isBlank()) projects else projects.filter { p ->
        p.key.contains(q, ignoreCase = true) || p.name.contains(q, ignoreCase = true)
    }

    Div({ style {
        width(280.px)
        backgroundColor(rgb(246, 247, 249))
        property("border-left", "1px solid #E4E7EB")
        padding(0.75.cssRem)
        height(100.percent)
        overflowY("auto")
        color(Color("#2F3A4A"))
    } }) {
        // Project selector (dropdown with search)
        Div({ style { fontWeight(600); color(Color("#2F3A4A")) } }) { SpanText("Project") }
        Div({ style { position(Position.Relative); marginTop(0.5.cssRem) } }) {
            // Display / trigger
            Div({
                style {
                    padding(0.5.cssRem)
                    backgroundColor(Color.white)
                    property("border", "1px solid #D6DAE1")
                    borderRadius(8.px)
                    display(DisplayStyle.Flex)
                    justifyContent(JustifyContent.SpaceBetween)
                    alignItems(AlignItems.Center)
                    property("cursor", "pointer")
                    property("box-shadow", "0 1px 2px rgba(0,0,0,.04)")
                }
                onClick { open = !open }
            }) {
                SpanText(displayText)
                Span({ style { marginLeft(0.5.cssRem); color(Color.gray) } }) { SpanText(if (open) "▲" else "▼") }
            }

            // Search field visible when open
            if (open) {
                Div({ style { marginTop(0.5.cssRem) } }) {
                    Input(type = org.jetbrains.compose.web.attributes.InputType.Text) {
                        attr("placeholder", "Search project…")
                        value(query)
                        onInput { e -> query = e.value ?: "" }
                        style {
                            width(100.percent)
                            padding(0.5.cssRem)
                            borderRadius(8.px)
                            property("border", "1px solid #D6DAE1")
                            backgroundColor(Color.white)
                            color(Color.black)
                        }
                    }
                }
                // Dropdown list
                Div({ style {
                    position(Position.Absolute)
                    left(0.px)
                    right(0.px)
                    backgroundColor(Color.white)
                    property("border", "1px solid #E4E7EB")
                    borderRadius(8.px)
                    property("box-shadow", "0 8px 24px rgba(0,0,0,.10)")
                    marginTop(0.5.cssRem)
                    maxHeight(260.px)
                    overflowY("auto")
                    property("z-index", "5")
                } }) {
                    if (filtered.isEmpty()) {
                        Div({ style { padding(0.5.cssRem); color(Color.gray) } }) { SpanText("No results") }
                    } else {
                        filtered.forEach { p ->
                            Div({
                                style {
                                    padding(0.5.cssRem)
                                    property("cursor", "pointer")
                                    backgroundColor(if (p.id == selectedId) Color("#F5F9FF") else Color.white)
                                }
                                onClick {
                                    onSelect(p.id)
                                    open = false
                                    // Keep query empty to show selected via displayText next time
                                    query = ""
                                }
                            }) { SpanText("${p.key} — ${p.name}") }
                        }
                    }
                }
            }
        }

        // Legend section for color explanations
        if (uiConfig.stateColors.isNotEmpty() || uiConfig.linkTypeColors.isNotEmpty()) {
            Div({ style { marginTop(1.cssRem); property("border-top", "1px solid #EDEFF2"); paddingTop(0.75.cssRem) } }) {
                Div({ style { fontWeight(600); color(Color("#2F3A4A")) } }) { SpanText("Legend") }

                if (uiConfig.stateColors.isNotEmpty()) {
                    Div({ style { marginTop(0.5.cssRem) } }) {
                        SpanText("Node states:")
                        uiConfig.stateColors.forEach { (state, color) ->
                            LegendItem(color = color, label = state)
                        }
                    }
                }
                if (uiConfig.linkTypeColors.isNotEmpty()) {
                    Div({ style { marginTop(0.75.cssRem) } }) {
                        SpanText("Edge types:")
                        uiConfig.linkTypeColors.forEach { (type, color) ->
                            LegendItem(color = color, label = type)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: String, label: String) {
    Div({ style { display(DisplayStyle.Flex); alignItems(AlignItems.Center); gap(0.5.cssRem); marginTop(0.25.cssRem) } }) {
        Div({ style { width(14.px); height(14.px); backgroundColor(Color(color)); borderRadius(3.px); property("border", "1px solid #ccc") } }) {}
        Span({ style { fontSize(0.9.cssRem) } }) { SpanText(label) }
    }
}

@Composable
fun FiltersBar(
    showOnlyBlockers: Boolean, onToggleBlockers: (Boolean) -> Unit,
    hideResolved: Boolean, onToggleResolved: (Boolean) -> Unit,
    query: String, onQueryChange: (String) -> Unit
) {
    Div({ style {
        display(DisplayStyle.Flex)
        gap(1.cssRem)
        alignItems(AlignItems.Center)
        padding(0.75.cssRem)
        backgroundColor(Color("#F8F9FB"))
        property("border-bottom", "1px solid #EDEFF2")
        color(Color("#2F3A4A"))
    } }) {
        Label {
            Input(type = InputType.Checkbox) {
                checked(showOnlyBlockers)
                onInput { onToggleBlockers(!showOnlyBlockers) }
            }
            SpanText(" Show only blockers")
        }
        Label {
            Input(type = InputType.Checkbox) {
                checked(hideResolved)
                onInput { onToggleResolved(!hideResolved) }
            }
            SpanText(" Hide resolved")
        }
        Div({ style { flexGrow(1) } }) {}
        Input(type = InputType.Text) {
            attr("placeholder", "Search by ID or summary…")
            value(query)
            onInput { e -> onQueryChange(e.value ?: "") }
            style {
                minWidth(320.px)
                padding(0.5.cssRem)
                borderRadius(999.px) // pill
                property("border", "1px solid #D6DAE1")
                property("box-shadow", "0 1px 2px rgba(0,0,0,.04) inset")
            }
        }
    }
}
