package org.jetbrains.youtrapdemo.components

import androidx.compose.runtime.Composable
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
    Div({ style { width(280.px); property("border-left", "1px solid lightgray"); padding(0.5.cssRem); height(100.percent); overflowY("auto") } }) {
        SpanText("Projects")
        Div({ style { display(DisplayStyle.Flex); flexDirection(FlexDirection.Column); gap(0.25.cssRem); marginTop(0.5.cssRem) } }) {
            projects.forEach { p ->
                Button(attrs = {
                    onClick { onSelect(p.id) }
                    style {
                        textAlign("left")
                        backgroundColor(if (selectedId == p.id) rgb(230, 240, 255) else Color.transparent)
                        padding(0.25.cssRem)
                        borderRadius(4.px)
                    }
                }) { SpanText("${p.key} — ${p.name}") }
            }
        }

        // Legend section for color explanations
        if (uiConfig.stateColors.isNotEmpty() || uiConfig.linkTypeColors.isNotEmpty()) {
            Div({ style { marginTop(1.cssRem); property("border-top", "1px solid #eee"); paddingTop(0.75.cssRem) } }) {
                SpanText("Legend")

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
fun FiltersBar(showOnlyBlockers: Boolean, onToggleBlockers: (Boolean) -> Unit,
               hideResolved: Boolean, onToggleResolved: (Boolean) -> Unit,
               query: String, onQueryChange: (String) -> Unit) {
    Div({ style { display(DisplayStyle.Flex); gap(0.75.cssRem); alignItems(AlignItems.Center); padding(0.5.cssRem); property("border-bottom", "1px solid lightgray") } }) {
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
        Input(type = InputType.Text) {
            attr("placeholder", "Search by ID or summary…")
            value(query)
            onInput { e -> onQueryChange(e.value ?: "") }
            style { minWidth(280.px); padding(0.25.cssRem) }
        }
    }
}
