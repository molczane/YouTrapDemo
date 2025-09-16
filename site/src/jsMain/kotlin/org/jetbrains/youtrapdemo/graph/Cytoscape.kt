@file:Suppress("UnsafeCastFromDynamic")

package org.jetbrains.youtrapdemo.graph

import androidx.compose.runtime.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.css.height
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.width
import kotlinx.browser.document
import org.jetbrains.youtrapdemo.model.EdgeModel
import org.jetbrains.youtrapdemo.model.GraphModel
import org.jetbrains.youtrapdemo.model.IssueNode
import kotlinx.browser.window
import org.w3c.dom.HTMLElement

@JsModule("cytoscape")
@JsNonModule
external fun cytoscape(options: dynamic = definedExternally): dynamic

private fun toCytoscapeElements(nodes: List<IssueNode>, edges: List<EdgeModel>): Array<dynamic> {
    val list = mutableListOf<dynamic>()
    nodes.forEach { n ->
        list.add(js("({ data: { id: n.id, label: n.key + ' ' + n.summary, url: n.url, state: n.state.name } })"))
    }
    edges.forEach { e ->
        list.add(js("({ data: { id: e.fromId + '->' + e.toId, source: e.fromId, target: e.toId, label: e.label, color: e.color } })"))
    }
    return list.toTypedArray()
}

@Composable
fun GraphCanvas(model: GraphModel, stateColors: Map<String, String>) {
    val containerId = remember { "cy-root" }
    var cyInstance by remember { mutableStateOf<dynamic>(null) }

    Div({
        attr("id", containerId)
        style {
            width(100.percent)
            height(100.percent)
        }
    })

    DisposableEffect(model, stateColors, containerId) {
        val root = document.getElementById(containerId) as HTMLElement?
        if (root != null) {
            cyInstance?.destroy()
            val cy = cytoscape(js("({ container: root, elements: toCytoscapeElements(model.nodes, model.edges), style: [ { selector: 'node', style: { 'background-color': function(ele){ var s = ele.data('state'); return stateColors[s] || '#888'; }, 'label': 'data(label)', 'font-size': 10 } }, { selector: 'edge', style: { 'curve-style': 'bezier', 'target-arrow-shape': 'triangle', 'line-color': 'data(color)', 'target-arrow-color': 'data(color)', 'width': 2, 'label': 'data(label)', 'font-size': 8 } } ], layout: { name: 'cose' } })"))
            cy.on("tap", "node") { evt: dynamic ->
                val url = evt.target.data("url") as String
                window.open(url, "_blank")
            }
            cyInstance = cy
        }
        onDispose {
            cyInstance?.destroy()
            cyInstance = null
        }
    }
}