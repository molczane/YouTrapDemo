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

    fun obj(): dynamic = js("{}")

    nodes.forEach { n ->
        val data = obj()
        data.id = n.id.toString()
        data.label = "${n.key} ${n.summary}"
        data.url = n.url
        data.state = n.stateLabel ?: n.state.name // prefer backend-provided label if present

        val el = obj()
        el.data = data
        list.add(el)
    }

    edges.forEach { e ->
        val data = obj()
        data.id = "${e.fromId}->${e.toId}"
        data.source = e.fromId.toString()
        data.target = e.toId.toString()
        data.label = e.label?.toString() ?: ""
        // Ensure color is a valid CSS color string, e.g. "#RRGGBB" or "rgb(...)"
        data.color = e.color?.toString() ?: "#888888"

        val el = obj()
        el.data = data
        list.add(el)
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
            property("background-color", "#FFF")
        }
    })

    DisposableEffect(model, stateColors, containerId) {
        val root = document.getElementById(containerId) as HTMLElement?
        if (root != null) {
            cyInstance?.destroy()

            val bgColorFn: (dynamic) -> Any = { ele ->
                val s = ele.data("state") as String
                stateColors[s] ?: "#888"
            }

            val coreStyle = js("({})")
            coreStyle.selector = "core"
            coreStyle.style = js("({})")
            coreStyle.style["background-color"] = "#FFF" // white background


            val nodeStyle = js("({})")
            nodeStyle.selector = "node"
            nodeStyle.style = js("({})")
            nodeStyle.style["background-color"] = bgColorFn
            nodeStyle.style["label"] = "data(label)"
            nodeStyle.style["font-size"] = 9
            nodeStyle.style["font-family"] = "Inter, Segoe UI, Roboto, system-ui, -apple-system, sans-serif"
            nodeStyle.style["font-weight"] = 400

            val edgeStyle = js("({})")
            edgeStyle.selector = "edge"
            edgeStyle.style = js("({})")
            edgeStyle.style["curve-style"] = "bezier"
            edgeStyle.style["target-arrow-shape"] = "triangle"
            edgeStyle.style["line-color"] = "data(color)"
            edgeStyle.style["target-arrow-color"] = "data(color)"
            edgeStyle.style["width"] = 2

            val layout = js("({})")
            layout.name = "cose"

            val options = js("({})")
            options.container = root
            options.elements = toCytoscapeElements(model.nodes, model.edges)
            console.log("Elements:", js("JSON.stringify")(options.elements))

            options.style = arrayOf(coreStyle, nodeStyle, edgeStyle)
            options.layout = layout

            val cy = cytoscape(options)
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