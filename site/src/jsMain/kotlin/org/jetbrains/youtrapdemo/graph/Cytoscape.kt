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
        // Default label: show only the issue key (number)
        data.key = n.key
        data.label = n.key
        // Keep summary available for hover
        data.summary = n.summary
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


            // Helpers to compute nice border colors based on the node fill color
            fun parseHex(c: String): Triple<Int, Int, Int> {
                val hex = c.removePrefix("#")
                val r = hex.substring(0, 2).toInt(16)
                val g = hex.substring(2, 4).toInt(16)
                val b = hex.substring(4, 6).toInt(16)
                return Triple(r, g, b)
            }
            fun clamp(v: Int) = v.coerceIn(0, 255)
            fun toHex(v: Int) = v.toString(16).padStart(2, '0')
            fun rgbToHex(r: Int, g: Int, b: Int) = "#${'$'}{toHex(r)}${'$'}{toHex(g)}${'$'}{toHex(b)}"
            fun darkenHex(hex: String, factor: Double): String {
                val (r0, g0, b0) = parseHex(hex)
                val r = clamp((r0 * (1.0 - factor)).toInt())
                val g = clamp((g0 * (1.0 - factor)).toInt())
                val b = clamp((b0 * (1.0 - factor)).toInt())
                return rgbToHex(r, g, b)
            }
            fun lightenHex(hex: String, factor: Double): String {
                val (r0, g0, b0) = parseHex(hex)
                val r = clamp((r0 + (255 - r0) * factor).toInt())
                val g = clamp((g0 + (255 - g0) * factor).toInt())
                val b = clamp((b0 + (255 - b0) * factor).toInt())
                return rgbToHex(r, g, b)
            }

            val borderColorFn: (dynamic) -> Any = { ele ->
                val s = ele.data("state") as String
                val base = stateColors[s] ?: "#888888"
                try { darkenHex(base, 0.35) } catch (t: dynamic) { base }
            }
            val borderHoverColorFn: (dynamic) -> Any = { ele ->
                val s = ele.data("state") as String
                val base = stateColors[s] ?: "#888888"
                try { lightenHex(base, 0.12) } catch (t: dynamic) { base }
            }

            val nodeStyle = js("({})")
            nodeStyle.selector = "node"
            nodeStyle.style = js("({})")
            nodeStyle.style["shape"] = "round-rectangle"
            nodeStyle.style["background-color"] = bgColorFn
            nodeStyle.style["label"] = "data(label)"
            // Make nodes wider and less tall (more rectangular than square)
            nodeStyle.style["width"] = 50
            nodeStyle.style["height"] = 15
            nodeStyle.style["font-size"] = 6
            nodeStyle.style["font-family"] = "Inter, Segoe UI, Roboto, system-ui, -apple-system, sans-serif"
            nodeStyle.style["font-weight"] = 600
            nodeStyle.style["text-valign"] = "center"
            nodeStyle.style["text-halign"] = "center"
            nodeStyle.style["text-wrap"] = "wrap"
            nodeStyle.style["text-max-width"] = "50px"
            nodeStyle.style["padding"] = "4px"
            nodeStyle.style["cursor"] = "pointer"
            // Nice border & subtle shadow
            nodeStyle.style["border-width"] = 0.5
            nodeStyle.style["border-style"] = "solid"
            nodeStyle.style["border-color"] = borderColorFn
            nodeStyle.style["border-opacity"] = 0.5
            nodeStyle.style["shadow-blur"] = 4
            nodeStyle.style["shadow-color"] = "#000000"
            nodeStyle.style["shadow-opacity"] = 0.08
            nodeStyle.style["shadow-offset-x"] = 0
            nodeStyle.style["shadow-offset-y"] = 1

            // Hover: emphasize border and use a lighter accent
            val nodeHoverStyle = js("({})")
            nodeHoverStyle.selector = "node:hover"
            nodeHoverStyle.style = js("({})")
            nodeHoverStyle.style["border-width"] = 0.3
            nodeHoverStyle.style["border-color"] = borderHoverColorFn
            nodeHoverStyle.style["shadow-blur"] = 6
            nodeHoverStyle.style["shadow-opacity"] = 0.14

            val edgeStyle = js("({})")
            edgeStyle.selector = "edge"
            edgeStyle.style = js("({})")
            edgeStyle.style["curve-style"] = "bezier"
            edgeStyle.style["target-arrow-shape"] = "triangle"
            edgeStyle.style["line-color"] = "data(color)"
            edgeStyle.style["target-arrow-color"] = "data(color)"
            edgeStyle.style["width"] = 1

            val layout = js("({})")
            layout.name = "cose"

            val options = js("({})")
            options.container = root
            options.elements = toCytoscapeElements(model.nodes, model.edges)
            console.log("Elements:", js("JSON.stringify")(options.elements))

            options.style = arrayOf(coreStyle, nodeStyle, edgeStyle, nodeHoverStyle)
            options.layout = layout

            val cy = cytoscape(options)

            // On hover: show issue summary instead of key
            cy.on("mouseover", "node") { evt: dynamic ->
                val t = evt.target
                val summary = t.data("summary") as String? ?: ""
                if (summary.isNotBlank()) t.data("label", summary)
            }
            // On leave: restore key as the label
            cy.on("mouseout", "node") { evt: dynamic ->
                val t = evt.target
                val key = t.data("key") as String? ?: t.id() as String
                t.data("label", key)
            }

            // Click opens YouTrack issue URL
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